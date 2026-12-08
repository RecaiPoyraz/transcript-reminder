package app.transcriptreminder.platform

import java.util.concurrent.TimeUnit

class WindowsAutostartManager(private val command: String) : AutostartManager {
    private val key = "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Run"
    private val name = "Transcript Reminder"

    override fun isEnabled(): Boolean = runReg("query", key, "/v", name) == 0

    override fun enable(): Result<Unit> = runCatching {
        check(runReg("add", key, "/v", name, "/t", "REG_SZ", "/d", "\"$command\"", "/f") == 0) {
            "Windows could not enable start at login"
        }
    }

    override fun disable(): Result<Unit> = runCatching {
        val exit = runReg("delete", key, "/v", name, "/f")
        check(exit == 0 || !isEnabled()) { "Windows could not disable start at login" }
    }

    private fun runReg(vararg args: String): Int {
        val process = ProcessBuilder(listOf("reg.exe") + args)
            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .redirectError(ProcessBuilder.Redirect.DISCARD)
            .start()
        if (!process.waitFor(5, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            return -1
        }
        return process.exitValue()
    }
}
