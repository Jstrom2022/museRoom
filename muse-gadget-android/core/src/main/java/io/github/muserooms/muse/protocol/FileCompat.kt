package io.github.muserooms.muse.protocol

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Atomic file replacement with safe fallback on older Android filesystems. */
object FileCompat {
    fun moveReplacing(source: File, target: File) {
        try {
            Files.move(source.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            return
        } catch (_: UnsupportedOperationException) {
            // Fall through to non-atomic replace.
        } catch (_: IOException) {
            // Retry with plain rename below (some filesystems reject ATOMIC_MOVE across mounts/FUSE).
        }
        if (source.renameTo(target)) return
        if (target.exists() && !target.delete()) {
            throw IOException("Failed to replace ${target.name}")
        }
        if (!source.renameTo(target)) {
            throw IOException("Failed to move ${source.name} to ${target.name}")
        }
    }

    fun isSameFile(a: File, b: File): Boolean =
        a.canonicalFile == b.canonicalFile ||
            runCatching { Files.isSameFile(a.toPath(), b.toPath()) }.getOrDefault(false)
}
