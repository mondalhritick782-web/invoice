package com.businesspilot.data.db.entity

import androidx.room.Embedded
import androidx.room.Relation

data class InvoiceWithClient(
    @Embedded val invoice: InvoiceEntity,
    @Relation(
        parentColumn = "clientId",
        entityColumn = "clientId"
    )
    val client: ClientEntity
)
