package com.aicode.feature.workspace.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aicode.feature.workspace.data.local.entity.RemoteConnectionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RemoteConnectionDao {
    @Query("SELECT * FROM remote_connections ORDER BY created_at ASC, rowid ASC")
    fun getAllConnections(): Flow<List<RemoteConnectionEntity>>

    @Query("SELECT * FROM remote_connections WHERE id = :id")
    suspend fun getConnectionById(id: String): RemoteConnectionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConnection(connection: RemoteConnectionEntity)

    @Delete
    suspend fun deleteConnection(connection: RemoteConnectionEntity)
}
