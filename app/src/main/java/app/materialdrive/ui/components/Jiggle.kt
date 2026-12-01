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
import app.materialdrive.core.settings.UiStyle
import app.materialdrive.ui.theme.DriveMotion
import app.materialdrive.ui.theme.LocalUiStyle
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SQUEEZE_Y = 0.22f
private const val SQUEEZE_X = 0.09f

private const val TILT_DEGREES = 11f

data class Squash(val x: Float, val y: Float)

fun jiggleTilt(side: Int, strength: Float = 1f): Float = TILT_DEGREES * strength * side

fun jiggleScale(amount: Float, strength: Float = 1f): Squash =
    Squash(x = 1f - SQUEEZE_X * strength * amount, y = 1f - SQUEEZE_Y * strength * amount)

private const val QUICK_TAP_AMOUNT = 0.85f

fun releaseStart(current: Float): Float = maxOf(current, QUICK_TAP_AMOUNT)

// Driven by press/release events, not isPressed: a quick tap can press and release within one frame.
@Composable
fun Modifier.jiggle(source: InteractionSource, strength: Float = 1f): Modifier {
    if (LocalUiStyle.current == UiStyle.MODERN) return this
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

class Jiggler(val source: MutableInteractionSource, val modifier: Modifier)

@Composable
fun rememberJiggler(strength: Float = SELECTION_JIGGLE): Jiggler {
    val source = remember { MutableInteractionSource() }
    return Jiggler(source, Modifier.jiggle(source, strength))
}

const val SELECTION_JIGGLE = 0.9f

const val CHOICE_JIGGLE = 0.35f
