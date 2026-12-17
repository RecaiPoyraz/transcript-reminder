package app.transcriptreminder.model

import java.time.Instant

enum class MeetingStatus { IDLE, UNCONFIRMED, CONFIRMED, NOT_NEEDED }

data class WindowBounds(val x: Int, val y: Int, val width: Int, val height: Int)

data class AppState(
    val status: MeetingStatus = MeetingStatus.IDLE,
    val panelVisible: Boolean = false,
    val reminderPanel: Boolean = false,
    val centerReminderOnMeetingScreen: Boolean = true,
    val aboutVisible: Boolean = false,
    val autostartEnabled: Boolean = false,
    val autostartWarning: Boolean = false,
    val detectionReason: String = "idle",
    val meetingWindow: WindowBounds? = null,
    val activeSession: Long = 0,
    val snoozedUntil: Instant? = null,
    val lastError: String? = null,
)

data class DetectionSample(val active: Boolean, val score: Int, val reasonCode: String, val probeSucceeded: Boolean = true)
