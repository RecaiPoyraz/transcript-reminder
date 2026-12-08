package app.transcriptreminder.detection

import app.transcriptreminder.model.DetectionSample
import java.nio.file.Path

class WindowsTeamsDetector : MeetingDetector {
    override fun sample(): DetectionSample {
        val resources = System.getProperty("compose.application.resources.dir")
            ?: return DetectionSample(false, 0, "teams-probe-missing", probeSucceeded = false)
        val probe = Path.of(resources).resolve("TeamsCallProbe.exe")
        return sampleCommand("teams-probe", listOf(probe.toString())) { line ->
            when (line) {
                "active" -> DetectionSample(true, 4, "teams-call-controls")
                "idle" -> DetectionSample(false, 1, "teams-no-call-controls")
                else -> DetectionSample(false, 0, "teams-probe-unavailable", probeSucceeded = false)
            }
        }
    }
}
