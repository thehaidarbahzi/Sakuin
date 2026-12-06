package com.example.sakuin.util

import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Currency helpers using integer minor units (Long) and BigDecimal to avoid
 * floating-point precision loss in wallet and transaction calculations.
 *
 * By default, 1 major unit (e.g. 1 IDR) = 100 minor units (scale = 2).
 */
object CurrencyUtils {
    private const val DEFAULT_SCALE = 2
    private val MINOR_FACTOR = BigDecimal(100)
    private val LOCALE_ID = Locale.Builder().setLanguage("id").setRegion("ID").build()

    fun addMinorUnits(a: Long, b: Long): Long = Math.addExact(a, b)

    fun subtractMinorUnits(a: Long, b: Long): Long = Math.subtractExact(a, b)

    fun toBigDecimal(minorUnits: Long): BigDecimal =
        BigDecimal.valueOf(minorUnits, DEFAULT_SCALE)

    fun fromBigDecimal(amount: BigDecimal): Long =
        amount.setScale(DEFAULT_SCALE, RoundingMode.HALF_UP)
            .multiply(MINOR_FACTOR)
            .longValueExact()

    /**
     * Parses a JSON numeric or string amount field via BigDecimal without Float/Double conversion.
     */
    fun parseJsonAmountToMinorUnits(json: JSONObject, key: String = "amount"): Long =
        parseRawAmountToMinorUnits(json.opt(key)?.toString())

    fun parseRawAmountToMinorUnits(raw: String?): Long {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed == "null") return 0L
        return runCatching { fromBigDecimal(BigDecimal(trimmed)) }.getOrDefault(0L)
    }

    fun toBackendMajorBigDecimal(minorUnits: Long): BigDecimal =
        toBigDecimal(minorUnits).stripTrailingZeros()

    fun parseMajorInputToMinorUnits(input: String): Long? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val normalized = when {
            trimmed.contains(',') -> trimmed.replace(".", "").replace(",", ".")
            Regex("""^\d{1,3}(\.\d{3})+$""").matches(trimmed) -> trimmed.replace(".", "")
            else -> trimmed
        }
        return runCatching {
            fromBigDecimal(BigDecimal(normalized))
        }.getOrNull()
    }

    fun formatIdr(minorUnits: Long): String {
        val major = toBigDecimal(minorUnits)
        val symbols = DecimalFormatSymbols(LOCALE_ID).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
        val pattern = if (minorUnits % 100L == 0L) "#,##0" else "#,##0.00"
        val formatted = DecimalFormat(pattern, symbols).format(major.abs())
        return if (minorUnits < 0L) "−Rp$formatted" else "Rp$formatted"
    }

    fun formatSignedIdr(minorUnits: Long, isIncome: Boolean): String {
        val absFormatted = formatIdr(kotlin.math.abs(minorUnits))
        return if (isIncome) "+$absFormatted" else "−$absFormatted"
    }

    fun formatInputMajor(minorUnits: Long): String {
        if (minorUnits <= 0L) return ""
        val major = toBigDecimal(minorUnits)
        val symbols = DecimalFormatSymbols(LOCALE_ID).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
        val pattern = if (minorUnits % 100L == 0L) "#,##0" else "#,##0.00"
        return DecimalFormat(pattern, symbols).format(major)
    }
}
