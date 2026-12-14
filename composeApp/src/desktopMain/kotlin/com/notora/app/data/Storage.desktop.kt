package com.notora.app.data

import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

actual object LocalStorage {
    private val dataDir: File by lazy {
        val appData = System.getenv("APPDATA")
        val base = if (!appData.isNullOrBlank()) {
            File(appData, "Notora")
        } else {
            File(System.getProperty("user.home"), ".notora")
        }
        if (!base.exists()) base.mkdirs()
        base
    }

    private val dataFile: File
        get() = File(dataDir, "notora_workspace.json")

    private val backupFile: File
        get() = File(dataDir, "notora_workspace.bak.json")

    private val tempFile: File
        get() = File(dataDir, "notora_workspace.json.tmp")

    private val backupDir: File
        get() = File(dataDir, "backups").also { if (!it.exists()) it.mkdirs() }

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
     * Crash-safe atomic write:
     * 1. Write & fsync to .tmp file
     * 2. Preserve previous valid primary file as .bak.json
     * 3. Atomically replace primary file with .tmp
     */
    @Synchronized
    actual fun saveRawJson(json: String) {
        if (json.isBlank()) return
        try {
            if (!dataDir.exists()) dataDir.mkdirs()

            // Step 1: Write and fsync temp file
            FileOutputStream(tempFile).use { fos ->
                fos.write(json.toByteArray(Charsets.UTF_8))
                fos.flush()
                try { fos.fd.sync() } catch (_: Exception) {}
            }

            // Step 2: Preserve previous primary as rolling backup
            if (dataFile.exists() && dataFile.length() > 16L) {
                try {
                    Files.copy(dataFile.toPath(), backupFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
                } catch (_: Exception) {}
            }

            // Step 3: Atomic move into place
            try {
                Files.move(tempFile.toPath(), dataFile.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            } catch (_: Exception) {
                Files.move(tempFile.toPath(), dataFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        } catch (_: Exception) {
        }
    }

    @Synchronized
    actual fun quarantineCorruptFile(): String? {
        return try {
            if (!dataFile.exists() || dataFile.length() == 0L) return null
            val qFile = File(backupDir, "notora_kurtarma_${System.currentTimeMillis()}.json")
            Files.copy(dataFile.toPath(), qFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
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
                // Keep only the latest 7 daily auto-snapshots to stay lightweight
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
