package com.azul991354.androidstudiomobile.core

import android.content.Context

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("andstud_mobile_prefs", Context.MODE_PRIVATE)

    var buildServerUrl: String
        get() = prefs.getString(KEY_BUILD_SERVER, DEFAULT_BUILD_SERVER) ?: DEFAULT_BUILD_SERVER
        set(value) = prefs.edit().putString(KEY_BUILD_SERVER, value.trim().trimEnd('/')).apply()

    var geminiApiKey: String
        get() = prefs.getString(KEY_GEMINI_API_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_GEMINI_API_KEY, value.trim()).apply()

    var geminiModel: String
        get() = prefs.getString(KEY_GEMINI_MODEL, DEFAULT_GEMINI_MODEL) ?: DEFAULT_GEMINI_MODEL
        set(value) = prefs.edit().putString(KEY_GEMINI_MODEL, value.trim().ifBlank { DEFAULT_GEMINI_MODEL }).apply()

    var isDarkTheme: Boolean
        get() = prefs.getBoolean(KEY_DARK_THEME, true)
        set(value) = prefs.edit().putBoolean(KEY_DARK_THEME, value).apply()

    companion object {
        const val DEFAULT_BUILD_SERVER = "http://127.0.0.1:8787"
        const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"

        private const val KEY_BUILD_SERVER = "build_server_url"
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"
        private const val KEY_GEMINI_MODEL = "gemini_model"
        private const val KEY_DARK_THEME = "dark_theme"
    }
}
