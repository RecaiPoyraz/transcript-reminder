package app.transcriptreminder.detection

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WindowsZoomDetectorTest {
    @Test fun recognizesZoomMeetingFramesAndSharingToolbar() {
        for (frame in listOf("ConfMultiTabContentWndClass", "ZPMeetingMainWndClass", "ZPContentViewWndClass",
            "ZPFloatVideoWndClass", "ZPFloatToolbarClass")) {
            assertTrue(WindowsZoomDetector.isMeetingClass(frame), frame)
        }
    }

    @Test fun homeJoinPreviewAndWaitingRoomAreIdle() {
        for (frame in listOf("ZPPTMainFrmWndClassEx", "VideoPreviewWndClass", "zWaitingRoomWndClass",
            "zWaitHostWndClass", "zChangeNameWndClass", "Chrome_WidgetWin_1")) {
            assertFalse(WindowsZoomDetector.isMeetingClass(frame), frame)
        }
        assertFalse(WindowsZoomDetector.scoreOwners(emptyList()).active)
    }

    @Test fun requiresZoomToOwnTheMeetingWindow() {
        assertFalse(WindowsZoomDetector.scoreOwners(listOf("C:\\Zoom.exe\\Other.exe", "NotZoom.exe")).active)
        assertFalse(WindowsZoomDetector.scoreOwners(listOf(null)).probeSucceeded)
        assertTrue(WindowsZoomDetector.scoreOwners(listOf(null, "C:\\Apps\\ZOOM.EXE")).active)
    }

    @Test fun enumeratesRealDesktopWindowsOnTheWindowsRunner() {
        if (System.getProperty("os.name").startsWith("Windows")) {
            assertTrue(WindowsZoomDetector().sample().probeSucceeded)
        }
    }
}
