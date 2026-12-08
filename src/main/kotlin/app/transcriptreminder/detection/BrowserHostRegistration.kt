package app.transcriptreminder.detection

import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.WinReg
import app.transcriptreminder.platform.SetupLog
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

internal object BrowserHostRegistration {
    private const val HOST_NAME = "app.transcriptreminder"
    private const val EXTENSION_ID = "dcgbpfhbdppjcipkndekkconnhmfakkg"
    private val windows get() = System.getProperty("os.name").startsWith("Windows")
    private val mac get() = System.getProperty("os.name").startsWith("Mac")
    private val support: Path get() = Path.of(System.getProperty("user.home"), "Library", "Application Support")
    private val appDirectory: Path get() = (if (windows) Path.of(System.getenv("LOCALAPPDATA")) else support)
        .resolve("Transcript Reminder")
    val sessions: Path get() = appDirectory.resolve("BrowserSessions")

    fun install() {
        if (!windows && !mac) return
        val resources = System.getProperty("compose.application.resources.dir") ?: return
        val host = Path.of(resources).toAbsolutePath().normalize().resolve(
            if (windows) "TranscriptReminderBrowserHost.exe" else "TranscriptReminderBrowserHost"
        )
        if (!Files.isRegularFile(host)) return
        runCatching {
            Files.createDirectories(sessions)
            if (windows) {
                val manifest = appDirectory.resolve("$HOST_NAME.json")
                writeManifest(manifest, host)
                for (browser in listOf("Google\\Chrome", "Microsoft\\Edge")) {
                    val key = "Software\\$browser\\NativeMessagingHosts\\$HOST_NAME"
                    Advapi32Util.registryCreateKey(WinReg.HKEY_CURRENT_USER, key)
                    Advapi32Util.registrySetStringValue(WinReg.HKEY_CURRENT_USER, key, "", manifest.toString())
                }
            } else {
                for (browser in listOf("Google/Chrome", "Microsoft Edge")) {
                    writeManifest(support.resolve("$browser/NativeMessagingHosts/$HOST_NAME.json"), host)
                }
            }
        }.onFailure { SetupLog.write("Browser host registration failed (${it.javaClass.simpleName}).") }
    }

    private fun writeManifest(target: Path, host: Path) {
        val content = """{"name":"$HOST_NAME","description":"Transcript Reminder","path":${jsonString(host.toString())},"type":"stdio","allowed_origins":["chrome-extension://$EXTENSION_ID/"]}"""
        if (Files.isRegularFile(target) && Files.readString(target) == content) return
        Files.createDirectories(target.parent)
        val temp = Files.createTempFile(target.parent, "$HOST_NAME-", ".tmp")
        try {
            Files.writeString(temp, content)
            try {
                Files.move(temp, target, ATOMIC_MOVE, REPLACE_EXISTING)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temp, target, REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(temp)
        }
    }

    private fun jsonString(value: String) = buildString {
        append('"')
        for (c in value) {
            when {
                c == '"' || c == '\\' -> append('\\').append(c)
                c.code < 32 -> append("\\u").append(c.code.toString(16).padStart(4, '0'))
                else -> append(c)
            }
        }
        append('"')
    }
}
