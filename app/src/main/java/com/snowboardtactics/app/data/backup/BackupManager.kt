package com.snowboardtactics.app.data.backup

import android.content.Context
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.snowboardtactics.app.data.repository.UserDataRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class BackupManager(
    private val context: Context,
    private val userDataRepository: UserDataRepository,
) {
    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()

    /** App-private but user-visible directory: …/Android/data/<pkg>/files/backups/ */
    private val backupsDir: File
        get() = File(context.getExternalFilesDir(null), "backups").apply { mkdirs() }

    val backupsDirPath: String get() = backupsDir.absolutePath

    /** Default filename when the user doesn't type one: `backup_2026-05-24_153000`. */
    fun defaultFilename(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd_HHmmss", Locale.US)
        return "backup_${sdf.format(Date())}"
    }

    /** Write a JSON snapshot of all user data. Returns the created File. */
    suspend fun export(filename: String): File = withContext(Dispatchers.IO) {
        val sanitized = sanitizeFilename(filename)
        val target = File(backupsDir, "$sanitized.json")
        val entities = userDataRepository.snapshotForExport()
        val payload = BackupFile(
            exportedAt = isoUtcNow(),
            data = BackupData(
                favorites = entities.filter { it.isFavorite }.map { it.tacticId },
                ratings = entities.mapNotNull { e -> e.rating?.let { e.tacticId to it } }.toMap(),
                notes = entities.filter { it.note.isNotEmpty() }.associate { it.tacticId to it.note },
            ),
        )
        target.writeText(gson.toJson(payload))
        target
    }

    /** Replace all local user data with the contents of [file]. Throws on bad JSON. */
    suspend fun import(file: File): ImportResult = withContext(Dispatchers.IO) {
        val backup = gson.fromJson(file.readText(), BackupFile::class.java)
            ?: throw IllegalArgumentException("Empty backup file")
        userDataRepository.replaceAll(backup.data)
        ImportResult(
            favoritesCount = backup.data.favorites.size,
            ratingsCount = backup.data.ratings.size,
            notesCount = backup.data.notes.size,
        )
    }

    suspend fun listBackups(): List<BackupFileInfo> = withContext(Dispatchers.IO) {
        backupsDir.listFiles { f -> f.isFile && f.extension.equals("json", ignoreCase = true) }
            ?.map { BackupFileInfo(it.nameWithoutExtension, it, it.lastModified(), it.length()) }
            ?.sortedByDescending { it.modifiedAt }
            ?: emptyList()
    }

    suspend fun delete(file: File): Boolean = withContext(Dispatchers.IO) { file.delete() }

    private fun sanitizeFilename(raw: String): String {
        val cleaned = raw.trim()
            .removeSuffix(".json")
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .replace(Regex("\\s+"), "_")
            .take(80)
        return cleaned.ifEmpty { defaultFilename() }
    }

    private fun isoUtcNow(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    companion object {
        @Volatile
        private var INSTANCE: BackupManager? = null
        fun get(context: Context): BackupManager =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: BackupManager(
                    context.applicationContext,
                    UserDataRepository.get(context),
                ).also { INSTANCE = it }
            }
    }
}
