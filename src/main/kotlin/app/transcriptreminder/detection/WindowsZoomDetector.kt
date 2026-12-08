package app.transcriptreminder.detection

import com.sun.jna.platform.win32.User32
import com.sun.jna.ptr.IntByReference
import app.transcriptreminder.model.DetectionSample

internal class WindowsZoomDetector : MeetingDetector {
    override fun sample(): DetectionSample = try {
        inspectWindows()
    } catch (_: RuntimeException) {
        unavailable()
    } catch (_: LinkageError) {
        unavailable()
    }

    private fun inspectWindows(): DetectionSample {
        val user = User32.INSTANCE
        val owners = mutableSetOf<Long>()
        val className = CharArray(256)
        val pid = IntByReference()
        val completed = user.EnumWindows({ window, _ ->
            if (user.IsWindowVisible(window)) {
                val length = user.GetClassName(window, className, className.size)
                if (length > 0 && isMeetingClass(String(className, 0, length)) &&
                    user.GetWindowThreadProcessId(window, pid) != 0
                ) {
                    owners.add(Integer.toUnsignedLong(pid.value))
                }
            }
            true
        }, null)
        if (!completed) return unavailable()

        return scoreOwners(owners.map { id ->
            ProcessHandle.of(id).flatMap { it.info().command() }.orElse(null)
        })
    }

    internal companion object {
        // Zoom's top-level meeting frame, floating video and share toolbar are independent
        // of the UI language and remain identifiable when the meeting title is customized.
        private val meetingClasses = setOf(
            "ConfMultiTabContentWndClass", "ZPMeetingMainWndClass", "ZPContentViewWndClass",
            "ZPFloatVideoWndClass", "ZPFloatToolbarClass",
        )

        fun isMeetingClass(name: String): Boolean = name in meetingClasses

        fun scoreOwners(commands: List<String?>): DetectionSample {
            val zoomFound = commands.filterNotNull().any { command ->
                command.substringAfterLast('\\').substringAfterLast('/').equals("Zoom.exe", ignoreCase = true)
            }
            if (zoomFound) return DetectionSample(true, 4, "zoom-meeting-window")
            if (null in commands) return unavailable()
            return DetectionSample(false, 1, "zoom-no-meeting-window")
        }

        private fun unavailable() = DetectionSample(false, 0, "windows-zoom-probe-unavailable", probeSucceeded = false)
    }
}
