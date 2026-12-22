package com.azul991354.androidstudiomobile.tools

import android.util.Xml
import org.xmlpull.v1.XmlPullParser

data class PreviewNode(
    val tag: String,
    val text: String = "",
    val hint: String = "",
    val orientation: String = "vertical",
    val backgroundHex: String? = null,
    val textColorHex: String? = null,
    val textSizeSp: Float = 14f,
    val paddingDp: Int = 0,
    val children: List<PreviewNode> = emptyList(),
)

data class PreviewResult(
    val root: PreviewNode?,
    val sourceKind: String,
    val error: String? = null,
)

/**
 * Equivalente nativo Android de `layoutlib_jni.so` (Linux x86-64).
 * Convierte layouts XML y bloques básicos de Jetpack Compose en un árbol visual
 * renderizado directamente sobre Jetpack Compose dentro de un marco de teléfono.
 */
object LayoutPreviewParser {

    fun parse(
        code: String,
        extension: String,
        strings: Map<String, String>,
        colors: Map<String, String>,
    ): PreviewResult {
        return if (extension.lowercase() == "xml") {
            parseXml(code, strings, colors)
        } else {
            parseCompose(code, strings, colors)
        }
    }

    private fun resolveString(value: String?, strings: Map<String, String>): String {
        if (value == null) return ""
        return if (value.startsWith("@string/")) {
            val key = value.removePrefix("@string/")
            strings[key] ?: value
        } else {
            value
        }
    }

    private fun resolveColor(value: String?, colors: Map<String, String>): String? {
        if (value.isNullOrBlank()) return null
        return when {
            value.startsWith("#") -> value
            value.startsWith("@color/") -> colors[value.removePrefix("@color/")]
            else -> null
        }
    }

    private fun parseDimensionDp(value: String?): Int {
        if (value.isNullOrBlank()) return 0
        return value.filter { it.isDigit() }.toIntOrNull() ?: 0
    }

    private fun parseDimensionSp(value: String?): Float {
        if (value.isNullOrBlank()) return 14f
        return value.filter { it.isDigit() || it == '.' }.toFloatOrNull() ?: 14f
    }

    private fun parseXml(
        xml: String,
        strings: Map<String, String>,
        colors: Map<String, String>,
    ): PreviewResult {
        return runCatching {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(xml.reader())

            val stack = ArrayDeque<MutablePreviewNode>()
            var root: MutablePreviewNode? = null

            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name.substringAfterLast('.')
                        val node = MutablePreviewNode(
                            tag = tag,
                            text = resolveString(parser.getAttributeValue(null, "android:text"), strings),
                            hint = resolveString(parser.getAttributeValue(null, "android:hint"), strings),
                            orientation = parser.getAttributeValue(null, "android:orientation") ?: "vertical",
                            backgroundHex = resolveColor(parser.getAttributeValue(null, "android:background"), colors),
                            textColorHex = resolveColor(parser.getAttributeValue(null, "android:textColor"), colors),
                            textSizeSp = parseDimensionSp(parser.getAttributeValue(null, "android:textSize")),
                            paddingDp = parseDimensionDp(parser.getAttributeValue(null, "android:padding")),
                        )
                        if (stack.isEmpty()) {
                            root = node
                        } else {
                            stack.last().children.add(node)
                        }
                        stack.addLast(node)
                    }
                    XmlPullParser.END_TAG -> {
                        if (stack.isNotEmpty()) stack.removeLast()
                    }
                }
                event = parser.next()
            }
            PreviewResult(root = root?.toImmutable(), sourceKind = "XML Layout")
        }.getOrElse { e ->
            PreviewResult(root = null, sourceKind = "XML Layout", error = "Error XML: ${e.message}")
        }
    }

    private fun parseCompose(
        code: String,
        strings: Map<String, String>,
        colors: Map<String, String>,
    ): PreviewResult {
        val children = mutableListOf<PreviewNode>()
        val textRegex = Regex("""Text\s*\(\s*(?:text\s*=\s*)?"([^"]+)"""")
        val buttonRegex = Regex("""Button\s*\([^)]*\)\s*\{\s*Text\s*\(\s*"([^"]+)"""")
        val cardRegex = Regex("""Card\b[^{]*\{\s*Text\s*\(\s*"([^"]+)"""")

        val buttonTexts = buttonRegex.findAll(code).map { it.groupValues[1] }.toSet()
        val cardTexts = cardRegex.findAll(code).map { it.groupValues[1] }.toSet()

        val allTokens = Regex("""(Button\s*\([^)]*\)\s*\{\s*Text\s*\(\s*"([^"]+)"\s*\)\s*\})|(Card\b[^{]*\{\s*Text\s*\(\s*"([^"]+)"\s*\)\s*\})|(Text\s*\(\s*(?:text\s*=\s*)?"([^"]+)")""")
        allTokens.findAll(code).forEach { m ->
            when {
                m.groupValues[1].isNotEmpty() -> {
                    children.add(
                        PreviewNode(
                            tag = "Button",
                            text = resolveString(m.groupValues[2], strings),
                        )
                    )
                }
                m.groupValues[3].isNotEmpty() -> {
                    children.add(
                        PreviewNode(
                            tag = "CardView",
                            backgroundHex = colors["surface_dark"] ?: "#26282C",
                            paddingDp = 12,
                            children = listOf(
                                PreviewNode(tag = "TextView", text = resolveString(m.groupValues[4], strings), textColorHex = "#DDDFE4")
                            ),
                        )
                    )
                }
                m.groupValues[5].isNotEmpty() -> {
                    val txt = m.groupValues[6]
                    if (txt !in buttonTexts && txt !in cardTexts) {
                        children.add(
                            PreviewNode(
                                tag = "TextView",
                                text = resolveString(txt, strings),
                                textColorHex = "#DDDFE4",
                                textSizeSp = if (children.isEmpty()) 20f else 14f,
                            )
                        )
                    }
                }
            }
        }

        if (children.isEmpty()) {
            // fallback simple scan
            textRegex.findAll(code).forEach {
                children.add(PreviewNode(tag = "TextView", text = it.groupValues[1], textColorHex = "#DDDFE4"))
            }
        }

        if (children.isEmpty()) {
            return PreviewResult(
                root = null,
                sourceKind = "Compose Preview",
                error = "No se detectaron composables Text/Button/Card en este archivo.",
            )
        }

        val isRow = code.contains("Row(") && !code.contains("Column(")
        return PreviewResult(
            root = PreviewNode(
                tag = "LinearLayout",
                orientation = if (isRow) "horizontal" else "vertical",
                backgroundHex = "#191A1C",
                paddingDp = 16,
                children = children,
            ),
            sourceKind = "Compose @Preview",
        )
    }

    private data class MutablePreviewNode(
        val tag: String,
        val text: String,
        val hint: String,
        val orientation: String,
        val backgroundHex: String?,
        val textColorHex: String?,
        val textSizeSp: Float,
        val paddingDp: Int,
        val children: MutableList<MutablePreviewNode> = mutableListOf(),
    ) {
        fun toImmutable(): PreviewNode = PreviewNode(
            tag = tag,
            text = text,
            hint = hint,
            orientation = orientation,
            backgroundHex = backgroundHex,
            textColorHex = textColorHex,
            textSizeSp = textSizeSp,
            paddingDp = paddingDp,
            children = children.map { it.toImmutable() },
        )
    }
}
