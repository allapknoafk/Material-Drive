package app.materialdrive.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class TypeTest {
    @Test
    fun label_styles_leave_the_colour_to_the_container() {
        assertEquals(Color.Unspecified, ModernTypography.labelLarge.color)
        assertEquals(Color.Unspecified, DriveTypography.labelLarge.color)
    }
}
