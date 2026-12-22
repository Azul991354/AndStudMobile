package com.azul991354.androidstudiomobile.core

import android.content.Context
import android.os.Build
import org.json.JSONObject

data class OriginalProductInfo(
    val name: String,
    val version: String,
    val buildNumber: String,
    val dataDirectoryName: String,
    val productVendor: String,
    val minRequiredJavaVersion: Int,
    val bundledPluginsCount: Int,
    val bundledPlugins: List<String>,
    val layoutItemsCount: Int,
    val originalArch: String,
    val portedAbis: List<String>,
) {
    val activeDeviceAbi: String
        get() = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"
}

object OriginalMetadataLoader {
    fun load(context: Context): OriginalProductInfo {
        return runCatching {
            val raw = context.assets.open("original/product_metadata.json")
                .bufferedReader()
                .use { it.readText() }
            val json = JSONObject(raw)
            val pluginsJson = json.optJSONArray("bundledPlugins")
            val plugins = buildList {
                if (pluginsJson != null) {
                    for (i in 0 until pluginsJson.length()) {
                        add(pluginsJson.optString(i))
                    }
                }
            }
            val abisJson = json.optJSONArray("portedAbis")
            val abis = buildList {
                if (abisJson != null) {
                    for (i in 0 until abisJson.length()) {
                        add(abisJson.optString(i))
                    }
                }
            }
            OriginalProductInfo(
                name = json.optString("name", "Android Studio"),
                version = json.optString("version", "AI-262.10968.63.2622.17032966"),
                buildNumber = json.optString("buildNumber", "262.10968.63.2622.17032966"),
                dataDirectoryName = json.optString("dataDirectoryName", "AndroidStudio2026.2.2"),
                productVendor = json.optString("productVendor", "Google"),
                minRequiredJavaVersion = json.optInt("minRequiredJavaVersion", 25),
                bundledPluginsCount = json.optInt("bundledPluginsCount", plugins.size),
                bundledPlugins = plugins,
                layoutItemsCount = json.optInt("layoutItemsCount", 0),
                originalArch = json.optString("originalArch", "amd64 (Linux x86-64)"),
                portedAbis = abis.ifEmpty { listOf("arm64-v8a", "x86_64") },
            )
        }.getOrElse {
            OriginalProductInfo(
                name = "Android Studio",
                version = "AI-262.10968.63.2622.17032966",
                buildNumber = "262.10968.63.2622.17032966",
                dataDirectoryName = "AndroidStudio2026.2.2",
                productVendor = "Google",
                minRequiredJavaVersion = 25,
                bundledPluginsCount = 78,
                bundledPlugins = emptyList(),
                layoutItemsCount = 843,
                originalArch = "amd64 (Linux x86-64)",
                portedAbis = listOf("arm64-v8a", "x86_64"),
            )
        }
    }
}
