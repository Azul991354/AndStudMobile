package com.azul991354.androidstudiomobile.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azul991354.androidstudiomobile.core.ProjectTemplate
import com.azul991354.androidstudiomobile.core.ProjectTemplates
import com.azul991354.androidstudiomobile.ui.theme.LocalIdePalette

@Composable
fun NewProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (template: ProjectTemplate, name: String, packageName: String, minSdk: Int) -> Unit,
) {
    val palette = LocalIdePalette.current
    var selected by remember { mutableStateOf(ProjectTemplates.all.first()) }
    var name by remember { mutableStateOf("MiAppAndroid") }
    var packageName by remember { mutableStateOf("com.example.miappandroid") }
    var minSdkText by remember { mutableStateOf("24") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.islandBg,
        title = {
            Text(
                text = "Nuevo proyecto (plantillas Android Studio)",
                color = palette.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Selecciona una plantilla (miniaturas extraídas de wizard-template.jar):",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ProjectTemplates.all, key = { it.id }) { tpl ->
                        val active = tpl.id == selected.id
                        Column(
                            modifier = Modifier
                                .width(118.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.editorBg)
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) palette.accentBlue else palette.border,
                                    shape = RoundedCornerShape(8.dp),
                                )
                                .clickable { selected = tpl }
                                .padding(6.dp),
                        ) {
                            Image(
                                painter = painterResource(id = tpl.previewRes),
                                contentDescription = tpl.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(5.dp)),
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = tpl.title,
                                color = palette.textPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = tpl.subtitle,
                                color = palette.textMuted,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        val slug = it.lowercase().filter { ch -> ch.isLetterOrDigit() }
                        if (slug.isNotBlank()) packageName = "com.example.$slug"
                    },
                    label = { Text("Nombre del proyecto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = packageName,
                    onValueChange = { packageName = it },
                    label = { Text("Package name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = minSdkText,
                    onValueChange = { minSdkText = it.filter(Char::isDigit).take(2) },
                    label = { Text("minSdk") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val minSdk = minSdkText.toIntOrNull()?.coerceIn(21, 37) ?: 24
                onCreate(selected, name.ifBlank { "MiApp" }, packageName.ifBlank { "com.example.app" }, minSdk)
            }) {
                Text("Crear proyecto", color = palette.accentGreen, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = palette.textSecondary)
            }
        },
    )
}
