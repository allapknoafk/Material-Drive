package app.materialdrive.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

/** The Mono scheme role values, checked one by one. */
class SchemeTest {

    private fun roles(s: ColorScheme) = mapOf(
        "primary" to s.primary, "onPrimary" to s.onPrimary,
        "primaryContainer" to s.primaryContainer, "onPrimaryContainer" to s.onPrimaryContainer,
        "secondary" to s.secondary, "secondaryContainer" to s.secondaryContainer,
        "onSecondaryContainer" to s.onSecondaryContainer,
        "tertiaryContainer" to s.tertiaryContainer, "onTertiaryContainer" to s.onTertiaryContainer,
        "surface" to s.surface, "surfaceContainerLow" to s.surfaceContainerLow,
        "surfaceContainer" to s.surfaceContainer, "surfaceContainerHigh" to s.surfaceContainerHigh,
        "surfaceContainerHighest" to s.surfaceContainerHighest,
        "onSurface" to s.onSurface, "onSurfaceVariant" to s.onSurfaceVariant,
        "outline" to s.outline, "outlineVariant" to s.outlineVariant,
        "inverseSurface" to s.inverseSurface, "inverseOnSurface" to s.inverseOnSurface,
        "inversePrimary" to s.inversePrimary,
        "error" to s.error, "onError" to s.onError,
        "errorContainer" to s.errorContainer, "onErrorContainer" to s.onErrorContainer,
    )

    private fun check(expected: Map<String, Long>, scheme: ColorScheme) {
        val actual = roles(scheme)
        assertEquals("every role is checked", expected.keys, actual.keys)
        for ((name, hex) in expected) assertEquals(name, Color(hex), actual.getValue(name))
    }

    @Test
    fun dark_scheme_matches_spec() = check(
        mapOf(
            "primary" to 0xFFD8D1EA, "onPrimary" to 0xFF332D41,
            "primaryContainer" to 0xFF4A4459, "onPrimaryContainer" to 0xFFF3EEFE,
            "secondary" to 0xFFD6D3DC, "secondaryContainer" to 0xFF48464D,
            "onSecondaryContainer" to 0xFFF2EFF8,
            "tertiaryContainer" to 0xFF524346, "onTertiaryContainer" to 0xFFFFECF0,
            "surface" to 0xFF141317, "surfaceContainerLow" to 0xFF1C1B1F,
            "surfaceContainer" to 0xFF201F23, "surfaceContainerHigh" to 0xFF2B292D,
            "surfaceContainerHighest" to 0xFF353438,
            "onSurface" to 0xFFE3E2E7, "onSurfaceVariant" to 0xFFD6D2DF,
            "outline" to 0xFFADA9B6, "outlineVariant" to 0xFF797581,
            "inverseSurface" to 0xFFE3E2E7, "inverseOnSurface" to 0xFF313034,
            "inversePrimary" to 0xFF615B71,
            "error" to 0xFFF2B8B5, "onError" to 0xFF601410,
            "errorContainer" to 0xFF8C1D18, "onErrorContainer" to 0xFFF9DEDC,
        ),
        MonoDarkScheme,
    )

    @Test
    fun light_scheme_matches_spec() = check(
        mapOf(
            "primary" to 0xFF4A4459, "onPrimary" to 0xFFFFFFFF,
            "primaryContainer" to 0xFFE7DFF8, "onPrimaryContainer" to 0xFF332D41,
            "secondary" to 0xFF48464D, "secondaryContainer" to 0xFFE4E1EA,
            "onSecondaryContainer" to 0xFF312F36,
            "tertiaryContainer" to 0xFFF0DEE2, "onTertiaryContainer" to 0xFF3A2D30,
            "surface" to 0xFFFAF8FE, "surfaceContainerLow" to 0xFFF4F3F8,
            "surfaceContainer" to 0xFFEFEDF3, "surfaceContainerHigh" to 0xFFE9E7ED,
            "surfaceContainerHighest" to 0xFFE3E2E7,
            "onSurface" to 0xFF1C1B1F, "onSurfaceVariant" to 0xFF3D3A44,
            "outline" to 0xFF605D68, "outlineVariant" to 0xFFA09CA8,
            "inverseSurface" to 0xFF313034, "inverseOnSurface" to 0xFFF2F0F5,
            "inversePrimary" to 0xFFCAC3DC,
            "error" to 0xFFB3261E, "onError" to 0xFFFFFFFF,
            "errorContainer" to 0xFFF9DEDC, "onErrorContainer" to 0xFF410E0B,
        ),
        MonoLightScheme,
    )
}
