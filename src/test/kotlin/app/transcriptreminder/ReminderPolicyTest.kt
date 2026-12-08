package app.transcriptreminder

import kotlin.test.*
import app.transcriptreminder.model.MeetingStatus

class ReminderPolicyTest {
    @Test fun snoozeFiresOnlyForSameUnconfirmedSession() {
        assertTrue(ReminderPolicy.isAwaitingAnswer(4, 4, MeetingStatus.UNCONFIRMED))
        assertFalse(ReminderPolicy.isAwaitingAnswer(4, 5, MeetingStatus.UNCONFIRMED))
        assertFalse(ReminderPolicy.isAwaitingAnswer(4, 4, MeetingStatus.CONFIRMED))
        assertFalse(ReminderPolicy.isAwaitingAnswer(4, 0, MeetingStatus.IDLE))
    }
}
