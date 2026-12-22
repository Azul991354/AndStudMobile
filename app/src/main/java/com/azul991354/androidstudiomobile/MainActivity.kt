package com.azul991354.androidstudiomobile

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.azul991354.androidstudiomobile.core.AppPreferences
import com.azul991354.androidstudiomobile.core.OriginalMetadataLoader
import com.azul991354.androidstudiomobile.core.WorkspaceManager
import com.azul991354.androidstudiomobile.core.WorkspaceProject
import com.azul991354.androidstudiomobile.ui.screens.IdeWorkspaceScreen
import com.azul991354.androidstudiomobile.ui.screens.NewProjectDialog
import com.azul991354.androidstudiomobile.ui.screens.SettingsDialog
import com.azul991354.androidstudiomobile.ui.screens.WelcomeScreen
import com.azul991354.androidstudiomobile.ui.theme.AndStudMobileTheme

class MainActivity : ComponentActivity() {

    private lateinit var workspaceManager: WorkspaceManager
    private lateinit var appPreferences: AppPreferences
    private var pendingExportProject: WorkspaceProject? = null

    private val exportZipLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val project = pendingExportProject ?: return@registerForActivityResult
        if (uri == null) return@registerForActivityResult
        runCatching {
            contentResolver.openOutputStream(uri)?.use { out ->
                workspaceManager.exportProjectZip(project, out)
            } ?: error("No se pudo abrir destino de archivo")
        }.onSuccess {
            Toast.makeText(this, "Proyecto ${project.name}.zip exportado", Toast.LENGTH_SHORT).show()
        }.onFailure { e ->
            Toast.makeText(this, "Error al exportar: ${e.message}", Toast.LENGTH_LONG).show()
        }
        pendingExportProject = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        workspaceManager = WorkspaceManager(this)
        workspaceManager.ensureSampleProject()
        appPreferences = AppPreferences(this)
        val productInfo = OriginalMetadataLoader.load(this)

        setContent {
            var isDarkTheme by remember { mutableStateOf(appPreferences.isDarkTheme) }
            var projects by remember { mutableStateOf(workspaceManager.listProjects()) }
            var activeProject by remember { mutableStateOf<WorkspaceProject?>(null) }
            var showNewProjectDialog by remember { mutableStateOf(false) }
            var showSettingsDialog by remember { mutableStateOf(false) }
            var settingsVersion by remember { mutableIntStateOf(0) }

            AndStudMobileTheme(darkTheme = isDarkTheme) {
                val toggleTheme = {
                    isDarkTheme = !isDarkTheme
                    appPreferences.isDarkTheme = isDarkTheme
                }

                val current = activeProject
                if (current == null) {
                    WelcomeScreen(
                        productInfo = productInfo,
                        projects = projects,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = toggleTheme,
                        onOpenProject = { activeProject = it },
                        onNewProjectClick = { showNewProjectDialog = true },
                        onDeleteProject = { proj ->
                            workspaceManager.deleteProject(proj)
                            projects = workspaceManager.listProjects()
                        },
                        onOpenSettings = { showSettingsDialog = true },
                    )
                } else {
                    IdeWorkspaceScreen(
                        project = current,
                        workspaceManager = workspaceManager,
                        productInfo = productInfo,
                        prefs = appPreferences,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = toggleTheme,
                        onBackToWelcome = {
                            projects = workspaceManager.listProjects()
                            activeProject = null
                        },
                        onExportZip = { proj ->
                            pendingExportProject = proj
                            exportZipLauncher.launch("${proj.name}.zip")
                        },
                        onOpenSettings = { showSettingsDialog = true },
                        settingsVersion = settingsVersion,
                    )
                }

                if (showNewProjectDialog) {
                    NewProjectDialog(
                        onDismiss = { showNewProjectDialog = false },
                        onCreate = { tpl, name, pkg, minSdk ->
                            val created = workspaceManager.createProject(tpl, name, pkg, minSdk)
                            projects = workspaceManager.listProjects()
                            showNewProjectDialog = false
                            activeProject = created
                        },
                    )
                }

                if (showSettingsDialog) {
                    SettingsDialog(
                        prefs = appPreferences,
                        onDismiss = { showSettingsDialog = false },
                        onSaved = { settingsVersion++ },
                    )
                }
            }
        }
    }
}
