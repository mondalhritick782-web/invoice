package com.businesspilot.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "invoices",
    foreignKeys = [
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["clientId"],
            childColumns = ["clientId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("clientId")]
)
data class InvoiceEntity(
    @PrimaryKey val invoiceId: String,
    val invoiceNumber: String,
    val clientId: String,
    val amount: Double,
    val dueDateEpochMillis: Long,
    val isPaid: Boolean = false,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val currency: String = "USD"
)
