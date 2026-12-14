package com.notora.app.data

expect object LocalStorage {
    fun loadRawJson(): String?
    fun loadBackupJson(): String?
    fun saveRawJson(json: String)
    fun quarantineCorruptFile(): String?
    fun saveDailyAutoSnapshot(dateIso: String, json: String)
    fun getStoragePathDescription(): String
    fun exportBackup(json: String): String
    fun importBackup(path: String): String?
}
