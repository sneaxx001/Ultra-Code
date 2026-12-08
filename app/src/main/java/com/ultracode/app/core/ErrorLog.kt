package com.ultracode.app.core

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LogEntry(
    val time: String,
    val level: String,
    val tag: String,
    val message: String
) {
    fun asLine(): String = "[$time] $level/$tag: $message"
}

/**
 * Everything that goes wrong in the app ends up here: a persistent file log,
 * a live list for the "Error Log" screen, and an uncaught-exception hook.
 */
object ErrorLog {

    private const val MAX_ENTRIES = 500

    private val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    private val _entries = MutableStateFlow<List<LogEntry>>(emptyList())
    val entries: StateFlow<List<LogEntry>> = _entries.asStateFlow()

    private var logFile: File? = null

    fun init(context: Context) {
        runCatching {
            val dir = File(context.filesDir, "logs").apply { mkdirs() }
            logFile = File(dir, "ultracode.log")
            loadFromDisk()
            i("APP", "Ultra Code başladı · Android ${Build.VERSION.RELEASE} · ${Build.SUPPORTED_ABIS.joinToString()}")
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                e("CRASH", "Tutulmamış xəta (${thread.name}): ${throwable.message}", throwable)
                previous?.uncaughtException(thread, throwable)
            }
        }
    }

    fun d(tag: String, message: String) = append("DEBUG", tag, message)
    fun i(tag: String, message: String) = append("INFO", tag, message)
    fun w(tag: String, message: String) = append("WARN", tag, message)

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        append("ERROR", tag, message, throwable)
    }

    @Synchronized
    private fun append(level: String, tag: String, message: String, throwable: Throwable? = null) {
        val entry = LogEntry(
            time = stamp.format(Date()),
            level = level,
            tag = tag,
            message = if (throwable != null) "$message\n${stackTrace(throwable)}" else message
        )
        _entries.value = (listOf(entry) + _entries.value).take(MAX_ENTRIES)
        runCatching {
            logFile?.appendText(entry.asLine() + "\n")
        }
    }

    private fun stackTrace(throwable: Throwable): String {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        return sw.toString()
    }

    private fun loadFromDisk() {
        runCatching {
            val file = logFile ?: return
            if (!file.exists()) return
            val lines = file.readLines().takeLast(MAX_ENTRIES).reversed()
            _entries.value = lines.mapNotNull { line ->
                val match = Regex("^\\[(.*?)] (\\w+)/(.*?): (.*)$").find(line) ?: return@mapNotNull null
                LogEntry(match.groupValues[1], match.groupValues[2], match.groupValues[3], match.groupValues[4])
            }
        }
    }

    fun allAsText(): String {
        val body = _entries.value.reversed().joinToString("\n") { it.asLine() }
        val header = buildString {
            appendLine("Ultra Code — Error Log")
            appendLine("Tarix: ${stamp.format(Date())}")
            appendLine("Cihaz: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("ABI: ${Build.SUPPORTED_ABIS.joinToString()}")
            appendLine("---")
        }
        return header + body
    }

    fun copyAll(context: Context): Int {
        val text = allAsText()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Ultra Code Error Log", text))
        return text.length
    }

    fun clear() {
        _entries.value = emptyList()
        runCatching { logFile?.writeText("") }
        i("APP", "Log təmizləndi")
    }

    fun fileSizeKb(): Long = runCatching { (logFile?.length() ?: 0L) / 1024L }.getOrDefault(0L)
}
