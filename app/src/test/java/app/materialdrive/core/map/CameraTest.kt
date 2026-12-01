package app.materialdrive.core.map

import org.junit.Assert.assertEquals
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
}
