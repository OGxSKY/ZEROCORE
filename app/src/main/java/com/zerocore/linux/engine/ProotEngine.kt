package com.zerocore.linux.engine

import android.content.Context
import android.net.Uri
import android.os.Build
import com.zerocore.linux.data.DistroCatalog
import com.zerocore.linux.data.DistroSpec
import com.zerocore.linux.data.InstalledDistro
import com.zerocore.linux.data.PackageManagerType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class ProotDiagnostics(
    val available: Boolean,
    val prootPath: String,
    val loaderPath: String,
    val loader32Path: String,
    val deviceAbi: String,
    val androidVersion: String,
    val apiLevel: Int,
    val note: String
)

/**
 * Manages real no-root Linux distro containers using statically-linked PRoot binaries
 * packaged under nativeLibraryDir (`libproot.so`, `libproot-loader.so`, `libproot-loader32.so`).
 * Satisfies Android 10–15 W^X SELinux rules via extractNativeLibs="true".
 */
class ProotEngine(private val context: Context) {
    private val prefs = context.getSharedPreferences("zerocore_linux", Context.MODE_PRIVATE)
    val containersDir = File(context.filesDir, "containers").apply { mkdirs() }
    val sharedWorkspace = File(context.getExternalFilesDir(null) ?: context.filesDir, "workspace").apply { mkdirs() }
    private val tmpDir = File(context.cacheDir, "proot-tmp").apply { mkdirs() }

    private val nativeDir = File(context.applicationInfo.nativeLibraryDir)
    val prootBin = File(nativeDir, "libproot.so")
    val loaderBin = File(nativeDir, "libproot-loader.so")
    val loader32Bin = File(nativeDir, "libproot-loader32.so")

    fun diagnostics(): ProotDiagnostics {
        val ok = prootBin.exists() && prootBin.canExecute() && loaderBin.exists()
        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"
        val note = when {
            ok -> "Ready — bundled static PRoot executable verified."
            !prootBin.exists() -> "libproot.so missing in nativeLibraryDir ($nativeDir). Rebuild APK via GitHub Actions."
            !prootBin.canExecute() -> "libproot.so exists but is not executable (check extractNativeLibs)."
            else -> "PRoot loader missing ($loaderBin)."
        }
        return ProotDiagnostics(
            available = ok,
            prootPath = prootBin.absolutePath,
            loaderPath = loaderBin.absolutePath,
            loader32Path = if (loader32Bin.exists()) loader32Bin.absolutePath else "(not needed on 32-bit)",
            deviceAbi = abi,
            androidVersion = Build.VERSION.RELEASE ?: "?",
            apiLevel = Build.VERSION.SDK_INT,
            note = note
        )
    }

    fun getDnsServers(): String = prefs.getString("dns_servers", "1.1.1.1\n8.8.8.8") ?: "1.1.1.1\n8.8.8.8"
    fun setDnsServers(dns: String) = prefs.edit().putString("dns_servers", dns.trim()).apply()

    fun getActiveDistroId(): String? = prefs.getString("active_distro", null)
    fun setActiveDistroId(id: String) = prefs.edit().putString("active_distro", id).apply()

    fun listInstalled(): List<InstalledDistro> {
        val out = mutableListOf<InstalledDistro>()
        containersDir.listFiles()?.sortedBy { it.name.lowercase() }?.forEach { dir ->
            if (!dir.isDirectory) return@forEach
            val rootfs = File(dir, "rootfs")
            val metaFile = File(dir, "meta.json")
            if (!rootfs.isDirectory || !metaFile.exists()) return@forEach
            try {
                val j = JSONObject(metaFile.readText())
                val pm = runCatching { PackageManagerType.valueOf(j.optString("pm", "GENERIC")) }
                    .getOrDefault(PackageManagerType.GENERIC)
                out += InstalledDistro(
                    id = j.optString("id", dir.name),
                    name = j.optString("name", dir.name),
                    version = j.optString("version", "custom"),
                    rootfsPath = rootfs.absolutePath,
                    defaultShell = j.optString("shell", "/bin/sh"),
                    packageManager = pm,
                    installedAt = j.optLong("installedAt", dir.lastModified()),
                    sizeBytes = j.optLong("cachedSizeBytes", 0L),
                    sourceLabel = j.optString("source", "official")
                )
            } catch (_: Throwable) {
            }
        }
        return out
    }

    suspend fun computeContainerSize(id: String): Long = withContext(Dispatchers.IO) {
        val dir = File(containersDir, id)
        if (!dir.exists()) return@withContext 0L
        var total = 0L
        dir.walkTopDown().forEach { f ->
            if (f.isFile) total += f.length()
        }
        val metaFile = File(dir, "meta.json")
        if (metaFile.exists()) {
            runCatching {
                val j = JSONObject(metaFile.readText())
                j.put("cachedSizeBytes", total)
                metaFile.writeText(j.toString(2))
            }
        }
        total
    }

    suspend fun installBuiltIn(
        spec: DistroSpec,
        onStatus: (message: String, progress: Float?) -> Unit
    ): InstalledDistro = withContext(Dispatchers.IO) {
        val url = spec.resolveUrlForDevice()
            ?: error("No compatible rootfs build for device ABI ${Build.SUPPORTED_ABIS.joinToString()}.")
        installFromUrl(
            id = spec.id,
            name = spec.name,
            version = spec.version,
            url = url,
            pm = spec.packageManager,
            defaultShell = spec.defaultShell,
            sourceLabel = "official",
            onStatus = onStatus
        )
    }

    suspend fun installFromUrl(
        id: String,
        name: String,
        version: String,
        url: String,
        pm: PackageManagerType = PackageManagerType.GENERIC,
        defaultShell: String = "/bin/sh",
        sourceLabel: String = "custom-url",
        onStatus: (message: String, progress: Float?) -> Unit
    ): InstalledDistro = withContext(Dispatchers.IO) {
        if (!url.startsWith("https://", ignoreCase = true)) {
            error("Only HTTPS rootfs URLs are allowed for security.")
        }
        val safeId = sanitizeId(id)
        val archive = File(context.cacheDir, "rootfs-$safeId.tar.gz")
        try {
            onStatus("Downloading $name...", 0f)
            downloadFile(url, archive) { downloaded, total ->
                val pct = if (total > 0) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else null
                val mbDone = "%.1f".format(downloaded / (1024f * 1024f))
                val msg = if (total > 0) {
                    "Downloading $name · $mbDone / ${"%.1f".format(total / (1024f * 1024f))} MB"
                } else {
                    "Downloading $name · $mbDone MB"
                }
                onStatus(msg, pct)
            }
            extractAndRegister(safeId, name, version, archive, pm, defaultShell, sourceLabel, onStatus)
        } finally {
            archive.delete()
        }
    }

    suspend fun installFromLocalUri(
        name: String,
        uri: Uri,
        onStatus: (message: String, progress: Float?) -> Unit
    ): InstalledDistro = withContext(Dispatchers.IO) {
        val safeId = sanitizeId(name)
        val archive = File(context.cacheDir, "local-$safeId.tar.gz")
        try {
            onStatus("Copying local rootfs archive...", null)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(archive).use { output ->
                    input.copyTo(output, 64 * 1024)
                }
            } ?: error("Could not read selected file.")
            extractAndRegister(safeId, name.trim(), "custom", archive, PackageManagerType.GENERIC, "/bin/sh", "local-file", onStatus)
        } finally {
            archive.delete()
        }
    }

    private suspend fun extractAndRegister(
        safeId: String,
        name: String,
        version: String,
        archive: File,
        pm: PackageManagerType,
        defaultShell: String,
        sourceLabel: String,
        onStatus: (message: String, progress: Float?) -> Unit
    ): InstalledDistro = withContext(Dispatchers.IO) {
        val containerDir = File(containersDir, safeId)
        val rootfs = File(containerDir, "rootfs")
        if (containerDir.exists()) containerDir.deleteRecursively()
        rootfs.mkdirs()

        onStatus("Extracting $name rootfs...", null)
        TarExtractor.extractTarGz(archive, rootfs) { count, entry ->
            onStatus("Extracting ($count files): $entry", null)
        }

        // Detect best available shell & package manager inside extracted rootfs
        val shell = when {
            File(rootfs, defaultShell.trimStart('/')).exists() -> defaultShell
            File(rootfs, "bin/bash").exists() -> "/bin/bash"
            File(rootfs, "bin/sh").exists() -> "/bin/sh"
            else -> "/bin/sh"
        }
        val detectedPm = when {
            pm != PackageManagerType.GENERIC -> pm
            File(rootfs, "sbin/apk").exists() || File(rootfs, "usr/bin/apk").exists() -> PackageManagerType.APK
            File(rootfs, "usr/bin/apt-get").exists() -> PackageManagerType.APT
            else -> PackageManagerType.GENERIC
        }

        configureRootfsDefaults(rootfs)
        val size = computeDirSizeQuick(rootfs)
        val meta = JSONObject().apply {
            put("id", safeId)
            put("name", name)
            put("version", version)
            put("shell", shell)
            put("pm", detectedPm.name)
            put("installedAt", System.currentTimeMillis())
            put("cachedSizeBytes", size)
            put("source", sourceLabel)
        }
        File(containerDir, "meta.json").writeText(meta.toString(2))
        setActiveDistroId(safeId)
        onStatus("Ready! $name installed.", 1f)

        InstalledDistro(safeId, name, version, rootfs.absolutePath, shell, detectedPm, System.currentTimeMillis(), size, sourceLabel)
    }

    fun configureRootfsDefaults(rootfs: File) {
        val etc = File(rootfs, "etc").apply { mkdirs() }
        val resolv = File(etc, "resolv.conf")
        val dnsLines = getDnsServers().lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n") { "nameserver $it" }
        runCatching {
            resolv.writeText("$dnsLines\n")
        }
        val hosts = File(etc, "hosts")
        if (!hosts.exists()) {
            runCatching { hosts.writeText("127.0.0.1 localhost\n::1 localhost\n") }
        }
        File(rootfs, "root").mkdirs()
        File(rootfs, "tmp").mkdirs()
        File(rootfs, "workspace").mkdirs()
    }

    suspend fun deleteDistro(id: String) = withContext(Dispatchers.IO) {
        File(containersDir, id).deleteRecursively()
        if (getActiveDistroId() == id) {
            val next = listInstalled().firstOrNull()?.id
            if (next != null) setActiveDistroId(next) else prefs.edit().remove("active_distro").apply()
        }
    }

    fun buildProotCommand(distro: InstalledDistro, shellCommand: String? = null): List<String> {
        val cmd = mutableListOf(
            prootBin.absolutePath,
            "--link2symlink",
            "-0",
            "-r", distro.rootfsPath,
            "-b", "/dev",
            "-b", "/proc",
            "-b", "/sys",
            "-b", "${sharedWorkspace.absolutePath}:/workspace",
            "-w", "/root",
            "/usr/bin/env", "-i",
            "HOME=/root",
            "USER=root",
            "TERM=xterm-256color",
            "LANG=C.UTF-8",
            "PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
        )
        if (shellCommand != null) {
            cmd += listOf(distro.defaultShell, "-c", shellCommand)
        } else {
            cmd += listOf(distro.defaultShell, "-l")
        }
        return cmd
    }

    fun startInteractiveShell(distro: InstalledDistro): Process {
        configureRootfsDefaults(File(distro.rootfsPath))
        tmpDir.mkdirs()
        val pb = ProcessBuilder(buildProotCommand(distro, null))
        pb.redirectErrorStream(true)
        pb.directory(context.filesDir)
        applyProotEnv(pb.environment())
        return pb.start()
    }

    suspend fun runCommand(
        distro: InstalledDistro,
        command: String,
        onLine: (String) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        val diag = diagnostics()
        if (!diag.available) {
            onLine("[PRoot unavailable] ${diag.note}")
            return@withContext 127
        }
        configureRootfsDefaults(File(distro.rootfsPath))
        tmpDir.mkdirs()
        val pb = ProcessBuilder(buildProotCommand(distro, command))
        pb.redirectErrorStream(true)
        pb.directory(context.filesDir)
        applyProotEnv(pb.environment())
        val proc = pb.start()
        BufferedReader(InputStreamReader(proc.inputStream)).use { reader ->
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                onLine(AnsiText.strip(line ?: ""))
            }
        }
        proc.waitFor()
    }

    fun sendInput(process: Process?, text: String) {
        if (process == null) return
        runCatching {
            val writer = OutputStreamWriter(process.outputStream)
            writer.write(text)
            writer.flush()
        }
    }

    private fun applyProotEnv(env: MutableMap<String, String>) {
        env["PROOT_TMP_DIR"] = tmpDir.absolutePath
        env["PROOT_LOADER"] = loaderBin.absolutePath
        if (loader32Bin.exists()) {
            env["PROOT_LOADER_32"] = loader32Bin.absolutePath
        }
        env["PROOT_NO_SECCOMP"] = "1"
    }

    private fun downloadFile(urlStr: String, target: File, onProgress: (Long, Long) -> Unit) {
        var current = urlStr
        var redirects = 0
        while (redirects < 5) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 20000
                readTimeout = 60000
                setRequestProperty("User-Agent", "ZEROCORE-Linux/1.0")
            }
            val code = conn.responseCode
            if (code in 301..308) {
                val loc = conn.getHeaderField("Location") ?: error("Redirect missing Location header")
                current = if (loc.startsWith("http")) loc else URL(URL(current), loc).toString()
                conn.disconnect()
                redirects++
                continue
            }
            if (code !in 200..299) {
                conn.disconnect()
                error("Download failed with HTTP $code from $current")
            }
            val total = conn.contentLengthLong
            conn.inputStream.use { input ->
                FileOutputStream(target).use { output ->
                    val buf = ByteArray(32 * 1024)
                    var done = 0L
                    var lastEmit = 0L
                    var n: Int
                    while (input.read(buf).also { n = it } != -1) {
                        output.write(buf, 0, n)
                        done += n
                        val now = System.currentTimeMillis()
                        if (now - lastEmit > 150) {
                            onProgress(done, total)
                            lastEmit = now
                        }
                    }
                    onProgress(done, total)
                }
            }
            conn.disconnect()
            return
        }
        error("Too many HTTP redirects while downloading rootfs.")
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.lowercase().replace(Regex("[^a-z0-9._-]"), "-").trim('-', '.')
        return cleaned.ifEmpty { "distro-${System.currentTimeMillis()}" }.take(40)
    }

    private fun computeDirSizeQuick(dir: File): Long {
        var total = 0L
        dir.walkTopDown().maxDepth(6).forEach { if (it.isFile) total += it.length() }
        return total
    }

    fun formatBytes(bytes: Long): String {
        return when {
            bytes >= 1024L * 1024L * 1024L -> "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
            bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
            bytes >= 1024L -> "%.0f KB".format(bytes / 1024.0)
            else -> "$bytes B"
        }
    }
}
