package com.example.antharjala.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.antharjala.ui.theme.*

@Composable
fun HomeScreen(navController: NavController) {
    Scaffold(containerColor = Night) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Anthar-Jala", color = TextMain, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("Community Groundwater Monitoring", color = TextMuted)

            FeatureCard("🔎 Check Before You Drill", "How deep are the wells around you?") { navController.navigate("nearby") }
            FeatureCard("💧 Add Borewell Data", "Share your well with the community") { navController.navigate("add") }
            FeatureCard("📍 Water Map", "Every well, coloured by depth") { navController.navigate("map") }
            FeatureCard("🔥 Heat Map", "Where wells have to go deepest") { navController.navigate("heatmap") }
            FeatureCard("📊 Analytics", "Compare villages and export data") { navController.navigate("analytics") }
            FeatureCard("🔔 Water Alerts", "Wells deeper than $CRITICAL_ABOVE_FT ft") { navController.navigate("alerts") }
            FeatureCard("📘 Recharge Guide", "Ways to refill groundwater") { navController.navigate("recharge") }
        }
    }
}

@Composable
fun FeatureCard(title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = NightCard),
        onClick = onClick
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(title, color = TextMain, fontSize = 18.sp)
            Text(subtitle, color = TextMuted, fontSize = 14.sp)
        }
    }
}
