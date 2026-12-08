package app.transcriptreminder.platform

import com.sun.jna.Native
import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinDef.RECT
import com.sun.jna.platform.win32.WinDef.HWND
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import app.transcriptreminder.detection.WindowsZoomDetector
import app.transcriptreminder.model.WindowBounds

internal object WindowsMeetingWindowLocator {
    private val windowState by lazy {
        Native.load("user32", WindowsWindowState::class.java, W32APIOptions.UNICODE_OPTIONS)
    }

    fun find(reasonCode: String): WindowBounds? {
        val kind = when {
            reasonCode.startsWith("teams-") -> "teams"
            reasonCode.startsWith("zoom-") -> "zoom"
            reasonCode == "browser-call" -> "browser"
            else -> return null
        }
        val user = User32.INSTANCE
        val foreground = user.GetForegroundWindow()
        val candidates = mutableListOf<Pair<HWND, WindowBounds>>()
        val processId = IntByReference()
        val className = CharArray(256)
        user.EnumWindows({ window, _ ->
            if (!user.IsWindowVisible(window) || windowState.IsIconic(window)) return@EnumWindows true
            if (user.GetWindowThreadProcessId(window, processId) == 0) return@EnumWindows true
            val command = runCatching {
                ProcessHandle.of(Integer.toUnsignedLong(processId.value))
                    .flatMap { it.info().command() }.orElse("")
                    .substringAfterLast('\\').substringAfterLast('/').lowercase()
            }.getOrNull() ?: return@EnumWindows true
            val matches = when (kind) {
                "teams" -> command in setOf("ms-teams.exe", "teams.exe", "msteams.exe")
                "zoom" -> command == "zoom.exe" && run {
                    val length = user.GetClassName(window, className, className.size)
                    length > 0 && WindowsZoomDetector.isMeetingClass(String(className, 0, length))
                }
                else -> window == foreground && command in setOf("chrome.exe", "msedge.exe")
            }
            if (matches) {
                val rectangle = RECT()
                if (user.GetWindowRect(window, rectangle)) {
                    val width = rectangle.right - rectangle.left
                    val height = rectangle.bottom - rectangle.top
                    if (width > 100 && height > 100) {
                        candidates += window to WindowBounds(rectangle.left, rectangle.top, width, height)
                    }
                }
            }
            true
        }, null)
        return candidates.firstOrNull { it.first == foreground }?.second
            ?: candidates.maxByOrNull { it.second.width.toLong() * it.second.height }?.second
    }
}

internal interface WindowsWindowState : StdCallLibrary {
    fun IsIconic(window: HWND): Boolean
}
