package com.businesspilot.data

import com.businesspilot.data.db.entity.UserProfileEntity
import com.businesspilot.data.dto.UserProfileDto
import com.businesspilot.data.dto.toDomain
import com.businesspilot.data.dto.toDto
import com.businesspilot.data.dto.toEntity
import com.businesspilot.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UserProfileRepositoryTest {

    @Test
    fun `UserProfile entity and dto conversion mapping test`() {
        val domainProfile = UserProfile(
            id = "user_789",
            fullName = "Alice Smith",
            businessName = "Alice Design",
            defaultCurrency = "EUR",
            paymentDetails = "IBAN: DE123456789",
            onboardingCompleted = true
        )

        val entity = domainProfile.toEntity()
        assertEquals("user_789", entity.id)
        assertEquals("Alice Smith", entity.fullName)
        assertEquals("Alice Design", entity.businessName)
        assertEquals("EUR", entity.defaultCurrency)
        assertEquals("IBAN: DE123456789", entity.paymentDetails)
        assertTrue(entity.onboardingCompleted)

        val dto = entity.toDto()
        assertEquals("user_789", dto.id)
        assertEquals("Alice Smith", dto.fullName)
        assertEquals("Alice Design", dto.businessName)

        val mappedEntity = dto.toEntity()
        val mappedDomain = mappedEntity.toDomain()
        assertEquals(domainProfile, mappedDomain)
    }

    @Test
    fun `UserProfileDto default values test`() {
        val dto = UserProfileDto(id = "user_456")
        assertEquals("", dto.fullName)
        assertEquals("", dto.businessName)
        assertEquals("INR", dto.defaultCurrency)
        assertEquals("", dto.paymentDetails)
        assertEquals(false, dto.onboardingCompleted)
    }
}
