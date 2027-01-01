package com.lumina.design

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

fun applySystemTheme(ctx: Context) {
    val night = ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    Bg = if (night) Color(0xFF0B0B0E) else Color(0xFFF4F5F0)
    Card = if (night) Color(0xFF1C1C22) else Color.White
}

private fun applyChosenTheme(ctx: Context) {
    when (ctx.settings().getString("Theme mode", "Dark")) {
        "AMOLED" -> { Bg = Color.Black; Card = Color(0xFF101014) }
        "Light" -> { Bg = Color(0xFFF4F5F0); Card = Color.White }
        else -> { Bg = Color(0xFF0B0B0E); Card = Color(0xFF1C1C22) }
    }
}

@Composable fun ExtraSettings() {
    val ctx = LocalContext.current
    val prefs = ctx.settings()
    var follow by remember { mutableStateOf(prefs.getBoolean("follow_system", false)) }
    var night by remember { mutableStateOf(prefs.getString("Night filter", "Off") == "On") }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Card).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Toggle("Follow system theme", "Light or dark, as your phone is set", follow) {
            follow = it
            prefs.edit().putBoolean("follow_system", it).apply()
            if (it) applySystemTheme(ctx) else applyChosenTheme(ctx)
        }
        Toggle("Night filter", "Warm tint over videos", night) {
            night = it
            prefs.edit().putString("Night filter", if (it) "On" else "Off").apply()
        }
    }
}

@Composable private fun Toggle(title: String, note: String, on: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(note, fontSize = 10.sp, color = Muted)
        }
        Switch(on, change)
    }
}
