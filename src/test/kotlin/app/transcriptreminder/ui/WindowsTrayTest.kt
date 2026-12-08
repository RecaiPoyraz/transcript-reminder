package app.transcriptreminder.ui

import com.sun.jna.Native
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class WindowsTrayTest {
    @Test fun notificationDataMatchesWindowsLayout() {
        if (!System.getProperty("os.name").startsWith("Windows")) return

        assertEquals(2, Native.WCHAR_SIZE)
        assertEquals(if (Native.POINTER_SIZE == 8) 976 else 956, NotifyIconData().cbSize)
    }

    @Test fun hasNativeIconForEveryTrayState() {
        for (color in listOf("gray", "red", "green")) {
            assertNotNull(javaClass.getResource("/icons/status-$color.ico"))
        }
    }
}
