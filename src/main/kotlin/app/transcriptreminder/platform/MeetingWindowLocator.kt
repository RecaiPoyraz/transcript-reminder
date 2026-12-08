package app.transcriptreminder.platform

import app.transcriptreminder.model.WindowBounds

interface MeetingWindowLocator {
    fun find(reasonCode: String): WindowBounds?
}

object PlatformMeetingWindowLocator : MeetingWindowLocator {
    override fun find(reasonCode: String): WindowBounds? = try {
        when {
            System.getProperty("os.name").startsWith("Windows") -> WindowsMeetingWindowLocator.find(reasonCode)
            System.getProperty("os.name").startsWith("Mac") -> MacMeetingWindowLocator.find(reasonCode)
            else -> null
        }
    } catch (_: RuntimeException) {
        null
    } catch (_: LinkageError) {
        null
    }
}
