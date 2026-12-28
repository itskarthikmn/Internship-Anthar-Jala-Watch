package com.example.antharjala

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.*
import com.example.antharjala.ui.screens.*
import com.example.antharjala.ui.theme.AntharJalaTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // White status bar icons, because the app is always dark.
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        super.onCreate(savedInstanceState)

        // Connect straight away, so wells saved offline upload even if no other screen is opened.
        BorewellRepository.start()

        setContent {
            AntharJalaTheme {
                val navController = rememberNavController()
                val back: () -> Unit = { navController.navigateUp() }

                NavHost(navController = navController, startDestination = "home") {
                    composable("home") { HomeScreen(navController) }
                    composable("add") { AddBorewellScreen(back) }
                    composable("nearby") { NearbyScreen(back) }
                    composable("map") { MapScreen(back) }
                    composable("analytics") { AnalyticsScreen(back) }
                    composable("alerts") { AlertsScreen(back) }
                    composable("recharge") { RechargeGuideScreen(back) }
                    composable("heatmap") { HeatMapScreen(back) }
                }
            }
        }
    }
}
