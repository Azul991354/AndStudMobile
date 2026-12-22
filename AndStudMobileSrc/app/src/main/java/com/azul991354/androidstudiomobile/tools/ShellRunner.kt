package com.azul991354.androidstudiomobile.tools

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class ShellOutput(
    val command: String,
    val output: String,
    val exitCode: Int,
)

/**
 * Equivalente nativo Android de `plugins/terminal` (jediterm + pty x86-64).
 * Ejecuta comandos reales de shell `/system/bin/sh` en la carpeta del proyecto abierto.
 */
object ShellRunner {
    suspend fun execute(command: String, workingDir: File): ShellOutput =
        withContext(Dispatchers.IO) {
            val trimmed = command.trim()
            if (trimmed.isEmpty()) return@withContext ShellOutput("", "", 0)

            runCatching {
                val process = ProcessBuilder("/system/bin/sh", "-c", trimmed)
                    .directory(workingDir)
                    .redirectErrorStream(true)
                    .start()
                val text = process.inputStream.bufferedReader().use { it.readText() }
                val code = process.waitFor()
                ShellOutput(
                    command = trimmed,
                    output = text.trimEnd().take(12_000),
                    exitCode = code,
                )
            }.getOrElse { e ->
                ShellOutput(
                    command = trimmed,
                    output = "Error ejecutando comando: ${e.message}",
                    exitCode = -1,
                )
            }
        }
}
