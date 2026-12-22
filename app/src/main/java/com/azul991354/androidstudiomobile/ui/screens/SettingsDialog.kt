package com.azul991354.androidstudiomobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azul991354.androidstudiomobile.core.AppPreferences
import com.azul991354.androidstudiomobile.tools.RemoteApkBuilder
import com.azul991354.androidstudiomobile.ui.theme.LocalIdePalette
import kotlinx.coroutines.launch

@Composable
fun SettingsDialog(
    prefs: AppPreferences,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val palette = LocalIdePalette.current
    val scope = rememberCoroutineScope()

    var serverUrl by remember { mutableStateOf(prefs.buildServerUrl) }
    var apiKey by remember { mutableStateOf(prefs.geminiApiKey) }
    var model by remember { mutableStateOf(prefs.geminiModel) }
    var healthStatus by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var testing by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.islandBg,
        title = {
            Text(
                text = "Ajustes · Build APK & Gemini IA",
                color = palette.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Servidor de compilación APK (scripts/build_server.py)",
                    color = palette.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    label = { Text("URL servidor (USB: 127.0.0.1:8787)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = !testing,
                        onClick = {
                            testing = true
                            scope.launch {
                                healthStatus = RemoteApkBuilder.checkHealth(serverUrl)
                                testing = false
                            }
                        },
                    ) {
                        Text(if (testing) "Probando..." else "Probar conexión", fontSize = 11.sp)
                    }
                }
                healthStatus?.let { (ok, msg) ->
                    Text(
                        text = msg,
                        color = if (ok) palette.accentGreen else palette.errorColor,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Agente IA (Google Gemini)",
                    color = palette.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Pega tu clave API de Google AI Studio (aistudio.google.com/apikey). Se guarda solo en este dispositivo.",
                    color = palette.textMuted,
                    fontSize = 10.sp,
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("Gemini API Key") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash").forEach { m ->
                        val active = model == m
                        Text(
                            text = m,
                            color = if (active) palette.accentBlue else palette.textSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (active) palette.accentBlue.copy(alpha = 0.2f) else palette.editorBg)
                                .clickable { model = m }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                prefs.buildServerUrl = serverUrl
                prefs.geminiApiKey = apiKey
                prefs.geminiModel = model
                onSaved()
                onDismiss()
            }) {
                Text("Guardar", color = palette.accentGreen, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = palette.textSecondary)
            }
        },
    )
}
