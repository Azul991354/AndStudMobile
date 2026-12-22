package com.azul991354.androidstudiomobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azul991354.androidstudiomobile.core.FileNode
import com.azul991354.androidstudiomobile.ui.theme.LocalIdePalette
import java.io.File

@Composable
fun FileTreePane(
    projectName: String,
    nodes: List<FileNode>,
    expandedDirs: Set<String>,
    activeFile: File?,
    onToggleDir: (String) -> Unit,
    onOpenFile: (File) -> Unit,
    onCreateFile: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onDeleteEntry: (File) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIdePalette.current
    var showCreateFile by remember { mutableStateOf(false) }
    var showCreateFolder by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<File?>(null) }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.islandBg)
            .border(1.dp, palette.border, RoundedCornerShape(10.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.toolbarBg)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Project · $projectName",
                color = palette.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "+Archivo",
                    color = palette.accentBlue,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { showCreateFile = true }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                )
                Text(
                    text = "+Dir",
                    color = palette.accentGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { showCreateFolder = true }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }
        HorizontalDivider(color = palette.border, thickness = 1.dp)

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(nodes, key = { it.relativePath }) { node ->
                val isSelected = !node.isDirectory && activeFile?.absolutePath == node.file.absolutePath
                val isExpanded = node.isDirectory && node.relativePath in expandedDirs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isSelected) palette.selectionBg else palette.islandBg)
                        .clickable {
                            if (node.isDirectory) onToggleDir(node.relativePath) else onOpenFile(node.file)
                        }
                        .padding(
                            start = (8 + node.depth * 14).dp,
                            end = 8.dp,
                            top = 6.dp,
                            bottom = 6.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (node.isDirectory) {
                        Text(
                            text = if (isExpanded) "▾" else "▸",
                            color = palette.textMuted,
                            fontSize = 11.sp,
                            modifier = Modifier.width(12.dp),
                        )
                    } else {
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    FileTypeBadge(fileName = node.file.name, isDirectory = node.isDirectory)
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = node.file.name,
                        color = if (isSelected) palette.textPrimary else palette.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "×",
                        color = palette.textMuted.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clickable { pendingDelete = node.file }
                            .padding(horizontal = 4.dp),
                    )
                }
            }
        }
    }

    if (showCreateFile) {
        var name by remember { mutableStateOf("app/src/main/java/NuevoArchivo.kt") }
        AlertDialog(
            onDismissRequest = { showCreateFile = false },
            title = { Text("Nuevo archivo") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Ruta relativa") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onCreateFile(name)
                    showCreateFile = false
                }) { Text("Crear") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFile = false }) { Text("Cancelar") }
            },
        )
    }

    if (showCreateFolder) {
        var name by remember { mutableStateOf("app/src/main/res/drawable") }
        AlertDialog(
            onDismissRequest = { showCreateFolder = false },
            title = { Text("Nueva carpeta") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Ruta relativa") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onCreateFolder(name)
                    showCreateFolder = false
                }) { Text("Crear") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolder = false }) { Text("Cancelar") }
            },
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar ${target.name}") },
            text = { Text("¿Seguro que quieres eliminar este elemento del proyecto?") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteEntry(target)
                    pendingDelete = null
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") }
            },
        )
    }
}
