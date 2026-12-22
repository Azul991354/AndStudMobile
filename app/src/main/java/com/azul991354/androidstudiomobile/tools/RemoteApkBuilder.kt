package com.azul991354.androidstudiomobile.tools

import android.content.Context
import android.content.Intent
import android.util.Base64
import androidx.core.content.FileProvider
import com.azul991354.androidstudiomobile.core.WorkspaceManager
import com.azul991354.androidstudiomobile.core.WorkspaceProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class ApkBuildResult(
    val ok: Boolean,
    val log: String,
    val apkFile: File? = null,
    val apkSizeBytes: Int = 0,
    val durationMs: Long = 0,
)

/**
 * Cliente real de compilación APK que envía el proyecto empaquetado en ZIP
 * al servidor PC (scripts/build_server.py), recibe el APK firmado real,
 * lo guarda en filesDir/builds/ y permite instalarlo via FileProvider.
 */
object RemoteApkBuilder {

    suspend fun checkHealth(serverUrl: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL("${serverUrl.trimEnd('/')}/health").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4000
                readTimeout = 4000
            }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            conn.disconnect()
            if (code in 200..299) {
                val json = JSONObject(body)
                val bt = json.optString("buildTools", "?")
                val plat = json.optString("platform", "?")
                val kt = if (json.optBoolean("hasKotlinc")) "kotlinc OK" else "sin kotlinc"
                true to "Conectado · Build-Tools $bt · $plat · $kt"
            } else {
                false to "Servidor respondió HTTP $code"
            }
        }.getOrElse { e ->
            false to "Sin conexión con $serverUrl (${e.message})"
        }
    }

    suspend fun buildApk(
        context: Context,
        project: WorkspaceProject,
        workspaceManager: WorkspaceManager,
        serverUrl: String,
    ): ApkBuildResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        runCatching {
            val zipOut = ByteArrayOutputStream()
            workspaceManager.exportProjectZip(project, zipOut)
            val zipBytes = zipOut.toByteArray()

            val url = URL("${serverUrl.trimEnd('/')}/build")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 240_000
                setRequestProperty("Content-Type", "application/zip")
                setFixedLengthStreamingMode(zipBytes.size)
            }
            conn.outputStream.use { it.write(zipBytes) }

            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            conn.disconnect()

            val json = JSONObject(body)
            val ok = json.optBoolean("ok", false) && code in 200..299
            val log = json.optString("log", body.ifBlank { "HTTP $code" })
            val durationMs = json.optLong("durationMs", System.currentTimeMillis() - start)

            if (!ok) {
                return@withContext ApkBuildResult(
                    ok = false,
                    log = log,
                    durationMs = durationMs,
                )
            }

            val apkBase64 = json.optString("apkBase64", "")
            if (apkBase64.isBlank()) {
                return@withContext ApkBuildResult(
                    ok = false,
                    log = "$log\nError: respuesta sin datos APK.",
                    durationMs = durationMs,
                )
            }

            val apkBytes = Base64.decode(apkBase64, Base64.DEFAULT)
            val buildsDir = File(context.filesDir, "builds").apply { mkdirs() }
            val apkName = json.optString("apkFileName", "${project.name}-debug.apk")
            val outFile = File(buildsDir, apkName)
            outFile.writeBytes(apkBytes)

            ApkBuildResult(
                ok = true,
                log = log,
                apkFile = outFile,
                apkSizeBytes = apkBytes.size,
                durationMs = durationMs,
            )
        }.getOrElse { e ->
            ApkBuildResult(
                ok = false,
                log = buildString {
                    appendLine("No se pudo conectar al servidor de compilación ($serverUrl).")
                    appendLine("Detalle: ${e.message}")
                    appendLine()
                    appendLine("Cómo activarlo en tu PC:")
                    appendLine("  python3 /home/kenny/AndStudMobile/scripts/build_server.py")
                    appendLine("Si usas cable USB:")
                    appendLine("  adb reverse tcp:8787 tcp:8787")
                    appendLine("O pon la IP Wi-Fi de tu PC (ej. http://192.168.100.32:8787) en Ajustes.")
                },
                durationMs = System.currentTimeMillis() - start,
            )
        }
    }

    fun installApk(context: Context, apkFile: File): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
