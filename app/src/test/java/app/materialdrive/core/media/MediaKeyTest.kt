package app.materialdrive.core.media

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaKeyTest {

    @Test
    fun each_button_sends_its_own_media_key() {
        assertEquals(KeyEvent.KEYCODE_MEDIA_PLAY, mediaKeyCode(MediaCommand.PLAY))
        assertEquals(KeyEvent.KEYCODE_MEDIA_PAUSE, mediaKeyCode(MediaCommand.PAUSE))
        assertEquals(KeyEvent.KEYCODE_MEDIA_NEXT, mediaKeyCode(MediaCommand.NEXT))
        assertEquals(KeyEvent.KEYCODE_MEDIA_PREVIOUS, mediaKeyCode(MediaCommand.PREVIOUS))
    }
}
