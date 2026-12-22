package com.azul991354.androidstudiomobile.core

import android.content.Context
import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class WorkspaceProject(
    val name: String,
    val rootDir: File,
    val lastModified: Long,
    val fileCount: Int,
) {
    val defaultEntryFile: File?
        get() {
            val allFiles = rootDir.walkTopDown()
                .filter { it.isFile && !it.name.startsWith(".") }
                .toList()
            return allFiles.firstOrNull { it.name == "MainActivity.kt" }
                ?: allFiles.firstOrNull { it.name == "activity_main.xml" }
                ?: allFiles.firstOrNull { it.name == "AndroidManifest.xml" }
                ?: allFiles.firstOrNull()
        }
}

data class FileNode(
    val file: File,
    val relativePath: String,
    val depth: Int,
    val isDirectory: Boolean,
)

class WorkspaceManager(context: Context) {
    val projectsRoot: File = File(context.filesDir, "projects").apply { mkdirs() }

    fun ensureSampleProject() {
        if (listProjects().isEmpty()) {
            createProject(
                template = ProjectTemplates.all.first { !it.usesCompose },
                name = "MiPrimerApp",
                packageName = "com.ejemplo.miprimerapp",
                minSdk = 24,
            )
            // Layout XML de ejemplo para compilar APK al instante y probar el Preview visual
            val sampleXml = File(projectsRoot, "MiPrimerApp/app/src/main/res/layout/activity_main.xml")
            sampleXml.parentFile?.mkdirs()
            sampleXml.writeText(
                """
                <?xml version="1.0" encoding="utf-8"?>
                <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                    android:layout_width="match_parent"
                    android:layout_height="match_parent"
                    android:orientation="vertical"
                    android:padding="20dp"
                    android:background="#191A1C">

                    <TextView
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:text="Bienvenido a AndStudMobile"
                        android:textColor="#DDDFE4"
                        android:textSize="22sp" />

                    <TextView
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:padding="8dp"
                        android:text="@string/hello_message"
                        android:textColor="#B5B7BD"
                        android:textSize="14sp" />

                    <CardView
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:padding="12dp"
                        android:background="#26282C">
                        <TextView
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="Edita este XML y mira el Preview en vivo"
                            android:textColor="#6DB083" />
                    </CardView>

                    <Button
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:text="@string/action_start" />
                </LinearLayout>
                """.trimIndent() + "\n"
            )
        }
    }

    fun listProjects(): List<WorkspaceProject> {
        return projectsRoot.listFiles()
            ?.filter { it.isDirectory }
            ?.map { dir ->
                val count = dir.walkTopDown().count { it.isFile }
                WorkspaceProject(
                    name = dir.name,
                    rootDir = dir,
                    lastModified = dir.lastModified(),
                    fileCount = count,
                )
            }
            ?.sortedByDescending { it.lastModified }
            .orEmpty()
    }

    fun createProject(
        template: ProjectTemplate,
        name: String,
        packageName: String,
        minSdk: Int,
    ): WorkspaceProject {
        val sanitized = name.trim()
            .replace(Regex("[^a-zA-Z0-9_-]"), "")
            .ifBlank { "NewProject" }
        var target = File(projectsRoot, sanitized)
        var counter = 2
        while (target.exists()) {
            target = File(projectsRoot, "${sanitized}_$counter")
            counter++
        }
        target.mkdirs()

        val files = ProjectTemplates.generateFiles(template, target.name, packageName, minSdk)
        files.forEach { (relPath, content) ->
            val file = File(target, relPath)
            file.parentFile?.mkdirs()
            file.writeText(content)
        }

        return WorkspaceProject(
            name = target.name,
            rootDir = target,
            lastModified = target.lastModified(),
            fileCount = files.size,
        )
    }

    fun deleteProject(project: WorkspaceProject): Boolean {
        return project.rootDir.deleteRecursively()
    }

    fun listFileTree(
        root: File,
        expandedDirs: Set<String>,
        androidCompactView: Boolean = false,
    ): List<FileNode> {
        val result = mutableListOf<FileNode>()
        fun walk(dir: File, depth: Int) {
            val children = dir.listFiles()
                ?.filter { !it.name.startsWith(".") }
                ?.sortedWith(compareBy<File>({ !it.isDirectory }, { it.name.lowercase() }))
                .orEmpty()
            for (child in children) {
                val rel = child.relativeTo(root).path
                if (androidCompactView && rel == "gradle.properties") continue
                result.add(
                    FileNode(
                        file = child,
                        relativePath = rel,
                        depth = depth,
                        isDirectory = child.isDirectory,
                    )
                )
                if (child.isDirectory && rel in expandedDirs) {
                    walk(child, depth + 1)
                }
            }
        }
        walk(root, 0)
        return result
    }

    fun readFile(file: File): String {
        return if (file.exists() && file.isFile) file.readText() else ""
    }

    fun writeFile(file: File, content: String) {
        file.parentFile?.mkdirs()
        file.writeText(content)
    }

    fun createNewFile(parentDir: File, fileName: String): File? {
        val clean = fileName.trim().removePrefix("/")
        if (clean.isBlank()) return null
        val target = File(parentDir, clean)
        if (target.exists()) return null
        target.parentFile?.mkdirs()
        target.createNewFile()
        if (target.extension.lowercase() == "kt") {
            val className = target.nameWithoutExtension
            target.writeText("package com.example.app\n\nclass $className {\n}\n")
        } else if (target.extension.lowercase() == "xml") {
            target.writeText(
                """
                <?xml version="1.0" encoding="utf-8"?>
                <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                    android:layout_width="match_parent"
                    android:layout_height="match_parent"
                    android:orientation="vertical"
                    android:padding="16dp">
                </LinearLayout>
                """.trimIndent() + "\n"
            )
        }
        return target
    }

    fun createNewDirectory(parentDir: File, dirName: String): File? {
        val clean = dirName.trim().removePrefix("/")
        if (clean.isBlank()) return null
        val target = File(parentDir, clean)
        if (target.exists()) return null
        return if (target.mkdirs()) target else null
    }

    fun deleteEntry(file: File): Boolean = file.deleteRecursively()

    fun exportProjectZip(project: WorkspaceProject, output: OutputStream) {
        ZipOutputStream(output.buffered()).use { zip ->
            project.rootDir.walkTopDown()
                .filter { it.isFile }
                .forEach { file ->
                    val entryName = "${project.name}/${file.relativeTo(project.rootDir).path}"
                    zip.putNextEntry(ZipEntry(entryName))
                    file.inputStream().use { input -> input.copyTo(zip) }
                    zip.closeEntry()
                }
        }
    }

    fun loadStringResources(projectRoot: File): Map<String, String> {
        val stringsFile = File(projectRoot, "app/src/main/res/values/strings.xml")
        if (!stringsFile.exists()) return emptyMap()
        val text = runCatching { stringsFile.readText() }.getOrDefault("")
        val regex = Regex("""<string\s+name="([^"]+)">([^<]*)</string>""")
        return regex.findAll(text).associate { it.groupValues[1] to it.groupValues[2] }
    }

    fun loadColorResources(projectRoot: File): Map<String, String> {
        val colorsFile = File(projectRoot, "app/src/main/res/values/colors.xml")
        if (!colorsFile.exists()) return emptyMap()
        val text = runCatching { colorsFile.readText() }.getOrDefault("")
        val regex = Regex("""<color\s+name="([^"]+)">([^<]*)</color>""")
        return regex.findAll(text).associate { it.groupValues[1] to it.groupValues[2].trim() }
    }
}
