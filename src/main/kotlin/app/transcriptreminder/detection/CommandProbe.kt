package app.transcriptreminder.detection

import app.transcriptreminder.model.DetectionSample
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

internal fun sampleCommand(
    name: String,
    command: List<String>,
    scoreLine: (String) -> DetectionSample?,
): DetectionSample {
    val process = try {
        ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start()
    } catch (_: Exception) {
        return DetectionSample(false, 0, "$name-error", probeSucceeded = false)
    }
    val read = FutureTask {
        process.inputStream.bufferedReader().useLines { lines ->
            lines.mapNotNull(scoreLine).maxByOrNull { it.score }
                ?: DetectionSample(false, 0, "teams-not-found")
        }
    }
    Thread.startVirtualThread(read)
    try {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(4)
        if (!process.waitFor(4, TimeUnit.SECONDS)) throw TimeoutException()
        if (process.exitValue() != 0) {
            return DetectionSample(false, 0, "$name-error", probeSucceeded = false)
        }
        return read.get(deadline - System.nanoTime(), TimeUnit.NANOSECONDS)
    } catch (_: TimeoutException) {
        return DetectionSample(false, 0, "$name-timeout", probeSucceeded = false)
    } catch (_: InterruptedException) {
        Thread.currentThread().interrupt()
        return DetectionSample(false, 0, "$name-interrupted", probeSucceeded = false)
    } catch (_: Exception) {
        return DetectionSample(false, 0, "$name-error", probeSucceeded = false)
    } finally {
        if (process.isAlive) process.destroyForcibly()
        read.cancel(true)
    }
}
