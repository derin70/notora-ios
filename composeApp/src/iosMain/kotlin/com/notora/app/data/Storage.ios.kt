package com.notora.app.data

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDate
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.stringWithContentsOfFile
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.writeToFile

@OptIn(ExperimentalForeignApi::class)
actual object LocalStorage {
    private val fm: NSFileManager
        get() = NSFileManager.defaultManager

    private val docsDir: String by lazy {
        val paths = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true)
        (paths.firstOrNull() as? String) ?: ""
    }

    private val dataPath: String
        get() = "$docsDir/notora_workspace.json"

    private val backupPath: String
        get() = "$docsDir/notora_workspace.bak.json"

    private val backupDir: String
        get() {
            val dir = "$docsDir/NotoraBackups"
            if (!fm.fileExistsAtPath(dir)) {
                fm.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
            }
            return dir
        }

    private fun readUtf8(path: String): String? {
        if (!fm.fileExistsAtPath(path)) return null
        return try {
            NSString.stringWithContentsOfFile(path, encoding = NSUTF8StringEncoding, error = null)
        } catch (_: Exception) {
            null
        }
    }

    private fun writeUtf8Atomic(path: String, content: String): Boolean {
        return try {
            val nsStr = NSString.create(string = content)
            nsStr.writeToFile(path, atomically = true, encoding = NSUTF8StringEncoding, error = null)
        } catch (_: Exception) {
            false
        }
    }

    actual fun loadRawJson(): String? = readUtf8(dataPath)?.takeIf { it.isNotBlank() }

    actual fun loadBackupJson(): String? = readUtf8(backupPath)?.takeIf { it.isNotBlank() }

    actual fun saveRawJson(json: String) {
        if (json.isBlank()) return
        // Preserve previous valid file as rolling backup before atomic write
        val existing = readUtf8(dataPath)
        if (!existing.isNullOrBlank() && existing.length > 16) {
            writeUtf8Atomic(backupPath, existing)
        }
        writeUtf8Atomic(dataPath, json)
    }

    actual fun quarantineCorruptFile(): String? {
        val raw = readUtf8(dataPath) ?: return null
        val ts = (NSDate().timeIntervalSince1970 * 1000.0).toLong()
        val qPath = "$backupDir/notora_kurtarma_$ts.json"
        return if (writeUtf8Atomic(qPath, raw)) qPath else null
    }

    actual fun saveDailyAutoSnapshot(dateIso: String, json: String) {
        if (json.isBlank()) return
        val snapPath = "$backupDir/auto_gunluk_$dateIso.json"
        if (!fm.fileExistsAtPath(snapPath)) {
            writeUtf8Atomic(snapPath, json)
            try {
                val files = (fm.contentsOfDirectoryAtPath(backupDir, error = null) as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.filter { it.startsWith("auto_gunluk_") && it.endsWith(".json") }
                    ?.sortedDescending()
                    .orEmpty()
                files.drop(7).forEach { old ->
                    fm.removeItemAtPath("$backupDir/$old", error = null)
                }
            } catch (_: Exception) {
            }
        }
    }

    actual fun getStoragePathDescription(): String = dataPath

    actual fun exportBackup(json: String): String {
        val ts = (NSDate().timeIntervalSince1970 * 1000.0).toLong()
        val path = "$backupDir/notora_yedek_$ts.json"
        writeUtf8Atomic(path, json)
        return path
    }

    actual fun importBackup(path: String): String? = readUtf8(path.trim().trim('"'))
}
