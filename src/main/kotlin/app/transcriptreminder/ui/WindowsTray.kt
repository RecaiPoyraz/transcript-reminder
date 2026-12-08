package app.transcriptreminder.ui

import com.sun.jna.Native
import com.sun.jna.Structure
import com.sun.jna.platform.win32.BaseTSD.ULONG_PTR
import com.sun.jna.platform.win32.Guid.GUID
import com.sun.jna.platform.win32.Kernel32
import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinDef.*
import com.sun.jna.platform.win32.WinUser
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import app.transcriptreminder.i18n.Copy
import app.transcriptreminder.model.MeetingStatus
import app.transcriptreminder.platform.SetupLog
import app.transcriptreminder.notifications.AppSounds
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.concurrent.atomic.AtomicReference
import javax.swing.SwingUtilities

internal class WindowsTray(private val copy: Copy) : AutoCloseable {
    private val status = AtomicReference(MeetingStatus.IDLE)
    @Volatile private var window: HWND? = null
    @Volatile private var closed = false

    fun start(open: () -> Unit, about: () -> Unit, quit: () -> Unit, unavailable: () -> Unit) {
        Thread({
            var reportedFailure = false
            fun reportFailure() {
                if (!closed && !reportedFailure) {
                    reportedFailure = true
                    SwingUtilities.invokeLater(unavailable)
                }
            }
            try {
                runMessageLoop(open, about, quit, ::reportFailure)
            } catch (failure: Exception) {
                SetupLog.write("Windows tray error: ${failure.stackTraceToString()}")
                reportFailure()
            } catch (failure: LinkageError) {
                SetupLog.write("Windows tray native library error: ${failure.stackTraceToString()}")
                reportFailure()
            }
        }, "windows-notification-area").apply { isDaemon = true }.start()
    }

    fun update(next: MeetingStatus) {
        if (status.getAndSet(next) != next) post(UPDATE)
    }

    override fun close() {
        closed = true
        post(WM_CLOSE)
    }

    private fun post(message: Int) {
        window?.let { User32.INSTANCE.PostMessage(it, message, WPARAM(0), LPARAM(0)) }
    }

    private fun runMessageLoop(open: () -> Unit, about: () -> Unit, quit: () -> Unit, unavailable: () -> Unit) {
        val user = User32.INSTANCE
        val menus = Native.load("user32", TrayMenu::class.java, W32APIOptions.UNICODE_OPTIONS)
        val shell = Native.load("shell32", NotificationArea::class.java, W32APIOptions.UNICODE_OPTIONS)
        val taskbarCreated = user.RegisterWindowMessage("TaskbarCreated")
        val instance = Kernel32.INSTANCE.GetModuleHandle(null)
        val windowClass = "TranscriptReminder.Tray"
        val icons = mutableMapOf<MeetingStatus, HICON>()
        val data = NotifyIconData()
        var registered = false

        fun register(): Boolean {
            data.uFlags = NIF_MESSAGE or NIF_ICON or NIF_TIP
            data.hIcon = icons.getValue(status.get())
            registered = shell.Shell_NotifyIcon(NIM_ADD, data)
            SetupLog.write("Explorer accepted notification area icon: $registered")
            return registered
        }

        fun showMenu(hwnd: HWND) {
            val menu = menus.CreatePopupMenu() ?: return
            try {
                menus.AppendMenu(menu, 0, ULONG_PTR(1), copy.appName)
                menus.AppendMenu(menu, 0, ULONG_PTR(2), copy.about)
                menus.AppendMenu(menu, 0, ULONG_PTR(3), copy.quit)
                val point = POINT()
                if (!user.GetCursorPos(point)) return
                user.SetForegroundWindow(hwnd)
                when (menus.TrackPopupMenu(menu, 0x0102, point.x, point.y, 0, hwnd, null)) {
                    1 -> SwingUtilities.invokeLater(open)
                    2 -> SwingUtilities.invokeLater { AppSounds.click(); about() }
                    3 -> SwingUtilities.invokeLater { AppSounds.click(); quit() }
                }
                user.PostMessage(hwnd, 0, WPARAM(0), LPARAM(0))
            } finally {
                menus.DestroyMenu(menu)
            }
        }

        val callback = WinUser.WindowProc { hwnd, msg, wParam, lParam ->
            when (msg) {
                taskbarCreated -> if (taskbarCreated != 0 && !register()) unavailable()
                UPDATE -> if (registered) {
                    data.uFlags = NIF_ICON
                    data.hIcon = icons.getValue(status.get())
                    shell.Shell_NotifyIcon(NIM_MODIFY, data)
                }
                TRAY_EVENT -> when (lParam.toInt()) {
                    0x0202 -> SwingUtilities.invokeLater(open) // WM_LBUTTONUP
                    0x0205 -> { AppSounds.click(); showMenu(hwnd) } // WM_RBUTTONUP
                }
                WM_CLOSE -> user.PostQuitMessage(0)
                else -> return@WindowProc user.DefWindowProc(hwnd, msg, wParam, lParam)
            }
            LRESULT(0)
        }

        val definition = WinUser.WNDCLASSEX().apply {
            cbSize = size()
            hInstance = instance
            lpszClassName = windowClass
            lpfnWndProc = callback
        }
        check(user.RegisterClassEx(definition).toInt() != 0)
        val hwnd = checkNotNull(user.CreateWindowEx(0, windowClass, copy.appName, 0, 0, 0, 0, 0, null, null, instance, null))
        try {
            for (state in MeetingStatus.entries) {
                val path = when (state) {
                    MeetingStatus.IDLE, MeetingStatus.NOT_NEEDED -> "status-gray"
                    MeetingStatus.UNCONFIRMED -> "status-red"
                    MeetingStatus.CONFIRMED -> "status-green"
                }
                icons[state] = loadIcon(user, path)
            }
            data.hWnd = hwnd
            data.uID = 1
            data.uCallbackMessage = TRAY_EVENT
            data.szTip = wide(copy.appName, 128)
            window = hwnd
            if (closed) return

            // Explorer may still be starting when Windows launches login apps.
            for (attempt in 1..3) {
                if (register()) break
                if (attempt < 3) Thread.sleep(500)
            }
            if (!registered) unavailable()

            val message = WinUser.MSG()
            while (user.GetMessage(message, null, 0, 0) > 0) {
                user.TranslateMessage(message)
                user.DispatchMessage(message)
            }
        } finally {
            window = null
            if (registered) shell.Shell_NotifyIcon(NIM_DELETE, data)
            user.DestroyWindow(hwnd)
            icons.values.forEach(user::DestroyIcon)
            java.lang.ref.Reference.reachabilityFence(callback)
        }
    }

    private fun loadIcon(user: User32, name: String): HICON {
        val file = Files.createTempFile("transcript-reminder-icon-", ".ico")
        try {
            checkNotNull(javaClass.getResourceAsStream("/icons/$name.ico")).use {
                Files.copy(it, file, StandardCopyOption.REPLACE_EXISTING)
            }
            val width = user.GetSystemMetrics(WinUser.SM_CXSMICON)
            val height = user.GetSystemMetrics(WinUser.SM_CYSMICON)
            val icon = checkNotNull(user.LoadImage(null, file.toString(), 1, width, height, 0x0010))
            return HICON(icon.pointer)
        } finally {
            Files.deleteIfExists(file)
        }
    }

    private companion object {
        const val WM_CLOSE = 0x0010
        const val TRAY_EVENT = 0x8001
        const val UPDATE = 0x8002
        const val NIM_ADD = 0
        const val NIM_MODIFY = 1
        const val NIM_DELETE = 2
        const val NIF_MESSAGE = 1
        const val NIF_ICON = 2
        const val NIF_TIP = 4

        fun wide(text: String, length: Int): CharArray =
            CharArray(length).also { text.take(length - 1).toCharArray().copyInto(it) }
    }
}

internal interface NotificationArea : StdCallLibrary {
    fun Shell_NotifyIcon(message: Int, data: NotifyIconData): Boolean
}

internal interface TrayMenu : StdCallLibrary {
    fun CreatePopupMenu(): HMENU?
    fun AppendMenu(menu: HMENU, flags: Int, id: ULONG_PTR, title: String): Boolean
    fun TrackPopupMenu(menu: HMENU, flags: Int, x: Int, y: Int, reserved: Int, window: HWND, rect: RECT?): Int
    fun DestroyMenu(menu: HMENU): Boolean
}

@Structure.FieldOrder(
    "cbSize", "hWnd", "uID", "uFlags", "uCallbackMessage", "hIcon", "szTip",
    "dwState", "dwStateMask", "szInfo", "uTimeoutOrVersion", "szInfoTitle",
    "dwInfoFlags", "guidItem", "hBalloonIcon",
)
internal class NotifyIconData : Structure() {
    @JvmField var cbSize = 0
    @JvmField var hWnd: HWND? = null
    @JvmField var uID = 0
    @JvmField var uFlags = 0
    @JvmField var uCallbackMessage = 0
    @JvmField var hIcon: HICON? = null
    @JvmField var szTip = CharArray(128)
    @JvmField var dwState = 0
    @JvmField var dwStateMask = 0
    @JvmField var szInfo = CharArray(256)
    @JvmField var uTimeoutOrVersion = 0
    @JvmField var szInfoTitle = CharArray(64)
    @JvmField var dwInfoFlags = 0
    @JvmField var guidItem = GUID()
    @JvmField var hBalloonIcon: HICON? = null

    init { cbSize = size() }
}
