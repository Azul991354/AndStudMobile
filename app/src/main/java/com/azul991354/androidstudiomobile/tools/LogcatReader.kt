package com.azul991354.androidstudiomobile.tools

import android.os.Process
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class LogLevel(val code: Char) {
    VERBOSE('V'),
    DEBUG('D'),
    INFO('I'),
    WARN('W'),
    ERROR('E'),
    ASSERT('A'),
    ;

    companion object {
        fun fromChar(c: Char): LogLevel = entries.firstOrNull { it.code == c.uppercaseChar() } ?: INFO
    }
}

data class LogcatEntry(
    val timestamp: String,
    val level: LogLevel,
    val tag: String,
    val message: String,
    val raw: String,
)

/**
 * Lector real de Logcat usando los colores Darcula extraídos de
 * `original/plugins/android/lib/android.jar/colorSchemes/LogcatColorSchemeDarcula.xml`.
 */
object LogcatReader {
    private val lineRegex = Regex("""^\d{2}-\d{2}\s+(\d{2}:\d{2}:\d{2}\.\d{3})\s+\d+\s+\d+\s+([VDIWEFA])\s+([^:]+):\s*(.*)$""")

    suspend fun readRecent(maxLines: Int = 180): List<LogcatEntry> = withContext(Dispatchers.IO) {
        val pid = Process.myPid()
        runCatching {
            val process = ProcessBuilder("logcat", "-d", "-v", "threadtime", "--pid=$pid")
                .redirectErrorStream(true)
                .start()
            val lines = process.inputStream.bufferedReader().readLines().takeLast(maxLines)
            process.waitFor()
            lines.mapNotNull { line -> parseLine(line) }
        }.getOrElse { e ->
            listOf(
                LogcatEntry(
                    timestamp = "--:--:--",
                    level = LogLevel.WARN,
                    tag = "LogcatReader",
                    message = "Logcat no disponible en este entorno: ${e.message}",
                    raw = lineOrEmpty(e.message),
                )
            )
        }
    }

    private fun parseLine(line: String): LogcatEntry? {
        if (line.startsWith("---------")) return null
        val match = lineRegex.matchEntire(line)
        return if (match != null) {
            LogcatEntry(
                timestamp = match.groupValues[1],
                level = LogLevel.fromChar(match.groupValues[2].first()),
                tag = match.groupValues[3].trim(),
                message = match.groupValues[4],
                raw = line,
            )
        } else {
            LogcatEntry(
                timestamp = "",
                level = LogLevel.VERBOSE,
                tag = "sys",
                message = line,
                raw = line,
            )
        }
    }

    private fun lineOrEmpty(msg: String?): String = msg.orEmpty()
}
