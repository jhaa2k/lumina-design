package com.lumina.design

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

object AudioEffects {
    private var equalizer: Equalizer? = null
    private var bass: BassBoost? = null
    private var loud: LoudnessEnhancer? = null

    fun apply(ctx: Context, session: Int) {
        val p = ctx.settings()
        equalizer?.release(); bass?.release(); loud?.release()
        equalizer = null; bass = null; loud = null
        if (p.getBoolean("eq_on", false)) runCatching {
            equalizer = Equalizer(0, session).apply {
                val count = numberOfBands.toInt()
                val range = bandLevelRange
                for (band in 0 until count) {
                    val level = p.getInt("eq_${band * 5 / count}", 0) * 100
                    setBandLevel(band.toShort(), level.coerceIn(range[0].toInt(), range[1].toInt()).toShort())
                }
                enabled = true
            }
        }
        val low = p.getInt("bass", 0)
        if (low > 0) runCatching { bass = BassBoost(0, session).apply { setStrength((low * 10).toShort()); enabled = true } }
        val gain = p.getInt("boost", 0)
        if (gain > 0) runCatching { loud = LoudnessEnhancer(session).apply { setTargetGain(gain * 15); enabled = true } }
    }
}

private val presets = listOf("Flat" to listOf(0, 0, 0, 0, 0), "Bass" to listOf(6, 4, 0, 0, 0), "Vocal" to listOf(-2, 0, 4, 3, 0), "Movie" to listOf(4, 1, 0, 2, 4), "Treble" to listOf(0, 0, 0, 4, 6))

@Composable fun AudioCard() {
    val prefs = LocalContext.current.settings()
    var on by remember { mutableStateOf(prefs.getBoolean("eq_on", false)) }
    val bands = remember { mutableStateListOf<Int>().apply { repeat(5) { add(prefs.getInt("eq_$it", 0)) } } }
    var bass by remember { mutableIntStateOf(prefs.getInt("bass", 0)) }
    var boost by remember { mutableIntStateOf(prefs.getInt("boost", 0)) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Card).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Audio equalizer", Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Switch(on, { on = it; prefs.edit().putBoolean("eq_on", it).apply() })
        }
        if (on) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { (name, values) ->
                    Chip(name, bands.toList() == values) {
                        values.forEachIndexed { i, v -> bands[i] = v; prefs.edit().putInt("eq_$i", v).apply() }
                    }
                }
            }
            listOf("Low", "Low-mid", "Mid", "High-mid", "High").forEachIndexed { i, label ->
                Level("$label  ${bands[i]} dB", bands[i], -12f..12f) { bands[i] = it; prefs.edit().putInt("eq_$i", it).apply() }
            }
        }
        Level("Bass boost  $bass%", bass, 0f..100f) { bass = it; prefs.edit().putInt("bass", it).apply() }
        Level("Volume boost  $boost%", boost, 0f..100f) { boost = it; prefs.edit().putInt("boost", it).apply() }
        Text("Applies to the next video you open. Needs Playback notification on. High boost can distort sound.", color = Muted, fontSize = 10.sp)
    }
}

@Composable private fun Level(label: String, value: Int, range: ClosedFloatingPointRange<Float>, change: (Int) -> Unit) {
    Text(label, Modifier.padding(top = 8.dp), fontSize = 12.sp)
    Slider(value.toFloat(), { change(it.toInt()) }, Modifier.height(32.dp), valueRange = range)
}
