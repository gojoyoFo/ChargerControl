package com.chargercontrol.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chargercontrol.R
import com.chargercontrol.data.Prefs
import com.chargercontrol.ui.theme.*
import com.chargercontrol.utils.BatteryControl
import com.chargercontrol.utils.SystemTweaks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { Prefs(context) }

    val thermalEnabled by prefs.thermalFlow.collectAsState(initial = false)
    val maxTemp by prefs.maxTempFlow.collectAsState(initial = 40f)
    val powerSaveEnabled by prefs.powerSaveFlow.collectAsState(initial = false)
    val autoBypassEnabled by prefs.autoBypassFlow.collectAsState(initial = false)
    val scheduleEnabled by prefs.scheduleFlow.collectAsState(initial = false)
    val scheduleStart by prefs.scheduleStartFlow.collectAsState(initial = 23)
    val scheduleEnd by prefs.scheduleEndFlow.collectAsState(initial = 7)
    val alarmEnabled by prefs.alarmFlow.collectAsState(initial = true)
    val tempAlarm by prefs.tempAlarmFlow.collectAsState(initial = 45f)
    val currentAlarm by prefs.currentAlarmFlow.collectAsState(initial = 2000f)
    val isAmoledMode by prefs.amoledFlow.collectAsState(initial = true)

    var showInfo by remember { mutableStateOf(false) }
    var toastMsg by remember { mutableStateOf<String?>(null) }

    toastMsg?.let {
        Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
        toastMsg = null
    }

    val bgColor = if (isAmoledMode) Color.Black else Color(0xFF1C1C1E)
    val cardColor = if (isAmoledMode) BgCardAlt else Color(0xFF2C2C2E)
    val textColor = Color.White
    val subtitleColor = if (isAmoledMode) Color.Gray else Color(0xFFAAAAAA)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp, top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Settings", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = textColor)
            IconButton(onClick = { scope.launch { prefs.setAmoled(!isAmoledMode) } }) {
                Icon(
                    if (isAmoledMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = null,
                    tint = textColor
                )
            }
        }

        Text("PROTEKSI", color = GreenNeon, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp, start = 4.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).background(RedAlert.copy(alpha = 0.1f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Thermostat, null, tint = RedAlert)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Thermal Cut-off", color = textColor, fontWeight = FontWeight.Bold)
                        Text("Hentikan pengisian saat suhu tinggi", color = subtitleColor, fontSize = 12.sp)
                    }
                    Switch(
                        checked = thermalEnabled,
                        onCheckedChange = { scope.launch { prefs.setThermal(it) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = GreenNeon)
                    )
                }

                if (thermalEnabled) {
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Batas Suhu", color = subtitleColor, fontSize = 12.sp)
                        Text("${maxTemp.toInt()}°C", color = RedAlert, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = maxTemp,
                        onValueChange = { scope.launch { prefs.setMaxTemp(it) } },
                        valueRange = 35f..50f,
                        steps = 14,
                        colors = SliderDefaults.colors(thumbColor = RedAlert, activeTrackColor = RedAlert)
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        Text("HARDWARE", color = OrangeWarn, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp, start = 4.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(40.dp).background(OrangeWarn.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Memory, null, tint = OrangeWarn)
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("CPU Power Save", color = textColor, fontWeight = FontWeight.Bold)
                    Text("Optimasi penggunaan daya prosesor", color = subtitleColor, fontSize = 12.sp)
                }
                Switch(
                    checked = powerSaveEnabled,
                    onCheckedChange = { enabled ->
                        scope.launch {
                            prefs.setPowerSave(enabled)
                            withContext(Dispatchers.IO) { BatteryControl.optimizeKernel(enabled) }
                            toastMsg = if (enabled) "CPU Power Save aktif" else "CPU Power Save nonaktif"
                        }
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = OrangeWarn)
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Text("JADWAL", color = BlueSystem, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp, start = 4.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).background(BlueInfo.copy(alpha = 0.1f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Schedule, null, tint = BlueInfo)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Charging Terjadwal", color = textColor, fontWeight = FontWeight.Bold)
                        Text("Batasi charging hanya di jam tertentu", color = subtitleColor, fontSize = 12.sp)
                    }
                    Switch(
                        checked = scheduleEnabled,
                        onCheckedChange = { scope.launch { prefs.setSchedule(it) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = BlueInfo)
                    )
                }

                if (scheduleEnabled) {
                    Spacer(Modifier.height(16.dp))
                    Text("Mulai: ${String.format("%02d:00", scheduleStart)}", color = subtitleColor, fontSize = 12.sp)
                    Slider(
                        value = scheduleStart.toFloat(),
                        onValueChange = { scope.launch { prefs.setScheduleStart(it.toInt()) } },
                        valueRange = 0f..23f,
                        steps = 23,
                        colors = SliderDefaults.colors(thumbColor = BlueInfo, activeTrackColor = BlueInfo)
                    )
                    Text("Berhenti: ${String.format("%02d:00", scheduleEnd)}", color = subtitleColor, fontSize = 12.sp)
                    Slider(
                        value = scheduleEnd.toFloat(),
                        onValueChange = { scope.launch { prefs.setScheduleEnd(it.toInt()) } },
                        valueRange = 0f..23f,
                        steps = 23,
                        colors = SliderDefaults.colors(thumbColor = BlueInfo, activeTrackColor = BlueInfo)
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        Text("OTOMATIS", color = BlueSystem, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp, start = 4.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).background(OrangeWarn.copy(alpha = 0.1f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, null, tint = OrangeWarn)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto Bypass", color = textColor, fontWeight = FontWeight.Bold)
                        Text("Hentikan charging otomatis saat kondisi kritis", color = subtitleColor, fontSize = 12.sp)
                    }
                    Switch(
                        checked = autoBypassEnabled,
                        onCheckedChange = { scope.launch { prefs.setAutoBypass(it) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = OrangeWarn)
                    )
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Alarm kondisi", color = textColor, fontWeight = FontWeight.Bold)
                    Switch(
                        checked = alarmEnabled,
                        onCheckedChange = { scope.launch { prefs.setAlarm(it) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = GreenNeon)
                    )
                }

                if (alarmEnabled) {
                    Spacer(Modifier.height(16.dp))
                    Text("Ambang suhu: ${tempAlarm.toInt()}°C", color = subtitleColor, fontSize = 12.sp)
                    Slider(
                        value = tempAlarm,
                        onValueChange = { scope.launch { prefs.setTempAlarm(it) } },
                        valueRange = 40f..55f,
                        steps = 15,
                        colors = SliderDefaults.colors(thumbColor = RedAlert, activeTrackColor = RedAlert)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Ambang arus: ${currentAlarm.toInt()} mA", color = subtitleColor, fontSize = 12.sp)
                    Slider(
                        value = currentAlarm,
                        onValueChange = { scope.launch { prefs.setCurrentAlarm(it) } },
                        valueRange = 500f..4000f,
                        steps = 35,
                        colors = SliderDefaults.colors(thumbColor = CyanAccent, activeTrackColor = CyanAccent)
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        Text("SISTEM", color = BlueSystem, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp, start = 4.dp))

        SettingsTile(
            icon = Icons.Rounded.History,
            title = "Kalibrasi Baterai",
            subtitle = "Mereset data statistik baterai sistem",
            iconColor = BlueSystem,
            cardColor = cardColor,
            textColor = textColor,
            subtitleColor = subtitleColor
        ) {
            scope.launch {
                val result = withContext(Dispatchers.IO) { SystemTweaks.resetBatteryStats() }
                toastMsg = if (result) "Kalibrasi berhasil" else "Kalibrasi gagal"
            }
        }

        Spacer(Modifier.height(8.dp))

        SettingsTile(
            icon = Icons.Rounded.Refresh,
            title = "Restart Daemon",
            subtitle = "Memuat ulang layanan kontrol",
            iconColor = PurpleAccent,
            cardColor = cardColor,
            textColor = textColor,
            subtitleColor = subtitleColor
        ) {
            scope.launch {
                withContext(Dispatchers.IO) { BatteryControl.executeRoot("pkill -f com.chargercontrol") }
                toastMsg = "Daemon direstart"
            }
        }

        Spacer(Modifier.height(8.dp))

        SettingsTile(
            icon = Icons.Rounded.Terminal,
            title = "Akses Izin",
            subtitle = "Memberikan izin tulis ke node sistem",
            iconColor = textColor,
            cardColor = cardColor,
            textColor = textColor,
            subtitleColor = subtitleColor
        ) {
            scope.launch {
                withContext(Dispatchers.IO) {
                    listOf("charging_enabled", "battery_charging_enabled", "input_suspend").forEach { node ->
                        BatteryControl.executeRoot("chmod 644 /sys/class/power_supply/battery/$node")
                    }
                }
                toastMsg = "Izin berhasil diberikan"
            }
        }

        Spacer(Modifier.height(24.dp))

        Text("INFORMASI", color = subtitleColor, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp, start = 4.dp))

        SettingsTile(
            icon = Icons.Rounded.BugReport,
            title = "Cek Node Aktif",
            subtitle = "Deteksi node charging yang tersedia di device",
            iconColor = GreenNeon,
            cardColor = cardColor,
            textColor = textColor,
            subtitleColor = subtitleColor
        ) {
            scope.launch {
                val node = withContext(Dispatchers.IO) { BatteryControl.getActiveChargingNode() }
                toastMsg = "Node aktif: $node"
            }
        }

        Spacer(Modifier.height(8.dp))

        SettingsTile(
            icon = Icons.Rounded.Info,
            title = "Tentang Aplikasi",
            subtitle = "Informasi versi dan pengembang",
            iconColor = textColor,
            cardColor = cardColor,
            textColor = textColor,
            subtitleColor = subtitleColor
        ) {
            showInfo = true
        }

        Spacer(Modifier.height(50.dp))
    }

    if (showInfo) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            containerColor = if (isAmoledMode) BgCardDeep else Color(0xFF2C2C2E),
            confirmButton = {
                TextButton(onClick = { showInfo = false }) { Text("Tutup", color = BlueInfo) }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.jawa),
                        contentDescription = null,
                        modifier = Modifier.size(100.dp).clip(CircleShape).background(Color.Gray)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Java_nih_deks", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("ChargerControl v2.0", color = GreenNeon, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/Java_nih_deks"))
                            context.startActivity(intent)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BlueTelegram),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Send, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Telegram Chat")
                    }
                }
            }
        )
    }
}

@Composable
fun SettingsTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconColor: Color,
    cardColor: Color,
    textColor: Color,
    subtitleColor: Color,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(iconColor.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = iconColor, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = subtitleColor, fontSize = 12.sp)
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = subtitleColor)
        }
    }
}
