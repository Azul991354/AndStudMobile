package com.azul991354.androidstudiomobile.editor

import java.io.File

data class EditorTab(
    val file: File,
    val relativePath: String,
    val content: String,
    val isDirty: Boolean = false,
    val undoStack: List<String> = emptyList(),
    val redoStack: List<String> = emptyList(),
) {
    val fileName: String get() = file.name
    val extension: String get() = file.extension.lowercase()
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val isPreviewable: Boolean
        get() = extension == "xml" && relativePath.contains("/layout/") ||
            extension == "kt" && (content.contains("@Composable") || content.contains("@Preview"))

    fun updateContent(newContent: String): EditorTab {
        if (newContent == content) return this
        val nextUndo = (undoStack + content).takeLast(40)
        return copy(
            content = newContent,
            isDirty = true,
            undoStack = nextUndo,
            redoStack = emptyList(),
        )
    }

    fun undo(): EditorTab {
        if (undoStack.isEmpty()) return this
        val previous = undoStack.last()
        return copy(
            content = previous,
            isDirty = true,
            undoStack = undoStack.dropLast(1),
            redoStack = (redoStack + content).takeLast(40),
        )
    }

    fun redo(): EditorTab {
        if (redoStack.isEmpty()) return this
        val next = redoStack.last()
        return copy(
            content = next,
            isDirty = true,
            undoStack = (undoStack + content).takeLast(40),
            redoStack = redoStack.dropLast(1),
        )
    }

    fun markSaved(): EditorTab = copy(isDirty = false)
}
