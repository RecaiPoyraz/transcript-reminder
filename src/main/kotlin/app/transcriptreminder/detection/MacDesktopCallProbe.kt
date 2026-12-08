package app.transcriptreminder.detection

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.platform.mac.CoreFoundation
import com.sun.jna.platform.mac.CoreFoundation.CFArrayRef
import com.sun.jna.platform.mac.CoreFoundation.CFStringRef
import com.sun.jna.platform.mac.CoreFoundation.CFTypeRef
import com.sun.jna.ptr.PointerByReference
import app.transcriptreminder.model.DetectionSample
import java.util.ArrayDeque

internal interface MacWindowControls {
    fun observe(identifier: String, labels: List<String>): Boolean
    val hasJoinButton: Boolean get() = false
}

internal class MacDesktopCallProbe(
    private val source: String,
    private val processes: () -> Set<Int>,
    private val windowControls: () -> MacWindowControls,
    private val meetingTitle: ((String) -> Boolean)? = null,
    extraButtonRoles: Set<String> = emptySet(),
) : MeetingDetector {
    private val buttonRoles = setOf("AXButton", "AXMenuButton", "AXCheckBox", "AXToggleButton") + extraButtonRoles
    private val leafRoles = buttonRoles + setOf("AXStaticText", "AXTextField", "AXImage", "AXLink")

    private val accessibility by lazy {
        Native.load(
            "/System/Library/Frameworks/ApplicationServices.framework/ApplicationServices",
            MacAccessibility::class.java,
        )
    }

    override fun sample(): DetectionSample = try {
        inspectApplications()
    } catch (_: RuntimeException) {
        DetectionSample(false, 0, "mac-probe-unavailable", probeSucceeded = false)
    } catch (_: LinkageError) {
        DetectionSample(false, 0, "mac-probe-unavailable", probeSucceeded = false)
    }

    private fun inspectApplications(): DetectionSample {
        if (accessibility.AXIsProcessTrusted().toInt() == 0) {
            return DetectionSample(false, 0, "mac-accessibility-required", probeSucceeded = false)
        }
        accessibility.AXUIElementCreateSystemWide()?.let { system ->
            try {
                accessibility.AXUIElementSetMessagingTimeout(system, 0.3f)
            } finally {
                CFTypeRef(system).release()
            }
        }
        val candidates = processes()
        if (candidates.isEmpty()) return DetectionSample(false, 0, "mac-$source-not-found")
        val budget = System.nanoTime() + 2_000_000_000
        var incomplete = false
        var titleMatch = false
        for (pid in candidates) {
            val application = accessibility.AXUIElementCreateApplication(pid) ?: continue
            try {
                when (inspectWindows(application, budget)) {
                    WindowEvidence.CONTROLS -> return DetectionSample(true, 4, "$source-call-controls")
                    WindowEvidence.TITLE -> titleMatch = true
                    WindowEvidence.INCOMPLETE -> incomplete = true
                    WindowEvidence.NONE -> Unit
                }
            } finally {
                CFTypeRef(application).release()
            }
        }
        if (titleMatch) return DetectionSample(true, 3, "$source-meeting-window")
        return if (incomplete) DetectionSample(false, 0, "mac-probe-unavailable", probeSucceeded = false)
        else DetectionSample(false, 1, "$source-no-call-controls")
    }

    private fun inspectWindows(application: Pointer, budget: Long): WindowEvidence {
        val windows = attribute(application, "AXWindows")?.asArray() ?: return WindowEvidence.INCOMPLETE
        try {
            var evidence = WindowEvidence.NONE
            for (index in 0 until windows.count) {
                val window = windows.getValueAtIndex(index)
                val titleMatch = meetingTitle?.invoke(stringAttribute(window, "AXTitle")) == true
                val windowBudget = minOf(budget, System.nanoTime() + 700_000_000)
                val result = inspectWindow(window, titleMatch, windowBudget)
                if (result == WindowEvidence.CONTROLS) return result
                if (result > evidence) evidence = result
            }
            return evidence
        } finally {
            windows.release()
        }
    }

    private fun inspectWindow(window: Pointer, titleMatch: Boolean, budget: Long): WindowEvidence {
        val queue = ArrayDeque<CFTypeRef>()
        queue.add(CFTypeRef(window).also { it.retain() })
        val controls = windowControls()
        var seen = 0
        var truncated = false
        try {
            while (queue.isNotEmpty()) {
                if (++seen > 500 || System.nanoTime() >= budget) {
                    truncated = true
                    break
                }
                val node = queue.removeFirst()
                try {
                    val role = stringAttribute(node.pointer, "AXRole")
                    if (role in buttonRoles) {
                        val identifier = stringAttribute(node.pointer, "AXIdentifier")
                        val labels = listOf("AXTitle", "AXDescription").map { stringAttribute(node.pointer, it) }
                        if (controls.observe(identifier, labels)) return WindowEvidence.CONTROLS
                    }
                    if (role !in leafRoles) {
                        val children = attribute(node.pointer, "AXChildren")?.asArray()
                        if (children != null) {
                            try {
                                val available = minOf(children.count, 500 - queue.size)
                                if (available < children.count) truncated = true
                                for (index in 0 until available) {
                                    val child = CFTypeRef(children.getValueAtIndex(index))
                                    child.retain()
                                    queue.add(child)
                                }
                            } finally {
                                children.release()
                            }
                        }
                    }
                } finally {
                    node.release()
                }
            }
        } finally {
            queue.forEach { it.release() }
        }
        return when {
            titleMatch && !controls.hasJoinButton -> WindowEvidence.TITLE
            truncated -> WindowEvidence.INCOMPLETE
            else -> WindowEvidence.NONE
        }
    }

    private enum class WindowEvidence { NONE, INCOMPLETE, TITLE, CONTROLS }

    private fun attribute(element: Pointer, name: String): CFTypeRef? {
        val key = CFStringRef.createCFString(name)
        try {
            val value = PointerByReference()
            if (accessibility.AXUIElementCopyAttributeValue(element, key, value) != 0) return null
            return value.value?.let(::CFTypeRef)
        } finally {
            key.release()
        }
    }

    private fun CFTypeRef.asArray(): CFArrayRef? {
        if (isTypeID(CoreFoundation.ARRAY_TYPE_ID)) return CFArrayRef(pointer)
        release()
        return null
    }

    private fun stringAttribute(element: Pointer, name: String): String {
        val value = attribute(element, name) ?: return ""
        try {
            return if (value.isTypeID(CoreFoundation.STRING_TYPE_ID)) CFStringRef(value.pointer).stringValue() else ""
        } finally {
            value.release()
        }
    }
}

internal interface MacAccessibility : Library {
    fun AXIsProcessTrusted(): Byte
    fun AXUIElementCreateApplication(pid: Int): Pointer?
    fun AXUIElementCreateSystemWide(): Pointer?
    fun AXUIElementSetMessagingTimeout(element: Pointer, timeout: Float): Int
    fun AXUIElementCopyAttributeValue(element: Pointer, key: CFStringRef, value: PointerByReference): Int
}
