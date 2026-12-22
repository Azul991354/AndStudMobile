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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azul991354.androidstudiomobile.core.OriginalProductInfo
import com.azul991354.androidstudiomobile.core.PortRegistry
import com.azul991354.androidstudiomobile.core.PortStatus
import com.azul991354.androidstudiomobile.tools.AiChatMessage
import com.azul991354.androidstudiomobile.tools.ApkBuildResult
import com.azul991354.androidstudiomobile.tools.BuildReport
import com.azul991354.androidstudiomobile.tools.DiagnosticSeverity
import com.azul991354.androidstudiomobile.tools.LogLevel
import com.azul991354.androidstudiomobile.tools.LogcatEntry
import com.azul991354.androidstudiomobile.tools.ShellOutput
import com.azul991354.androidstudiomobile.ui.theme.CodeTextStyle
import com.azul991354.androidstudiomobile.ui.theme.IslandsColors
import com.azul991354.androidstudiomobile.ui.theme.LocalIdePalette
import java.io.File

enum class ToolTab(val label: String) {
    BUILD("Build"),
    AI_AGENT("Gemini IA"),
    LOGCAT("Logcat"),
    TERMINAL("Terminal"),
    PORT_MAP("Port Map"),
}

@Composable
fun BottomToolPanels(
    selectedTab: ToolTab,
    onSelectTab: (ToolTab) -> Unit,
    buildReport: BuildReport?,
    apkBuildResult: ApkBuildResult?,
    isBuildingApk: Boolean,
    onRunValidate: () -> Unit,
    onBuildApk: () -> Unit,
    onInstallApk: (File) -> Unit,
    onOpenDiagnosticFile: (File) -> Unit,
    aiMessages: List<AiChatMessage>,
    isAiThinking: Boolean,
    hasApiKey: Boolean,
    onSendAiPrompt: (String) -> Unit,
    onApplyAiActions: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    logcatEntries: List<LogcatEntry>,
    onRefreshLogcat: () -> Unit,
    shellHistory: List<ShellOutput>,
    onRunCommand: (String) -> Unit,
    productInfo: OriginalProductInfo,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIdePalette.current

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
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToolTab.entries.forEach { tab ->
                val active = tab == selectedTab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (active) palette.accentBlue.copy(alpha = 0.2f) else Color.Transparent)
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = tab.label,
                        color = if (active) palette.accentBlue else palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
        HorizontalDivider(color = palette.border, thickness = 1.dp)

        when (selectedTab) {
            ToolTab.BUILD -> BuildOutputPanel(
                buildReport = buildReport,
                apkBuildResult = apkBuildResult,
                isBuildingApk = isBuildingApk,
                onRunValidate = onRunValidate,
                onBuildApk = onBuildApk,
                onInstallApk = onInstallApk,
                onOpenSettings = onOpenSettings,
                onOpenDiagnosticFile = onOpenDiagnosticFile,
            )
            ToolTab.AI_AGENT -> AiAgentPanel(
                messages = aiMessages,
                isThinking = isAiThinking,
                hasApiKey = hasApiKey,
                onSendPrompt = onSendAiPrompt,
                onApplyActions = onApplyAiActions,
                onOpenSettings = onOpenSettings,
            )
            ToolTab.LOGCAT -> LogcatPanel(
                entries = logcatEntries,
                onRefresh = onRefreshLogcat,
            )
            ToolTab.TERMINAL -> TerminalPanel(
                history = shellHistory,
                onRunCommand = onRunCommand,
            )
            ToolTab.PORT_MAP -> PortMapPanel(productInfo = productInfo)
        }
    }
}

@Composable
private fun BuildOutputPanel(
    buildReport: BuildReport?,
    apkBuildResult: ApkBuildResult?,
    isBuildingApk: Boolean,
    onRunValidate: () -> Unit,
    onBuildApk: () -> Unit,
    onInstallApk: (File) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDiagnosticFile: (File) -> Unit,
) {
    val palette = LocalIdePalette.current
    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (isBuildingApk) "Compilando..." else "▶ Compilar APK",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (isBuildingApk) palette.textMuted else palette.accentGreen)
                    .clickable(enabled = !isBuildingApk, onClick = onBuildApk)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            )
            Text(
                text = "Validar",
                color = palette.accentBlue,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(palette.accentBlue.copy(alpha = 0.16f))
                    .clickable(onClick = onRunValidate)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
            apkBuildResult?.apkFile?.takeIf { apkBuildResult.ok && it.exists() }?.let { apk ->
                Text(
                    text = "Instalar APK (${apkBuildResult.apkSizeBytes / 1024} KB)",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(palette.accentBlue)
                        .clickable { onInstallApk(apk) }
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                )
            }
            Text(
                text = "⚙ Servidor",
                color = palette.textSecondary,
                fontSize = 10.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(palette.editorBg)
                    .border(1.dp, palette.border, RoundedCornerShape(5.dp))
                    .clickable(onClick = onOpenSettings)
                    .padding(horizontal = 7.dp, vertical = 4.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (apkBuildResult != null) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.editorBg)
                            .border(
                                1.dp,
                                if (apkBuildResult.ok) palette.accentGreen.copy(alpha = 0.6f) else palette.errorColor.copy(alpha = 0.6f),
                                RoundedCornerShape(6.dp),
                            )
                            .padding(8.dp),
                    ) {
                        Text(
                            text = if (apkBuildResult.ok) {
                                "APK compilado correctamente (${apkBuildResult.durationMs}ms)"
                            } else {
                                "Falló compilación APK"
                            },
                            color = if (apkBuildResult.ok) palette.accentGreen else palette.errorColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = apkBuildResult.log,
                            color = palette.textPrimary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }
            items(buildReport?.diagnostics.orEmpty()) { diag ->
                val color = when (diag.severity) {
                    DiagnosticSeverity.ERROR -> palette.errorColor
                    DiagnosticSeverity.WARNING -> palette.warnColor
                    DiagnosticSeverity.INFO -> palette.accentGreen
                }
                val tag = when (diag.severity) {
                    DiagnosticSeverity.ERROR -> "ERR"
                    DiagnosticSeverity.WARNING -> "WARN"
                    DiagnosticSeverity.INFO -> "INFO"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(5.dp))
                        .background(palette.editorBg)
                        .clickable(enabled = diag.file != null) { diag.file?.let(onOpenDiagnosticFile) }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = tag,
                        color = color,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.width(38.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = diag.message, color = palette.textPrimary, fontSize = 11.sp)
                        val loc = if (diag.line != null) "${diag.relativePath}:${diag.line}" else diag.relativePath
                        Text(text = loc, color = palette.textMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
            if (apkBuildResult == null && buildReport == null) {
                item {
                    Text(
                        text = "Pulsa '▶ Compilar APK' para compilar con tu servidor PC (scripts/build_server.py), o 'Validar' para revisar XML/llaves/recursos localmente.",
                        color = palette.textMuted,
                        fontSize = 11.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun AiAgentPanel(
    messages: List<AiChatMessage>,
    isThinking: Boolean,
    hasApiKey: Boolean,
    onSendPrompt: (String) -> Unit,
    onApplyActions: (Int) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val palette = LocalIdePalette.current
    var prompt by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        if (!hasApiKey) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.warnColor.copy(alpha = 0.14f))
                    .border(1.dp, palette.warnColor.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Agrega tu clave API de Gemini para activar el agente.",
                    color = palette.textPrimary,
                    fontSize = 10.sp,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "Configurar",
                    color = palette.accentBlue,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable(onClick = onOpenSettings)
                        .padding(start = 8.dp),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            listOf(
                "Agrega un contador con botón +1",
                "Mejora el diseño visual XML",
                "Arregla el último error de build",
            ).forEach { quick ->
                Text(
                    text = quick,
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(palette.editorBg)
                        .border(1.dp, palette.border, RoundedCornerShape(4.dp))
                        .clickable(enabled = !isThinking) { onSendPrompt(quick) }
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(palette.editorBg)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    Text(
                        text = "Agente Gemini listo. Pídele que cree pantallas, modifique XML/Kotlin o corrija errores de tu proyecto abierto.",
                        color = palette.textMuted,
                        fontSize = 11.sp,
                    )
                }
            }
            itemsIndexed(messages) { idx, msg ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (msg.isUser) palette.selectionBg else palette.islandBg)
                        .padding(8.dp),
                ) {
                    Text(
                        text = if (msg.isUser) "Tú" else "Gemini Agent",
                        color = if (msg.isUser) palette.accentBlue else palette.accentGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = msg.text,
                        color = palette.textPrimary,
                        fontSize = 11.sp,
                    )
                    if (msg.actions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        msg.actions.forEach { action ->
                            Text(
                                text = "• ${action.path} — ${action.summary}",
                                color = palette.textSecondary,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (msg.applied) "✓ Cambios aplicados" else "Aplicar ${msg.actions.size} cambio(s) al proyecto",
                            color = if (msg.applied) palette.accentGreen else Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (msg.applied) palette.accentGreen.copy(alpha = 0.2f) else palette.accentGreen)
                                .clickable(enabled = !msg.applied) { onApplyActions(idx) }
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            if (isThinking) {
                item {
                    Text(
                        text = "Gemini está analizando tu proyecto...",
                        color = palette.accentBlue,
                        fontSize = 11.sp,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(5.dp))
                    .background(palette.editorBg)
                    .border(1.dp, palette.border, RoundedCornerShape(5.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                if (prompt.isEmpty()) Text("Pídele a Gemini qué construir...", color = palette.textMuted, fontSize = 11.sp)
                BasicTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    textStyle = CodeTextStyle.copy(color = palette.textPrimary, fontSize = 11.sp),
                    cursorBrush = SolidColor(palette.accentBlue),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                text = if (isThinking) "..." else "Enviar",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (isThinking) palette.textMuted else palette.accentBlue)
                    .clickable(enabled = !isThinking && prompt.isNotBlank()) {
                        val toSend = prompt
                        prompt = ""
                        onSendPrompt(toSend)
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun LogcatPanel(
    entries: List<LogcatEntry>,
    onRefresh: () -> Unit,
) {
    val palette = LocalIdePalette.current
    var query by remember { mutableStateOf("") }
    var minLevel by remember { mutableStateOf(LogLevel.VERBOSE) }

    val filtered = remember(entries, query, minLevel) {
        entries.filter { e ->
            e.level.ordinal >= minLevel.ordinal &&
                (query.isBlank() || e.tag.contains(query, true) || e.message.contains(query, true))
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(5.dp))
                    .background(palette.editorBg)
                    .border(1.dp, palette.border, RoundedCornerShape(5.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                if (query.isEmpty()) Text("Filtrar tag o mensaje...", color = palette.textMuted, fontSize = 11.sp)
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    textStyle = CodeTextStyle.copy(color = palette.textPrimary, fontSize = 11.sp),
                    cursorBrush = SolidColor(palette.accentBlue),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                text = "↻",
                color = palette.accentBlue,
                fontSize = 14.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .clickable(onClick = onRefresh)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(LogLevel.VERBOSE, LogLevel.DEBUG, LogLevel.INFO, LogLevel.WARN, LogLevel.ERROR).forEach { lvl ->
                val active = minLevel == lvl
                Text(
                    text = lvl.code.toString(),
                    color = if (active) Color.White else palette.textSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (active) palette.accentBlue else palette.editorBg)
                        .clickable { minLevel = lvl }
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items(filtered) { entry ->
                val (badgeBg, badgeFg, msgFg) = logcatColors(entry.level)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 1.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = " ${entry.level.code} ",
                        color = badgeFg,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(badgeBg),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${entry.timestamp} ${entry.tag}: ${entry.message}",
                        color = msgFg,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }
    }
}

private fun logcatColors(level: LogLevel): Triple<Color, Color, Color> = when (level) {
    LogLevel.VERBOSE -> Triple(IslandsColors.LogcatVerboseBg, IslandsColors.LogcatVerboseFg, IslandsColors.LogcatVerboseMsg)
    LogLevel.DEBUG -> Triple(IslandsColors.LogcatDebugBg, IslandsColors.LogcatDebugFg, IslandsColors.LogcatDebugMsg)
    LogLevel.INFO -> Triple(IslandsColors.LogcatInfoBg, IslandsColors.LogcatInfoFg, IslandsColors.LogcatInfoMsg)
    LogLevel.WARN -> Triple(IslandsColors.LogcatWarnBg, IslandsColors.LogcatWarnFg, IslandsColors.LogcatWarnMsg)
    LogLevel.ERROR -> Triple(IslandsColors.LogcatErrorBg, IslandsColors.LogcatErrorFg, IslandsColors.LogcatErrorMsg)
    LogLevel.ASSERT -> Triple(IslandsColors.LogcatAssertBg, IslandsColors.LogcatAssertFg, IslandsColors.LogcatAssertMsg)
}

@Composable
private fun TerminalPanel(
    history: List<ShellOutput>,
    onRunCommand: (String) -> Unit,
) {
    val palette = LocalIdePalette.current
    var command by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            listOf("ls -la", "pwd", "find . -maxdepth 3", "uname -m", "cat README.md").forEach { quick ->
                Text(
                    text = quick,
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(palette.editorBg)
                        .border(1.dp, palette.border, RoundedCornerShape(4.dp))
                        .clickable { onRunCommand(quick) }
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(palette.editorBg)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (history.isEmpty()) {
                item {
                    Text(
                        text = "$ Shell nativo (/system/bin/sh) listo en la carpeta del proyecto.",
                        color = palette.textMuted,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
            items(history) { item ->
                Column {
                    Text(
                        text = "$ ${item.command}  [exit ${item.exitCode}]",
                        color = if (item.exitCode == 0) palette.accentGreen else palette.errorColor,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                    )
                    if (item.output.isNotBlank()) {
                        Text(
                            text = item.output,
                            color = palette.textPrimary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(text = "$", color = palette.accentGreen, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(5.dp))
                    .background(palette.editorBg)
                    .border(1.dp, palette.border, RoundedCornerShape(5.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                if (command.isEmpty()) Text("Escribe comando sh...", color = palette.textMuted, fontSize = 11.sp)
                BasicTextField(
                    value = command,
                    onValueChange = { command = it },
                    textStyle = CodeTextStyle.copy(color = palette.textPrimary, fontSize = 11.sp),
                    cursorBrush = SolidColor(palette.accentBlue),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                text = "Ejecutar",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(palette.accentBlue)
                    .clickable {
                        if (command.isNotBlank()) {
                            onRunCommand(command)
                            command = ""
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun PortMapPanel(productInfo: OriginalProductInfo) {
    val palette = LocalIdePalette.current
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.editorBg)
                    .padding(8.dp),
            ) {
                Text(
                    text = "${productInfo.name} ${productInfo.version}",
                    color = palette.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Original: ${productInfo.originalArch} · JBR ${productInfo.minRequiredJavaVersion} · ${productInfo.bundledPluginsCount} plugins",
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                )
                Text(
                    text = "Port ABIs: ${productInfo.portedAbis.joinToString()} · Dispositivo actual: ${productInfo.activeDeviceAbi}",
                    color = palette.accentGreen,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }
        }
        items(PortRegistry.entries) { entry ->
            val chipColor = when (entry.status) {
                PortStatus.PORTED_DIRECT -> palette.accentGreen
                PortStatus.EQUIVALENT_NATIVE -> palette.accentBlue
                PortStatus.HYBRID -> palette.warnColor
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.editorBg)
                    .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                    .padding(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = entry.originalComponent,
                        color = palette.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = entry.status.label,
                        color = chipColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(chipColor.copy(alpha = 0.16f))
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = entry.androidEquivalent,
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                )
            }
        }
    }
}
