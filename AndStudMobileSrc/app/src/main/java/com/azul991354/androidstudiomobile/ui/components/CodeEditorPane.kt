package com.azul991354.androidstudiomobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azul991354.androidstudiomobile.editor.EditorTab
import com.azul991354.androidstudiomobile.editor.SyntaxHighlighter
import com.azul991354.androidstudiomobile.ui.theme.CodeTextStyle
import com.azul991354.androidstudiomobile.ui.theme.LocalIdePalette

private val accessorySymbols = listOf(
    "⇥" to "    ",
    "{" to "{",
    "}" to "}",
    "(" to "(",
    ")" to ")",
    "[" to "[",
    "]" to "]",
    "=" to " = ",
    "\"" to "\"",
    ";" to ";",
    "." to ".",
    ":" to ":",
    "->" to " -> ",
    "//" to "// ",
    "<" to "<",
    ">" to ">",
)

@Composable
fun CodeEditorPane(
    tabs: List<EditorTab>,
    activeTabIndex: Int,
    onSelectTab: (Int) -> Unit,
    onCloseTab: (Int) -> Unit,
    onContentChange: (String) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    onTogglePreview: () -> Unit,
    showPreviewButton: Boolean,
    previewActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIdePalette.current
    val activeTab = tabs.getOrNull(activeTabIndex)
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.editorBg)
            .border(1.dp, palette.border, RoundedCornerShape(10.dp)),
    ) {
        // Tab bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .background(palette.islandBg)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (tabs.isEmpty()) {
                Text(
                    text = "Sin archivos abiertos",
                    color = palette.textMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            } else {
                tabs.forEachIndexed { idx, tab ->
                    val selected = idx == activeTabIndex
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .background(if (selected) palette.tabActiveBg else palette.islandBg)
                            .clickable { onSelectTab(idx) }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FileTypeBadge(fileName = tab.fileName, isDirectory = false)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tab.fileName,
                                color = if (selected) palette.textPrimary else palette.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (tab.isDirty) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(palette.accentBlue),
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "×",
                                color = palette.textMuted,
                                fontSize = 14.sp,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onCloseTab(idx) }
                                    .padding(horizontal = 2.dp),
                            )
                        }
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(palette.tabIndicator),
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = palette.border, thickness = 1.dp)

        if (activeTab == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Abre un archivo desde el panel Project para empezar a editar.",
                    color = palette.textMuted,
                    fontSize = 13.sp,
                )
            }
            return@Column
        }

        // Mini editor action bar (path + Undo/Redo/Find/Save/Preview)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.toolbarBg.copy(alpha = 0.65f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = activeTab.relativePath,
                color = palette.textMuted,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                MiniChip("↶", enabled = activeTab.canUndo, onClick = onUndo)
                MiniChip("↷", enabled = activeTab.canRedo, onClick = onRedo)
                MiniChip("Buscar", active = showFindBar) { showFindBar = !showFindBar }
                MiniChip(if (activeTab.isDirty) "Guardar*" else "Guardado", active = activeTab.isDirty, onClick = onSave)
                if (showPreviewButton) {
                    MiniChip("Preview", active = previewActive, onClick = onTogglePreview)
                }
            }
        }

        // Find / Replace bar
        if (showFindBar) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.islandBg)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CompactInput(
                    value = findQuery,
                    onValueChange = { findQuery = it },
                    placeholder = "Buscar...",
                    modifier = Modifier.weight(1f),
                )
                CompactInput(
                    value = replaceQuery,
                    onValueChange = { replaceQuery = it },
                    placeholder = "Reemplazar...",
                    modifier = Modifier.weight(1f),
                )
                MiniChip(
                    label = "Todo",
                    enabled = findQuery.isNotEmpty(),
                    onClick = {
                        if (findQuery.isNotEmpty()) {
                            onContentChange(activeTab.content.replace(findQuery, replaceQuery))
                        }
                    },
                )
            }
            HorizontalDivider(color = palette.border, thickness = 1.dp)
        }

        var fieldValue by remember(activeTab.file.absolutePath, activeTab.content) {
            mutableStateOf(
                TextFieldValue(
                    text = activeTab.content,
                    selection = TextRange(activeTab.content.length.coerceAtLeast(0)),
                )
            )
        }

        val visualTransformation = remember(activeTab.extension, palette) {
            VisualTransformation { text ->
                val highlighted = SyntaxHighlighter.highlight(text.text, activeTab.extension, palette)
                TransformedText(highlighted, OffsetMapping.Identity)
            }
        }

        val vScroll = rememberScrollState()
        val hScroll = rememberScrollState()
        val lineCount = remember(fieldValue.text) { fieldValue.text.count { it == '\n' } + 1 }

        // Main code surface with gutter + editor
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(vScroll)
                .padding(vertical = 6.dp),
        ) {
            // Line numbers gutter
            Column(
                modifier = Modifier
                    .width(42.dp)
                    .background(palette.gutterBg)
                    .padding(end = 6.dp),
                horizontalAlignment = Alignment.End,
            ) {
                for (ln in 1..lineCount) {
                    Text(
                        text = ln.toString(),
                        style = CodeTextStyle.copy(
                            color = palette.textMuted.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                        ),
                        maxLines = 1,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(palette.border.copy(alpha = 0.5f)),
            )
            BasicTextField(
                value = fieldValue,
                onValueChange = { updated ->
                    fieldValue = updated
                    if (updated.text != activeTab.content) {
                        onContentChange(updated.text)
                    }
                },
                textStyle = CodeTextStyle.copy(color = palette.syntaxPlain),
                cursorBrush = SolidColor(palette.accentBlue),
                visualTransformation = visualTransformation,
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(hScroll)
                    .padding(horizontal = 10.dp),
            )
        }

        // Mobile symbol accessory bar
        HorizontalDivider(color = palette.border, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.toolbarBg)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            accessorySymbols.forEach { (label, insert) ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.islandBg)
                        .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                        .clickable {
                            val start = fieldValue.selection.min.coerceIn(0, fieldValue.text.length)
                            val end = fieldValue.selection.max.coerceIn(0, fieldValue.text.length)
                            val newText = fieldValue.text.replaceRange(start, end, insert)
                            val newCursor = start + insert.length
                            fieldValue = TextFieldValue(newText, TextRange(newCursor))
                            onContentChange(newText)
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = label,
                        color = palette.textPrimary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniChip(
    label: String,
    active: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val palette = LocalIdePalette.current
    val bg = when {
        active -> palette.accentBlue.copy(alpha = 0.25f)
        else -> palette.islandBg
    }
    val border = if (active) palette.accentBlue else palette.border
    val textColor = when {
        !enabled -> palette.textMuted.copy(alpha = 0.45f)
        active -> palette.accentBlue
        else -> palette.textSecondary
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(5.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Text(text = label, color = textColor, fontSize = 10.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun CompactInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIdePalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(palette.editorBg)
            .border(1.dp, palette.border, RoundedCornerShape(5.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
    ) {
        if (value.isEmpty()) {
            Text(text = placeholder, color = palette.textMuted, fontSize = 11.sp)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = CodeTextStyle.copy(color = palette.textPrimary, fontSize = 11.sp),
            cursorBrush = SolidColor(palette.accentBlue),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
