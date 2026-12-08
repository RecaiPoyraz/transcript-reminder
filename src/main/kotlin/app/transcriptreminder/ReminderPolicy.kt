package app.transcriptreminder

import app.transcriptreminder.model.MeetingStatus

object ReminderPolicy {
    fun isAwaitingAnswer(scheduledSession: Long, currentSession: Long, status: MeetingStatus): Boolean =
        scheduledSession != 0L && scheduledSession == currentSession && status == MeetingStatus.UNCONFIRMED
}
