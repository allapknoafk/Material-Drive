package app.materialdrive.ui.settings

import app.materialdrive.core.units.UnitSystem
import app.materialdrive.ui.drive.speedAlertChoices
import org.junit.Assert.assertEquals
import org.junit.Test

class GridTest {
    @Test
    fun speedChoicesFillTwoRowsOfThree() {
        assertEquals(
            listOf(listOf(0, 45, 55), listOf(65, 75, 85)),
            gridRows(listOf(0) + speedAlertChoices(UnitSystem.MILES), 3),
        )
        assertEquals(
            listOf(listOf(0, 70, 90), listOf(105, 120, 135)),
            gridRows(listOf(0) + speedAlertChoices(UnitSystem.KM), 3),
        )
    }

    @Test
    fun lastRowMayBeShort() {
        assertEquals(listOf(listOf(1, 2, 3), listOf(4, 5)), gridRows(listOf(1, 2, 3, 4, 5), 3))
    }

    @Test
    fun emptyGivesNoRows() {
        assertEquals(emptyList<List<Int>>(), gridRows(emptyList<Int>(), 3))
    }
}
