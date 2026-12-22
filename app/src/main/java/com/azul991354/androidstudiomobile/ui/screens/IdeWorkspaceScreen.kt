package com.azul991354.androidstudiomobile.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azul991354.androidstudiomobile.R
import com.azul991354.androidstudiomobile.core.AppPreferences
import com.azul991354.androidstudiomobile.core.OriginalProductInfo
import com.azul991354.androidstudiomobile.core.WorkspaceManager
import com.azul991354.androidstudiomobile.core.WorkspaceProject
import com.azul991354.androidstudiomobile.core.WorkspaceWatcher
import com.azul991354.androidstudiomobile.editor.EditorTab
import com.azul991354.androidstudiomobile.tools.AiChatMessage
import com.azul991354.androidstudiomobile.tools.ApkBuildResult
import com.azul991354.androidstudiomobile.tools.BuildReport
import com.azul991354.androidstudiomobile.tools.GeminiAgentClient
import com.azul991354.androidstudiomobile.tools.LayoutPreviewParser
import com.azul991354.androidstudiomobile.tools.LogcatEntry
import com.azul991354.androidstudiomobile.tools.LogcatReader
import com.azul991354.androidstudiomobile.tools.ProjectValidator
import com.azul991354.androidstudiomobile.tools.RemoteApkBuilder
import com.azul991354.androidstudiomobile.tools.ShellOutput
import com.azul991354.androidstudiomobile.tools.ShellRunner
import com.azul991354.androidstudiomobile.ui.components.BottomToolPanels
import com.azul991354.androidstudiomobile.ui.components.CodeEditorPane
import com.azul991354.androidstudiomobile.ui.components.FileTreePane
import com.azul991354.androidstudiomobile.ui.components.LayoutPreviewPane
import com.azul991354.androidstudiomobile.ui.components.ToolTab
import com.azul991354.androidstudiomobile.ui.theme.LocalIdePalette
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun IdeWorkspaceScreen(
    project: WorkspaceProject,
    workspaceManager: WorkspaceManager,
    productInfo: OriginalProductInfo,
    prefs: AppPreferences,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onBackToWelcome: () -> Unit,
    onExportZip: (WorkspaceProject) -> Unit,
    onOpenSettings: () -> Unit,
    settingsVersion: Int,
) {
    val palette = LocalIdePalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var treeVersion by remember { mutableIntStateOf(0) }
    var expandedDirs by remember(project.rootDir.absolutePath) {
        mutableStateOf(
            setOf(
                "app",
                "app/src",
                "app/src/main",
                "app/src/main/java",
                "app/src/main/res",
                "app/src/main/res/layout",
                "app/src/main/res/values",
            )
        )
    }

    val fileNodes = remember(project.rootDir.absolutePath, expandedDirs, treeVersion) {
        workspaceManager.listFileTree(project.rootDir, expandedDirs)
    }

    var tabs by remember(project.rootDir.absolutePath) { mutableStateOf<List<EditorTab>>(emptyList()) }
    var activeTabIndex by remember(project.rootDir.absolutePath) { mutableIntStateOf(0) }

    var showProjectPanel by remember { mutableStateOf(true) }
    var showPreview by remember { mutableStateOf(false) }
    var showBottomDock by remember { mutableStateOf(true) }
    var selectedToolTab by remember { mutableStateOf(ToolTab.BUILD) }

    var buildReport by remember(project.rootDir.absolutePath) { mutableStateOf<BuildReport?>(null) }
    var apkBuildResult by remember(project.rootDir.absolutePath) { mutableStateOf<ApkBuildResult?>(null) }
    var isBuildingApk by remember { mutableStateOf(false) }

    var aiMessages by remember(project.rootDir.absolutePath) { mutableStateOf<List<AiChatMessage>>(emptyList()) }
    var isAiThinking by remember { mutableStateOf(false) }
    val hasApiKey = remember(settingsVersion) { prefs.geminiApiKey.isNotBlank() }

    var logcatEntries by remember { mutableStateOf<List<LogcatEntry>>(emptyList()) }
    var shellHistory by remember(project.rootDir.absolutePath) { mutableStateOf<List<ShellOutput>>(emptyList()) }
    var statusMessage by remember { mutableStateOf("Listo · ${project.name}") }

    fun openFile(file: File) {
        if (!file.exists() || !file.isFile) return
        val content = workspaceManager.readFile(file)
        val rel = file.relativeTo(project.rootDir).path
        val existingIdx = tabs.indexOfFirst { it.file.absolutePath == file.absolutePath }
        if (existingIdx >= 0) {
            tabs = tabs.toMutableList().also {
                it[existingIdx] = it[existingIdx].copy(content = content, isDirty = false)
            }
            activeTabIndex = existingIdx
            return
        }
        tabs = tabs + EditorTab(file = file, relativePath = rel, content = content)
        activeTabIndex = tabs.lastIndex
        statusMessage = "Abierto: $rel"
    }

    fun saveActiveTab() {
        val tab = tabs.getOrNull(activeTabIndex) ?: return
        workspaceManager.writeFile(tab.file, tab.content)
        tabs = tabs.toMutableList().also { it[activeTabIndex] = tab.markSaved() }
        statusMessage = "Guardado: ${tab.fileName}"
    }

    fun saveAllDirtyTabs() {
        tabs = tabs.map { tab ->
            if (tab.isDirty) {
                workspaceManager.writeFile(tab.file, tab.content)
                tab.markSaved()
            } else {
                tab
            }
        }
    }

    fun runValidation() {
        saveAllDirtyTabs()
        val report = ProjectValidator.runCheck(project.rootDir, workspaceManager)
        buildReport = report
        selectedToolTab = ToolTab.BUILD
        showBottomDock = true
        statusMessage = if (report.isSuccess) {
            "Validación OK (${report.durationMs}ms)"
        } else {
            "${report.errorCount} error(es) encontrados"
        }
    }

    fun runBuildApk() {
        saveAllDirtyTabs()
        selectedToolTab = ToolTab.BUILD
        showBottomDock = true
        isBuildingApk = true
        statusMessage = "Compilando APK en ${prefs.buildServerUrl}..."
        scope.launch {
            val res = RemoteApkBuilder.buildApk(context, project, workspaceManager, prefs.buildServerUrl)
            apkBuildResult = res
            isBuildingApk = false
            statusMessage = if (res.ok) {
                "APK listo: ${res.apkFile?.name}"
            } else {
                "Error al compilar APK"
            }
        }
    }

    fun sendAiPrompt(prompt: String) {
        saveAllDirtyTabs()
        selectedToolTab = ToolTab.AI_AGENT
        showBottomDock = true
        val userMsg = AiChatMessage(isUser = true, text = prompt)
        val historySnapshot = aiMessages
        aiMessages = aiMessages + userMsg
        isAiThinking = true
        statusMessage = "Consultando Gemini (${prefs.geminiModel})..."

        val allFilesSummary = project.rootDir.walkTopDown()
            .filter { it.isFile && !it.name.startsWith(".") }
            .take(60)
            .joinToString("\n") { "- ${it.relativeTo(project.rootDir).path}" }
        val active = tabs.getOrNull(activeTabIndex)
        val lastLog = apkBuildResult?.log
            ?: buildReport?.diagnostics?.joinToString("\n") { "${it.severity}: ${it.relativePath}: ${it.message}" }

        scope.launch {
            val result = GeminiAgentClient.ask(
                apiKey = prefs.geminiApiKey,
                model = prefs.geminiModel,
                userPrompt = prompt,
                projectName = project.name,
                fileTreeSummary = allFilesSummary,
                activeFilePath = active?.relativePath,
                activeFileContent = active?.content,
                lastBuildLog = lastLog,
                history = historySnapshot,
            )
            isAiThinking = false
            result.onSuccess { reply ->
                aiMessages = aiMessages + reply
                statusMessage = if (reply.actions.isNotEmpty()) {
                    "Gemini propuso ${reply.actions.size} cambio(s)"
                } else {
                    "Respuesta de Gemini lista"
                }
            }.onFailure { err ->
                aiMessages = aiMessages + AiChatMessage(
                    isUser = false,
                    text = "⚠️ ${err.message ?: "Error desconocido"}",
                )
                statusMessage = "Error en Gemini IA"
            }
        }
    }

    fun applyAiActions(msgIndex: Int) {
        val msg = aiMessages.getOrNull(msgIndex) ?: return
        if (msg.actions.isEmpty() || msg.applied) return
        var lastOpened: File? = null
        msg.actions.forEach { action ->
            val target = File(project.rootDir, action.path)
            workspaceManager.writeFile(target, action.content)
            lastOpened = target
        }
        aiMessages = aiMessages.toMutableList().also {
            it[msgIndex] = msg.copy(applied = true)
        }
        treeVersion++
        lastOpened?.let(::openFile)
        statusMessage = "Aplicados ${msg.actions.size} cambio(s) de Gemini"
        Toast.makeText(context, "Cambios aplicados (${msg.actions.size} archivo(s))", Toast.LENGTH_SHORT).show()
    }

    // Open initial file on project launch
    LaunchedEffect(project.rootDir.absolutePath) {
        project.defaultEntryFile?.let(::openFile)
        logcatEntries = LogcatReader.readRecent()
    }

    // Native FileObserver replacing bin/fsnotifier
    DisposableEffect(project.rootDir.absolutePath) {
        val watcher = WorkspaceWatcher(project.rootDir) {
            treeVersion++
        }
        watcher.start()
        onDispose { watcher.stop() }
    }

    val activeTab = tabs.getOrNull(activeTabIndex)
    val previewResult = remember(activeTab?.content, activeTab?.extension, treeVersion) {
        if (activeTab == null) {
            null
        } else {
            val strings = workspaceManager.loadStringResources(project.rootDir)
            val colors = workspaceManager.loadColorResources(project.rootDir)
            LayoutPreviewParser.parse(activeTab.content, activeTab.extension, strings, colors)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.windowBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        // Top Android Studio toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.toolbarBg)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_studio_logo),
                contentDescription = "Studio",
                modifier = Modifier
                    .size(26.dp)
                    .clickable(onClick = onBackToWelcome),
            )
            ToolbarPill(label = "←", onClick = onBackToWelcome)
            Text(
                text = project.name,
                color = palette.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
            ToolbarPill(
                label = if (isBuildingApk) "Compilando..." else "▶ APK",
                accent = palette.accentGreen,
                onClick = { if (!isBuildingApk) runBuildApk() },
            )
            ToolbarPill(
                label = "✦ Gemini IA",
                accent = palette.accentBlue,
                active = showBottomDock && selectedToolTab == ToolTab.AI_AGENT,
                onClick = {
                    selectedToolTab = ToolTab.AI_AGENT
                    showBottomDock = true
                },
            )
            ToolbarPill(
                label = "Project",
                active = showProjectPanel,
                onClick = { showProjectPanel = !showProjectPanel },
            )
            ToolbarPill(
                label = "ZIP",
                onClick = {
                    saveAllDirtyTabs()
                    onExportZip(project)
                },
            )
            ToolbarPill(label = "⚙", onClick = onOpenSettings)
            ToolbarPill(label = if (isDarkTheme) "☀" else "☾", onClick = onToggleTheme)
        }

        // Responsive IDE body (tablet 3-pane vs phone compact)
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(6.dp),
        ) {
            val isWide = maxWidth >= 800.dp

            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .weight(if (showBottomDock) 0.58f else 1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (showProjectPanel) {
                        FileTreePane(
                            projectName = project.name,
                            nodes = fileNodes,
                            expandedDirs = expandedDirs,
                            activeFile = activeTab?.file,
                            onToggleDir = { rel ->
                                expandedDirs = if (rel in expandedDirs) expandedDirs - rel else expandedDirs + rel
                            },
                            onOpenFile = { file ->
                                openFile(file)
                                if (!isWide) showProjectPanel = false
                            },
                            onCreateFile = { rel ->
                                val created = workspaceManager.createNewFile(project.rootDir, rel)
                                if (created != null) {
                                    treeVersion++
                                    openFile(created)
                                    statusMessage = "Creado: $rel"
                                } else {
                                    statusMessage = "No se pudo crear $rel"
                                }
                            },
                            onCreateFolder = { rel ->
                                val created = workspaceManager.createNewDirectory(project.rootDir, rel)
                                if (created != null) {
                                    expandedDirs = expandedDirs + rel
                                    treeVersion++
                                    statusMessage = "Carpeta creada: $rel"
                                }
                            },
                            onDeleteEntry = { target ->
                                workspaceManager.deleteEntry(target)
                                tabs = tabs.filterNot { it.file.absolutePath.startsWith(target.absolutePath) }
                                activeTabIndex = activeTabIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))
                                treeVersion++
                                statusMessage = "Eliminado: ${target.name}"
                            },
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(if (isWide) 240.dp else 205.dp),
                        )
                    }

                    if (showPreview && previewResult != null && !isWide) {
                        LayoutPreviewPane(
                            result = previewResult,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    } else {
                        CodeEditorPane(
                            tabs = tabs,
                            activeTabIndex = activeTabIndex,
                            onSelectTab = { activeTabIndex = it },
                            onCloseTab = { idx ->
                                val updated = tabs.toMutableList().apply { removeAt(idx) }
                                tabs = updated
                                activeTabIndex = activeTabIndex.coerceIn(0, (updated.size - 1).coerceAtLeast(0))
                            },
                            onContentChange = { newText ->
                                tabs.getOrNull(activeTabIndex)?.let { current ->
                                    tabs = tabs.toMutableList().also {
                                        it[activeTabIndex] = current.updateContent(newText)
                                    }
                                }
                            },
                            onUndo = {
                                tabs.getOrNull(activeTabIndex)?.let { current ->
                                    tabs = tabs.toMutableList().also { it[activeTabIndex] = current.undo() }
                                }
                            },
                            onRedo = {
                                tabs.getOrNull(activeTabIndex)?.let { current ->
                                    tabs = tabs.toMutableList().also { it[activeTabIndex] = current.redo() }
                                }
                            },
                            onSave = ::saveActiveTab,
                            onTogglePreview = { showPreview = !showPreview },
                            showPreviewButton = activeTab?.isPreviewable == true,
                            previewActive = showPreview,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        if (showPreview && previewResult != null && isWide) {
                            LayoutPreviewPane(
                                result = previewResult,
                                modifier = Modifier.width(330.dp).fillMaxHeight(),
                            )
                        }
                    }
                }

                if (showBottomDock) {
                    BottomToolPanels(
                        selectedTab = selectedToolTab,
                        onSelectTab = { tab ->
                            selectedToolTab = tab
                            if (tab == ToolTab.LOGCAT) {
                                scope.launch { logcatEntries = LogcatReader.readRecent() }
                            }
                        },
                        buildReport = buildReport,
                        apkBuildResult = apkBuildResult,
                        isBuildingApk = isBuildingApk,
                        onRunValidate = ::runValidation,
                        onBuildApk = ::runBuildApk,
                        onInstallApk = { apk ->
                            RemoteApkBuilder.installApk(context, apk).onFailure { e ->
                                Toast.makeText(context, "Error al instalar: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        },
                        onOpenDiagnosticFile = { file -> openFile(file) },
                        aiMessages = aiMessages,
                        isAiThinking = isAiThinking,
                        hasApiKey = hasApiKey,
                        onSendAiPrompt = ::sendAiPrompt,
                        onApplyAiActions = ::applyAiActions,
                        onOpenSettings = onOpenSettings,
                        logcatEntries = logcatEntries,
                        onRefreshLogcat = {
                            scope.launch { logcatEntries = LogcatReader.readRecent() }
                        },
                        shellHistory = shellHistory,
                        onRunCommand = { cmd ->
                            scope.launch {
                                val res = ShellRunner.execute(cmd, project.rootDir)
                                shellHistory = (shellHistory + res).takeLast(40)
                                treeVersion++
                            }
                        },
                        productInfo = productInfo,
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxWidth(),
                    )
                }
            }
        }

        // Bottom status bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.toolbarBg)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = statusMessage,
                color = palette.textSecondary,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "UTF-8 · ${productInfo.activeDeviceAbi} · ${activeTab?.extension?.uppercase() ?: "IDLE"}",
                color = palette.textMuted,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}

@Composable
private fun ToolbarPill(
    label: String,
    active: Boolean = false,
    accent: Color? = null,
    onClick: () -> Unit,
) {
    val palette = LocalIdePalette.current
    val bg = when {
        accent != null -> accent.copy(alpha = 0.22f)
        active -> palette.accentBlue.copy(alpha = 0.22f)
        else -> palette.islandBg
    }
    val fg = when {
        accent != null -> accent
        active -> palette.accentBlue
        else -> palette.textPrimary
    }
    val border = when {
        accent != null -> accent.copy(alpha = 0.65f)
        active -> palette.accentBlue
        else -> palette.border
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
    ) {
        Text(text = label, color = fg, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}
