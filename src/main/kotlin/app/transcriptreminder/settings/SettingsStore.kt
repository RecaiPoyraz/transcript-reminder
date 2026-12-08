package app.transcriptreminder.settings

import java.util.prefs.Preferences

class SettingsStore {
    private val prefs = Preferences.userRoot().node("app/transcriptreminder")
    var onboardingSeen: Boolean
        get() = prefs.getBoolean("onboardingSeen", false)
        set(value) = prefs.putBoolean("onboardingSeen", value)
    var soundEnabled: Boolean
        get() = prefs.getBoolean("soundEnabled", true)
        set(value) = prefs.putBoolean("soundEnabled", value)
}
