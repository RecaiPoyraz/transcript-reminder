package app.transcriptreminder.settings

import java.util.prefs.Preferences

class SettingsStore internal constructor(private val prefs: Preferences) {
    constructor() : this(Preferences.userRoot().node("app/transcriptreminder"))
    var onboardingSeen: Boolean
        get() = prefs.getBoolean("onboardingSeen", false)
        set(value) = prefs.putBoolean("onboardingSeen", value)
    var soundEnabled: Boolean
        get() = prefs.getBoolean("soundEnabled", true)
        set(value) = prefs.putBoolean("soundEnabled", value)
    var centerReminderOnMeetingScreen: Boolean
        get() = prefs.getBoolean("centerReminderOnMeetingScreen", true)
        set(value) = prefs.putBoolean("centerReminderOnMeetingScreen", value)
}
