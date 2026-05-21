package com.chargercontrol.service

import android.app.*
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.chargercontrol.MainActivity
import com.chargercontrol.data.Prefs
import com.chargercontrol.utils.BatteryControl
import com.chargercontrol.utils.LogStore
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Calendar

class ChargingService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var prefs: Prefs
    private lateinit var notificationManager: NotificationManager
    private val channelId = "charging_limit_channel"
    private val alertChannelId = "battery_alert_channel"

    private enum class StopReason { NONE, LIMIT_REACHED, THERMAL_CUTOFF, SCHEDULE_PAUSED }
    private var stopReason = StopReason.NONE
    private var isBypassActive = false
    private var tempAlarmTriggered = false
    private var currentAlarmTriggered = false

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        notificationManager = getSystemService(NotificationManager::class.java)
        createNotificationChannel()
        createAlarmChannel()
        startForeground(1, buildNotification("Monitoring charging limit..."))
        monitorBattery()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Battery Control Service",
                NotificationManager.IMPORTANCE_LOW
            )
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createAlarmChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                alertChannelId,
                "Battery Alert Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts for temperature, current, and scheduled charging events"
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): android.app.Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("Battery Control Active")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(text: String) {
        notificationManager.notify(1, buildNotification(text))
    }

    private fun sendAlarmNotification(message: String) {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, alertChannelId)
            .setContentTitle("ChargerControl Alert")
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        notificationManager.notify(2, notification)
    }

    private fun monitorBattery() {
        serviceScope.launch {
            while (isActive) {
                val isEnabled = prefs.enabledFlow.first()
                val limit = prefs.limitFlow.first()
                val thermalOn = prefs.thermalFlow.first()
                val maxTemp = prefs.maxTempFlow.first()
                val autoBypass = prefs.autoBypassFlow.first()
                val scheduleEnabled = prefs.scheduleFlow.first()
                val scheduleStart = prefs.scheduleStartFlow.first()
                val scheduleEnd = prefs.scheduleEndFlow.first()
                val alarmEnabled = prefs.alarmFlow.first()
                val tempAlarm = prefs.tempAlarmFlow.first()
                val currentAlarm = prefs.currentAlarmFlow.first()

                if (!isEnabled) {
                    stopSelf()
                    return@launch
                }

                val currentLevel = BatteryControl.getBatteryLevel(this@ChargingService)
                val currentTemp = BatteryControl.getTemperature(this@ChargingService)
                val currentMa = BatteryControl.getFormattedCurrent(this@ChargingService)

                val nowHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                val scheduleAllowed = !scheduleEnabled || isWithinSchedule(scheduleStart, scheduleEnd, nowHour)

                if (!scheduleAllowed) {
                    if (stopReason != StopReason.SCHEDULE_PAUSED) {
                        BatteryControl.setChargingLimit(false)
                        stopReason = StopReason.SCHEDULE_PAUSED
                        val message = "🚫 Charging dijeda sesuai jadwal sampai ${formatHour(scheduleEnd)}"
                        updateNotification(message)
                        LogStore.appendLog(this@ChargingService, message)
                    }
                    delay(10000)
                    continue
                }

                if (stopReason == StopReason.SCHEDULE_PAUSED) {
                    stopReason = StopReason.NONE
                    val message = "✅ Jadwal aktif — charging kembali"
                    updateNotification(message)
                    LogStore.appendLog(this@ChargingService, message)
                }

                if (alarmEnabled) {
                    if (currentTemp >= tempAlarm && !tempAlarmTriggered) {
                        tempAlarmTriggered = true
                        sendAlarmNotification("Suhu baterai tinggi: ${currentTemp}°C")
                        LogStore.appendLog(this@ChargingService, "Alarm suhu: ${currentTemp}°C")
                    } else if (currentTemp < tempAlarm - 2) {
                        tempAlarmTriggered = false
                    }

                    if (kotlin.math.abs(currentMa) >= currentAlarm && !currentAlarmTriggered) {
                        currentAlarmTriggered = true
                        sendAlarmNotification("Arus tinggi terdeteksi: ${currentMa.toInt()} mA")
                        LogStore.appendLog(this@ChargingService, "Alarm arus: ${currentMa.toInt()} mA")
                    } else if (kotlin.math.abs(currentMa) < currentAlarm - 100) {
                        currentAlarmTriggered = false
                    }
                }

                if (isBypassActive) {
                    delay(10000)
                    continue
                }

                if (thermalOn && currentTemp >= maxTemp) {
                    if (stopReason != StopReason.THERMAL_CUTOFF) {
                        BatteryControl.setChargingLimit(false)
                        stopReason = StopReason.THERMAL_CUTOFF
                        val message = "⚠️ Charging dihentikan — Suhu ${currentTemp}°C (batas ${maxTemp.toInt()}°C)"
                        updateNotification(message)
                        LogStore.appendLog(this@ChargingService, message)
                        if (autoBypass) activateAutoBypass("Suhu terlalu tinggi")
                    }
                    delay(10000)
                    continue
                }

                if (stopReason == StopReason.THERMAL_CUTOFF) {
                    if (currentLevel < limit) {
                        BatteryControl.setChargingLimit(true)
                        stopReason = StopReason.NONE
                        val message = "✅ Suhu normal — Charging dilanjutkan ($currentLevel%)"
                        updateNotification(message)
                        LogStore.appendLog(this@ChargingService, message)
                        if (autoBypass && isBypassActive) deactivateBypass("Suhu normal kembali")
                    }
                    delay(10000)
                    continue
                }

                when {
                    currentLevel >= limit -> {
                        if (stopReason != StopReason.LIMIT_REACHED) {
                            BatteryControl.setChargingLimit(false)
                            stopReason = StopReason.LIMIT_REACHED
                            val message = "🔋 Limit tercapai — Charging berhenti di $limit%"
                            updateNotification(message)
                            LogStore.appendLog(this@ChargingService, message)
                            if (autoBypass) activateAutoBypass("Limit charging tercapai")
                        }
                    }
                    currentLevel <= (limit - 2) && stopReason == StopReason.LIMIT_REACHED -> {
                        BatteryControl.setChargingLimit(true)
                        stopReason = StopReason.NONE
                        val message = "⚡ Charging aktif — Level: $currentLevel% | Limit: $limit%"
                        updateNotification(message)
                        LogStore.appendLog(this@ChargingService, message)
                        if (autoBypass && isBypassActive) deactivateBypass("Kembali ke mode normal")
                    }
                    else -> {
                        updateNotification("⚡ Charging aktif — Level: $currentLevel% | Limit: $limit% | Suhu: ${currentTemp}°C")
                    }
                }

                delay(10000)
            }
        }
    }

    private fun isWithinSchedule(startHour: Int, endHour: Int, currentHour: Int): Boolean {
        return if (startHour <= endHour) {
            currentHour in startHour until endHour
        } else {
            currentHour >= startHour || currentHour < endHour
        }
    }

    private fun formatHour(hour: Int): String {
        val normalized = (hour + 24) % 24
        return String.format("%02d:00", normalized)
    }

    private fun activateAutoBypass(reason: String) {
        if (isBypassActive) return
        isBypassActive = true
        serviceScope.launch {
            withContext(Dispatchers.IO) {
                BatteryControl.executeRoot("echo 1 > /sys/class/power_supply/battery/input_suspend")
                BatteryControl.executeRoot("echo 0 > /sys/class/power_supply/battery/charging_enabled")
                BatteryControl.executeRoot("echo 0 > /sys/class/power_supply/main/charging_enabled")
            }
            val message = "⚡ Auto bypass aktif — $reason"
            updateNotification(message)
            LogStore.appendLog(this@ChargingService, message)
        }
    }

    private fun deactivateBypass(reason: String) {
        if (!isBypassActive) return
        isBypassActive = false
        serviceScope.launch {
            withContext(Dispatchers.IO) {
                BatteryControl.executeRoot("echo 0 > /sys/class/power_supply/battery/input_suspend")
                BatteryControl.executeRoot("echo 1 > /sys/class/power_supply/battery/charging_enabled")
                BatteryControl.executeRoot("echo 1 > /sys/class/power_supply/main/charging_enabled")
            }
            val message = "✅ Auto bypass nonaktif — $reason"
            updateNotification(message)
            LogStore.appendLog(this@ChargingService, message)
        }
    }

    companion object {
        const val ACTION_BYPASS_ON = "com.chargercontrol.BYPASS_ON"
        const val ACTION_BYPASS_OFF = "com.chargercontrol.BYPASS_OFF"
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_BYPASS_ON -> {
                isBypassActive = true
                serviceScope.launch {
                    withContext(Dispatchers.IO) {
                        BatteryControl.executeRoot("echo 1 > /sys/class/power_supply/battery/input_suspend")
                        BatteryControl.executeRoot("echo 0 > /sys/class/power_supply/battery/charging_enabled")
                        BatteryControl.executeRoot("echo 0 > /sys/class/power_supply/main/charging_enabled")
                    }
                    updateNotification("⚡ Bypass Mode AKTIF — Daya masuk diputus")
                }
            }
            ACTION_BYPASS_OFF -> {
                isBypassActive = false
                serviceScope.launch {
                    withContext(Dispatchers.IO) {
                        BatteryControl.executeRoot("echo 0 > /sys/class/power_supply/battery/input_suspend")
                        BatteryControl.executeRoot("echo 1 > /sys/class/power_supply/battery/charging_enabled")
                        BatteryControl.executeRoot("echo 1 > /sys/class/power_supply/main/charging_enabled")
                    }
                    updateNotification("✅ Bypass Mode OFF — Kembali ke mode normal")
                }
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        serviceScope.cancel()
        BatteryControl.setChargingLimit(true)
        super.onDestroy()
    }
}
