package app.materialdrive.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.staticCompositionLocalOf

interface HapticFeel {
    fun tick()

    fun click()

    fun ripple()

    fun warn()
}

object NoHaptics : HapticFeel {
    override fun tick() = Unit
    override fun click() = Unit
    override fun ripple() = Unit
    override fun warn() = Unit
}

// Drives the vibrator directly so it works even with the system's touch feedback off.
class Haptics(context: Context) : HapticFeel {
    @Volatile var enabled: Boolean = true

    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }

    override fun tick() = predefined(VibrationEffect.EFFECT_TICK)

    override fun click() = predefined(VibrationEffect.EFFECT_CLICK)

    override fun ripple() = play(
        VibrationEffect.createWaveform(
            longArrayOf(0, 22, 70, 16, 90, 12, 110, 9),
            intArrayOf(0, 220, 0, 160, 0, 110, 0, 70),
            -1,
        ),
    )

    override fun warn() = play(
        VibrationEffect.createWaveform(longArrayOf(0, 45, 70, 45), intArrayOf(0, 255, 0, 210), -1),
    )

    private fun predefined(effect: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            play(VibrationEffect.createPredefined(effect))
        } else {
            play(VibrationEffect.createOneShot(12, 110))
        }
    }

    private fun play(effect: VibrationEffect) {
        if (!enabled) return
        val v = vibrator ?: return
        if (v.hasVibrator()) v.vibrate(effect)
    }
}

val LocalHaptics = staticCompositionLocalOf<HapticFeel> { NoHaptics }

val LocalAnimated = staticCompositionLocalOf { true }
