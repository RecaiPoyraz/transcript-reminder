package app.transcriptreminder.ui

import app.transcriptreminder.model.WindowBounds
import java.awt.Rectangle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MonitorSelectionTest {
    private val screens = listOf(Rectangle(0, 0, 1920, 1080), Rectangle(-2560, 0, 2560, 1440))

    @Test fun meetingOnLeftDisplayUsesThatDisplay() {
        assertEquals(1, monitorFor(WindowBounds(-1800, 200, 1200, 800), screens))
    }

    @Test fun spanningWindowUsesDisplayWithLargestOverlap() {
        assertEquals(0, monitorFor(WindowBounds(-200, 100, 1400, 800), screens))
    }

    @Test fun offscreenWindowFallsBackToDefault() {
        assertNull(monitorFor(WindowBounds(4000, 100, 1000, 700), screens))
    }
}
