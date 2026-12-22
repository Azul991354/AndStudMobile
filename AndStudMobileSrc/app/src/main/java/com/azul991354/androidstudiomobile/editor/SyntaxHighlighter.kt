package com.azul991354.androidstudiomobile.editor

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.azul991354.androidstudiomobile.ui.theme.IdePalette

/**
 * Resaltador sintáctico nativo (equivalente ligero al lexer de IntelliJ/fleet.andel)
 * soportando Kotlin, Java, Gradle KTS, XML, JSON, Properties y Markdown.
 */
object SyntaxHighlighter {

    private val kotlinKeywords = setOf(
        "package", "import", "class", "interface", "object", "fun", "val", "var",
        "override", "private", "public", "internal", "protected", "open", "abstract",
        "data", "enum", "sealed", "companion", "if", "else", "when", "for", "while",
        "do", "return", "break", "continue", "true", "false", "null", "this", "super",
        "is", "as", "in", "by", "try", "catch", "finally", "throw", "suspend", "inline",
        "const", "lateinit", "typealias", "new", "void", "extends", "implements",
        "static", "final", "boolean", "int", "long", "float", "double", "String",
        "plugins", "dependencies", "android", "defaultConfig", "buildTypes",
        "buildFeatures", "implementation", "testImplementation", "androidTestImplementation",
        "debugImplementation", "id", "version", "apply", "include", "rootProject",
    )

    fun highlight(code: String, extension: String, palette: IdePalette): AnnotatedString {
        return when (extension.lowercase()) {
            "xml", "html", "svg" -> highlightXml(code, palette)
            "json" -> highlightJson(code, palette)
            "properties", "toml" -> highlightProperties(code, palette)
            else -> highlightCodeLike(code, palette)
        }
    }

    private fun highlightCodeLike(code: String, palette: IdePalette): AnnotatedString {
        val keywordStyle = SpanStyle(color = palette.syntaxKeyword, fontWeight = FontWeight.Medium)
        val stringStyle = SpanStyle(color = palette.syntaxString)
        val commentStyle = SpanStyle(color = palette.syntaxComment)
        val numberStyle = SpanStyle(color = palette.syntaxNumber)
        val annotationStyle = SpanStyle(color = palette.syntaxAnnotation)
        val functionStyle = SpanStyle(color = palette.syntaxFunction)

        return buildAnnotatedString {
            append(code)
            var i = 0
            val n = code.length
            while (i < n) {
                val c = code[i]
                when {
                    // Single-line comment
                    c == '/' && i + 1 < n && code[i + 1] == '/' -> {
                        val end = code.indexOf('\n', i).let { if (it == -1) n else it }
                        addStyle(commentStyle, i, end)
                        i = end
                    }
                    // Block comment
                    c == '/' && i + 1 < n && code[i + 1] == '*' -> {
                        val end = code.indexOf("*/", i + 2).let { if (it == -1) n else it + 2 }
                        addStyle(commentStyle, i, end)
                        i = end
                    }
                    // Triple-quoted string
                    c == '"' && code.startsWith("\"\"\"", i) -> {
                        val end = code.indexOf("\"\"\"", i + 3).let { if (it == -1) n else it + 3 }
                        addStyle(stringStyle, i, end)
                        i = end
                    }
                    // Double-quoted string
                    c == '"' -> {
                        var j = i + 1
                        while (j < n && code[j] != '"') {
                            if (code[j] == '\\' && j + 1 < n) j++
                            j++
                        }
                        val end = (j + 1).coerceAtMost(n)
                        addStyle(stringStyle, i, end)
                        i = end
                    }
                    // Annotation
                    c == '@' && i + 1 < n && code[i + 1].isLetter() -> {
                        var j = i + 1
                        while (j < n && (code[j].isLetterOrDigit() || code[j] == '_')) j++
                        addStyle(annotationStyle, i, j)
                        i = j
                    }
                    // Number
                    c.isDigit() -> {
                        var j = i
                        while (j < n && (code[j].isLetterOrDigit() || code[j] == '.' || code[j] == '_')) j++
                        addStyle(numberStyle, i, j)
                        i = j
                    }
                    // Identifier / keyword / function call
                    c.isLetter() || c == '_' -> {
                        var j = i
                        while (j < n && (code[j].isLetterOrDigit() || code[j] == '_')) j++
                        val word = code.substring(i, j)
                        if (word in kotlinKeywords) {
                            addStyle(keywordStyle, i, j)
                        } else if (j < n && code[j] == '(') {
                            addStyle(functionStyle, i, j)
                        }
                        i = j
                    }
                    else -> i++
                }
            }
        }
    }

    private fun highlightXml(code: String, palette: IdePalette): AnnotatedString {
        val tagStyle = SpanStyle(color = palette.syntaxTag, fontWeight = FontWeight.Medium)
        val attrStyle = SpanStyle(color = palette.syntaxAttr)
        val stringStyle = SpanStyle(color = palette.syntaxString)
        val commentStyle = SpanStyle(color = palette.syntaxComment)

        return buildAnnotatedString {
            append(code)
            var i = 0
            val n = code.length
            while (i < n) {
                when {
                    code.startsWith("<!--", i) -> {
                        val end = code.indexOf("-->", i + 4).let { if (it == -1) n else it + 3 }
                        addStyle(commentStyle, i, end)
                        i = end
                    }
                    code[i] == '<' -> {
                        var j = i + 1
                        if (j < n && (code[j] == '/' || code[j] == '?')) j++
                        val nameStart = j
                        while (j < n && !code[j].isWhitespace() && code[j] != '>' && code[j] != '/') j++
                        if (j > nameStart) addStyle(tagStyle, i, j)
                        // Attributes inside tag
                        while (j < n && code[j] != '>') {
                            when {
                                code[j] == '"' -> {
                                    val end = code.indexOf('"', j + 1).let { if (it == -1) n else it + 1 }
                                    addStyle(stringStyle, j, end)
                                    j = end
                                }
                                code[j].isLetter() -> {
                                    val aStart = j
                                    while (j < n && (code[j].isLetterOrDigit() || code[j] in ":_-")) j++
                                    addStyle(attrStyle, aStart, j)
                                }
                                else -> j++
                            }
                        }
                        if (j < n) {
                            addStyle(tagStyle, j, j + 1)
                            j++
                        }
                        i = j
                    }
                    else -> i++
                }
            }
        }
    }

    private fun highlightJson(code: String, palette: IdePalette): AnnotatedString {
        val keyStyle = SpanStyle(color = palette.syntaxKeyword)
        val stringStyle = SpanStyle(color = palette.syntaxString)
        val numberStyle = SpanStyle(color = palette.syntaxNumber)
        return buildAnnotatedString {
            append(code)
            val keyRegex = Regex(""""[^"]*"(?=\s*:)""")
            val strRegex = Regex(""""(?:\\.|[^"\\])*"""")
            val numRegex = Regex("""\b-?\d+(\.\d+)?\b|\b(true|false|null)\b""")
            strRegex.findAll(code).forEach { m -> addStyle(stringStyle, m.range.first, m.range.last + 1) }
            keyRegex.findAll(code).forEach { m -> addStyle(keyStyle, m.range.first, m.range.last + 1) }
            numRegex.findAll(code).forEach { m -> addStyle(numberStyle, m.range.first, m.range.last + 1) }
        }
    }

    private fun highlightProperties(code: String, palette: IdePalette): AnnotatedString {
        val keyStyle = SpanStyle(color = palette.syntaxKeyword)
        val stringStyle = SpanStyle(color = palette.syntaxString)
        val commentStyle = SpanStyle(color = palette.syntaxComment)
        return buildAnnotatedString {
            append(code)
            var offset = 0
            code.lines().forEach { line ->
                val trimmed = line.trimStart()
                if (trimmed.startsWith("#") || trimmed.startsWith("!")) {
                    addStyle(commentStyle, offset, offset + line.length)
                } else {
                    val eq = line.indexOf('=')
                    if (eq > 0) {
                        addStyle(keyStyle, offset, offset + eq)
                        addStyle(stringStyle, offset + eq + 1, offset + line.length)
                    }
                }
                offset += line.length + 1
            }
        }
    }
}
