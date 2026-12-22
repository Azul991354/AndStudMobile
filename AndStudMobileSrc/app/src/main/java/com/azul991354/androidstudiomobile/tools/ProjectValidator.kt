package com.azul991354.androidstudiomobile.tools

import android.util.Xml
import com.azul991354.androidstudiomobile.core.WorkspaceManager
import org.xmlpull.v1.XmlPullParser
import java.io.File

enum class DiagnosticSeverity { INFO, WARNING, ERROR }

data class BuildDiagnostic(
    val severity: DiagnosticSeverity,
    val file: File?,
    val relativePath: String,
    val line: Int?,
    val message: String,
)

data class BuildReport(
    val timestampMs: Long,
    val diagnostics: List<BuildDiagnostic>,
    val filesScanned: Int,
    val durationMs: Long,
) {
    val errorCount: Int get() = diagnostics.count { it.severity == DiagnosticSeverity.ERROR }
    val warningCount: Int get() = diagnostics.count { it.severity == DiagnosticSeverity.WARNING }
    val isSuccess: Boolean get() = errorCount == 0
}

/**
 * Equivalente local en el dispositivo de las verificaciones del Build Daemon:
 * valida XML (Manifest, layouts, values), balance de llaves/paréntesis en Kotlin/Java/KTS
 * y referencias a @string / @color.
 */
object ProjectValidator {

    fun runCheck(projectRoot: File, workspaceManager: WorkspaceManager): BuildReport {
        val start = System.currentTimeMillis()
        val diagnostics = mutableListOf<BuildDiagnostic>()
        val strings = workspaceManager.loadStringResources(projectRoot)
        val colors = workspaceManager.loadColorResources(projectRoot)

        val files = projectRoot.walkTopDown()
            .filter { it.isFile && !it.name.startsWith(".") }
            .toList()

        val manifest = File(projectRoot, "app/src/main/AndroidManifest.xml")
        if (!manifest.exists()) {
            diagnostics.add(
                BuildDiagnostic(
                    severity = DiagnosticSeverity.ERROR,
                    file = null,
                    relativePath = "app/src/main/AndroidManifest.xml",
                    line = null,
                    message = "Falta AndroidManifest.xml en el módulo :app",
                )
            )
        }

        val refStringRegex = Regex("""@string/([a-zA-Z0-9_]+)""")
        val refColorRegex = Regex("""@color/([a-zA-Z0-9_]+)""")

        for (file in files) {
            val rel = file.relativeTo(projectRoot).path
            val ext = file.extension.lowercase()
            val content = runCatching { file.readText() }.getOrElse { continue }

            when (ext) {
                "xml" -> {
                    runCatching {
                        val parser = Xml.newPullParser()
                        parser.setInput(content.reader())
                        while (parser.next() != XmlPullParser.END_DOCUMENT) { /* validate */ }
                    }.onFailure { e ->
                        diagnostics.add(
                            BuildDiagnostic(
                                severity = DiagnosticSeverity.ERROR,
                                file = file,
                                relativePath = rel,
                                line = extractXmlLine(e.message),
                                message = "XML inválido: ${e.message?.lineSequence()?.firstOrNull() ?: "error de sintaxis"}",
                            )
                        )
                    }
                    refStringRegex.findAll(content).forEach { m ->
                        val key = m.groupValues[1]
                        if (key !in strings) {
                            diagnostics.add(
                                BuildDiagnostic(
                                    severity = DiagnosticSeverity.WARNING,
                                    file = file,
                                    relativePath = rel,
                                    line = lineOfIndex(content, m.range.first),
                                    message = "Recurso @string/$key no encontrado en strings.xml",
                                )
                            )
                        }
                    }
                    refColorRegex.findAll(content).forEach { m ->
                        val key = m.groupValues[1]
                        if (key !in colors) {
                            diagnostics.add(
                                BuildDiagnostic(
                                    severity = DiagnosticSeverity.WARNING,
                                    file = file,
                                    relativePath = rel,
                                    line = lineOfIndex(content, m.range.first),
                                    message = "Recurso @color/$key no encontrado en colors.xml",
                                )
                            )
                        }
                    }
                }
                "kt", "java", "kts" -> {
                    checkDelimiterBalance(content, file, rel, '{', '}', "llaves {}", diagnostics)
                    checkDelimiterBalance(content, file, rel, '(', ')', "paréntesis ()", diagnostics)
                }
            }
        }

        if (diagnostics.isEmpty()) {
            diagnostics.add(
                BuildDiagnostic(
                    severity = DiagnosticSeverity.INFO,
                    file = null,
                    relativePath = projectRoot.name,
                    line = null,
                    message = "Validación correcta: ${files.size} archivos revisados, 0 errores, 0 advertencias. Listo para exportar ZIP o compilar en PC/CI.",
                )
            )
        } else {
            diagnostics.add(
                BuildDiagnostic(
                    severity = DiagnosticSeverity.INFO,
                    file = null,
                    relativePath = projectRoot.name,
                    line = null,
                    message = "Resumen: ${files.size} archivos analizados.",
                )
            )
        }

        return BuildReport(
            timestampMs = System.currentTimeMillis(),
            diagnostics = diagnostics,
            filesScanned = files.size,
            durationMs = (System.currentTimeMillis() - start).coerceAtLeast(1L),
        )
    }

    private fun checkDelimiterBalance(
        code: String,
        file: File,
        rel: String,
        open: Char,
        close: Char,
        label: String,
        out: MutableList<BuildDiagnostic>,
    ) {
        var depth = 0
        var inString = false
        var inLineComment = false
        var line = 1
        var i = 0
        while (i < code.length) {
            val c = code[i]
            if (c == '\n') {
                line++
                inLineComment = false
                i++
                continue
            }
            if (inLineComment) {
                i++
                continue
            }
            if (c == '/' && i + 1 < code.length && code[i + 1] == '/' && !inString) {
                inLineComment = true
                i += 2
                continue
            }
            if (c == '"' && (i == 0 || code[i - 1] != '\\')) {
                inString = !inString
                i++
                continue
            }
            if (!inString) {
                if (c == open) depth++
                if (c == close) {
                    depth--
                    if (depth < 0) {
                        out.add(
                            BuildDiagnostic(
                                severity = DiagnosticSeverity.ERROR,
                                file = file,
                                relativePath = rel,
                                line = line,
                                message = "Cierre inesperado '$close' en balance de $label",
                            )
                        )
                        return
                    }
                }
            }
            i++
        }
        if (depth > 0) {
            out.add(
                BuildDiagnostic(
                    severity = DiagnosticSeverity.ERROR,
                    file = file,
                    relativePath = rel,
                    line = line,
                    message = "Faltan $depth cierre(s) '$close' en balance de $label",
                )
            )
        }
    }

    private fun extractXmlLine(message: String?): Int? {
        if (message == null) return null
        return Regex("""line[:\s]+(\d+)""", RegexOption.IGNORE_CASE)
            .find(message)?.groupValues?.get(1)?.toIntOrNull()
    }

    private fun lineOfIndex(content: String, idx: Int): Int {
        var line = 1
        for (i in 0 until idx.coerceAtMost(content.length)) {
            if (content[i] == '\n') line++
        }
        return line
    }
}
