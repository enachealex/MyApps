package com.family.kidview.updates

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun StartupScreen(checked: Boolean, parent: Boolean = false) {
    val purple = Color(0xFF6C4BF4)
    Column(Modifier.fillMaxSize().background(Color(0xFFF7F2FF)).safeDrawingPadding(),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(72.dp).clip(RoundedCornerShape(22.dp)).background(purple), contentAlignment = Alignment.Center) {
            Text("▶", color = Color.White, fontSize = 32.sp)
        }
        Spacer(Modifier.height(16.dp))
        Text(if (parent) "KidView Parent" else "KidView", color = Color(0xFF3B2A8C), fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(24.dp))
        LinearProgressIndicator(Modifier.width(208.dp), color = purple, trackColor = Color(0xFFE2DAFA))
        Spacer(Modifier.height(14.dp))
        Text(when {
            parent -> "Checking for updates…"
            !checked -> "Checking for updates and loading videos…"
            else -> "Getting your videos ready…"
        }, fontSize = 15.sp, color = Color(0xFF534875))
    }
}
