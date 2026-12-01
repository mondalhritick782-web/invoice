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

    @Query("SELECT * FROM communication_events WHERE invoiceId = :invoiceId ORDER BY timestampMillis DESC")
    fun observeEventsForInvoice(invoiceId: String): Flow<List<CommunicationEventEntity>>

    @Query("SELECT * FROM communication_events")
    suspend fun getAllEvents(): List<CommunicationEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: CommunicationEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<CommunicationEventEntity>)

    @Query("SELECT COUNT(*) FROM communication_events WHERE invoiceId = :invoiceId")
    suspend fun getEventCountForInvoice(invoiceId: String): Int

    @Query("DELETE FROM communication_events WHERE clientId = :clientId")
    suspend fun deleteEventsForClient(clientId: String)

    @Query("DELETE FROM communication_events")
    suspend fun deleteAllEvents()
}
