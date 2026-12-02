package app.materialdrive.core.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraTest {
    @Test fun noFixKeepsZoomAndTiltsOnRequest() {
        assertEquals(CameraWish(15.0, 0.0, 55.0), idleCamera(15.0, headingUp = false, tilted = true, bearingDeg = 90f))
    }

    @Test fun noFixFlatWhenNotTilted() {
        assertEquals(CameraWish(12.0, 0.0, 0.0), idleCamera(12.0, headingUp = false, tilted = false, bearingDeg = null))
    }

    @Test fun headingUpUsesBearingOrNorth() {
        assertEquals(90.0, idleCamera(14.0, headingUp = true, tilted = false, bearingDeg = 90f).bearing, 0.0)
        assertEquals(0.0, idleCamera(14.0, headingUp = true, tilted = false, bearingDeg = null).bearing, 0.0)
    }

    @Test fun noCardsKeepsTheOldLookAhead() {
        assertEquals(FollowPadding(0, 267, 0, 0), followPadding(892, 892, lookAhead = true, startPx = 0, bottomPx = 0))
        assertEquals(FollowPadding(0, 0, 0, 0), followPadding(892, 892, lookAhead = false, startPx = 0, bottomPx = 0))
    }

    @Test fun aCardBelowLiftsTheCarIntoTheClearArea() {
        // Look-ahead is taken from the visible part above the card.
        assertEquals(
            FollowPadding(0, 210, 0, 192),
            followPadding(892, 892, lookAhead = true, startPx = 0, bottomPx = 192),
        )
    }

    @Test fun aColumnOnTheLeftShiftsTheCarRight() {
        assertEquals(
            FollowPadding(452, 123, 0, 0),
            followPadding(892, 411, lookAhead = true, startPx = 452, bottomPx = 0),
        )
    }

    @Test fun cardsNeverTakeMoreThanTwoThirdsOfTheMap() {
        assertEquals(
            FollowPadding(594, 0, 0, 274),
            followPadding(892, 411, lookAhead = false, startPx = 900, bottomPx = 600),
        )
        assertEquals(FollowPadding(0, 0, 0, 0), followPadding(0, 0, lookAhead = true, startPx = 40, bottomPx = 40))
    }

    private val base = ViewState(zoom = 4.0, tilted = false, headingUp = true)

    @Test fun firstRunDoesNotMove() {
        assertFalse(shouldIdleMove(null, base))
    }

    @Test fun unchangedDoesNotMove() {
        assertFalse(shouldIdleMove(base, base.copy()))
    }

    @Test fun zoomChangeMoves() {
        assertTrue(shouldIdleMove(base, base.copy(zoom = 5.0)))
    }

    @Test fun tiltToggleMoves() {
        assertTrue(shouldIdleMove(base, base.copy(tilted = true)))
    }

    @Test fun headingToggleMoves() {
        assertTrue(shouldIdleMove(base, base.copy(headingUp = false)))
    }

    @Test
    fun follows_when_nobody_has_panned() {
        assertTrue(shouldFollow(null, 1_000))
    }

    @Test
    fun auto_resume_waits_the_full_window() {
        assertFalse(shouldFollow(lastGestureMs = 0, nowMs = 14_999))
        assertTrue(shouldFollow(lastGestureMs = 0, nowMs = 15_000))
    }

    @Test
    fun default_is_a_close_street_level_view() {
        assertEquals(17.0, DEFAULT_ZOOM, 0.0)
    }

    @Test
    fun adjust_moves_by_the_step() {
        assertEquals(18.0, adjustZoom(17.0, +1.0), 1e-9)
        assertEquals(16.0, adjustZoom(17.0, -1.0), 1e-9)
    }

    @Test
    fun adjust_stays_within_the_limits() {
        assertEquals(MAX_ZOOM, adjustZoom(MAX_ZOOM, +1.0), 0.0)
        assertEquals(MIN_ZOOM, adjustZoom(MIN_ZOOM, -1.0), 0.0)
        assertEquals(MAX_ZOOM, adjustZoom(MAX_ZOOM - 0.4, +1.0), 0.0)
    }
}
