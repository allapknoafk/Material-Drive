package app.materialdrive.ui.theme

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import org.junit.Assert.assertEquals
import org.junit.Test

/** The Material 3 Expressive spring tokens: spatial springs overshoot a little, effects springs never do. */
class DriveMotionTest {

    private fun spring(spec: FiniteAnimationSpec<Float>) = spec as SpringSpec<Float>

    @Test
    fun default_spatial_is_080_damping_and_380_stiffness() {
        val s = spring(DriveMotion.spatial())
        assertEquals(0.8f, s.dampingRatio, 0f)
        assertEquals(380f, s.stiffness, 0f)
    }

    @Test
    fun fast_spatial_is_snappier_and_bouncier() {
        val s = spring(DriveMotion.fastSpatial())
        assertEquals(0.6f, s.dampingRatio, 0f)
        assertEquals(800f, s.stiffness, 0f)
    }

    @Test
    fun slow_spatial_is_softer() {
        val s = spring(DriveMotion.slowSpatial())
        assertEquals(0.8f, s.dampingRatio, 0f)
        assertEquals(200f, s.stiffness, 0f)
    }

    @Test
    fun the_jiggle_spring_is_very_bouncy() {
        val s = spring(DriveMotion.jiggle())
        assertEquals(0.2f, s.dampingRatio, 0.04f)
        assertEquals(420f, s.stiffness, 50f)
    }

    @Test
    fun effects_springs_have_no_overshoot() {
        for (spec in listOf(DriveMotion.effects<Float>(), DriveMotion.fastEffects<Float>())) {
            assertEquals(1f, spring(spec).dampingRatio, 0f)
        }
        assertEquals(1600f, spring(DriveMotion.effects()).stiffness, 0f)
        assertEquals(3800f, spring(DriveMotion.fastEffects()).stiffness, 0f)
    }
}
