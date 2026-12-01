package com.businesspilot.domain.util

import java.text.NumberFormat
import java.util.Locale

object CurrencyFormatter {
    fun formatCurrencyString(raw: String): String {
        if (raw.isBlank()) return raw
        val symbol = raw.filter { !it.isDigit() && it != '.' && it != ',' && it != '-' }.trim()
        val numberOnly = raw.filter { it.isDigit() || it == '.' || it == '-' }
        val doubleValue = numberOnly.toDoubleOrNull() ?: return raw
        val formattedNumber = NumberFormat.getNumberInstance(Locale.US).format(doubleValue.toLong())
        val actualSymbol = if (symbol.isEmpty()) "$" else symbol
        return "$actualSymbol$formattedNumber"
    }
}
