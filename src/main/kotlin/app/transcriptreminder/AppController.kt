package app.transcriptreminder

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import app.transcriptreminder.detection.DetectionEvent
import app.transcriptreminder.detection.MeetingMonitor
import app.transcriptreminder.model.DetectionSample
import app.transcriptreminder.i18n.Copy
import app.transcriptreminder.model.AppState
import app.transcriptreminder.model.MeetingStatus
import app.transcriptreminder.notifications.Notifier
import app.transcriptreminder.notifications.AppSounds
import app.transcriptreminder.notifications.SoundPlayer
import app.transcriptreminder.platform.PlatformServices
import app.transcriptreminder.platform.MeetingWindowLocator
import app.transcriptreminder.platform.PlatformMeetingWindowLocator
import app.transcriptreminder.platform.SetupLog
import app.transcriptreminder.settings.SettingsStore
import java.time.Instant

class AppController(
    private val services: PlatformServices,
    private val notifier: Notifier?,
    private val copy: Copy,
    private val settings: SettingsStore,
    private val allowWithoutAutostart: Boolean,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    private val sounds: SoundPlayer = AppSounds,
    private val windowLocator: MeetingWindowLocator = PlatformMeetingWindowLocator,
) {
    private val monitor = MeetingMonitor(services.detectors.size)
    private var sessionCount = 0L
    private var snoozeJob: Job? = null
    private val mutable = MutableStateFlow(
        AppState(centerReminderOnMeetingScreen = settings.centerReminderOnMeetingScreen)
    )
    val state: StateFlow<AppState> = mutable

    fun start() {
        refreshAutostart()
        if (mutable.value.autostartWarning && !settings.onboardingSeen) {
            mutable.update { it.copy(panelVisible = true) }
            settings.onboardingSeen = true
        }
        services.detectors.forEachIndexed { index, detector ->
            scope.launch {
                while (isActive) {
                    val sample = detector.sample()
                    if (isActive) acceptSample(index, sample)
                    delay(2_500)
                }
            }
        }
    }

    @Synchronized
    private fun acceptSample(index: Int, sample: DetectionSample) {
        if (!scope.isActive) return
        val observation = monitor.accept(index, sample)
        if (mutable.value.detectionReason != observation.reasonCode) {
            SetupLog.write("Meeting detection: ${observation.reasonCode}")
            mutable.update { it.copy(detectionReason = observation.reasonCode) }
        }
        when (observation.event) {
            DetectionEvent.MEETING_STARTED -> meetingStarted()
            DetectionEvent.MEETING_ENDED -> meetingEnded()
            DetectionEvent.NONE -> Unit
        }
    }

    @Synchronized
    private fun meetingStarted() {
        if (!scope.isActive) return
        snoozeJob?.cancel()
        val session = ++sessionCount
        val meetingWindow = windowLocator.find(mutable.value.detectionReason)
        mutable.update {
            it.copy(status = MeetingStatus.UNCONFIRMED, activeSession = session, panelVisible = true,
                reminderPanel = true, aboutVisible = false, snoozedUntil = null, meetingWindow = meetingWindow)
        }
        notifyNow()
    }

    @Synchronized
    private fun meetingEnded() {
        snoozeJob?.cancel()
        mutable.update { it.copy(status = MeetingStatus.IDLE, activeSession = 0, panelVisible = false, reminderPanel = false, snoozedUntil = null, meetingWindow = null) }
    }

    fun confirm(session: Long = state.value.activeSession) = finishReminder(session, MeetingStatus.CONFIRMED)

    fun dismissForMeeting(session: Long = state.value.activeSession) = finishReminder(session, MeetingStatus.NOT_NEEDED)

    @Synchronized
    private fun finishReminder(session: Long, status: MeetingStatus) {
        if (!awaitingAnswer(session)) return
        snoozeJob?.cancel()
        mutable.update { it.copy(status = status, panelVisible = false, reminderPanel = false, snoozedUntil = null) }
    }

    fun decline(session: Long = state.value.activeSession) = snooze(2, session)

    fun showPanel() = mutable.update { it.copy(panelVisible = true, reminderPanel = false, aboutVisible = false) }
    fun togglePanel() = mutable.update { it.copy(panelVisible = !it.panelVisible, reminderPanel = false, aboutVisible = false) }
    fun closePanel() = mutable.update { it.copy(panelVisible = false, reminderPanel = false, aboutVisible = false) }
    fun showAbout() = mutable.update { it.copy(panelVisible = true, aboutVisible = true) }
    fun hideAbout() = mutable.update { it.copy(aboutVisible = false) }

    fun setCenterReminderOnMeetingScreen(enabled: Boolean) {
        settings.centerReminderOnMeetingScreen = enabled
        mutable.update { it.copy(centerReminderOnMeetingScreen = enabled) }
    }

    @Synchronized
    fun snooze(minutes: Long, session: Long = state.value.activeSession) {
        if (!awaitingAnswer(session)) return
        snoozeJob?.cancel()
        val until = Instant.now().plusSeconds(minutes * 60)
        mutable.update { it.copy(panelVisible = false, reminderPanel = false, snoozedUntil = until) }
        snoozeJob = scope.launch {
            delay(minutes * 60_000)
            synchronized(this@AppController) {
                if (isActive && awaitingAnswer(session)) {
                    val meetingWindow = windowLocator.find(mutable.value.detectionReason)
                    mutable.update {
                        it.copy(panelVisible = true, reminderPanel = true, aboutVisible = false,
                            snoozedUntil = null, meetingWindow = meetingWindow ?: it.meetingWindow)
                    }
                    notifyNow()
                }
            }
        }
    }

    private fun awaitingAnswer(session: Long): Boolean {
        val current = mutable.value
        return ReminderPolicy.isAwaitingAnswer(session, current.activeSession, current.status)
    }

    fun enableAutostart() {
        val result = services.autostart.enable()
        if (result.isSuccess) settings.onboardingSeen = true
        mutable.update { it.copy(lastError = result.exceptionOrNull()?.message) }
        refreshAutostart()
    }

    private fun refreshAutostart() {
        val enabled = services.autostart.isEnabled()
        mutable.update { it.copy(autostartEnabled = enabled, autostartWarning = !enabled && !allowWithoutAutostart) }
    }

    private fun notifyNow() {
        notifier?.remind(copy.notificationTitle, copy.notificationBody, false)
        if (settings.soundEnabled) sounds.reminder()
    }
    @Synchronized
    fun stop() {
        snoozeJob?.cancel()
        scope.cancel()
    }
}
