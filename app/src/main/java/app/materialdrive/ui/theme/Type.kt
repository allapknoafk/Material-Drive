package app.materialdrive.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import app.materialdrive.R

val DriveTypography: Typography = Typography().let { t ->
    t.copy(
        displayLarge = t.displayLarge.copy(fontWeight = FontWeight.Bold),
        displayMedium = t.displayMedium.copy(fontWeight = FontWeight.Bold),
        headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.Bold),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.Bold),
        labelLarge = t.labelLarge.copy(fontWeight = FontWeight.Bold),
    )
}

private val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

// Tabular figures keep changing numbers from jittering.
private fun TextStyle.inter(weight: FontWeight, tabular: Boolean = false) = copy(
    fontFamily = Inter,
    fontWeight = weight,
    fontFeatureSettings = if (tabular) "tnum" else null,
)

val ModernTypography: Typography = Typography().let { t ->
    Typography(
        displayLarge = t.displayLarge.inter(FontWeight.SemiBold, tabular = true),
        displayMedium = t.displayMedium.inter(FontWeight.SemiBold, tabular = true),
        displaySmall = t.displaySmall.inter(FontWeight.SemiBold, tabular = true),
        headlineLarge = t.headlineLarge.inter(FontWeight.SemiBold, tabular = true),
        headlineMedium = t.headlineMedium.inter(FontWeight.SemiBold, tabular = true),
        headlineSmall = t.headlineSmall.inter(FontWeight.SemiBold, tabular = true),
        titleLarge = t.titleLarge.inter(FontWeight.SemiBold, tabular = true),
        titleMedium = t.titleMedium.inter(FontWeight.SemiBold, tabular = true),
        titleSmall = t.titleSmall.inter(FontWeight.Medium, tabular = true),
        bodyLarge = t.bodyLarge.inter(FontWeight.Normal),
        bodyMedium = t.bodyMedium.inter(FontWeight.Normal),
        bodySmall = t.bodySmall.inter(FontWeight.Normal),
        labelLarge = t.labelLarge.inter(FontWeight.Medium),
        labelMedium = t.labelMedium.inter(FontWeight.Medium),
        labelSmall = t.labelSmall.inter(FontWeight.Medium),
    )
}
