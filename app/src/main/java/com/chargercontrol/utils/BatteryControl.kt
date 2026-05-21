package com.chargercontrol.utils

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager

object BatteryControl {

    private val chargingNodes = listOf(
        "/sys/class/power_supply/battery/charging_enabled",
        "/sys/class/power_supply/main/charging_enabled",
        "/sys/class/power_supply/battery/battery_charging_enabled"
    )

    private val suspendNodes = listOf(
        "/sys/class/power_supply/battery/input_suspend",
        "/sys/class/power_supply/usb/input_suspend"
    )

    fun executeRoot(command: String): Int {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", command))
            process.waitFor()
            process.exitValue()
        } catch (e: Exception) {
            -1
        }
    }

    fun optimizeKernel(powerSave: Boolean): Int {
        val gov = if (powerSave) "powersave" else "schedutil"
        return executeRoot("echo $gov > /sys/devices/system/cpu/cpu0/cpufreq/scaling_governor")
    }

    private fun readNode(path: String): String {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", "cat $path"))
            process.inputStream.bufferedReader().use { it.readText() }.trim()
        } catch (e: Exception) {
            ""
        }
    }

    private fun writeNode(path: String, value: String): Boolean {
        val result = executeRoot("echo $value > $path")
        return result == 0
    }

    private fun nodeExists(path: String): Boolean {
        val result = executeRoot("test -f $path")
        return result == 0
    }

    fun setChargingEnabled(enable: Boolean) {
        val enableVal = if (enable) "1" else "0"
        val suspendVal = if (enable) "0" else "1"

        for (node in chargingNodes) {
            if (nodeExists(node)) {
                writeNode(node, enableVal)
            }
        }

        for (node in suspendNodes) {
            if (nodeExists(node)) {
                writeNode(node, suspendVal)
            }
        }
    }

    fun setChargingLimit(enable: Boolean) = setChargingEnabled(enable)

    fun getActiveChargingNode(): String {
        for (node in chargingNodes + suspendNodes) {
            if (nodeExists(node)) return node
        }
        return "none"
    }

    fun getBatteryLevel(context: Context): Int {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        return intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
    }

    fun getCurrentNow(): Int {
        val paths = listOf(
            "/sys/class/power_supply/battery/current_now",
            "/sys/class/power_supply/bms/current_now",
            "/sys/class/power_supply/main/current_now",
            "/sys/class/power_supply/battery/batt_current_now",
            "/sys/class/power_supply/usb/current_now"
        )
        for (path in paths) {
            val raw = readNode(path)
            val value = raw.toIntOrNull() ?: 0
            if (value != 0) return value
        }
        return 0
    }

    fun getFormattedCurrent(context: Context): Float {
        val rawCurrent = getCurrentNow()
        var currentMa = rawCurrent.toFloat()
        if (Math.abs(currentMa) > 10000) {
            currentMa /= 1000f
        }
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        if (status == BatteryManager.BATTERY_STATUS_DISCHARGING) {
            if (currentMa > 0) currentMa *= -1
        } else {
            if (currentMa < 0) currentMa *= -1
        }
        return currentMa
    }

    fun getWattage(context: Context): Float {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val voltageRaw = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val volt = voltageRaw.toFloat() / 1000f
        val amp = getFormattedCurrent(context) / 1000f
        return volt * amp
    }

    fun getBatteryTechnology(context: Context): String {
        val paths = listOf(
            "/sys/class/power_supply/battery/technology",
            "/sys/class/power_supply/battery/type",
            "/sys/class/power_supply/bms/battery_type"
        )
        for (path in paths) {
            val raw = readNode(path)
            if (raw.isNotEmpty()) return raw
        }
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        return intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "Li-ion"
    }

    fun getDesignedCapacity(context: Context): String {
        val paths = listOf(
            "/sys/class/power_supply/battery/charge_full_design",
            "/sys/class/power_supply/bms/charge_full_design",
            "/sys/class/power_supply/battery/capacity_design_uah"
        )
        for (path in paths) {
            val raw = readNode(path)
            val value = raw.toLongOrNull() ?: continue
            if (value > 0) {
                val mah = if (value > 100000) value / 1000 else value
                return "$mah mAh"
            }
        }
        return "N/A"
    }

    fun getCycleCount(): String {
        val paths = listOf(
            "/sys/class/power_supply/battery/cycle_count",
            "/sys/class/power_supply/bms/cycle_count",
            "/sys/class/power_supply/main/cycle_count"
        )
        for (path in paths) {
            val raw = readNode(path)
            if (raw.isNotEmpty() && raw != "0") return raw
        }
        return "N/A"
    }

    fun getTemperature(context: Context): Float {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val rawTemp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        return rawTemp / 10f
    }

    fun getBatteryHealth(context: Context): String {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        return when (intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            else -> "Good"
        }
    }
}
