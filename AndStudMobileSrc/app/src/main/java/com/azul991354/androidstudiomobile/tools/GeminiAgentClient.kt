package com.azul991354.androidstudiomobile.tools

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AiFileAction(
    val path: String,
    val content: String,
    val summary: String,
)

data class AiChatMessage(
    val isUser: Boolean,
    val text: String,
    val actions: List<AiFileAction> = emptyList(),
    val applied: Boolean = false,
)

/**
 * Agente IA estilo Gemini en Android Studio.
 * Usa la API REST oficial de Google AI Studio (Gemini) con la clave API configurada por el usuario.
 * Permite crear y modificar archivos reales del proyecto abierto a partir del contexto del workspace.
 */
object GeminiAgentClient {

    private val systemPrompt = """
        Eres el asistente agente IA integrado en Android Studio Mobile (AndStudMobile).
        Responde en español de forma clara y concisa.
        Cuando el usuario te pida crear, editar o arreglar código en el proyecto Android,
        incluye AL FINAL de tu respuesta UN bloque JSON delimitado exactamente así:
        ```andstud_actions
        {
          "actions": [
            {
              "path": "app/src/main/java/.../Archivo.kt",
              "summary": "Qué cambia en una línea",
              "content": "contenido COMPLETO del archivo"
            }
          ]
        }
        ```
        Si el usuario solo pregunta algo conceptual y no pide cambios de archivo, NO incluyas el bloque andstud_actions.
        Usa código Android limpio y compatible con proyectos Java/Kotlin + XML estándar (minSdk 24)
        cuando el proyecto no tenga Compose, o Jetpack Compose si el proyecto ya lo usa.
    """.trimIndent()

    suspend fun ask(
        apiKey: String,
        model: String,
        userPrompt: String,
        projectName: String,
        fileTreeSummary: String,
        activeFilePath: String?,
        activeFileContent: String?,
        lastBuildLog: String?,
        history: List<AiChatMessage>,
    ): Result<AiChatMessage> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("Configura tu clave API de Gemini en ⚙ Ajustes (obtén una en aistudio.google.com/apikey).")
            )
        }
        runCatching {
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 60_000
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }

            val contextBlock = buildString {
                appendLine("Proyecto abierto: $projectName")
                appendLine("Archivos:\n$fileTreeSummary")
                if (!activeFilePath.isNullOrBlank()) {
                    appendLine("\nArchivo activo: $activeFilePath")
                    appendLine("```")
                    appendLine(activeFileContent.orEmpty().take(4500))
                    appendLine("```")
                }
                if (!lastBuildLog.isNullOrBlank()) {
                    appendLine("\nÚltimo log de compilación/validación:")
                    appendLine(lastBuildLog.take(1500))
                }
                appendLine("\nSolicitud del usuario:\n$userPrompt")
            }

            val contents = JSONArray()
            history.takeLast(6).forEach { msg ->
                contents.put(
                    JSONObject().apply {
                        put("role", if (msg.isUser) "user" else "model")
                        put("parts", JSONArray().put(JSONObject().put("text", msg.text.take(2000))))
                    }
                )
            }
            contents.put(
                JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", contextBlock)))
                }
            )

            val payload = JSONObject().apply {
                put(
                    "system_instruction",
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))),
                )
                put("contents", contents)
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("temperature", 0.3)
                        put("maxOutputTokens", 4096)
                    },
                )
            }

            conn.outputStream.bufferedWriter().use { it.write(payload.toString()) }
            val code = conn.responseCode
            val rawResponse = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            conn.disconnect()

            if (code !in 200..299) {
                val errMsg = runCatching {
                    JSONObject(rawResponse).optJSONObject("error")?.optString("message")
                }.getOrNull() ?: rawResponse.take(300)
                error("Error Gemini (HTTP $code): $errMsg")
            }

            val responseJson = JSONObject(rawResponse)
            val text = responseJson
                .optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                .orEmpty()

            parseAgentResponse(text)
        }
    }

    private fun parseAgentResponse(rawText: String): AiChatMessage {
        val actionRegex = Regex("""```andstud_actions\s*([\s\S]*?)\s*```""")
        val match = actionRegex.find(rawText)
        val cleanText = actionRegex.replace(rawText, "").trim()
        val actions = mutableListOf<AiFileAction>()

        if (match != null) {
            runCatching {
                val json = JSONObject(match.groupValues[1])
                val arr = json.optJSONArray("actions")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val path = obj.optString("path").trim().removePrefix("/")
                        val content = obj.optString("content")
                        val summary = obj.optString("summary", "Actualizar $path")
                        if (path.isNotBlank() && content.isNotBlank()) {
                            actions.add(AiFileAction(path = path, content = content, summary = summary))
                        }
                    }
                }
            }
        }

        return AiChatMessage(
            isUser = false,
            text = cleanText.ifBlank { if (actions.isNotEmpty()) "Propongo estos cambios en tu proyecto:" else "Sin respuesta." },
            actions = actions,
        )
    }
}
