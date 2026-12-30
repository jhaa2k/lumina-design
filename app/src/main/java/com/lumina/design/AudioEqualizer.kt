package com.lumina.design

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val eqLabels = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
private val eqKeys = (0..9).map { "eq_band_$it" }
private val eqFrequenciesMilliHz = listOf(31000, 62000, 125000, 250000, 500000, 1000000, 2000000, 4000000, 8000000, 16000000)
private val eqPresets = linkedMapOf(
    "Flat" to listOf(0,0,0,0,0,0,0,0,0,0),
    "Cinema" to listOf(4,5,3,0,1,3,4,4,3,2),
    "Music" to listOf(3,4,2,0,-1,1,2,3,3,2),
    "Voice" to listOf(-2,-1,0,2,4,4,3,1,0,-1),
    "Rock" to listOf(4,3,1,-1,-2,1,3,4,4,3)
)

class AudioEffectsController(context: Context, sessionId: Int) {
    private val prefs = context.settings()
    private val equalizer = runCatching { Equalizer(0, sessionId).apply { enabled = true } }.getOrNull()
    private val bass = runCatching { BassBoost(0, sessionId).apply { enabled = true } }.getOrNull()
    private val virtualizer = runCatching { Virtualizer(0, sessionId).apply { enabled = true } }.getOrNull()
    private val loudness = runCatching { LoudnessEnhancer(sessionId).apply { enabled = true } }.getOrNull()

    fun apply() {
        val eq = equalizer
        if (eq != null) {
            val ranges = runCatching { eq.bandLevelRange }.getOrNull() ?: shortArrayOf(-1500, 1500)
            val min = ranges[0].toInt()
            val max = ranges[1].toInt()
            eqFrequenciesMilliHz.forEachIndexed { i, frequency ->
                val value = prefs.getInt(eqKeys[i], 0).coerceIn(-15, 15) * 100
                runCatching {
                    val band = eq.getBand(frequency)
                    if (band >= 0) eq.setBandLevel(band, value.coerceIn(min, max).toShort())
                }
            }
        }
        runCatching { bass?.setStrength((prefs.getInt("eq_bass", 40).coerceIn(0, 100) * 10).toShort()) }
        runCatching { virtualizer?.setStrength((prefs.getInt("eq_virtual", 30).coerceIn(0, 100) * 10).toShort()) }
        runCatching { loudness?.setTargetGain(prefs.getInt("eq_loudness", 25).coerceIn(0, 100) * 30) }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bass?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudness?.release() }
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
        title = { Text("Equaliser") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    eqPresets.forEach { (name, values) ->
                        val selected = eqKeys.indices.all { prefs.getInt(eqKeys[it], 0) == values[it] }
                        FilterChip(selected, onClick = {
                            eqKeys.forEachIndexed { i, key -> prefs.edit().putInt(key, values[i]).apply() }
                            prefs.edit().putString("eq_preset", name).apply()
                            revision++
                        }, label = { Text(name, fontSize = 10.sp) })
                    }
                }
                Text("10-band equaliser · dB", color = Muted, fontSize = 10.sp)
                eqLabels.forEachIndexed { i, label ->
                    var value by remember(revision, i) { mutableFloatStateOf(prefs.getInt(eqKeys[i], 0).toFloat()) }
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("$label Hz", fontSize = 11.sp)
                            Text(if (value > 0) "+${value.toInt()} dB" else "${value.toInt()} dB", color = Lime, fontSize = 10.sp)
                        }
                        Slider(value, { value = it; prefs.edit().putInt(eqKeys[i], it.toInt()).putString("eq_preset", "Custom").apply(); revision++ }, valueRange = -15f..15f)
                    }
                }
                var bass by remember(revision) { mutableFloatStateOf(prefs.getInt("eq_bass", 40).toFloat()) }
                var virtual by remember(revision) { mutableFloatStateOf(prefs.getInt("eq_virtual", 30).toFloat()) }
                var loudness by remember(revision) { mutableFloatStateOf(prefs.getInt("eq_loudness", 25).toFloat()) }
                Text("Bass boost  ${bass.toInt()}%", fontSize = 11.sp)
                Slider(bass, { bass = it; prefs.edit().putInt("eq_bass", it.toInt()).apply(); revision++ }, valueRange = 0f..100f)
                Text("Virtualiser  ${virtual.toInt()}%", fontSize = 11.sp)
                Slider(virtual, { virtual = it; prefs.edit().putInt("eq_virtual", it.toInt()).apply(); revision++ }, valueRange = 0f..100f)
                Text("Loudness  ${loudness.toInt()}%", fontSize = 11.sp)
                Slider(loudness, { loudness = it; prefs.edit().putInt("eq_loudness", it.toInt()).apply(); revision++ }, valueRange = 0f..100f)
                Text("Available audio effects depend on your device. Changes apply when the next video starts.", color = Muted, fontSize = 9.sp)
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.End) {
                TextButton(onClick = {
                    eqKeys.forEach { prefs.edit().putInt(it, 0).apply() }
                    prefs.edit().putInt("eq_bass", 0).putInt("eq_virtual", 0).putInt("eq_loudness", 0).putString("eq_preset", "Flat").apply()
                    revision++
                }) { Text("Reset") }
                TextButton(onClick = onDismiss) { Text("Done", color = Lime) }
            }
        }
    )
}
