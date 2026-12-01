package com.businesspilot.data

import com.businesspilot.data.db.entity.CommunicationEventEntity
import com.businesspilot.data.db.entity.InvoiceEntity
import com.businesspilot.data.dto.ClientDto
import com.businesspilot.data.dto.CommunicationEventDto
import com.businesspilot.data.dto.InvoiceDto
import com.businesspilot.data.dto.ensureValidUuid
import com.businesspilot.data.dto.formatMillisToIso
import com.businesspilot.data.dto.formatMillisToIsoDate
import com.businesspilot.data.dto.isValidUuid
import com.businesspilot.data.dto.parseDueDateToMillis
import com.businesspilot.data.dto.parseIsoToMillis
import com.businesspilot.data.dto.toDto
import com.businesspilot.data.dto.toEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class SyncMappingTest {

    @Test
    fun clientDto_toEntityAndToDto_preservesFields() {
        val clientId = UUID.randomUUID().toString()
        val userId = UUID.randomUUID().toString()

        val dto = ClientDto(
            id = clientId,
            userId = userId,
            name = "John Doe",
            company = "Acme Corp",
            email = "john@acme.com",
            phone = "123-456",
            createdAt = "2025-01-01T12:00:00Z"
        )

        val entity = dto.toEntity()
        assertEquals(clientId, entity.clientId)
        assertEquals("Acme Corp", entity.companyName)
        assertEquals("John Doe", entity.contactPerson)
        assertEquals("john@acme.com", entity.email)

        val mappedBackDto = entity.toDto(userId)
        assertEquals(clientId, mappedBackDto.id)
        assertEquals(userId, mappedBackDto.userId)
        assertEquals("John Doe", mappedBackDto.name)
        assertEquals("Acme Corp", mappedBackDto.company)
        assertEquals("john@acme.com", mappedBackDto.email)
    }

    @Test
    fun clientEntity_withBlankPhone_toDto_serializesAsEmptyStringNeverNull() {
        val client = com.businesspilot.data.db.entity.ClientEntity(
            clientId = UUID.randomUUID().toString(),
            companyName = "Acme",
            email = "acme@test.com",
            phone = ""
        )
        val dto = client.toDto("user123")
        assertEquals("", dto.phone)
    }

    @Test
    fun clientEntity_withBlankContactPerson_toDto_storesEmptyStringWhenNotGiven() {
        val client = com.businesspilot.data.db.entity.ClientEntity(
            clientId = UUID.randomUUID().toString(),
            companyName = "ABC Studio",
            contactPerson = "",
            email = "info@abc.com",
            phone = "+12345"
        )
        val dto = client.toDto("user123")
        assertEquals("", dto.name)
        assertEquals("ABC Studio", dto.company)
    }

    @Test
    fun clientDto_jsonSerialization_encodesPhoneAsEmptyStringAndHandlesNullInJson() {
        val client = com.businesspilot.data.db.entity.ClientEntity(
            clientId = UUID.randomUUID().toString(),
            companyName = "Acme",
            email = "acme@test.com",
            phone = ""
        )
        val dto = client.toDto("user123")
        val json = kotlinx.serialization.json.Json { encodeDefaults = true }
        val jsonStr = json.encodeToString(ClientDto.serializer(), dto)
        assertTrue(jsonStr.contains("\"phone\":\"\""))
        assertFalse(jsonStr.contains("\"phone\":null"))

        val jsonWithNullPhone = """{"id":"${dto.id}","user_id":"user123","name":null,"company":null,"email":null,"phone":null}"""
        val decoded = json.decodeFromString<ClientDto>(jsonWithNullPhone)
        assertEquals("", decoded.phone)
        assertEquals("", decoded.name)
        assertEquals("", decoded.company)
        assertEquals("", decoded.email)
    }

    @Test
    fun invoiceDto_toEntityAndToDto_preservesStatusAndAmount() {
        val invoiceId = UUID.randomUUID().toString()
        val userId = UUID.randomUUID().toString()
        val clientId = UUID.randomUUID().toString()
        val dueDateMillis = System.currentTimeMillis() + 86400000L

        val dtoPaid = InvoiceDto(
            id = invoiceId,
            userId = userId,
            clientId = clientId,
            invoiceNumber = "Invoice #101",
            amount = 1500.0,
            currency = "USD",
            dueDate = dueDateMillis,
            status = "PAID",
            notes = "Test notes"
        )

        val entityPaid = dtoPaid.toEntity()
        assertEquals(invoiceId, entityPaid.invoiceId)
        assertEquals(clientId, entityPaid.clientId)
        assertEquals(1500.0, entityPaid.amount, 0.001)
        assertTrue(entityPaid.isPaid)

        val mappedBackPaidDto = entityPaid.toDto(userId)
        assertEquals("PAID", mappedBackPaidDto.status)
        assertEquals("USD", mappedBackPaidDto.currency)

        val dtoUnpaid = dtoPaid.copy(status = "UNPAID")
        val entityUnpaid = dtoUnpaid.toEntity()
        assertFalse(entityUnpaid.isPaid)
    }

    @Test
    fun communicationEventDto_toEntityAndToDto_mapsFieldsCorrectly() {
        val eventId = UUID.randomUUID().toString()
        val userId = UUID.randomUUID().toString()
        val invoiceId = UUID.randomUUID().toString()
        val clientId = UUID.randomUUID().toString()

        val dto = CommunicationEventDto(
            id = eventId,
            userId = userId,
            invoiceId = invoiceId,
            tone = "FRIENDLY",
            subject = "Friendly Follow-up",
            body = "Hi there, just checking in.",
            sentAt = "2025-03-01T10:00:00Z"
        )

        val entity = dto.toEntity(clientId)
        assertEquals(eventId, entity.eventId)
        assertEquals(invoiceId, entity.invoiceId)
        assertEquals(clientId, entity.clientId)
        assertEquals("FRIENDLY", entity.tone)
        assertEquals("Friendly Follow-up", entity.title)
        assertEquals("Hi there, just checking in.", entity.messageBody)

        val mappedBackDto = entity.toDto(userId)
        assertEquals(eventId, mappedBackDto.id)
        assertEquals(userId, mappedBackDto.userId)
        assertEquals("Friendly Follow-up", mappedBackDto.subject)
        assertEquals("Hi there, just checking in.", mappedBackDto.body)
    }

    @Test
    fun uuidUtilities_convertLegacyIdsToValidUuids() {
        val validUuid = UUID.randomUUID().toString()
        assertTrue(isValidUuid(validUuid))
        assertEquals(validUuid, ensureValidUuid(validUuid))

        val legacyId = "client_abc"
        assertFalse(isValidUuid(legacyId))
        val converted = ensureValidUuid(legacyId)
        assertTrue(isValidUuid(converted))
        // Deterministic conversion: same input yields same UUID
        assertEquals(converted, ensureValidUuid(legacyId))
    }

    @Test
    fun dateUtilities_handleIsoAndDueDateFormatsGracefully() {
        val millis = 1735689600000L // 2025-01-01T00:00:00Z
        val isoStr = formatMillisToIso(millis)
        assertEquals(millis, parseIsoToMillis(isoStr))

        val dateStr = formatMillisToIsoDate(millis)
        assertEquals("2025-01-01", dateStr)

        val parsedDueDate = parseDueDateToMillis("2025-01-01")
        assertNotNull(parsedDueDate)

        // Invalid date string should not throw exception
        val fallbackMillis = parseDueDateToMillis("invalid-date-string")
        assertTrue(fallbackMillis > 0)
    }

    @Test
    fun flexibleDueDateDeserialization_handlesLongAndString() {
        val jsonNum = """{"id":"1","user_id":"u1","client_id":"c1","invoice_number":"INV-1","amount":100.0,"due_date":1735689600000,"status":"UNPAID"}"""
        val dto1 = kotlinx.serialization.json.Json.decodeFromString<InvoiceDto>(jsonNum)
        assertEquals(1735689600000L, dto1.dueDate)

        val jsonStr = """{"id":"1","user_id":"u1","client_id":"c1","invoice_number":"INV-1","amount":100.0,"due_date":"2025-01-01","status":"UNPAID"}"""
        val dto2 = kotlinx.serialization.json.Json.decodeFromString<InvoiceDto>(jsonStr)
        assertTrue(dto2.dueDate > 0L)
    }

    @Test
    fun sanitizeSyncErrorMessage_stripsSensitiveInfoAndStackTraces() {
        val err1 = RuntimeException("Failed to connect URL: https://api.supabase.co/rest/v1/invoices Headers: Bearer eyJhbGci... at com.businesspilot.data.sync.SupabaseSyncManager.sync")
        val sanitized1 = com.businesspilot.data.sync.sanitizeSyncErrorMessage(err1)
        assertFalse(sanitized1.contains("URL:"))
        assertFalse(sanitized1.contains("Headers:"))
        assertFalse(sanitized1.contains("Bearer"))
        assertFalse(sanitized1.contains("at "))

        val err2 = RuntimeException("401 Unauthorized: JWT expired")
        val sanitized2 = com.businesspilot.data.sync.sanitizeSyncErrorMessage(err2)
        assertEquals("Sync failed: permission denied", sanitized2)

        val err3 = java.net.UnknownHostException("Unable to resolve host api.supabase.co")
        val sanitized3 = com.businesspilot.data.sync.sanitizeSyncErrorMessage(err3)
        assertEquals("No internet connection", sanitized3)
    }

    @Test
    fun invoiceDto_currencyMapping_preservesCurrencyAndHandlesFallback() {
        val invoiceId = UUID.randomUUID().toString()
        val userId = UUID.randomUUID().toString()
        val clientId = UUID.randomUUID().toString()

        for (curr in listOf("INR", "EUR", "GBP", "USD")) {
            val dto = InvoiceDto(
                id = invoiceId,
                userId = userId,
                clientId = clientId,
                invoiceNumber = "INV-100",
                amount = 1000.0,
                currency = curr,
                dueDate = System.currentTimeMillis(),
                status = "UNPAID"
            )
            val entity = dto.toEntity()
            assertEquals(curr, entity.currency)
            val mappedDto = entity.toDto(userId)
            assertEquals(curr, mappedDto.currency)
        }

        // Test blank/missing legacy fallback to USD
        val dtoBlank = InvoiceDto(
            id = invoiceId,
            userId = userId,
            clientId = clientId,
            invoiceNumber = "INV-100",
            amount = 1000.0,
            currency = "",
            dueDate = System.currentTimeMillis(),
            status = "UNPAID"
        )
        val entityBlank = dtoBlank.toEntity()
        assertEquals("USD", entityBlank.currency)
        assertEquals("USD", entityBlank.toDto(userId).currency)
    }
}
