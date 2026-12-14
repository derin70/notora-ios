package com.notora.app.data

import android.content.Context
import java.io.File
import java.io.FileOutputStream

private var appContextRef: Context? = null

fun initAndroidStorage(context: Context) {
    appContextRef = context.applicationContext
}

actual object LocalStorage {
    private val dataDir: File
        get() {
            val dir = appContextRef?.filesDir ?: File("/data/local/tmp/notora")
            if (!dir.exists()) dir.mkdirs()
            return dir
        }

    private val dataFile: File
        get() = File(dataDir, "notora_workspace.json")

    private val backupFile: File
        get() = File(dataDir, "notora_workspace.bak.json")

    private val tempFile: File
        get() = File(dataDir, "notora_workspace.json.tmp")

    private val backupDir: File
        get() {
            val externalDir = appContextRef?.getExternalFilesDir(null) ?: dataDir
            return File(externalDir, "NotoraBackups").also { if (!it.exists()) it.mkdirs() }
        }

    actual fun loadRawJson(): String? {
        return try {
            if (dataFile.exists() && dataFile.length() > 0L) dataFile.readText(Charsets.UTF_8) else null
        } catch (_: Exception) {
            null
        }
    }

    actual fun loadBackupJson(): String? {
        return try {
            if (backupFile.exists() && backupFile.length() > 0L) backupFile.readText(Charsets.UTF_8) else null
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Crash-safe atomic write on Android:
     * 1. Write & fsync to .tmp file
     * 2. Copy previous valid primary file to .bak.json
     * 3. Atomically rename .tmp -> primary
     */
    @Synchronized
    actual fun saveRawJson(json: String) {
        if (json.isBlank()) return
        try {
            if (!dataDir.exists()) dataDir.mkdirs()

            FileOutputStream(tempFile).use { fos ->
                fos.write(json.toByteArray(Charsets.UTF_8))
                fos.flush()
                try { fos.fd.sync() } catch (_: Exception) {}
            }

            if (dataFile.exists() && dataFile.length() > 16L) {
                try {
                    dataFile.copyTo(backupFile, overwrite = true)
                } catch (_: Exception) {}
            }

            if (!tempFile.renameTo(dataFile)) {
                tempFile.copyTo(dataFile, overwrite = true)
                tempFile.delete()
            }
        } catch (_: Exception) {
        }
    }

    @Synchronized
    actual fun quarantineCorruptFile(): String? {
        return try {
            if (!dataFile.exists() || dataFile.length() == 0L) return null
            val qFile = File(backupDir, "notora_kurtarma_${System.currentTimeMillis()}.json")
            dataFile.copyTo(qFile, overwrite = true)
            qFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    @Synchronized
    actual fun saveDailyAutoSnapshot(dateIso: String, json: String) {
        if (json.isBlank()) return
        try {
            val snap = File(backupDir, "auto_gunluk_$dateIso.json")
            if (!snap.exists()) {
                snap.writeText(json, Charsets.UTF_8)
                val autos = backupDir.listFiles { f -> f.isFile && f.name.startsWith("auto_gunluk_") && f.name.endsWith(".json") }
                    ?.sortedByDescending { it.name }
                    .orEmpty()
                autos.drop(7).forEach { old -> try { old.delete() } catch (_: Exception) {} }
            }
        } catch (_: Exception) {
        }
    }

    actual fun getStoragePathDescription(): String = dataFile.absolutePath

    actual fun exportBackup(json: String): String {
        val file = File(backupDir, "notora_yedek_${System.currentTimeMillis()}.json")
        file.writeText(json, Charsets.UTF_8)
        return file.absolutePath
    }

    actual fun importBackup(path: String): String? {
        return try {
            val file = File(path.trim().trim('"'))
            if (file.exists() && file.isFile) file.readText(Charsets.UTF_8) else null
        } catch (_: Exception) {
            null
        }
    }
}
