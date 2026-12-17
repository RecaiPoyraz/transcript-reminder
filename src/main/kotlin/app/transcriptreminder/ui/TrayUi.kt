package app.transcriptreminder.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.*
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import app.transcriptreminder.AppController
import app.transcriptreminder.i18n.Copy
import app.transcriptreminder.model.AppState
import app.transcriptreminder.model.MeetingStatus
import app.transcriptreminder.notifications.AppSounds
import java.awt.AWTEvent
import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.awt.Point
import java.awt.Rectangle
import java.awt.Toolkit
import java.awt.event.WindowEvent
import java.awt.event.WindowFocusListener
import java.awt.event.AWTEventListener
import java.awt.event.MouseEvent
import java.util.concurrent.atomic.AtomicReference
import javax.swing.SwingUtilities

@Composable
internal fun ApplicationScope.TranscriptReminderUi(controller: AppController, flow: StateFlow<AppState>, copy: Copy, windowsTray: WindowsTray?, onQuit: () -> Unit) {
    val state by flow.collectAsState()
    var trayUnavailable by remember { mutableStateOf(false) }
    val isMac = System.getProperty("os.name").startsWith("Mac")
    var macAnchor by remember { mutableStateOf<Point?>(null) }
    val uiScope = rememberCoroutineScope()
    val focusLossJob = remember { AtomicReference<Job?>(null) }
    val toggleFromTray = {
        AppSounds.click()
        focusLossJob.getAndSet(null)?.cancel()
        controller.togglePanel()
    }
    val quit by rememberUpdatedState(onQuit)
    if (windowsTray != null) {
        DisposableEffect(windowsTray) {
            windowsTray.start(toggleFromTray, controller::showAbout, { quit() }) {
                trayUnavailable = true
            }
            onDispose { windowsTray.close() }
        }
        SideEffect { windowsTray.update(state.status) }
    } else if (isMac) {
        MacTray(statusIconPath(state.status), copy.appName, copy.quit, onQuit, onClick = {
            macAnchor = it
            toggleFromTray()
        }, onFailure = { trayUnavailable = true })
    } else {
        Tray(
            icon = painterResource(statusIconPath(state.status)),
            tooltip = copy.appName,
            onAction = toggleFromTray,
            menu = {
                Item(copy.about, onClick = { AppSounds.click(); controller.showAbout() })
                Separator()
                Item(copy.quit, onClick = { AppSounds.click(); onQuit() })
            }
        )
    }
    if (state.panelVisible || trayUnavailable) {
        val graphics = GraphicsEnvironment.getLocalGraphicsEnvironment()
        val configurations = graphics.screenDevices.map { it.defaultConfiguration }
        val meetingActive = state.status != MeetingStatus.IDLE
        val meetingDisplay = state.meetingWindow?.takeIf { meetingActive }?.let { bounds ->
            monitorFor(bounds, configurations.map { it.bounds })?.let(configurations::get)
        }
        val configuration = meetingDisplay ?: if (meetingActive) graphics.defaultScreenDevice.defaultConfiguration
            else macAnchor?.let { point -> configurations.firstOrNull { it.bounds.contains(point) } }
                ?: graphics.defaultScreenDevice.defaultConfiguration
        val screen = configuration.bounds
        val insets = Toolkit.getDefaultToolkit().getScreenInsets(configuration)
        val workWidth = screen.width - insets.left - insets.right
        val workHeight = screen.height - insets.top - insets.bottom
        val width = minOf(390, workWidth)
        val panelHeight = when {
            state.aboutVisible -> 360
            state.status == MeetingStatus.UNCONFIRMED -> 562
            else -> 512
        }
        val height = minOf(panelHeight, workHeight)
        val centerReminder = remember(state.reminderPanel, state.activeSession) {
            state.centerReminderOnMeetingScreen
        }
        val meetingScreenKnown = meetingDisplay != null || configurations.size == 1
        val point = panelPosition(
            workArea = Rectangle(screen.x + insets.left, screen.y + insets.top, workWidth, workHeight),
            panelSize = Dimension(width, height),
            centered = state.reminderPanel && !state.aboutVisible && centerReminder && meetingScreenKnown,
            isMac = isMac,
            trayAnchor = macAnchor.takeUnless { meetingActive },
        )
        val position = WindowPosition(point.x.dp, point.y.dp)
        val size = DpSize(width.dp, height.dp)
        val panelWindowState = rememberWindowState(position = position, size = size)
        LaunchedEffect(position, size) {
            panelWindowState.position = position
            panelWindowState.size = size
        }
        Window(
            onCloseRequest = { if (trayUnavailable) quit() else controller.closePanel() },
            title = copy.appName,
            undecorated = true,
            transparent = true,
            resizable = false,
            alwaysOnTop = true,
            state = panelWindowState
        ) {
            SideEffect { window.isAutoRequestFocus = !state.reminderPanel || state.aboutVisible }
            DisposableEffect(window) {
                val clickListener = AWTEventListener { event ->
                    if (event is MouseEvent && event.id == MouseEvent.MOUSE_PRESSED &&
                        SwingUtilities.getWindowAncestor(event.component) == window
                    ) AppSounds.click()
                }
                Toolkit.getDefaultToolkit().addAWTEventListener(clickListener, AWTEvent.MOUSE_EVENT_MASK)
                onDispose { Toolkit.getDefaultToolkit().removeAWTEventListener(clickListener) }
            }
            DisposableEffect(window, trayUnavailable) {
                val focusListener = object : WindowFocusListener {
                    override fun windowGainedFocus(event: WindowEvent) = Unit
                    override fun windowLostFocus(event: WindowEvent) {
                        if (!trayUnavailable && controller.state.value.panelVisible) {
                            val job = uiScope.launch {
                                delay(150)
                                controller.closePanel()
                            }
                            focusLossJob.getAndSet(job)?.cancel()
                        }
                    }
                }
                window.addWindowFocusListener(focusListener)
                onDispose { window.removeWindowFocusListener(focusListener) }
            }
            MaterialTheme(colors = darkColors(primary = Color(0xFF8AB4F8), surface = Color(0xEE202124))) {
                Surface(
                    modifier = Modifier.fillMaxSize().padding(8.dp),
                    color = Color(0xEE202124),
                    shape = RoundedCornerShape(22.dp),
                    elevation = 14.dp
                ) {
                    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        if (state.aboutVisible) AboutPanel(copy, controller, state.detectionReason.takeIf { isMac })
                        else StatusPanel(copy, state, controller, onQuit, trayUnavailable)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun StatusPanel(copy: Copy, state: AppState, controller: AppController, onQuit: () -> Unit, trayUnavailable: Boolean) {
    Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(copy.appName, style = MaterialTheme.typography.h6, modifier = Modifier.weight(1f))
            TextButton(onClick = { controller.showAbout() }) { Text("ⓘ") }
            TextButton(onClick = { if (trayUnavailable) onQuit() else controller.closePanel() }) { Text("✕") }
        }
        if (trayUnavailable) Text(copy.trayUnavailable, color = MaterialTheme.colors.error)
        if (state.detectionReason == "mac-accessibility-required") {
            Text(copy.macAccessibilityRequired, color = Color(0xFFFFC857))
            TextButton(onClick = {
                runCatching {
                    ProcessBuilder("/usr/bin/open", "x-apple.systempreferences:com.apple.preference.security?Privacy_Accessibility").start()
                }
            }) { Text(copy.openSettings) }
        }
        val statusText = when (state.status) {
            MeetingStatus.IDLE -> copy.idle
            MeetingStatus.UNCONFIRMED -> copy.meeting
            MeetingStatus.CONFIRMED -> copy.confirmed
            MeetingStatus.NOT_NEEDED -> copy.dismissedForMeeting
        }
        val dot = when (state.status) {
            MeetingStatus.IDLE, MeetingStatus.NOT_NEEDED -> Color.Gray
            MeetingStatus.UNCONFIRMED -> Color(0xFFE05252)
            MeetingStatus.CONFIRMED -> Color(0xFF43A047)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(12.dp).background(dot, RoundedCornerShape(50)))
            Spacer(Modifier.width(10.dp)); Text(statusText)
        }
        if (state.status == MeetingStatus.UNCONFIRMED) {
            Divider(); Text(copy.question, style = MaterialTheme.typography.subtitle1)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { controller.confirm(state.activeSession) }) { Text(copy.yes) }
                OutlinedButton(onClick = { controller.decline(state.activeSession) }) { Text(copy.no) }
                TextButton(onClick = { controller.dismissForMeeting(state.activeSession) }) { Text(copy.notNeeded) }
            }
            Text(copy.remindIn)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1L, 5L, 10L, 15L).forEach { m -> OutlinedButton(onClick = { controller.snooze(m, state.activeSession) }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("$m ${copy.minutes}") } }
            }
        }
        Divider()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val label = if (state.autostartEnabled) "✓ ${copy.startAtLogin}" else copy.startAtLogin
            val color = if (state.autostartEnabled) Color(0xFF8FDC93) else Color(0xFFC5C9D0)
            Text(label, modifier = Modifier.weight(1f), color = color, style = MaterialTheme.typography.subtitle2)
            if (!state.autostartEnabled) {
                Button(onClick = { controller.enableAutostart() }) { Text(copy.enable) }
            }
        }
        if (!state.autostartEnabled && state.autostartWarning) {
            Text(copy.autostartWarning, color = Color(0xFFFFC857), style = MaterialTheme.typography.body2)
        }
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                value = state.centerReminderOnMeetingScreen,
                role = Role.Switch,
                onValueChange = controller::setCenterReminderOnMeetingScreen,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(copy.notificationPlacement, style = MaterialTheme.typography.subtitle2)
                Text(copy.centerOnMeetingScreen, style = MaterialTheme.typography.caption)
            }
            Switch(checked = state.centerReminderOnMeetingScreen, onCheckedChange = null)
        }
        state.lastError?.let { Text(it, color = MaterialTheme.colors.error, style = MaterialTheme.typography.caption) }
    }
}

@Composable private fun AboutPanel(copy: Copy, controller: AppController, detectionReason: String?) {
    Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(copy.about, style = MaterialTheme.typography.h6, modifier = Modifier.weight(1f))
            TextButton(onClick = { controller.hideAbout() }) { Text("←") }
        }
        Text(copy.appName, style = MaterialTheme.typography.h5)
        Text(System.getProperty("transcriptReminder.version") ?: copy.unknownVersion)
        Text(copy.description)
        Text(copy.supportedMeetings, style = MaterialTheme.typography.body2)
        Divider()
        Text(System.getProperty("os.name"))
        if (detectionReason != null) {
            Text("${copy.detectionDiagnostics} · $detectionReason", style = MaterialTheme.typography.caption)
        }
        Text("https://github.com/RecaiPoyraz/transcript-reminder", color = MaterialTheme.colors.primary)
        Text("Copyright © 2026 Transcript Reminder contributors")
    }
}


private fun statusIconPath(status: MeetingStatus): String = when (status) {
    MeetingStatus.IDLE, MeetingStatus.NOT_NEEDED -> "icons/status-gray.png"
    MeetingStatus.UNCONFIRMED -> "icons/status-red.png"
    MeetingStatus.CONFIRMED -> "icons/status-green.png"
}
