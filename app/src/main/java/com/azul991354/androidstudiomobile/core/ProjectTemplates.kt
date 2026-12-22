package com.azul991354.androidstudiomobile.core

import androidx.annotation.DrawableRes
import com.azul991354.androidstudiomobile.R

data class ProjectTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val usesCompose: Boolean,
    @param:DrawableRes val previewRes: Int,
)

object ProjectTemplates {
    val all: List<ProjectTemplate> = listOf(
        ProjectTemplate(
            id = "empty_activity",
            title = "Empty Activity",
            subtitle = "Jetpack Compose + Material 3",
            usesCompose = true,
            previewRes = R.drawable.tpl_empty_activity,
        ),
        ProjectTemplate(
            id = "basic_material3",
            title = "Basic Views Activity",
            subtitle = "XML Layout + Material 3",
            usesCompose = false,
            previewRes = R.drawable.tpl_basic_material3,
        ),
        ProjectTemplate(
            id = "bottom_nav",
            title = "Bottom Navigation Views",
            subtitle = "XML + Barra inferior",
            usesCompose = false,
            previewRes = R.drawable.tpl_bottom_nav,
        ),
        ProjectTemplate(
            id = "nav_drawer",
            title = "Navigation Drawer Views",
            subtitle = "XML + Menú lateral",
            usesCompose = false,
            previewRes = R.drawable.tpl_nav_drawer,
        ),
        ProjectTemplate(
            id = "scrolling",
            title = "Scrolling Views Activity",
            subtitle = "XML + Lista desplazable",
            usesCompose = false,
            previewRes = R.drawable.tpl_scrolling,
        ),
        ProjectTemplate(
            id = "settings",
            title = "Settings Views Activity",
            subtitle = "XML + Pantalla de ajustes",
            usesCompose = false,
            previewRes = R.drawable.tpl_settings,
        ),
    )

    fun generateFiles(
        template: ProjectTemplate,
        projectName: String,
        packageName: String,
        minSdk: Int,
    ): Map<String, String> {
        val pkgPath = packageName.replace('.', '/')
        val safeName = projectName.trim().ifBlank { "MyAndroidApp" }
        val files = linkedMapOf<String, String>()

        files["settings.gradle.kts"] = """
            pluginManagement {
                repositories {
                    google()
                    mavenCentral()
                    gradlePluginPortal()
                }
            }
            dependencyResolutionManagement {
                repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
                repositories {
                    google()
                    mavenCentral()
                }
            }
            rootProject.name = "$safeName"
            include(":app")
        """.trimIndent() + "\n"

        files["build.gradle.kts"] = """
            plugins {
                id("com.android.application") version "8.9.0" apply false
                id("org.jetbrains.kotlin.android") version "2.1.20" apply false
                ${if (template.usesCompose) """id("org.jetbrains.kotlin.plugin.compose") version "2.1.20" apply false""" else ""}
            }
        """.trimIndent() + "\n"

        files["gradle.properties"] = """
            org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
            android.useAndroidX=true
            kotlin.code.style=official
        """.trimIndent() + "\n"

        files["app/build.gradle.kts"] = """
            plugins {
                id("com.android.application")
                id("org.jetbrains.kotlin.android")
                ${if (template.usesCompose) """id("org.jetbrains.kotlin.plugin.compose")""" else ""}
            }

            android {
                namespace = "$packageName"
                compileSdk = 35

                defaultConfig {
                    applicationId = "$packageName"
                    minSdk = $minSdk
                    targetSdk = 35
                    versionCode = 1
                    versionName = "1.0"
                }

                buildFeatures {
                    compose = ${template.usesCompose}
                }
            }

            dependencies {
                implementation("androidx.core:core-ktx:1.15.0")
                implementation("androidx.appcompat:appcompat:1.7.0")
                ${if (template.usesCompose) {
            """implementation(platform("androidx.compose:compose-bom:2025.02.00"))
                implementation("androidx.activity:activity-compose:1.10.1")
                implementation("androidx.compose.material3:material3")"""
        } else {
            """implementation("com.google.android.material:material:1.12.0")"""
        }}
            }
        """.trimIndent() + "\n"

        files["app/src/main/AndroidManifest.xml"] = """
            <?xml version="1.0" encoding="utf-8"?>
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">

                <application
                    android:allowBackup="true"
                    android:label="@string/app_name"
                    android:supportsRtl="true"
                    android:theme="@style/Theme.App">
                    <activity
                        android:name=".MainActivity"
                        android:exported="true">
                        <intent-filter>
                            <action android:name="android.intent.action.MAIN" />
                            <category android:name="android.intent.category.LAUNCHER" />
                        </intent-filter>
                    </activity>
                </application>
            </manifest>
        """.trimIndent() + "\n"

        files["app/src/main/res/values/strings.xml"] = """
            <?xml version="1.0" encoding="utf-8"?>
            <resources>
                <string name="app_name">$safeName</string>
                <string name="hello_message">Hola desde Android Studio Mobile</string>
                <string name="action_start">Continuar</string>
            </resources>
        """.trimIndent() + "\n"

        files["app/src/main/res/values/colors.xml"] = """
            <?xml version="1.0" encoding="utf-8"?>
            <resources>
                <color name="primary">#538AF9</color>
                <color name="accent">#4E9D6C</color>
                <color name="surface_dark">#212326</color>
            </resources>
        """.trimIndent() + "\n"

        files["app/src/main/res/values/themes.xml"] = """
            <?xml version="1.0" encoding="utf-8"?>
            <resources>
                <style name="Theme.App" parent="android:Theme.Material.NoActionBar" />
            </resources>
        """.trimIndent() + "\n"

        if (template.usesCompose) {
            files["app/src/main/java/$pkgPath/MainActivity.kt"] = """
                package $packageName

                import android.os.Bundle
                import androidx.activity.ComponentActivity
                import androidx.activity.compose.setContent
                import androidx.compose.foundation.layout.Column
                import androidx.compose.foundation.layout.Spacer
                import androidx.compose.foundation.layout.fillMaxSize
                import androidx.compose.foundation.layout.height
                import androidx.compose.foundation.layout.padding
                import androidx.compose.material3.Button
                import androidx.compose.material3.Card
                import androidx.compose.material3.Text
                import androidx.compose.runtime.Composable
                import androidx.compose.ui.Modifier
                import androidx.compose.ui.tooling.preview.Preview
                import androidx.compose.ui.unit.dp

                class MainActivity : ComponentActivity() {
                    override fun onCreate(savedInstanceState: Bundle?) {
                        super.onCreate(savedInstanceState)
                        setContent {
                            AppScreen()
                        }
                    }
                }

                @Preview
                @Composable
                fun AppScreen() {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp)
                    ) {
                        Text("$safeName")
                        Spacer(modifier = Modifier.height(12.dp))
                        Card {
                            Text("Proyecto Compose creado en AndStudMobile")
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { /* TODO */ }) {
                            Text("Ejecutar acción")
                        }
                    }
                }
            """.trimIndent() + "\n"
        } else {
            files["app/src/main/java/$pkgPath/MainActivity.kt"] = """
                package $packageName

                import android.app.Activity
                import android.os.Bundle

                class MainActivity : Activity() {
                    override fun onCreate(savedInstanceState: Bundle?) {
                        super.onCreate(savedInstanceState)
                        setContentView(R.layout.activity_main)
                    }
                }
            """.trimIndent() + "\n"

            files["app/src/main/res/layout/activity_main.xml"] = buildXmlLayout(template.id, safeName)
        }

        files["README.md"] = """
            # $safeName

            Proyecto generado con **Android Studio Mobile** (port nativo Android).
            - Plantilla: ${template.title}
            - Paquete: `$packageName`
            - minSdk: $minSdk

            Puedes editar el código, previsualizar el diseño XML/Compose, validar recursos y exportar el proyecto en ZIP.
        """.trimIndent() + "\n"

        return files
    }

    private fun buildXmlLayout(templateId: String, safeName: String): String {
        return when (templateId) {
            "bottom_nav" -> """
                <?xml version="1.0" encoding="utf-8"?>
                <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                    android:layout_width="match_parent"
                    android:layout_height="match_parent"
                    android:orientation="vertical"
                    android:background="#191A1C">

                    <TextView
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:padding="16dp"
                        android:text="$safeName"
                        android:textColor="#DDDFE4"
                        android:textSize="20sp"
                        android:background="#26282C" />

                    <FrameLayout
                        android:layout_width="match_parent"
                        android:layout_height="0dp"
                        android:layout_weight="1"
                        android:padding="20dp">
                        <TextView
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="@string/hello_message"
                            android:textColor="#B5B7BD"
                            android:textSize="15sp" />
                    </FrameLayout>

                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:orientation="horizontal"
                        android:padding="12dp"
                        android:background="#212326">
                        <Button
                            android:layout_width="0dp"
                            android:layout_height="wrap_content"
                            android:layout_weight="1"
                            android:text="Inicio" />
                        <Button
                            android:layout_width="0dp"
                            android:layout_height="wrap_content"
                            android:layout_weight="1"
                            android:text="Panel" />
                        <Button
                            android:layout_width="0dp"
                            android:layout_height="wrap_content"
                            android:layout_weight="1"
                            android:text="Avisos" />
                    </LinearLayout>
                </LinearLayout>
            """.trimIndent() + "\n"

            "settings" -> """
                <?xml version="1.0" encoding="utf-8"?>
                <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                    android:layout_width="match_parent"
                    android:layout_height="match_parent"
                    android:orientation="vertical"
                    android:padding="16dp"
                    android:background="#191A1C">

                    <TextView
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:text="Configuración — $safeName"
                        android:textColor="#DDDFE4"
                        android:textSize="20sp" />

                    <Switch
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:padding="12dp"
                        android:text="Modo oscuro Islands" />

                    <Switch
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:padding="12dp"
                        android:text="Guardado automático" />

                    <EditText
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:hint="Servidor Gradle remoto (opcional)" />
                </LinearLayout>
            """.trimIndent() + "\n"

            "scrolling" -> """
                <?xml version="1.0" encoding="utf-8"?>
                <ScrollView xmlns:android="http://schemas.android.com/apk/res/android"
                    android:layout_width="match_parent"
                    android:layout_height="match_parent"
                    android:background="#191A1C">

                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:orientation="vertical"
                        android:padding="16dp">

                        <TextView
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:text="$safeName"
                            android:textColor="#DDDFE4"
                            android:textSize="22sp"
                            android:padding="8dp" />

                        <CardView
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:padding="14dp"
                            android:background="#26282C">
                            <TextView
                                android:layout_width="match_parent"
                                android:layout_height="wrap_content"
                                android:text="Tarjeta 1 — Vista desplazable nativa"
                                android:textColor="#DDDFE4" />
                        </CardView>

                        <CardView
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:padding="14dp"
                            android:background="#26282C">
                            <TextView
                                android:layout_width="match_parent"
                                android:layout_height="wrap_content"
                                android:text="Tarjeta 2 — Edita este XML y mira el cambio en vivo"
                                android:textColor="#B5B7BD" />
                        </CardView>

                        <Button
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:text="@string/action_start" />
                    </LinearLayout>
                </ScrollView>
            """.trimIndent() + "\n"

            else -> """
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
                        android:text="$safeName"
                        android:textColor="#DDDFE4"
                        android:textSize="22sp" />

                    <TextView
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:padding="8dp"
                        android:text="@string/hello_message"
                        android:textColor="#B5B7BD"
                        android:textSize="14sp" />

                    <EditText
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:hint="Escribe tu texto aquí" />

                    <Button
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="@string/action_start" />
                </LinearLayout>
            """.trimIndent() + "\n"
        }
    }
}
