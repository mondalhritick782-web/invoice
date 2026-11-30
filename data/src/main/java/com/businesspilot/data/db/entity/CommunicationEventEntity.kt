package com.businesspilot.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "communication_events")
data class CommunicationEventEntity(
    @PrimaryKey val eventId: String,
    val invoiceId: String,
    val clientId: String,
    val tone: String,
    val title: String,
    val messageBody: String,
    val timestampMillis: Long = System.currentTimeMillis()
)
