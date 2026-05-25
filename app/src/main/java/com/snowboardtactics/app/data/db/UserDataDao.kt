package com.snowboardtactics.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDataDao {

    @Query("SELECT * FROM user_tactic_data")
    fun observeAll(): Flow<List<UserTacticDataEntity>>

    @Query("SELECT * FROM user_tactic_data WHERE tactic_id = :id")
    fun observe(id: String): Flow<UserTacticDataEntity?>

    @Query("SELECT * FROM user_tactic_data WHERE tactic_id = :id")
    suspend fun get(id: String): UserTacticDataEntity?

    @Query("SELECT * FROM user_tactic_data")
    suspend fun getAll(): List<UserTacticDataEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: UserTacticDataEntity)

    @Query("DELETE FROM user_tactic_data WHERE tactic_id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM user_tactic_data")
    suspend fun deleteAll()
}
