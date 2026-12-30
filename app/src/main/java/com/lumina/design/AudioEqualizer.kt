package com.lumina.design

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val eqLabels = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")
private val eqKeys = listOf("eq_60", "eq_230", "eq_910", "eq_3600", "eq_14000")

class AudioEffectsController(context: Context, sessionId: Int) {
    private val prefs = context.settings()
    private val equalizer = runCatching { Equalizer(0, sessionId).apply { enabled = true } }.getOrNull()
    private val bass = runCatching { BassBoost(0, sessionId).apply { enabled = true } }.getOrNull()
    private val virtualizer = runCatching { Virtualizer(0, sessionId).apply { enabled = true } }.getOrNull()

    init { apply() }

    fun apply() {
        val eq = equalizer ?: return
        val ranges = runCatching { eq.bandLevelRange }.getOrNull() ?: shortArrayOf(-1500, 1500)
        val min = ranges[0].toInt()
        val max = ranges[1].toInt()
        eqLabels.forEachIndexed { i, _ ->
            val value = prefs.getInt(eqKeys[i], 0).coerceIn(-15, 15) * 100
            runCatching {
                val frequency = listOf(60000, 230000, 910000, 3600000, 14000000)[i]
                val band = eq.getBand(frequency)
                eq.setBandLevel(band, value.coerceIn(min, max).toShort())
            }
        }
        runCatching { bass?.setStrength(prefs.getInt("eq_bass", 0).coerceIn(0, 1000).toShort()) }
        runCatching { virtualizer?.setStrength(prefs.getInt("eq_virtual", 0).coerceIn(0, 1000).toShort()) }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bass?.release() }
        runCatching { virtualizer?.release() }
    }
}

@Composable fun AudioEqualizerDialog(onDismiss: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var revision by remember { mutableIntStateOf(0) }
    val prefs = ctx.settings()
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = Card,
        title = { Text("Audio equalizer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Fine-tune the sound for every video.", color = Muted, fontSize = 11.sp)
                eqLabels.forEachIndexed { i, label ->
                    var value by remember(revision, i) { mutableFloatStateOf(prefs.getInt(eqKeys[i], 0).toFloat()) }
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(label, fontSize = 12.sp)
                            Text("${value.toInt()} dB", color = Lime, fontSize = 11.sp)
                        }
                        Slider(value, { value = it; prefs.edit().putInt(eqKeys[i], it.toInt()).apply(); revision++ }, valueRange = -15f..15f)
                    }
                }
                var bass by remember(revision) { mutableFloatStateOf(prefs.getInt("eq_bass", 0) / 10f) }
                var virtual by remember(revision) { mutableFloatStateOf(prefs.getInt("eq_virtual", 0) / 10f) }
                Text("Bass boost  ${bass.toInt()}%", fontSize = 12.sp)
                Slider(bass, { bass = it; prefs.edit().putInt("eq_bass", (it * 10).toInt()).apply(); revision++ }, valueRange = 0f..100f)
                Text("Virtualizer  ${virtual.toInt()}%", fontSize = 12.sp)
                Slider(virtual, { virtual = it; prefs.edit().putInt("eq_virtual", (it * 10).toInt()).apply(); revision++ }, valueRange = 0f..100f)
                Text("Effect support depends on the phone's audio hardware.", color = Muted, fontSize = 10.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = { eqKeys.forEach { prefs.edit().putInt(it, 0).apply() }; prefs.edit().putInt("eq_bass", 0).putInt("eq_virtual", 0).apply(); revision++ }) { Text("Reset") }
            TextButton(onClick = onDismiss) { Text("Done", color = Lime) }
        }
    )
}
