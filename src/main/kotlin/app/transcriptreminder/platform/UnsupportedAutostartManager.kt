package app.transcriptreminder.platform

class UnsupportedAutostartManager : AutostartManager {
    override fun isEnabled() = false
    override fun enable() = Result.failure<Unit>(UnsupportedOperationException("Autostart is unsupported"))
    override fun disable() = Result.success(Unit)
}
