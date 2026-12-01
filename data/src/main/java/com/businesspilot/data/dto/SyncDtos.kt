package com.businesspilot.data.dto

import com.businesspilot.data.db.entity.ClientEntity
import com.businesspilot.data.db.entity.CommunicationEventEntity
import com.businesspilot.data.db.entity.InvoiceEntity
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonPrimitive
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

object SafeStringSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("SafeStringSerializer", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: String) {
        encoder.encodeString(value.trim())
    }

    override fun deserialize(decoder: Decoder): String {
        return try {
            val jsonDecoder = decoder as? JsonDecoder
            if (jsonDecoder != null) {
                val element = jsonDecoder.decodeJsonElement()
                if (element is JsonPrimitive && element.isString) {
                    element.content.trim()
                } else {
                    ""
                }
            } else {
                decoder.decodeString().trim()
            }
        } catch (_: Exception) {
            ""
        }
    }
}

object FlexibleDueDateSerializer : KSerializer<Long> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("FlexibleDueDateSerializer", PrimitiveKind.LONG)

    override fun serialize(encoder: Encoder, value: Long) {
        encoder.encodeLong(value)
    }

    override fun deserialize(decoder: Decoder): Long {
        return try {
            val jsonDecoder = decoder as? JsonDecoder
            if (jsonDecoder != null) {
                val element = jsonDecoder.decodeJsonElement()
                if (element is JsonPrimitive) {
                    val content = element.content
                    content.toLongOrNull() ?: parseDueDateToMillis(content)
                } else {
                    System.currentTimeMillis()
                }
            } else {
                decoder.decodeLong()
            }
        } catch (_: Exception) {
            try {
                parseDueDateToMillis(decoder.decodeString())
            } catch (_: Exception) {
                System.currentTimeMillis()
            }
        }
    }
}

fun isValidUuid(str: String): Boolean {
    if (str.isBlank()) return false
    return try {
        UUID.fromString(str)
        true
    } catch (_: Exception) {
        false
    }
}

fun ensureValidUuid(str: String): String {
    if (isValidUuid(str)) return str
    return UUID.nameUUIDFromBytes(str.toByteArray()).toString()
}

@Serializable
data class ClientDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    @Serializable(with = SafeStringSerializer::class) val name: String = "",
    @Serializable(with = SafeStringSerializer::class) val company: String = "",
    @Serializable(with = SafeStringSerializer::class) val email: String = "",
    @Serializable(with = SafeStringSerializer::class) val phone: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class InvoiceDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("client_id") val clientId: String,
    @SerialName("invoice_number") val invoiceNumber: String,
    val amount: Double,
    @Serializable(with = SafeStringSerializer::class) val currency: String = "USD",
    @Serializable(with = FlexibleDueDateSerializer::class)
    @SerialName("due_date") val dueDate: Long,
    val status: String,
    @Serializable(with = SafeStringSerializer::class) val notes: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class CommunicationEventDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("invoice_id") val invoiceId: String,
    @Serializable(with = SafeStringSerializer::class) val tone: String = "",
    @Serializable(with = SafeStringSerializer::class) val subject: String = "",
    @Serializable(with = SafeStringSerializer::class) val body: String = "",
    @SerialName("sent_at") val sentAt: String? = null
)

fun ClientDto.toEntity(): ClientEntity {
    return ClientEntity(
        clientId = id,
        companyName = company.ifBlank { name },
        contactPerson = name,
        email = email,
        phone = phone,
        createdAtMillis = parseIsoToMillis(createdAt) ?: System.currentTimeMillis()
    )
}

fun ClientEntity.toDto(userId: String): ClientDto {
    val isoNow = formatMillisToIso(System.currentTimeMillis())

    return ClientDto(
        id = ensureValidUuid(clientId),
        userId = userId,
        name = contactPerson.trim(),
        company = companyName.trim(),
        email = email.trim(),
        phone = phone.trim(),
        createdAt = formatMillisToIso(createdAtMillis),
        updatedAt = isoNow
    )
}

fun InvoiceDto.toEntity(): InvoiceEntity {
    return InvoiceEntity(
        invoiceId = id,
        invoiceNumber = invoiceNumber.trim(),
        clientId = clientId,
        amount = amount,
        dueDateEpochMillis = dueDate,
        isPaid = status.equals("PAID", ignoreCase = true),
        notes = notes,
        createdAtMillis = parseIsoToMillis(createdAt) ?: System.currentTimeMillis(),
        currency = currency.ifBlank { "USD" }
    )
}

fun InvoiceEntity.toDto(userId: String): InvoiceDto {
    val isoNow = formatMillisToIso(System.currentTimeMillis())
    val statusString = when {
        isPaid -> "PAID"
        dueDateEpochMillis < System.currentTimeMillis() -> "OVERDUE"
        else -> "UNPAID"
    }

    return InvoiceDto(
        id = ensureValidUuid(invoiceId),
        userId = userId,
        clientId = ensureValidUuid(clientId),
        invoiceNumber = invoiceNumber.trim(),
        amount = amount,
        currency = currency.trim().ifBlank { "USD" },
        dueDate = dueDateEpochMillis,
        status = statusString,
        notes = notes.trim(),
        createdAt = formatMillisToIso(createdAtMillis),
        updatedAt = isoNow
    )
}

fun CommunicationEventDto.toEntity(clientId: String): CommunicationEventEntity {
    return CommunicationEventEntity(
        eventId = id,
        invoiceId = invoiceId,
        clientId = clientId,
        tone = tone,
        title = subject,
        messageBody = body,
        timestampMillis = parseIsoToMillis(sentAt) ?: System.currentTimeMillis()
    )
}

fun CommunicationEventEntity.toDto(userId: String): CommunicationEventDto {
    return CommunicationEventDto(
        id = ensureValidUuid(eventId),
        userId = userId,
        invoiceId = ensureValidUuid(invoiceId),
        tone = tone.trim(),
        subject = title.trim(),
        body = messageBody.trim(),
        sentAt = formatMillisToIso(timestampMillis)
    )
}

fun parseIsoToMillis(isoString: String?): Long? {
    if (isoString.isNullOrBlank()) return null
    return try {
        isoString.toLongOrNull() ?: Instant.parse(isoString).toEpochMilli()
    } catch (_: Exception) {
        null
    }
}

fun parseDueDateToMillis(dueDateStr: String): Long {
    if (dueDateStr.isBlank()) return System.currentTimeMillis()
    dueDateStr.toLongOrNull()?.let { return it }
    return try {
        if (dueDateStr.contains("T")) {
            Instant.parse(dueDateStr).toEpochMilli()
        } else {
            LocalDate.parse(dueDateStr, DateTimeFormatter.ISO_LOCAL_DATE)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        }
    } catch (_: Exception) {
        System.currentTimeMillis()
    }
}

fun formatMillisToIso(millis: Long): String {
    return Instant.ofEpochMilli(millis).toString()
}

fun formatMillisToIsoDate(millis: Long): String {
    return Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
}
