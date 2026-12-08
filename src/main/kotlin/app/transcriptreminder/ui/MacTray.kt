package app.transcriptreminder.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import java.awt.Point
import java.awt.MenuItem
import java.awt.PopupMenu
import java.awt.SystemTray
import java.awt.TrayIcon
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.imageio.ImageIO
import app.transcriptreminder.notifications.AppSounds

@Composable
internal fun MacTray(iconPath: String, tooltip: String, quitLabel: String, onQuit: () -> Unit, onClick: (Point) -> Unit, onFailure: () -> Unit) {
    val clicked = rememberUpdatedState(onClick)
    val quit = rememberUpdatedState(onQuit)
    val image = remember(iconPath) {
        ImageIO.read(requireNotNull(MacTrayResources::class.java.getResource("/$iconPath")))
    }
    val icon = remember(tooltip, quitLabel) {
        if (!SystemTray.isSupported()) null else TrayIcon(image, tooltip).apply {
            isImageAutoSize = true
            popupMenu = PopupMenu().apply {
                add(MenuItem(quitLabel).apply { addActionListener { AppSounds.click(); quit.value() } })
            }
            addMouseListener(object : MouseAdapter() {
                override fun mousePressed(event: MouseEvent) {
                    if (event.button == MouseEvent.BUTTON1) clicked.value(event.locationOnScreen)
                    if (event.button == MouseEvent.BUTTON3) AppSounds.click()
                }
            })
        }
    }
    DisposableEffect(icon) {
        val tray = if (icon == null) null else runCatching {
            SystemTray.getSystemTray().also { it.add(icon) }
        }.getOrNull()
        if (tray == null) onFailure()
        onDispose { tray?.remove(icon) }
    }
    SideEffect {
        if (icon != null && icon.image != image) icon.image = image
    }
}

private object MacTrayResources
