package com.azul991354.androidstudiomobile.core

import android.os.Build
import android.os.FileObserver
import java.io.File

/**
 * Equivalente nativo Android de `bin/fsnotifier` (ELF x86-64 en Android Studio original).
 */
class WorkspaceWatcher(
    private val directory: File,
    private val onChange: () -> Unit,
) {
    private var observer: FileObserver? = null

    fun start() {
        stop()
        val mask = FileObserver.CREATE or
            FileObserver.DELETE or
            FileObserver.MOVED_FROM or
            FileObserver.MOVED_TO or
            FileObserver.CLOSE_WRITE

        observer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            object : FileObserver(directory, mask) {
                override fun onEvent(event: Int, path: String?) {
                    if (path != null && !path.startsWith(".")) onChange()
                }
            }
        } else {
            @Suppress("DEPRECATION")
            object : FileObserver(directory.absolutePath, mask) {
                override fun onEvent(event: Int, path: String?) {
                    if (path != null && !path.startsWith(".")) onChange()
                }
            }
        }
        observer?.startWatching()
    }

    fun stop() {
        observer?.stopWatching()
        observer = null
    }
}
