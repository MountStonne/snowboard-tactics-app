package com.snowboardtactics.app.data.backup

import com.google.gson.annotations.SerializedName
import java.io.File

/** Top-level JSON shape written to disk on export. */
data class BackupFile(
    @SerializedName("app_version") val appVersion: String = "1.0",
    @SerializedName("schema_version") val schemaVersion: Int = 1,
    @SerializedName("exported_at") val exportedAt: String,
    @SerializedName("data") val data: BackupData,
)

data class BackupData(
    @SerializedName("favorites") val favorites: List<String> = emptyList(),
    @SerializedName("ratings") val ratings: Map<String, Int> = emptyMap(),
    @SerializedName("notes") val notes: Map<String, String> = emptyMap(),
)

/** Sidecar info shown to the user when listing/picking backups. */
data class BackupFileInfo(
    val displayName: String,
    val file: File,
    val modifiedAt: Long,
    val sizeBytes: Long,
)

/** Result of a successful import — surfaced as a snackbar message. */
data class ImportResult(
    val favoritesCount: Int,
    val ratingsCount: Int,
    val notesCount: Int,
)
