package app.transcriptreminder.detection

import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer
import com.sun.jna.platform.mac.CoreFoundation.CFStringRef

internal object MacBundleProcesses {
    private val objc by lazy { NativeLibrary.getInstance("objc") }
    private val send by lazy { objc.getFunction("objc_msgSend") }

    fun find(bundleIds: List<String>, executableNames: Set<String>): Set<Int> {
        val pids = try {
            installedBundleProcesses(bundleIds)
        } catch (_: RuntimeException) {
            emptySet()
        } catch (_: LinkageError) {
            emptySet()
        }

        return pids + ProcessHandle.allProcesses().use { processes ->
            processes.filter { process ->
                val command = process.info().command().orElse("")
                command.substringAfterLast('/').lowercase() in executableNames &&
                    command.contains(".app/Contents/MacOS/")
            }.mapToInt { it.pid().toInt() }.toArray().toSet()
        }
    }

    private fun installedBundleProcesses(bundleIds: List<String>): Set<Int> {
        NativeLibrary.getInstance("/System/Library/Frameworks/AppKit.framework/AppKit")
        val pool = objc.getFunction("objc_autoreleasePoolPush").invokePointer(emptyArray())
        try {
            val runningApplication = objc.getFunction("objc_getClass").invokePointer(arrayOf("NSRunningApplication"))
                ?: return emptySet()
            val applicationsSelector = selector("runningApplicationsWithBundleIdentifier:")
            val countSelector = selector("count")
            val itemSelector = selector("objectAtIndex:")
            val pidSelector = selector("processIdentifier")

            return buildSet {
                for (id in bundleIds) {
                    val bundleId = CFStringRef.createCFString(id)
                    try {
                        val apps = send.invokePointer(arrayOf(runningApplication, applicationsSelector, bundleId.pointer))
                            ?: continue
                        val count = send.invokeLong(arrayOf(apps, countSelector))
                        for (index in 0 until count) {
                            val app = send.invokePointer(arrayOf(apps, itemSelector, index)) ?: continue
                            val pid = send.invokeInt(arrayOf(app, pidSelector))
                            if (pid > 0) add(pid)
                        }
                    } finally {
                        bundleId.release()
                    }
                }
            }
        } finally {
            objc.getFunction("objc_autoreleasePoolPop").invokeVoid(arrayOf(pool))
        }
    }

    private fun selector(name: String): Pointer = objc.getFunction("sel_registerName").invokePointer(arrayOf(name))
}
