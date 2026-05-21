package com.chargercontrol.ui.screens

import android.content.Intent
import android.os.Build
import com.chargercontrol.ui.theme.*
import androidx.compose.foundation.background
import com.chargercontrol.ui.theme.*
import androidx.compose.foundation.layout.*
import com.chargercontrol.ui.theme.*
import androidx.compose.foundation.shape.RoundedCornerShape
import com.chargercontrol.ui.theme.*
import androidx.compose.material3.*
import com.chargercontrol.ui.theme.*
import androidx.compose.runtime.*
import com.chargercontrol.ui.theme.*
import androidx.compose.ui.Alignment
import com.chargercontrol.ui.theme.*
import androidx.compose.ui.Modifier
import com.chargercontrol.ui.theme.*
import androidx.compose.ui.graphics.Color
import com.chargercontrol.ui.theme.*
import androidx.compose.ui.platform.LocalContext
import com.chargercontrol.ui.theme.*
import androidx.compose.ui.text.font.FontWeight
import com.chargercontrol.ui.theme.*
import androidx.compose.ui.unit.dp
import com.chargercontrol.ui.theme.*
import androidx.compose.ui.unit.sp
import com.chargercontrol.data.Prefs
import com.chargercontrol.service.ChargingService
import com.chargercontrol.utils.BatteryControl
import kotlinx.coroutines.launch

@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { Prefs(context) }

    val isEnabled by prefs.enabledFlow.collectAsState(initial = false)
    val limit by prefs.limitFlow.collectAsState(initial = 100)
    var currentLevel by remember { mutableStateOf(0) }
    var bypassStatus by remember { mutableStateOf("NORMAL") }

    LaunchedEffect(Unit) {
        while (true) {
            currentLevel = BatteryControl.getBatteryLevel(context)
            kotlinx.coroutines.delay(15000)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(BgPrimary).padding(20.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth().height(100.dp),
            colors = CardDefaults.cardColors(containerColor = BgCardAlt),
            shape = RoundedCornerShape(24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Service Status", color = Color.Gray, fontSize = 12.sp)
                    Text(if (isEnabled) "ACTIVE" else "INACTIVE", color = if (isEnabled) GreenNeon else RedAlert, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                }
                Switch(
                    checked = isEnabled,
                    onCheckedChange = { isChecked ->
                        scope.launch { 
                            prefs.setEnabled(isChecked)
                            val intent = Intent(context, ChargingService::class.java)
                            if (isChecked) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    context.startForegroundService(intent)
                                } else {
                                    context.startService(intent)
                                }
                            } else {
                                context.stopService(intent)
                            }
                        }
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = GreenNeon)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = if (isEnabled) BgCard else BgCard.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Charging Limit", color = if (isEnabled) Color.White else Color.Gray, fontWeight = FontWeight.Bold)
                Slider(
                    value = limit.toFloat(),
                    onValueChange = { scope.launch { prefs.setLimit(it.toInt()) } },
                    enabled = isEnabled,
                    valueRange = 50f..100f,
                    steps = 50,
                    colors = SliderDefaults.colors(thumbColor = if (isEnabled) GreenNeon else Color.DarkGray, activeTrackColor = if (isEnabled) GreenNeon else Color.DarkGray)
                )
                Text(if (isEnabled) "Batas: $limit% (Mulai isi di ${limit - 5}%)" else "Service OFF", color = Color.Gray, fontSize = 11.sp)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = BgCard),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Bypass Mode", color = Color.White, fontWeight = FontWeight.Bold)
                Text("Status: $bypassStatus", color = Color.Gray, fontSize = 12.sp)
                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = {
                            if (isEnabled) {
                                bypassStatus = "BYPASS ACTIVE"
                                val intent = Intent(context, ChargingService::class.java).apply {
                                    action = ChargingService.ACTION_BYPASS_ON
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    context.startForegroundService(intent)
                                } else {
                                    context.startService(intent)
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BgButton, contentColor = GreenNeon)
                    ) { Text("ON", fontWeight = FontWeight.ExtraBold) }
                    Button(
                        onClick = {
                            bypassStatus = "NORMAL"
                            val intent = Intent(context, ChargingService::class.java).apply {
                                action = ChargingService.ACTION_BYPASS_OFF
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                context.startForegroundService(intent)
                            } else {
                                context.startService(intent)
                            }
                        },
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BgButton, contentColor = RedAlert)
                    ) { Text("OFF", fontWeight = FontWeight.ExtraBold) }
                }
            }
        }
    }
}
