package com.ultracode.app.core

import android.content.Context
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter

/**
 * PRoot layer: runs aarch64 Ubuntu binaries without root by translating syscalls.
 *
 * Bundled assets (app/src/main/assets/proot):
 *   proot, libtalloc.so.2, libandroid-shmem.so  (Termux aarch64 builds)
 * They are extracted into filesDir/proot on first use and executed from there.
 */
object Proot {

    private const val ASSET_DIR = "proot"

    fun prootDir(context: Context): File = File(context.filesDir, ASSET_DIR)

    fun binary(context: Context): File? {
        val dir = prootDir(context)
        val exe = File(dir, "proot")
        if (!exe.exists()) extractAssets(context, dir)
        if (exe.exists()) exe.setExecutable(true, false)
        if (exe.exists()) return exe

        // Fallback: a proot binary dropped in manually.
        val manual = File(dir, "proot")
        return manual.takeIf { it.exists() }
    }

    private fun extractAssets(context: Context, dir: File) {
        runCatching {
            dir.mkdirs()
            val names = context.assets.list(ASSET_DIR) ?: emptyArray()
            names.forEach { name ->
                val out = File(dir, name)
                context.assets.open("$ASSET_DIR/$name").use { input ->
                    out.outputStream().use { output -> input.copyTo(output) }
                }
                out.setExecutable(true, false)
            }
            ErrorLog.i("PROOT", "PRoot assets çıxarıldı: ${names.joinToString()}")
        }.onFailure {
            ErrorLog.e("PROOT", "PRoot asset-ləri çıxarıla bilmədi", it)
        }
    }

    fun isReady(context: Context): Boolean =
        binary(context) != null && Ubuntu.state.value.status == UbuntuStatus.READY

    fun arguments(context: Context, command: List<String>, workDir: String = "/root"): List<String>? {
        val proot = binary(context) ?: return null
        val root = Ubuntu.rootfsDir(context)
        if (!File(root, "bin/bash").exists() && !File(root, "usr/bin/bash").exists()) return null
        val tmp = File(context.filesDir, "proot-tmp").apply { mkdirs() }
        return buildList {
            add(proot.absolutePath)
            add("--link2symlink")
            add("-0")
            add("-r")
            add(root.absolutePath)
            add("-w")
            add(workDir)
            add("-b")
            add("/dev")
            add("-b")
            add("/proc")
            add("-b")
            add("/sys")
            add("-b")
            add("${context.filesDir.absolutePath}:/host")
            add("-b")
            add("${tmp.absolutePath}:/tmp")
            addAll(command)
        }
    }

    fun env(context: Context): Map<String, String> = mapOf(
        "HOME" to "/root",
        "PATH" to "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin",
        "TERM" to "xterm-256color",
        "LANG" to "C.UTF-8",
        "LC_ALL" to "C.UTF-8",
        "PROOT_NO_SECCOMP" to "1",
        "PROOT_TMP_DIR" to File(context.filesDir, "proot-tmp").absolutePath,
        "LD_LIBRARY_PATH" to "${prootDir(context).absolutePath}:/usr/lib:/usr/lib/aarch64-linux-gnu",
        "TMPDIR" to "/tmp"
    )

    /** Runs a bash command inside Ubuntu and streams output lines. Returns exit code (-1 on setup error). */
    fun exec(context: Context, command: String, onLine: (String) -> Unit): Int {
        val args = arguments(context, listOf("/bin/bash", "-lc", command))
        if (args == null) {
            onLine("PRoot hazır deyil — əvvəlcə Ayarlar bölməsindən Ubuntu-nu quraşdır.")
            return -1
        }
        return try {
            val builder = ProcessBuilder(args)
            builder.redirectErrorStream(true)
            builder.environment().putAll(env(context))
            val process = builder.start()
            BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                var line = reader.readLine()
                while (line != null) {
                    onLine(line)
                    line = reader.readLine()
                }
            }
            process.waitFor()
        } catch (t: Throwable) {
            ErrorLog.e("PROOT", "Komanda icra olunmadı: ${t.message}", t)
            onLine("Xəta: ${t.message}")
            -1
        }
    }
}

/** Interactive bash session inside the Ubuntu rootfs (used by the Terminal screen). */
class ShellSession(private val context: Context) {

    private val _lines = kotlinx.coroutines.flow.MutableStateFlow<List<String>>(emptyList())
    val lines: kotlinx.coroutines.flow.StateFlow<List<String>> = _lines

    private val _running = kotlinx.coroutines.flow.MutableStateFlow(false)
    val running: kotlinx.coroutines.flow.StateFlow<Boolean> = _running

    private var process: Process? = null
    private var writer: BufferedWriter? = null

    fun append(line: String) {
        _lines.value = (_lines.value + line).takeLast(1500)
    }

    fun clear() {
        _lines.value = emptyList()
    }

    fun start() {
        if (_running.value) return
        val args = Proot.arguments(context, listOf("/bin/bash", "-s"))
        if (args == null) {
            append("PRoot/Ubuntu hazır deyil. Ayarlar → Ubuntu bölməsindən quraşdırın.")
            return
        }
        try {
            val builder = ProcessBuilder(args)
            builder.redirectErrorStream(true)
            builder.environment().putAll(Proot.env(context))
            val p = builder.start()
            process = p
            writer = BufferedWriter(OutputStreamWriter(p.outputStream))
            _running.value = true
            append("Ubuntu sessiyası başladı · PRoot sandbox · root@localhost")
            append("Məsləhət: 'ls /', 'apt update', 'uname -a'")
            Thread {
                try {
                    BufferedReader(InputStreamReader(p.inputStream)).use { reader ->
                        var line = reader.readLine()
                        while (line != null) {
                            append(line)
                            line = reader.readLine()
                        }
                    }
                } catch (t: Throwable) {
                    ErrorLog.e("SHELL", "Oxuma xətası: ${t.message}", t)
                } finally {
                    _running.value = false
                    append("[sessiya bitdi]")
                }
            }.start()
        } catch (t: Throwable) {
            ErrorLog.e("SHELL", "Sessiya başlamadı: ${t.message}", t)
            append("Sessiya başlamadı: ${t.message}")
        }
    }

    fun send(command: String) {
        val w = writer
        if (w == null) {
            append("Sessiya yoxdur — 'Başlat' düyməsini basın.")
            return
        }
        try {
            append("root@localhost:~# $command")
            w.write(command)
            w.newLine()
            w.flush()
        } catch (t: Throwable) {
            ErrorLog.e("SHELL", "Yazma xətası: ${t.message}", t)
            append("Yazma xətası: ${t.message}")
        }
    }

    fun stop() {
        runCatching { writer?.close() }
        runCatching { process?.destroy() }
        process = null
        writer = null
        _running.value = false
    }
}
