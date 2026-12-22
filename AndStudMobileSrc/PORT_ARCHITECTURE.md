# AndStudMobile — Arquitectura del Port Nativo

Proyecto Android nativo basado en los recursos y diseño de **Android Studio `AI-262.10968.63.2622.17032966` (`AndroidStudio2026.2.2`)** ubicado en `/home/kenny/AndStudMobile/original` (sin modificar `original/`).

- **Application ID:** `com.azul991354.androidstudiomobile`
- **ABIs objetivo:** `arm64-v8a` y `x86_64`
- **UI:** Jetpack Compose + Material 3 (paletas **Islands Dark** e **Islands Light** extraídas de `original/lib/intellij.platform.ide.impl.jar`)

## Qué se portó directamente desde `original/`
Ejecuta `python3 scripts/extract_original_assets.py` para regenerar los assets:
- `product-info.json` → `app/src/main/assets/original/product_metadata.json`
- `bin/studio.png` → `app/src/main/res/drawable-nodpi/ic_studio_logo.png`
- `ManyIslandsDark.theme.json` y `ManyIslandsLight.theme.json` → `app/src/main/assets/original/theme_islands_*.json`
- `colorSchemes/LogcatColorSchemeDarcula.xml` → `app/src/main/assets/original/logcat_darcula.xml`
- Miniaturas de `plugins/android/lib/wizard-template.jar` → `app/src/main/res/drawable-nodpi/tpl_*.png`

## Equivalentes nativos para lo que no corre en Android
| Componente original (`original/`) | Equivalente en `AndStudMobile` |
|---|---|
| `jbr/` (OpenJDK 25 x86-64 glibc) | Android ART Runtime (DEX) en `arm64-v8a` + `x86_64` |
| Swing / AWT / Skiko / Jewel | Jetpack Compose + Material 3 táctil/responsivo (móvil y tablet) |
| `bin/fsnotifier` (ELF x86-64) | `WorkspaceWatcher` (`android.os.FileObserver`) |
| IntelliJ Editor / `fleet.andel` | `CodeEditorPane` + `SyntaxHighlighter` (KT, Java, KTS, XML, JSON, properties) |
| `design-tools` (`layoutlib_jni.so` x86-64) | `LayoutPreviewParser` + `LayoutPreviewPane` (XML y Compose `@Preview` en vivo) |
| `plugins/terminal` (`jediterm` + pty) | `ShellRunner` (`/system/bin/sh` en la carpeta del proyecto) |
| Logcat Desktop | `LogcatReader` (colores exactos Darcula + filtros) |
| Gradle Build Daemon (x86-64) | `ProjectValidator` (XML, Manifest, llaves/paréntesis, `@string`/`@color`) + exportador `.zip` vía SAF |

## Compilar
```bash
cd /home/kenny/AndStudMobile
JAVA_HOME=/home/kenny/android-studio/jbr ./gradlew assembleDebug
```
El APK quedará en `app/build/outputs/apk/debug/app-debug.apk`.
