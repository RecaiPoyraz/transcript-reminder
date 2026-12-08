package app.transcriptreminder.platform

import app.transcriptreminder.detection.*
import java.nio.file.Path

data class PlatformServices(val detectors: List<MeetingDetector>, val autostart: AutostartManager) {
    constructor(detector: MeetingDetector, autostart: AutostartManager) : this(listOf(detector), autostart)
}

object PlatformFactory {
    fun create(args: Array<String>): PlatformServices {
        if (args.contains("--simulate-meeting")) return PlatformServices(SimulatedDetector(), UnsupportedAutostartManager())
        val os = System.getProperty("os.name").lowercase()
        val command = ProcessHandle.current().info().command().orElse(Path.of(System.getProperty("java.home"), "bin", "java").toString())
        return when {
            os.contains("win") -> PlatformServices(
                listOf(WindowsTeamsDetector(), WindowsZoomDetector(), BrowserMeetingDetector()),
                WindowsAutostartManager(command),
            )
            os.contains("mac") -> PlatformServices(
                listOf(MacTeamsDetector(), MacZoomDetector(), BrowserMeetingDetector()),
                MacAutostartManager(),
            )
            else -> PlatformServices(UnsupportedDetector(), UnsupportedAutostartManager())
        }
    }
}
