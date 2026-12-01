package com.businesspilot.domain.model

data class UserProfile(
    val id: String = "",
    val fullName: String = "",
    val businessName: String = "",
    val defaultCurrency: String = "INR",
    val paymentDetails: String = "",
    val onboardingCompleted: Boolean = false
)
