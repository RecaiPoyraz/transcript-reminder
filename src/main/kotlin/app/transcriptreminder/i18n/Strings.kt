package app.transcriptreminder.i18n

import java.util.Locale

data class Copy(
    val appName: String, val idle: String, val meeting: String, val confirmed: String,
    val question: String, val yes: String, val no: String, val notNeeded: String, val dismissedForMeeting: String, val remindIn: String,
    val minutes: String, val startAtLogin: String, val autostartWarning: String,
    val enable: String, val about: String, val quit: String, val close: String,
    val description: String, val supportedMeetings: String, val unknownVersion: String,
    val notificationTitle: String, val notificationBody: String, val github: String, val trayUnavailable: String,
    val macAccessibilityRequired: String, val openSettings: String, val detectionDiagnostics: String,
    val notificationPlacement: String, val centerOnMeetingScreen: String,
)

object Strings {
    fun forLocale(locale: Locale = Locale.getDefault()): Copy = if (locale.language == "sv") sv else en

    private val en = Copy(
        "Transcript Reminder", "No meeting detected", "Meeting in progress", "Transcription confirmed",
        "Have you started transcription?", "Yes", "No, remind me in 2 min", "Not needed",
        "Transcription skipped for this meeting", "Remind me in", "min",
        "Start at login", "Start at login is off. Automatic reminders are reliable only while the app is running.",
        "Enable", "About", "Quit", "Close",
        "Reminds you to start transcription when you join a meeting.",
        "Supports Teams and Zoom desktop apps. Teams, Zoom and Google Meet in Chrome or Edge require the browser extension.",
        "Unknown version",
        "Meeting detected",
        "Have you started transcription? Open Transcript Reminder to respond.",
        "GitHub repository",
        "The app could not add its status icon. You can keep this panel open and use the app here.",
        "Allow Transcript Reminder in System Settings → Privacy & Security → Accessibility to detect meetings in supported desktop apps.",
        "Open System Settings", "Meeting diagnostics",
        "Notification placement", "Center on meeting screen"
    )
    private val sv = Copy(
        "Transcript Reminder", "Inget möte upptäckt", "Möte pågår", "Transkribering bekräftad",
        "Har du startat transkriberingen?", "Ja", "Nej, påminn om 2 min", "Behövs inte",
        "Transkribering behövs inte för det här mötet", "Påminn mig om", "min",
        "Starta vid inloggning", "Start vid inloggning är avstängd. Automatiska påminnelser fungerar bara när appen körs.",
        "Aktivera", "Om", "Avsluta", "Stäng",
        "Påminner dig om att starta transkriberingen när du går med i ett möte.",
        "Stöder Teams och Zoom som skrivbordsappar. Teams, Zoom och Google Meet i Chrome eller Edge kräver webbläsartillägget.",
        "Okänd version",
        "Möte upptäckt",
        "Har du startat transkriberingen? Öppna Transcript Reminder för att svara.",
        "GitHub-repository",
        "Appen kunde inte lägga till statusikonen. Du kan låta panelen vara öppen och använda appen här.",
        "Tillåt Transcript Reminder under Systeminställningar → Integritet och säkerhet → Hjälpmedel för att upptäcka möten i skrivbordsappar som stöds.",
        "Öppna Systeminställningar", "Mötesdiagnostik",
        "Notisplacering", "Centrera på mötesskärmen"
    )
}
