package com.businesspilot.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.businesspilot.data.db.dao.ClientDao
import com.businesspilot.data.db.dao.CommunicationEventDao
import com.businesspilot.data.db.dao.InvoiceDao
import com.businesspilot.data.db.entity.ClientEntity
import com.businesspilot.data.db.entity.CommunicationEventEntity
import com.businesspilot.data.db.entity.InvoiceEntity

@Database(
    entities = [
        ClientEntity::class,
        InvoiceEntity::class,
        CommunicationEventEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun clientDao(): ClientDao
    abstract fun invoiceDao(): InvoiceDao
    abstract fun communicationEventDao(): CommunicationEventDao
}
