package app.transcriptreminder.detection

import app.transcriptreminder.model.DetectionSample

object TeamsEvidence {
    private val teamsProcesses = setOf("teams.exe", "ms-teams.exe", "msteams.exe", "microsoft teams")
    private val meetingTerm = Regex("""(?<![\p{L}\p{N}])(?:meeting|call|möte|samtal)(?![\p{L}\p{N}])""")
    private val nonMeetingExact = setOf("microsoft teams", "teams")

    fun score(processName: String, windowTitle: String): DetectionSample {
        val process = processName.trim().lowercase()
        val title = windowTitle.trim().lowercase()
        if (teamsProcesses.none { process == it || process.endsWith("/$it") || process.endsWith("\\$it") }) {
            return DetectionSample(false, 0, "not-teams")
        }
        if (title.isBlank() || title in nonMeetingExact || title == "n/a") {
            return DetectionSample(false, 1, "teams-no-meeting-window")
        }
        return if (meetingTerm.containsMatchIn(title)) {
            DetectionSample(true, 4, "teams-meeting-window")
        } else {
            DetectionSample(false, 2, "teams-window-ambiguous")
        }
    }
}
