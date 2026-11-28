package de.wikaar.wikarradio.data

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.StringRes
import de.wikaar.wikarradio.R
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Equalizer model: five bands the user sees (60 Hz … 14 kHz, ±12 dB) mapped onto whatever bands the
 * device's audio effect offers. Pure parts are unit tested.
 */
object EqModel {
    val BAND_HZ = intArrayOf(60, 230, 910, 3600, 14000)
    const val MAX_DB = 12f

    enum class Preset(@StringRes val label: Int, val gains: FloatArray?) {
        FLAT(R.string.eq_preset_flat, floatArrayOf(0f, 0f, 0f, 0f, 0f)),
        BASS(R.string.eq_preset_bass, floatArrayOf(6f, 4f, 0f, 0f, 0f)),
        ROCK(R.string.eq_preset_rock, floatArrayOf(4f, 2f, -2f, 2f, 4f)),
        POP(R.string.eq_preset_pop, floatArrayOf(-1f, 2f, 4f, 2f, -1f)),
        VOICE(R.string.eq_preset_voice, floatArrayOf(-3f, 0f, 4f, 3f, -1f)),
        JAZZ(R.string.eq_preset_jazz, floatArrayOf(3f, 1f, -1f, 1f, 3f)),
        CLASSICAL(R.string.eq_preset_classical, floatArrayOf(4f, 2f, -1f, 2f, 3f)),
        CUSTOM(R.string.eq_preset_custom, null);
    }

    /**
     * Device band levels in millibels for [gainsDb] (our five bands). Each device band takes the gain of
     * our band nearest in log frequency, clamped to the device range [minMb]..[maxMb].
     */
    fun deviceLevels(centersMilliHz: IntArray, gainsDb: FloatArray, minMb: Int, maxMb: Int): IntArray =
        IntArray(centersMilliHz.size) { i ->
            val hz = centersMilliHz[i] / 1000.0
            val nearest = BAND_HZ.indices.minByOrNull { abs(ln(hz.coerceAtLeast(1.0)) - ln(BAND_HZ[it].toDouble())) } ?: 0
            (gainsDb.getOrElse(nearest) { 0f } * 100).roundToInt().coerceIn(minMb, maxMb)
        }

    fun parseGains(text: String?): FloatArray {
        val values = text.orEmpty().split(',').mapNotNull { it.trim().toFloatOrNull() }
        return FloatArray(BAND_HZ.size) { values.getOrElse(it) { 0f }.coerceIn(-MAX_DB, MAX_DB) }
    }

    fun formatGains(gains: FloatArray) = gains.joinToString(",") { ((it * 10).roundToInt() / 10f).toString() }
}

data class EqState(val enabled: Boolean, val preset: EqModel.Preset, val gains: FloatArray) {
    override fun equals(other: Any?) =
        other is EqState && enabled == other.enabled && preset == other.preset && gains.contentEquals(other.gains)
    override fun hashCode() = 31 * (31 * enabled.hashCode() + preset.hashCode()) + gains.contentHashCode()
}

/** Equalizer settings shared by the settings screen and the playback service (same process). */
class EqualizerSettings(context: Context) {
    val prefs: SharedPreferences = context.applicationContext.getSharedPreferences("equalizer", Context.MODE_PRIVATE)

    fun load(): EqState {
        val preset = runCatching { EqModel.Preset.valueOf(prefs.getString("preset", null) ?: "FLAT") }.getOrDefault(EqModel.Preset.FLAT)
        val gains = preset.gains?.copyOf() ?: customGains()
        return EqState(prefs.getBoolean("enabled", false), preset, gains)
    }

    /** The user's own band setting survives picking a preset and can be selected again. */
    fun hasCustom(): Boolean = prefs.contains("custom_gains") || prefs.getString("preset", null) == EqModel.Preset.CUSTOM.name

    private fun customGains(): FloatArray = EqModel.parseGains(prefs.getString("custom_gains", null) ?: prefs.getString("gains", null))

    fun setEnabled(enabled: Boolean) = prefs.edit().putBoolean("enabled", enabled).apply()

    fun setPreset(preset: EqModel.Preset) {
        val edit = prefs.edit().putString("preset", preset.name)
        // Before switching away from the user's own setting, keep it.
        if (!prefs.contains("custom_gains") && prefs.getString("preset", null) == EqModel.Preset.CUSTOM.name) {
            prefs.getString("gains", null)?.let { edit.putString("custom_gains", it) }
        }
        edit.putString("gains", EqModel.formatGains(preset.gains ?: customGains()))
        edit.apply()
    }

    fun setBand(index: Int, db: Float) {
        val gains = load().gains
        if (index !in gains.indices) return
        gains[index] = db.coerceIn(-EqModel.MAX_DB, EqModel.MAX_DB)
        val text = EqModel.formatGains(gains)
        prefs.edit().putString("preset", EqModel.Preset.CUSTOM.name).putString("gains", text).putString("custom_gains", text).apply()
    }
}
