package app.transcriptreminder.ui

import app.transcriptreminder.model.WindowBounds
import java.awt.Dimension
import java.awt.Point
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

    @Test fun centeredReminderUsesTheWorkAreaOfTheMeetingDisplay() {
        val workArea = Rectangle(-2560, 24, 2560, 1376)
        val size = Dimension(390, 562)
        assertEquals(Point(-1475, 431), panelPosition(workArea, size, true, true, null))
        assertEquals(Point(-1475, 431), panelPosition(workArea, size, true, false, null))
    }

    @Test fun cornerPlacementRetainsPlatformEdges() {
        val workArea = Rectangle(0, 24, 1920, 1016)
        val size = Dimension(390, 562)
        assertEquals(Point(1518, 466), panelPosition(workArea, size, false, false, null))
        assertEquals(Point(1518, 28), panelPosition(workArea, size, false, true, null))
    }
}
