package app.transcriptreminder.notifications

import java.awt.SystemTray
import java.awt.TrayIcon
import java.util.concurrent.TimeUnit

class SystemNotifier : Notifier {
    override fun remind(title: String, body: String, sound: Boolean) {
        val os = System.getProperty("os.name").lowercase()
        if (os.contains("mac")) {
            val safeTitle = title.replace("\\", "\\\\").replace("\"", "\\\"")
            val safeBody = body.replace("\\", "\\\\").replace("\"", "\\\"")
            val soundClause = if (sound) " sound name \"Glass\"" else ""
            runCatching {
                val script = "display notification \"$safeBody\" with title \"$safeTitle\"$soundClause"
                val process = ProcessBuilder("/usr/bin/osascript", "-e", script)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start()
                process.onExit().orTimeout(3, TimeUnit.SECONDS).exceptionally {
                    process.destroyForcibly()
                    null
                }
            }
        } else if (SystemTray.isSupported()) {
            SystemTray.getSystemTray().trayIcons.firstOrNull()?.displayMessage(title, body, TrayIcon.MessageType.INFO)
        }
    }
}
