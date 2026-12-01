package com.businesspilot.domain.model

data class AuthUser(
    val id: String,
    val email: String? = null,
    val displayName: String? = null,
    val avatarUrl: String? = null
)
