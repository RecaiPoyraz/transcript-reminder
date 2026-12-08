package app.transcriptreminder.platform

import java.nio.file.Files
import java.nio.file.Path

class MacAutostartManager : AutostartManager {
    private val plist: Path = Path.of(System.getProperty("user.home"), "Library", "LaunchAgents", "app.transcriptreminder.plist")
    override fun isEnabled(): Boolean = Files.exists(plist)
    override fun enable(): Result<Unit> = runCatching {
        Files.createDirectories(plist.parent)
        Files.writeString(plist, """<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0"><dict>
<key>Label</key><string>app.transcriptreminder</string>
<key>ProgramArguments</key><array><string>/usr/bin/open</string><string>-a</string><string>Transcript Reminder</string></array>
<key>RunAtLoad</key><true/>
</dict></plist>
""")
    }
    override fun disable(): Result<Unit> = runCatching { Files.deleteIfExists(plist) }
}
