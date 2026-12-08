package app.transcriptreminder.platform

import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.file.Path
import java.nio.file.StandardOpenOption

class SingleInstanceLock private constructor(private val channel: FileChannel, private val lock: FileLock) : AutoCloseable {
    override fun close() { lock.release(); channel.close() }
    companion object {
        fun acquire(): SingleInstanceLock? {
            val path = Path.of(System.getProperty("java.io.tmpdir"), "transcript-reminder.lock")
            val channel = FileChannel.open(path, StandardOpenOption.CREATE, StandardOpenOption.WRITE)
            val lock = runCatching { channel.tryLock() }.getOrNull()
            return if (lock == null) { channel.close(); null } else SingleInstanceLock(channel, lock)
        }
    }
}
