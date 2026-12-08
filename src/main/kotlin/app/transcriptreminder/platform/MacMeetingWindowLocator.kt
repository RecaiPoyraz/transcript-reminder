package app.transcriptreminder.platform

import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.platform.mac.CoreFoundation
import com.sun.jna.platform.mac.CoreFoundation.CFArrayRef
import com.sun.jna.platform.mac.CoreFoundation.CFStringRef
import com.sun.jna.platform.mac.CoreFoundation.CFTypeRef
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.PointerByReference
import app.transcriptreminder.detection.MacBundleProcesses
import app.transcriptreminder.model.WindowBounds
import kotlin.math.roundToInt

internal object MacMeetingWindowLocator {
    private val accessibility by lazy {
        Native.load(
            "/System/Library/Frameworks/ApplicationServices.framework/ApplicationServices",
            WindowAccessibility::class.java,
        )
    }

    fun find(reasonCode: String): WindowBounds? {
        if (accessibility.AXIsProcessTrusted().toInt() == 0) return null
        val processes = when {
            reasonCode.startsWith("teams-") -> MacBundleProcesses.find(
                listOf("com.microsoft.teams2", "com.microsoft.teams"),
                setOf("msteams", "teams", "microsoft teams", "microsoft teams (work or school)"),
            )
            reasonCode.startsWith("zoom-") -> MacBundleProcesses.find(
                listOf("us.zoom.xos"), setOf("zoom.us"),
            )
            reasonCode == "browser-call" -> MacBundleProcesses.find(
                listOf("com.google.Chrome", "com.microsoft.edgemac"),
                setOf("google chrome", "microsoft edge"),
            )
            else -> return null
        }
        if (processes.isEmpty()) return null
        val focusedPid = focusedApplicationPid()
        if (reasonCode == "browser-call" && focusedPid !in processes) return null
        val candidates = processes.mapNotNull { pid ->
            val application = accessibility.AXUIElementCreateApplication(pid) ?: return@mapNotNull null
            try {
                accessibility.AXUIElementSetMessagingTimeout(application, 0.3f)
                val focused = attribute(application, "AXFocusedWindow")?.let { window ->
                    try { bounds(window.pointer) } finally { window.release() }
                }
                if (pid == focusedPid && focused != null) return@mapNotNull focused to true
                val windows = attribute(application, "AXWindows") ?: return@mapNotNull null
                if (!windows.isTypeID(CoreFoundation.ARRAY_TYPE_ID)) {
                    windows.release()
                    return@mapNotNull null
                }
                val array = CFArrayRef(windows.pointer)
                try {
                    (0 until array.count).mapNotNull { bounds(array.getValueAtIndex(it)) }
                        .maxByOrNull { it.width.toLong() * it.height }
                        ?.let { it to false }
                } finally {
                    array.release()
                }
            } finally {
                CFTypeRef(application).release()
            }
        }
        return candidates.firstOrNull { it.second }?.first
            ?: candidates.maxByOrNull { it.first.width.toLong() * it.first.height }?.first
    }

    private fun focusedApplicationPid(): Int? {
        val system = accessibility.AXUIElementCreateSystemWide() ?: return null
        try {
            val application = attribute(system, "AXFocusedApplication") ?: return null
            try {
                val pid = IntByReference()
                return if (accessibility.AXUIElementGetPid(application.pointer, pid) == 0 && pid.value > 0)
                    pid.value else null
            } finally {
                application.release()
            }
        } finally {
            CFTypeRef(system).release()
        }
    }

    private fun bounds(window: Pointer): WindowBounds? {
        val position = pairAttribute(window, "AXPosition", 1) ?: return null
        val size = pairAttribute(window, "AXSize", 2) ?: return null
        val values = listOf(position.first, position.second, size.first, size.second)
        if (values.any { !it.isFinite() || it !in -100_000.0..100_000.0 }) return null
        val width = size.first.roundToInt()
        val height = size.second.roundToInt()
        if (width <= 100 || height <= 100) return null
        return WindowBounds(position.first.roundToInt(), position.second.roundToInt(), width, height)
    }

    private fun pairAttribute(element: Pointer, name: String, type: Int): Pair<Double, Double>? {
        val value = attribute(element, name) ?: return null
        try {
            if (accessibility.AXValueGetType(value.pointer) != type) return null
            val target = Memory(16)
            if (accessibility.AXValueGetValue(value.pointer, type, target).toInt() == 0) return null
            return target.getDouble(0) to target.getDouble(8)
        } finally {
            value.release()
        }
    }

    private fun attribute(element: Pointer, name: String): CFTypeRef? {
        val key = CFStringRef.createCFString(name)
        try {
            val value = PointerByReference()
            return if (accessibility.AXUIElementCopyAttributeValue(element, key, value) == 0)
                value.value?.let(::CFTypeRef) else null
        } finally {
            key.release()
        }
    }
}

internal interface WindowAccessibility : Library {
    fun AXIsProcessTrusted(): Byte
    fun AXUIElementCreateApplication(pid: Int): Pointer?
    fun AXUIElementCreateSystemWide(): Pointer?
    fun AXUIElementSetMessagingTimeout(element: Pointer, timeout: Float): Int
    fun AXUIElementCopyAttributeValue(element: Pointer, key: CFStringRef, value: PointerByReference): Int
    fun AXUIElementGetPid(element: Pointer, pid: IntByReference): Int
    fun AXValueGetType(value: Pointer): Int
    fun AXValueGetValue(value: Pointer, type: Int, result: Pointer): Byte
}
