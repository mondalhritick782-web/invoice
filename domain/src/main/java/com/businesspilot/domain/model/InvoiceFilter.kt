package com.businesspilot.domain.model

enum class InvoiceFilter(val displayName: String) {
    ALL("All"),
    OVERDUE("Overdue"),
    DUE_SOON("Upcoming"),
    PAID("Paid")
}
