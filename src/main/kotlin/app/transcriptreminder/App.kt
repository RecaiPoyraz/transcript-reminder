package app.transcriptreminder

import androidx.compose.ui.window.application
import app.transcriptreminder.detection.BrowserHostRegistration
import app.transcriptreminder.i18n.Strings
import app.transcriptreminder.notifications.SystemNotifier
import app.transcriptreminder.platform.PlatformFactory
import app.transcriptreminder.platform.SingleInstanceLock
import app.transcriptreminder.platform.SetupLog
import app.transcriptreminder.settings.SettingsStore
import app.transcriptreminder.ui.TranscriptReminderUi
import app.transcriptreminder.ui.WindowsTray

fun main(args: Array<String>) {
    SetupLog.write("Application starting.")
    val lock = SingleInstanceLock.acquire() ?: run {
        SetupLog.write("Another application instance holds the lock.")
        return
    }
    if ("--simulate-meeting" !in args) {
        Thread.startVirtualThread { BrowserHostRegistration.install() }
    }
    val copy = Strings.forLocale()
    val windowsTray = if (System.getProperty("os.name").startsWith("Windows")) WindowsTray(copy) else null
    val controller = AppController(
        services = PlatformFactory.create(args),
        notifier = if (windowsTray == null) SystemNotifier() else null,
        copy = copy,
        settings = SettingsStore(),
        allowWithoutAutostart = args.contains("--allow-without-autostart")
    )
    controller.start()
    if ("--show-panel" in args) controller.showPanel()
    application {
        TranscriptReminderUi(controller, controller.state, copy, windowsTray) {
            windowsTray?.close()
            controller.stop()
            lock.close()
            exitApplication()
        }
    }
}
