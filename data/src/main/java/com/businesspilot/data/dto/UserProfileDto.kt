package com.businesspilot.data.dto

import com.businesspilot.data.db.entity.UserProfileEntity
import com.businesspilot.domain.model.UserProfile
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserProfileDto(
    @SerialName("id") val id: String,
    @Serializable(with = SafeStringSerializer::class) @SerialName("full_name") val fullName: String = "",
    @Serializable(with = SafeStringSerializer::class) @SerialName("business_name") val businessName: String = "",
    @Serializable(with = SafeStringSerializer::class) @SerialName("default_currency") val defaultCurrency: String = "INR",
    @Serializable(with = SafeStringSerializer::class) @SerialName("payment_details") val paymentDetails: String = "",
    @SerialName("onboarding_completed") val onboardingCompleted: Boolean = false,
    @SerialName("updated_at") val updatedAt: String? = null
)

fun UserProfileDto.toEntity() = UserProfileEntity(
    id = id,
    fullName = fullName.trim(),
    businessName = businessName.trim(),
    defaultCurrency = defaultCurrency.trim().ifBlank { "INR" },
    paymentDetails = paymentDetails.trim(),
    onboardingCompleted = onboardingCompleted
)

fun UserProfileEntity.toDto() = UserProfileDto(
    id = id,
    fullName = fullName.trim(),
    businessName = businessName.trim(),
    defaultCurrency = defaultCurrency.trim().ifBlank { "INR" },
    paymentDetails = paymentDetails.trim(),
    onboardingCompleted = onboardingCompleted
)

fun UserProfileEntity.toDomain() = UserProfile(
    id = id,
    fullName = fullName,
    businessName = businessName,
    defaultCurrency = defaultCurrency,
    paymentDetails = paymentDetails,
    onboardingCompleted = onboardingCompleted
)

fun UserProfile.toEntity() = UserProfileEntity(
    id = id,
    fullName = fullName,
    businessName = businessName,
    defaultCurrency = defaultCurrency,
    paymentDetails = paymentDetails,
    onboardingCompleted = onboardingCompleted
)

fun UserProfile.toDto() = UserProfileDto(
    id = id,
    fullName = fullName.trim(),
    businessName = businessName.trim(),
    defaultCurrency = defaultCurrency.trim().ifBlank { "INR" },
    paymentDetails = paymentDetails.trim(),
    onboardingCompleted = onboardingCompleted
)
