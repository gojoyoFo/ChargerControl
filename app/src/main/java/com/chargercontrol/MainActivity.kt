package com.chargercontrol

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import com.chargercontrol.ui.theme.*
import androidx.activity.ComponentActivity
import com.chargercontrol.ui.theme.*
import androidx.activity.compose.setContent
import com.chargercontrol.ui.theme.*
import androidx.compose.foundation.layout.padding
import com.chargercontrol.ui.theme.*
import androidx.compose.material.icons.Icons
import com.chargercontrol.ui.theme.*
import androidx.compose.material.icons.rounded.Bolt
import com.chargercontrol.ui.theme.*
import androidx.compose.material.icons.rounded.Home
import com.chargercontrol.ui.theme.*
import androidx.compose.material.icons.rounded.Settings
import com.chargercontrol.ui.theme.*
import androidx.compose.material3.*
import com.chargercontrol.ui.theme.*
import androidx.compose.runtime.getValue
import com.chargercontrol.ui.theme.*
import androidx.compose.ui.Modifier
import com.chargercontrol.ui.theme.*
import androidx.compose.ui.graphics.Color
import com.chargercontrol.ui.theme.*
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.chargercontrol.ui.theme.*
import androidx.navigation.compose.NavHost
import com.chargercontrol.ui.theme.*
import androidx.navigation.compose.composable
import com.chargercontrol.ui.theme.*
import androidx.navigation.compose.currentBackStackEntryAsState
import com.chargercontrol.ui.theme.*
import androidx.navigation.compose.rememberNavController
import com.chargercontrol.service.ChargingService
import com.chargercontrol.ui.screens.HomeScreen
import com.chargercontrol.ui.screens.SettingsScreen
import com.chargercontrol.ui.screens.StatusScreen
import com.chargercontrol.ui.theme.ChargerControlTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        initAppCore()

        setContent {
            ChargerControlTheme {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                Scaffold(
                    bottomBar = {
                        NavigationBar(
                            containerColor = BgCardDeep
                        ) {
                            NavigationBarItem(
                                icon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                                label = { Text("Home") },
                                selected = currentRoute == "home",
                                onClick = {
                                    navController.navigate("home") {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = GreenNeon,
                                    selectedTextColor = GreenNeon,
                                    indicatorColor = Color.Transparent,
                                    unselectedIconColor = Color.Gray,
                                    unselectedTextColor = Color.Gray
                                )
                            )
                            NavigationBarItem(
                                icon = { Icon(Icons.Rounded.Bolt, contentDescription = null) },
                                label = { Text("Status") },
                                selected = currentRoute == "status",
                                onClick = {
                                    navController.navigate("status") {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = GreenNeon,
                                    selectedTextColor = GreenNeon,
                                    indicatorColor = Color.Transparent,
                                    unselectedIconColor = Color.Gray,
                                    unselectedTextColor = Color.Gray
                                )
                            )
                            NavigationBarItem(
                                icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                label = { Text("Settings") },
                                selected = currentRoute == "settings",
                                onClick = {
                                    navController.navigate("settings") {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = GreenNeon,
                                    selectedTextColor = GreenNeon,
                                    indicatorColor = Color.Transparent,
                                    unselectedIconColor = Color.Gray,
                                    unselectedTextColor = Color.Gray
                                )
                            )
                        }
                    }
                ) { padding ->
                    NavHost(
                        navController = navController,
                        startDestination = "home",
                        modifier = Modifier.padding(padding)
                    ) {
                        composable("home") { HomeScreen() }
                        composable("status") { StatusScreen() }
                        composable("settings") { SettingsScreen() }
                    }
                }
            }
        }
    }

    private fun initAppCore() {
        checkRoot()
        requestPermissions()
        startChargingService()
    }

    private fun checkRoot() {
        Thread {
            try {
                Runtime.getRuntime().exec("su")
            } catch (e: Exception) {}
        }.start()
    }

    private fun requestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
        }

        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!pm.isIgnoringBatteryOptimizations(packageName)) {
            try {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            } catch (e: Exception) {}
        }
    }

    private fun startChargingService() {
        val intent = Intent(this, ChargingService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }
}
