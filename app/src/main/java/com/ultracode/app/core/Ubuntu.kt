package com.ultracode.app.core

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.FilterInputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.Files
import java.nio.file.Paths
import java.nio.file.attribute.PosixFilePermission

enum class UbuntuStatus { NOT_INSTALLED, DOWNLOADING, EXTRACTING, READY, ERROR }

data class UbuntuState(
    val status: UbuntuStatus = UbuntuStatus.NOT_INSTALLED,
    val progress: Float = 0f,
    val detail: String = "Ubuntu kök fayl sistemi hələ yüklənməyib",
    val error: String? = null,
    val rootfsPath: String = "",
    val sizeMb: Long = 0L
)

/**
 * Downloads a real Ubuntu base root filesystem (arm64) into app storage and extracts it
 * with commons-compress so the PRoot layer can use it. No root required.
 */
object Ubuntu {

    private val CANDIDATES = listOf(
        "https://cdimage.ubuntu.com/ubuntu-base/releases/24.04/release/ubuntu-base-24.04.3-base-arm64.tar.gz",
        "https://cdimage.ubuntu.com/ubuntu-base/releases/24.04/release/ubuntu-base-24.04-base-arm64.tar.gz",
        "https://cdimage.ubuntu.com/ubuntu-base/releases/22.04/release/ubuntu-base-22.04.5-base-arm64.tar.gz"
    )

    private const val MAX_REDIRECTS = 6

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(UbuntuState())
    val state: StateFlow<UbuntuState> = _state.asStateFlow()

    private var job: Job? = null

    fun baseDir(context: Context): File = File(context.filesDir, "ubuntu")
    fun rootfsDir(context: Context): File = File(baseDir(context), "rootfs")
    fun tarball(context: Context): File = File(baseDir(context), "rootfs.tar.gz")

    fun init(context: Context) {
        refresh(context)
    }

    fun refresh(context: Context) {
        val root = rootfsDir(context)
        val installed = File(root, "bin/bash").exists() || File(root, "usr/bin/bash").exists()
        if (job?.isActive == true) return
        _state.value = UnityStateBuilder(installed, context)
    }

    private fun UnityStateBuilder(installed: Boolean, context: Context): UbuntuState {
        val root = rootfsDir(context)
        val size = directorySizeMb(root)
        return if (installed) {
            UbuntuState(
                status = UbuntuStatus.READY,
                progress = 1f,
                detail = "Ubuntu rootfs hazırdır",
                rootfsPath = root.absolutePath,
                sizeMb = size
            )
        } else {
            UbuntuState(
                status = UbuntuStatus.NOT_INSTALLED,
                detail = "Ubuntu yüklənməyib",
                rootfsPath = root.absolutePath,
                sizeMb = size
            )
        }
    }

    fun install(context: Context) {
        if (job?.isActive == true) return
        val app = context.applicationContext
        job = scope.launch {
            val base = baseDir(app).apply { mkdirs() }
            val tarball = tarball(app)
            try {
                var downloaded = false
                var lastError: String? = null
                for (url in CANDIDATES) {
                    try {
                        _state.value = UbuntuState(
                            status = UbuntuStatus.DOWNLOADING,
                            progress = 0f,
                            detail = "Ubuntu 24.04 rootfs endirilir…",
                            rootfsPath = rootfsDir(app).absolutePath
                        )
                        download(url, tarball) { fraction, bytes ->
                            val mb = bytes / (1024 * 1024)
                            _state.value = _state.value.copy(
                                status = UbuntuStatus.DOWNLOADING,
                                progress = fraction,
                                detail = "Endirilir… ${(fraction * 100).toInt()}% · $mb MB",
                                sizeMb = mb
                            )
                        }
                        downloaded = true
                        break
                    } catch (t: Throwable) {
                        lastError = t.message
                        ErrorLog.w("UBUNTU", "Mənbə alınmadı: $url → ${t.message}")
                        runCatching { tarball.delete() }
                    }
                }
                if (!downloaded) {
                    throw IllegalStateException("Heç bir mənbədən rootfs endirilə bilmədi: $lastError")
                }

                _state.value = _state.value.copy(
                    status = UbuntuStatus.EXTRACTING,
                    progress = 0f,
                    detail = "Arxiv açılır…"
                )
                val root = rootfsDir(app)
                if (root.exists()) root.deleteRecursively()
                root.mkdirs()
                extract(tarball, root) { fraction ->
                    _state.value = _state.value.copy(
                        status = UbuntuStatus.EXTRACTING,
                        progress = fraction,
                        detail = "Arxiv açılır… ${(fraction * 100).toInt()}%"
                    )
                }
                runCatching { tarball.delete() }

                val ok = File(root, "bin/bash").exists() || File(root, "usr/bin/bash").exists()
                if (!ok) throw IllegalStateException("Rootfs açıldı, amma /bin/bash tapılmadı")

                _state.value = UbuntuState(
                    status = UbuntuStatus.READY,
                    progress = 1f,
                    detail = "Ubuntu hazırdır",
                    rootfsPath = root.absolutePath,
                    sizeMb = directorySizeMb(root)
                )
                ErrorLog.i("UBUNTU", "Rootfs hazırdır: ${root.absolutePath}")
            } catch (t: Throwable) {
                ErrorLog.e("UBUNTU", "Ubuntu quraşdırıla bilmədi: ${t.message}", t)
                _state.value = UbuntuState(
                    status = UbuntuStatus.ERROR,
                    progress = 0f,
                    detail = "Quraşdırma alınmadı",
                    error = t.message ?: t.javaClass.simpleName,
                    rootfsPath = rootfsDir(app).absolutePath
                )
            }
        }
    }

    fun uninstall(context: Context) {
        job?.cancel()
        scope.launch {
            runCatching { baseDir(context).deleteRecursively() }
            ErrorLog.i("UBUNTU", "Rootfs silindi")
            refresh(context)
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
    }

    private fun download(url: String, target: File, onProgress: (Float, Long) -> Unit) {
        var current = URL(url)
        var redirects = 0
        var connection = (current.openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = 30_000
            readTimeout = 60_000
            setRequestProperty("User-Agent", "UltraCode/1.0 (Android)")
        }
        while (redirects < MAX_REDIRECTS) {
            val code = connection.responseCode
            if (code in 300..399) {
                val location = connection.getHeaderField("Location")
                    ?: throw IllegalStateException("Yönləndirmə ünvanı yoxdur ($code)")
                connection.disconnect()
                current = URL(current, location)
                connection = (current.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 30_000
                    readTimeout = 60_000
                    setRequestProperty("User-Agent", "UltraCode/1.0 (Android)")
                }
                redirects++
                continue
            }
            if (code !in 200..299) throw IllegalStateException("HTTP $code — $url")
            break
        }

        val total = connection.contentLengthLong.takeIf { it > 0 } ?: -1L
        var bytes = 0L
        connection.inputStream.use { input ->
            FileOutputStream(target).use { output ->
                val buffer = ByteArray(128 * 1024)
                var read: Int
                while (true) {
                    read = input.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    bytes += read
                    if (total > 0) onProgress((bytes.toFloat() / total).coerceIn(0f, 1f), bytes)
                }
                output.flush()
            }
        }
        connection.disconnect()
        if (bytes < 1024 * 1024) throw IllegalStateException("Endirilən fayl çox kiçikdir ($bytes bayt)")
    }

    private fun extract(tarball: File, target: File, onProgress: (Float) -> Unit) {
        val total = tarball.length().coerceAtLeast(1L)
        FileInputStreamCounting(tarball).use { raw ->
            val counting = CountingStream(BufferedInputStream(raw, 256 * 1024))
            GzipCompressorInputStream(counting, true).use { gzip ->
                TarArchiveInputStream(BufferedInputStream(gzip, 256 * 1024)).use { tar ->
                    var entry = tar.nextEntry
                    while (entry != null) {
                        val cleanName = entry.name.trimStart('/').trimEnd('/')
                        if (cleanName.isNotEmpty() && !cleanName.contains("..")) {
                            val out = File(target, cleanName)
                            when {
                                entry.isDirectory -> out.mkdirs()
                                entry.isSymbolicLink -> {
                                    out.parentFile?.mkdirs()
                                    runCatching {
                                        out.delete()
                                        if (out.exists()) out.delete()
                                        Files.createSymbolicLink(
                                            Paths.get(out.absolutePath),
                                            Paths.get(entry.linkName)
                                        )
                                    }
                                }
                                entry.isLink -> {
                                    out.parentFile?.mkdirs()
                                    val source = File(target, entry.linkName)
                                    // Android sandboxes often deny link(); fall back to a copy.
                                    val linked = runCatching {
                                        out.delete()
                                        Files.createLink(
                                            Paths.get(out.absolutePath),
                                            Paths.get(source.absolutePath)
                                        )
                                    }.isSuccess
                                    if (!linked && source.exists()) {
                                        runCatching {
                                            source.copyTo(out, overwrite = true)
                                            applyMode(out, entry.mode)
                                        }
                                    }
                                }
                                else -> {
                                    out.parentFile?.mkdirs()
                                    FileOutputStream(out).use { fos -> tar.copyTo(fos) }
                                    applyMode(out, entry.mode)
                                }
                            }
                        }
                        onProgress((counting.count.toFloat() / total).coerceIn(0f, 1f))
                        entry = tar.nextEntry
                    }
                }
            }
        }
    }

    private fun applyMode(file: File, mode: Int) {
        runCatching {
            val perms = HashSet<PosixFilePermission>()
            if (mode and 0b100_000_000 != 0) perms.add(PosixFilePermission.OWNER_READ)
            if (mode and 0b010_000_000 != 0) perms.add(PosixFilePermission.OWNER_WRITE)
            if (mode and 0b001_000_000 != 0) perms.add(PosixFilePermission.OWNER_EXECUTE)
            if (mode and 0b000_100_000 != 0) perms.add(PosixFilePermission.GROUP_READ)
            if (mode and 0b000_010_000 != 0) perms.add(PosixFilePermission.GROUP_WRITE)
            if (mode and 0b000_001_000 != 0) perms.add(PosixFilePermission.GROUP_EXECUTE)
            if (mode and 0b000_000_100 != 0) perms.add(PosixFilePermission.OTHERS_READ)
            if (mode and 0b000_000_010 != 0) perms.add(PosixFilePermission.OTHERS_WRITE)
            if (mode and 0b000_000_001 != 0) perms.add(PosixFilePermission.OTHERS_EXECUTE)
            Files.setPosixFilePermissions(Paths.get(file.absolutePath), perms)
        }
    }

    fun directorySizeMb(dir: File): Long {
        if (!dir.exists()) return 0L
        var bytes = 0L
        dir.walkTopDown().forEach { file ->
            bytes += if (file.isFile) file.length() else 0L
            if (bytes > 2_000_000_000L) return bytes / (1024 * 1024)
        }
        return bytes / (1024 * 1024)
    }

    private class CountingStream(input: InputStream) : FilterInputStream(input) {
        var count: Long = 0
            private set

        override fun read(): Int {
            val b = super.read()
            if (b >= 0) count++
            return b
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val read = super.read(b, off, len)
            if (read > 0) count += read
            return read
        }
    }

    private class FileInputStreamCounting(file: File) : java.io.FileInputStream(file)
}
