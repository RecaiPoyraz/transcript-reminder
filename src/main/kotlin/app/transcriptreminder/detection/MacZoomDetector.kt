package app.transcriptreminder.detection

class MacZoomDetector : MeetingDetector by MacDesktopCallProbe(
    source = "zoom",
    processes = {
        MacBundleProcesses.find(
            bundleIds = listOf("us.zoom.xos"),
            executableNames = setOf("zoom.us"),
        )
    },
    windowControls = ::ZoomWindowControls,
    extraButtonRoles = setOf("AXPopUpButton"),
)

internal class ZoomWindowControls : MacWindowControls {
    private var leave = false
    private var media = false
    private var meetingToolbar = false

    override fun observe(identifier: String, labels: List<String>): Boolean {
        for (label in labels) {
            // Zoom adds shortcuts in parentheses and may append the current state after a comma.
            val action = label.substringBefore(" (").substringBefore(',').trim().lowercase()
            if (action in leaveLabels) leave = true
            if (action in mediaLabels) media = true
            if (action in toolbarLabels || participantCount.matches(action)) meetingToolbar = true
        }
        // The waiting room can offer Leave and local camera controls as well.
        return leave && media && meetingToolbar
    }

    private companion object {
        val leaveLabels = setOf(
            "leave", "leave meeting", "end", "end meeting", "end meeting for all",
            "lämna", "lämna mötet", "avsluta", "avsluta mötet", "avsluta mötet för alla",
        )
        val mediaLabels = setOf(
            "mute", "unmute", "mute my audio", "unmute my audio", "join audio",
            "audio", "video", "start video", "stop video", "start my video", "stop my video",
            "ljud", "stäng av ljud", "stäng av ljudet", "slå på ljud", "slå på ljudet", "anslut ljud",
            "starta video", "stoppa video", "starta min video", "stoppa min video",
        )
        val toolbarLabels = setOf(
            "participants", "manage participants", "share screen", "share", "screen share",
            "deltagare", "hantera deltagare", "dela skärm", "dela skärmen", "dela",
        )
        val participantCount = Regex("(participants|deltagare) [0-9]+")
    }
}
