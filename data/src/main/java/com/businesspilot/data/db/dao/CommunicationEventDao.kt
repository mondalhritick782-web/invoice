package com.businesspilot.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.businesspilot.data.db.entity.CommunicationEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CommunicationEventDao {
    @Query("SELECT * FROM communication_events WHERE clientId = :clientId ORDER BY timestampMillis ASC")
    fun observeEventsForClient(clientId: String): Flow<List<CommunicationEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: CommunicationEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<CommunicationEventEntity>)
}
