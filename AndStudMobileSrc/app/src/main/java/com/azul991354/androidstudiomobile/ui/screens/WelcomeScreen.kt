package com.azul991354.androidstudiomobile.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azul991354.androidstudiomobile.R
import com.azul991354.androidstudiomobile.core.OriginalProductInfo
import com.azul991354.androidstudiomobile.core.WorkspaceProject
import com.azul991354.androidstudiomobile.ui.theme.LocalIdePalette

@Composable
fun WelcomeScreen(
    productInfo: OriginalProductInfo,
    projects: List<WorkspaceProject>,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenProject: (WorkspaceProject) -> Unit,
    onNewProjectClick: () -> Unit,
    onDeleteProject: (WorkspaceProject) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val palette = LocalIdePalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.windowBg)
            .statusBarsPadding()
            .padding(16.dp),
    ) {
        // Header matching Android Studio Welcome screen
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.islandBg)
                .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_studio_logo),
                contentDescription = "Android Studio Logo",
                modifier = Modifier.size(52.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Android Studio Mobile",
                    color = palette.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Basado en ${productInfo.version}",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                )
                Text(
                    text = "ABIs: ${productInfo.portedAbis.joinToString()} · ${productInfo.bundledPluginsCount} plugins analizados",
                    color = palette.accentGreen,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onOpenSettings) {
                    Text(text = "⚙", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onToggleTheme) {
                    Text(text = if (isDarkTheme) "Claro" else "Oscuro", fontSize = 11.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onNewProjectClick,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accentBlue),
                modifier = Modifier.weight(1f),
            ) {
                Text(text = "+ Nuevo Proyecto", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = { projects.firstOrNull()?.let(onOpenProject) },
                enabled = projects.isNotEmpty(),
            ) {
                Text(text = "Abrir último")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Recent projects list
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.islandBg)
                .border(1.dp, palette.border, RoundedCornerShape(14.dp)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.toolbarBg)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Proyectos recientes (${projects.size})",
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Dispositivo: ${productInfo.activeDeviceAbi}",
                    color = palette.textMuted,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }
            HorizontalDivider(color = palette.border, thickness = 1.dp)

            if (projects.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Crea tu primer proyecto Android para comenzar.",
                        color = palette.textMuted,
                        fontSize = 13.sp,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(projects, key = { it.rootDir.absolutePath }) { project ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.editorBg)
                                .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                                .clickable { onOpenProject(project) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.accentGreen.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = project.name.take(2).uppercase(),
                                    color = palette.accentGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = project.name,
                                    color = palette.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "${project.fileCount} archivos · ${project.rootDir.path}",
                                    color = palette.textMuted,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                )
                            }
                            Text(
                                text = "Borrar",
                                color = palette.errorColor,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .clickable { onDeleteProject(project) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
