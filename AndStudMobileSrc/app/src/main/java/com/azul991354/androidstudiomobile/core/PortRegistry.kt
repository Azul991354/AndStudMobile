package com.azul991354.androidstudiomobile.core

enum class PortStatus(val label: String) {
    PORTED_DIRECT("Portado directo"),
    EQUIVALENT_NATIVE("Equivalente nativo"),
    HYBRID("Híbrido / Bridge"),
}

data class PortMappingEntry(
    val originalComponent: String,
    val originalDetail: String,
    val androidEquivalent: String,
    val status: PortStatus,
)

object PortRegistry {
    val entries: List<PortMappingEntry> = listOf(
        PortMappingEntry(
            originalComponent = "product-info.json & studio.png",
            originalDetail = "Metadatos e icono oficial de Android Studio 2026.2.2",
            androidEquivalent = "Assets extraídos directamente en app/src/main/assets/original y res/drawable-nodpi",
            status = PortStatus.PORTED_DIRECT,
        ),
        PortMappingEntry(
            originalComponent = "ManyIslandsDark / Light & LogcatColorSchemeDarcula.xml",
            originalDetail = "Esquemas de color desde intellij.platform.ide.impl.jar y android.jar",
            androidEquivalent = "Paleta IslandsColors / IslandsDarkPalette / IslandsLightPalette en Jetpack Compose",
            status = PortStatus.PORTED_DIRECT,
        ),
        PortMappingEntry(
            originalComponent = "wizard-template.jar (miniaturas)",
            originalDetail = "Vistas previas de plantillas (Empty, Material 3, Bottom Nav, Drawer, Scroll, Settings)",
            androidEquivalent = "NewProjectDialog con vistas previas reales y generador Kotlin/XML/Gradle en el móvil",
            status = PortStatus.PORTED_DIRECT,
        ),
        PortMappingEntry(
            originalComponent = "jbr/ (JetBrains Runtime Java 25 x86-64)",
            originalDetail = "JVM de escritorio glibc x86-64 incompatible con Android",
            androidEquivalent = "Android ART Runtime (DEX) compilado para arm64-v8a y x86_64",
            status = PortStatus.EQUIVALENT_NATIVE,
        ),
        PortMappingEntry(
            originalComponent = "Swing / AWT / Skiko / Jewel",
            originalDetail = "Toolkits gráficos de escritorio (X11/Wayland)",
            androidEquivalent = "Interfaz táctil nativa en Jetpack Compose + Material 3",
            status = PortStatus.EQUIVALENT_NATIVE,
        ),
        PortMappingEntry(
            originalComponent = "bin/fsnotifier (ELF x86-64)",
            originalDetail = "Observador de archivos nativo Linux x86-64",
            androidEquivalent = "WorkspaceWatcher basado en android.os.FileObserver + coroutines",
            status = PortStatus.EQUIVALENT_NATIVE,
        ),
        PortMappingEntry(
            originalComponent = "IntelliJ Editor / fleet.andel",
            originalDetail = "Motor de editor de escritorio",
            androidEquivalent = "CodeEditorPane con resaltado Kotlin/Java/XML/Gradle/JSON, números de línea, Undo/Redo, Buscar/Reemplazar y barra de símbolos",
            status = PortStatus.EQUIVALENT_NATIVE,
        ),
        PortMappingEntry(
            originalComponent = "design-tools (layoutlib_jni.so x86-64)",
            originalDetail = "Motor de renderizado XML/Compose para Linux x86-64",
            androidEquivalent = "LayoutPreviewParser + LayoutPreviewPane renderizando XML y bloques Compose en vivo dentro de un marco de teléfono",
            status = PortStatus.EQUIVALENT_NATIVE,
        ),
        PortMappingEntry(
            originalComponent = "plugins/terminal (jediterm + pty x86-64)",
            originalDetail = "Emulador de terminal Swing",
            androidEquivalent = "ShellRunner ejecutando comandos reales /system/bin/sh dentro de la carpeta del proyecto",
            status = PortStatus.EQUIVALENT_NATIVE,
        ),
        PortMappingEntry(
            originalComponent = "Logcat Tool Window",
            originalDetail = "Cliente ADB de escritorio",
            androidEquivalent = "LogcatReader leyendo logcat en tiempo real con filtros y colores Darcula exactos",
            status = PortStatus.EQUIVALENT_NATIVE,
        ),
        PortMappingEntry(
            originalComponent = "plugins/gradle-plugin & Build Daemon",
            originalDetail = "Daemon Gradle + javac/kotlinc x86-64 (>2 GB RAM)",
            androidEquivalent = "ProjectValidator (revisa Manifest, XML, llaves y @string/@color) + exportador ZIP listo para compilar en PC/CI/Termux",
            status = PortStatus.HYBRID,
        ),
    )
}
