package app.transcriptreminder.platform

interface AutostartManager {
    fun isEnabled(): Boolean
    fun enable(): Result<Unit>
    fun disable(): Result<Unit>
}
