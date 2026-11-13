package app.materialdrive.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import app.materialdrive.ui.theme.DriveMotion
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Height changes about two and a half times as much as width: mostly a tall bounce, with some side to side. */
private const val SQUEEZE_Y = 0.22f
private const val SQUEEZE_X = 0.09f

/** Degrees of side-to-side tilt kicked in on each release (alternating direction) at full strength. */
private const val TILT_DEGREES = 11f

data class Squash(val x: Float, val y: Float)

/** Tilt in degrees for a release on [side] (+1 or -1); each tap tips the other way. */
fun jiggleTilt(side: Int, strength: Float = 1f): Float = TILT_DEGREES * strength * side

/**
 * Scale for a jiggle [amount]: 1 is fully pressed, 0 is at rest, below 0 is the rebound past rest (stretched).
 * [strength] 1 is the full effect; selection controls use less.
 */
fun jiggleScale(amount: Float, strength: Float = 1f): Squash =
    Squash(x = 1f - SQUEEZE_X * strength * amount, y = 1f - SQUEEZE_Y * strength * amount)

/** A tap can be over before the squeeze animation gets going; it still rebounds from at least this much. */
private const val QUICK_TAP_AMOUNT = 0.85f

fun releaseStart(current: Float): Float = maxOf(current, QUICK_TAP_AMOUNT)

/**
 * Squeeze while pressed, then spring back past rest and bounce up and down a few times. Pass the same
 * [source] to the control's `interactionSource` so presses (touch, knob or keyboard) drive it. It listens to
 * the press and release events themselves rather than a "currently pressed" flag, because a quick tap can press
 * and release within one frame and that flag never turns on. Does nothing when Animated mode is off.
 */
@Composable
fun Modifier.jiggle(source: InteractionSource, strength: Float = 1f): Modifier {
    val animated = LocalAnimated.current
    val amount = remember { Animatable(0f) }
    val tilt = remember { Animatable(0f) }
    LaunchedEffect(source, animated) {
        if (!animated) {
            amount.snapTo(0f)
            tilt.snapTo(0f)
            return@LaunchedEffect
        }
        coroutineScope {
            var running: Job? = null
            var side = 1
            source.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> {
                        running?.cancel()
                        running = launch { amount.animateTo(1f, DriveMotion.fastSpatial()) }
                    }
                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        running?.cancel()
                        side = -side
                        val kick = jiggleTilt(side, strength)
                        running = launch {
                            launch {
                                tilt.snapTo(kick)
                                tilt.animateTo(0f, DriveMotion.jiggle())
                            }
                            amount.snapTo(releaseStart(amount.value))
                            amount.animateTo(0f, DriveMotion.jiggle())
                        }
                    }
                    else -> Unit
                }
            }
        }
    }
    return graphicsLayer {
        val s = jiggleScale(amount.value, strength)
        scaleX = s.x
        scaleY = s.y
        rotationZ = tilt.value
    }
}

/** True while pressed and for a moment after, so even a very quick tap shows its feedback (such as a corner morph). */
@Composable
fun rememberPressedHold(source: InteractionSource, holdMs: Long = 90): State<Boolean> {
    val held = remember { mutableStateOf(false) }
    LaunchedEffect(source) {
        coroutineScope {
            var releasing: Job? = null
            source.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> {
                        releasing?.cancel()
                        held.value = true
                    }
                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        releasing?.cancel()
                        releasing = launch {
                            delay(holdMs)
                            held.value = false
                        }
                    }
                    else -> Unit
                }
            }
        }
    }
    return held
}

/** A press source plus the jiggle modifier driven by it, for controls that take an `interactionSource`. */
class Jiggler(val source: MutableInteractionSource, val modifier: Modifier)

@Composable
fun rememberJiggler(strength: Float = SELECTION_JIGGLE): Jiggler {
    val source = remember { MutableInteractionSource() }
    return Jiggler(source, Modifier.jiggle(source, strength))
}

/** Chips, segmented choices, cards and switches bounce just a little less than the main buttons. */
const val SELECTION_JIGGLE = 0.9f

/** The Miles / Kilometers choice sits in one tight row, so it moves less than the other selections. */
const val CHOICE_JIGGLE = 0.35f
