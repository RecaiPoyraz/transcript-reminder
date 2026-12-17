package app.transcriptreminder

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import app.transcriptreminder.detection.MeetingDetector
import app.transcriptreminder.i18n.Strings
import app.transcriptreminder.model.DetectionSample
import app.transcriptreminder.model.MeetingStatus
import app.transcriptreminder.model.WindowBounds
import app.transcriptreminder.notifications.Notifier
import app.transcriptreminder.notifications.SoundPlayer
import app.transcriptreminder.platform.PlatformServices
import app.transcriptreminder.platform.MeetingWindowLocator
import app.transcriptreminder.platform.UnsupportedAutostartManager
import app.transcriptreminder.settings.SettingsStore
import java.util.UUID
import java.util.prefs.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AppControllerTest {
    private class Meeting : MeetingDetector, Notifier {
        var active = true
        var notifications = 0

        override fun sample() = DetectionSample(active, if (active) 6 else 0, "test")
        override fun remind(title: String, body: String, sound: Boolean) { notifications++ }
    }

    private object SilentSounds : SoundPlayer {
        override fun reminder() = Unit
        override fun click() = Unit
    }

    private object NoWindow : MeetingWindowLocator {
        override fun find(reasonCode: String): WindowBounds? = null
    }

    private fun TestScope.join(meeting: Meeting, locator: MeetingWindowLocator = NoWindow): AppController {
        val controller = AppController(
            PlatformServices(meeting, UnsupportedAutostartManager()), meeting, Strings.forLocale(), SettingsStore(),
            allowWithoutAutostart = true, scope = backgroundScope, sounds = SilentSounds, windowLocator = locator,
        )
        controller.start()
        advanceTimeBy(2_500)
        runCurrent()
        assertTrue(controller.state.value.panelVisible)
        assertTrue(controller.state.value.reminderPanel)
        assertEquals(1, meeting.notifications)
        return controller
    }

    @Test fun meetingScreenIsRememberedOnlyForCurrentMeeting() = runTest {
        val meeting = Meeting()
        val bounds = WindowBounds(-1500, 100, 1200, 800)
        val locator = object : MeetingWindowLocator {
            override fun find(reasonCode: String) = bounds
        }
        val controller = join(meeting, locator)
        assertEquals(bounds, controller.state.value.meetingWindow)
        meeting.active = false
        advanceTimeBy(7_500)
        runCurrent()
        assertNull(controller.state.value.meetingWindow)
    }

    @Test fun noAsksAgainAfterTwoMinutesAndCanBeRepeated() = runTest {
        val meeting = Meeting()
        val controller = join(meeting)
        repeat(2) { index ->
            controller.decline()
            advanceTimeBy(119_999)
            runCurrent()
            assertFalse(controller.state.value.panelVisible)
            assertEquals(1 + index, meeting.notifications)
            advanceTimeBy(1)
            runCurrent()
            assertTrue(controller.state.value.panelVisible)
            assertTrue(controller.state.value.reminderPanel)
            assertEquals(MeetingStatus.UNCONFIRMED, controller.state.value.status)
            assertEquals(2 + index, meeting.notifications)
        }
    }

    @Test fun placementDefaultsToCenterAndTheChosenSettingSurvivesReopening() = runTest {
        val prefs = Preferences.userRoot().node("app/transcriptreminder-tests/${UUID.randomUUID()}")
        try {
            val settings = SettingsStore(prefs)
            val controller = AppController(
                PlatformServices(Meeting(), UnsupportedAutostartManager()), null, Strings.forLocale(), settings,
                allowWithoutAutostart = true, scope = backgroundScope, sounds = SilentSounds,
            )
            assertTrue(controller.state.value.centerReminderOnMeetingScreen)
            controller.setCenterReminderOnMeetingScreen(false)
            assertFalse(controller.state.value.centerReminderOnMeetingScreen)
            assertFalse(SettingsStore(prefs).centerReminderOnMeetingScreen)
        } finally {
            prefs.removeNode()
        }
    }

    @Test fun snoozeReturnsFromAboutToTheQuestionWhenDue() = runTest {
        val meeting = Meeting()
        val controller = join(meeting)
        controller.snooze(5)
        controller.showAbout()
        advanceTimeBy(300_000)
        runCurrent()
        assertTrue(controller.state.value.panelVisible)
        assertFalse(controller.state.value.aboutVisible)
        assertEquals(2, meeting.notifications)
    }

    @Test fun notNeededCancelsPendingReminderAndNextMeetingAsksAgain() = runTest {
        val meeting = Meeting()
        val controller = join(meeting)
        val firstSession = controller.state.value.activeSession
        controller.decline()
        controller.showPanel()
        controller.dismissForMeeting()

        advanceTimeBy(120_000)
        runCurrent()
        assertEquals(MeetingStatus.NOT_NEEDED, controller.state.value.status)
        assertNull(controller.state.value.snoozedUntil)
        assertFalse(controller.state.value.panelVisible)
        assertEquals(1, meeting.notifications)

        meeting.active = false
        advanceTimeBy(7_500)
        runCurrent()
        assertEquals(MeetingStatus.IDLE, controller.state.value.status)
        meeting.active = true
        advanceTimeBy(5_000)
        runCurrent()
        assertTrue(controller.state.value.activeSession > firstSession)
        // A click from the old panel may be delivered after the new meeting started.
        controller.dismissForMeeting(firstSession)
        controller.decline(firstSession)
        assertNull(controller.state.value.snoozedUntil)
        assertTrue(controller.state.value.panelVisible)
        assertEquals(MeetingStatus.UNCONFIRMED, controller.state.value.status)
        assertEquals(2, meeting.notifications)
    }

    @Test fun priorMeetingsTimerNeverFiresDuringNextMeeting() = runTest {
        val meeting = Meeting()
        val controller = join(meeting)
        controller.decline()
        meeting.active = false
        advanceTimeBy(7_500)
        runCurrent()
        meeting.active = true
        advanceTimeBy(5_000)
        runCurrent()
        controller.closePanel()
        advanceTimeBy(120_000)
        runCurrent()
        assertFalse(controller.state.value.panelVisible)
        assertEquals(2, meeting.notifications)
    }

    @Test fun choosingAnotherDelayReplacesNoAndYesCancelsIt() = runTest {
        val meeting = Meeting()
        val controller = join(meeting)
        controller.decline()
        controller.showPanel()
        controller.snooze(5)
        advanceTimeBy(120_000)
        runCurrent()
        assertFalse(controller.state.value.panelVisible)
        assertEquals(1, meeting.notifications)
        controller.showPanel()
        controller.confirm()
        advanceTimeBy(180_000)
        runCurrent()
        assertFalse(controller.state.value.panelVisible)
        assertEquals(MeetingStatus.CONFIRMED, controller.state.value.status)
        assertEquals(1, meeting.notifications)
    }
}
