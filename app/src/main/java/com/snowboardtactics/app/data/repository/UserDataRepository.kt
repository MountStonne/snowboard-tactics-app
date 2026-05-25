package com.snowboardtactics.app.data.repository

import android.content.Context
import com.snowboardtactics.app.data.backup.BackupData
import com.snowboardtactics.app.data.db.AppDatabase
import com.snowboardtactics.app.data.db.UserDataDao
import com.snowboardtactics.app.data.db.UserTacticDataEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class UserDataRepository(private val dao: UserDataDao) {

    // App-level scope so writes (notes/favorites/ratings) survive ViewModel cancellation.
    // Without this, a user typing notes and immediately tapping Back would lose the 500ms
    // debounce window — the LaunchedEffect cancels and viewModelScope cancels with it.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** All user data keyed by tactic ID. Tactics without any user activity are absent. */
    val allUserData: Flow<Map<String, UserTacticDataEntity>> =
        dao.observeAll().map { rows -> rows.associateBy { it.tacticId } }

    fun observe(tacticId: String): Flow<UserTacticDataEntity?> = dao.observe(tacticId)

    fun setFavorite(tacticId: String, isFavorite: Boolean) {
        scope.launch {
            val current = dao.get(tacticId) ?: UserTacticDataEntity(tacticId = tacticId)
            commit(current.copy(isFavorite = isFavorite))
        }
    }

    /** Pass null to clear the rating. */
    fun setRating(tacticId: String, rating: Int?) {
        scope.launch {
            val current = dao.get(tacticId) ?: UserTacticDataEntity(tacticId = tacticId)
            commit(current.copy(rating = rating))
        }
    }

    fun setNote(tacticId: String, note: String) {
        scope.launch {
            val current = dao.get(tacticId) ?: UserTacticDataEntity(tacticId = tacticId)
            commit(current.copy(note = note))
        }
    }

    /** One-shot read of all rows — used by export. */
    suspend fun snapshotForExport(): List<UserTacticDataEntity> = dao.getAll()

    /** Wipe everything. Awaitable so the caller can show success only after it lands. */
    suspend fun resetAll() {
        dao.deleteAll()
    }

    /** Replace local user data with the contents of a backup. */
    suspend fun replaceAll(data: BackupData) {
        val now = System.currentTimeMillis()
        val tacticIds = (data.favorites + data.ratings.keys + data.notes.keys).toSet()
        val entities = tacticIds.map { id ->
            UserTacticDataEntity(
                tacticId = id,
                isFavorite = id in data.favorites,
                rating = data.ratings[id],
                note = data.notes[id].orEmpty(),
                updatedAt = now,
            )
        }
        dao.deleteAll()
        entities.forEach { dao.upsert(it) }
    }

    private suspend fun commit(next: UserTacticDataEntity) {
        val stamped = next.copy(updatedAt = System.currentTimeMillis())
        if (!stamped.isFavorite && stamped.rating == null && stamped.note.isEmpty()) {
            dao.delete(stamped.tacticId)
        } else {
            dao.upsert(stamped)
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: UserDataRepository? = null

        fun get(context: Context): UserDataRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: UserDataRepository(AppDatabase.get(context).userDataDao()).also { INSTANCE = it }
            }
    }
}
