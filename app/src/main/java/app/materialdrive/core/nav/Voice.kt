package app.materialdrive.core.nav

import android.content.Context
import android.speech.tts.TextToSpeech
import app.materialdrive.core.units.METERS_PER_MILE
import app.materialdrive.core.units.UnitSystem
import java.util.Locale
import kotlin.math.roundToInt

interface Voice {
    fun speak(text: String)
    fun shutdown()
}

/** Spoken when the guidance engine reports arrival. */
const val ARRIVED_TEXT = "You have arrived"

/** Android's built-in text-to-speech. Silently does nothing if the engine is missing or not ready. */
class TtsVoice(context: Context) : Voice {
    private var tts: TextToSpeech? = null
    private var ready = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.setLanguage(Locale.getDefault())
                ready = true
            }
        }
    }

    override fun speak(text: String) {
        if (ready) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "material-drive-prompt")
    }

    override fun shutdown() {
        tts?.shutdown()
        tts = null
        ready = false
    }
}

/** What to say for this guidance state, or null when nothing should be said. */
fun promptText(state: GuidanceState, units: UnitSystem): String? {
    val next = state.next ?: return null
    return when (state.announcement) {
        Announcement.NONE -> null
        Announcement.NEAR -> next.instruction
        Announcement.FAR ->
            "In ${spokenDistance(state.distanceToNextM, units)}, ${next.instruction.replaceFirstChar { it.lowercase() }}"
    }
}

private const val FEET_PER_METER = 3.28084

internal fun spokenDistance(meters: Double, units: UnitSystem): String = when (units) {
    UnitSystem.KM ->
        if (meters >= 950.0) {
            val km = (meters / 100.0).roundToInt() / 10.0
            if (km == 1.0) "1 kilometer" else "${oneDecimal(km)} kilometers"
        } else {
            "${roundToNearest50(meters)} meters"
        }
    UnitSystem.MILES -> {
        val miles = meters / METERS_PER_MILE
        if (miles >= 0.2) {
            val tenths = (miles * 10).roundToInt() / 10.0
            if (tenths == 1.0) "1 mile" else "${oneDecimal(tenths)} miles"
        } else {
            "${roundToNearest50(meters * FEET_PER_METER)} feet"
        }
    }
}

private fun roundToNearest50(value: Double): Int = ((value / 50.0).roundToInt() * 50).coerceAtLeast(50)

private fun oneDecimal(value: Double): String = String.format(Locale.US, "%.1f", value)
