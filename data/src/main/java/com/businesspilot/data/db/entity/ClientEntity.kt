package com.businesspilot.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "clients")
data class ClientEntity(
    @PrimaryKey val clientId: String,
    val companyName: String,
    val contactPerson: String = "",
    val email: String = "",
    val phone: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)
