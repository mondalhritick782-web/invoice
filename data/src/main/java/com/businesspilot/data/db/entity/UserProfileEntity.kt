package com.businesspilot.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "full_name") val fullName: String,
    @ColumnInfo(name = "business_name") val businessName: String,
    @ColumnInfo(name = "default_currency") val defaultCurrency: String,
    @ColumnInfo(name = "payment_details") val paymentDetails: String,
    @ColumnInfo(name = "onboarding_completed") val onboardingCompleted: Boolean,
    @ColumnInfo(name = "updated_at") val updatedAtEpochMillis: Long = System.currentTimeMillis()
)
