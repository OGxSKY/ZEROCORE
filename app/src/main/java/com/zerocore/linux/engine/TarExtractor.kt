package com.zerocore.linux.engine

import android.system.Os
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Extracts official Linux rootfs `.tar.gz` archives preserving symlinks, hard links,
 * and POSIX permissions while blocking directory traversal outside destDir.
 */
object TarExtractor {
    fun extractTarGz(
        archive: File,
        destDir: File,
        onProgress: (extractedEntries: Int, currentName: String) -> Unit
    ) {
        if (!destDir.exists()) destDir.mkdirs()
        val canonicalRoot = destDir.canonicalPath
        val pendingHardLinks = mutableListOf<Pair<File, String>>()
        val dirModes = mutableListOf<Pair<File, Int>>()
        var count = 0

        FileInputStream(archive).use { fis ->
            BufferedInputStream(fis, 64 * 1024).use { bis ->
                GzipCompressorInputStream(bis).use { gzis ->
                    TarArchiveInputStream(gzis).use { tais ->
                        var entry: TarArchiveEntry? = tais.nextEntry
                        val buffer = ByteArray(32 * 1024)
                        while (entry != null) {
                            val rawName = entry.name.trimStart('/')
                            val cleaned = rawName.removePrefix("./")
                            if (cleaned.isNotEmpty() && cleaned != ".") {
                                val outFile = File(destDir, cleaned)
                                // Guard against Zip-Slip / path traversal without resolving symlinks (API 24 safe).
                                val normTarget = normalizePath(outFile.absolutePath)
                                val normRoot = normalizePath(destDir.absolutePath)
                                if (normTarget == normRoot || normTarget.startsWith("$normRoot/")) {
                                    when {
                                        entry.isDirectory -> {
                                            outFile.mkdirs()
                                            dirModes += outFile to (entry.mode and 0b111111111)
                                        }
                                        entry.isSymbolicLink -> {
                                            outFile.parentFile?.mkdirs()
                                            if (outFile.exists() || isSymlink(outFile)) {
                                                outFile.delete()
                                            }
                                            try {
                                                Os.symlink(entry.linkName, outFile.absolutePath)
                                            } catch (_: Throwable) {
                                                // Skip symlinks unsupported by filesystem edge cases
                                            }
                                        }
                                        entry.isLink -> {
                                            val linkTarget = entry.linkName.trimStart('/').removePrefix("./")
                                            pendingHardLinks += outFile to linkTarget
                                        }
                                        entry.isFile -> {
                                            outFile.parentFile?.mkdirs()
                                            if (outFile.exists() || isSymlink(outFile)) {
                                                outFile.delete()
                                            }
                                            FileOutputStream(outFile).use { fos ->
                                                var n: Int
                                                while (tais.read(buffer).also { n = it } != -1) {
                                                    fos.write(buffer, 0, n)
                                                }
                                            }
                                            try {
                                                val mode = entry.mode and 0b111111111
                                                // Ensure owner can always read/write in userspace proot
                                                val safeMode = mode or 0b110000000
                                                Os.chmod(outFile.absolutePath, safeMode)
                                            } catch (_: Throwable) {
                                            }
                                        }
                                    }
                                    count++
                                    if (count % 120 == 0) {
                                        onProgress(count, cleaned)
                                    }
                                }
                            }
                            entry = tais.nextEntry
                        }
                    }
                }
            }
        }

        // Resolve hard links after regular files are extracted.
        val normRootForLinks = normalizePath(destDir.absolutePath)
        for ((dest, targetRel) in pendingHardLinks) {
            val target = File(destDir, targetRel)
            val normTarget = normalizePath(target.absolutePath)
            if ((normTarget == normRootForLinks || normTarget.startsWith("$normRootForLinks/")) && target.exists()) {
                dest.parentFile?.mkdirs()
                if (dest.exists()) dest.delete()
                try {
                    Os.link(target.absolutePath, dest.absolutePath)
                } catch (_: Throwable) {
                    try {
                        target.copyTo(dest, overwrite = true)
                    } catch (_: Throwable) {
                    }
                }
            }
        }

        // Apply directory permissions ensuring owner rwx.
        for ((dir, mode) in dirModes) {
            try {
                Os.chmod(dir.absolutePath, mode or 0b111000000)
            } catch (_: Throwable) {
            }
        }
        onProgress(count, "Done")
    }

    private fun isSymlink(file: File): Boolean {
        return try {
            val stat = Os.lstat(file.absolutePath)
            (stat.st_mode and 0xF000) == 0xA000
        } catch (_: Throwable) {
            false
        }
    }

    private fun normalizePath(path: String): String {
        val parts = ArrayDeque<String>()
        for (seg in path.replace('\\', '/').split('/')) {
            when {
                seg.isEmpty() || seg == "." -> Unit
                seg == ".." -> if (parts.isNotEmpty()) parts.removeLast()
                else -> parts.addLast(seg)
            }
        }
        return "/" + parts.joinToString("/")
    }
}
