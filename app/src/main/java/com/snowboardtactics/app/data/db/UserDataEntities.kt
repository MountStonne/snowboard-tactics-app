package com.snowboardtactics.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

// Single-table design: at most 40 rows (one per tactic that has any user data).
// is_favorite, rating, and note all live together because a row is cheap and
// queries stay trivial. A tactic with no user activity has no row.
@Entity(tableName = "user_tactic_data")
data class UserTacticDataEntity(
    @PrimaryKey
    @ColumnInfo(name = "tactic_id")
    val tacticId: String,

    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean = false,

    // 1..10, null = unrated.
    @ColumnInfo(name = "rating")
    val rating: Int? = null,

    @ColumnInfo(name = "note")
    val note: String = "",

    // Epoch millis of last change — used by the backup merge strategy.
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = 0L,
)
