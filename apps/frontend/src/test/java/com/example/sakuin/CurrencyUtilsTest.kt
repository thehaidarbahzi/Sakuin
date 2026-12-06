package com.example.sakuin

import com.example.sakuin.util.CurrencyUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class CurrencyUtilsTest {

    @Test
    fun minorUnitAdditionAndSubtractionAreExact() {
        // 0.10 + 0.20 = 0.30 in minor units (10 + 20 = 30), avoiding float 0.30000000000000004
        val sum = CurrencyUtils.addMinorUnits(10L, 20L)
        assertEquals(30L, sum)

        val diff = CurrencyUtils.subtractMinorUnits(100_000L, 25_050L)
        assertEquals(74_950L, diff)
    }

    @Test
    fun bigDecimalRoundTripPreservesScale() {
        val minor = CurrencyUtils.fromBigDecimal(BigDecimal("12500.50"))
        assertEquals(1_250_050L, minor)
        assertEquals(BigDecimal("12500.50"), CurrencyUtils.toBigDecimal(minor))
    }

    @Test
    fun parseMajorInputHandlesCommaAndDot() {
        assertEquals(150_000L, CurrencyUtils.parseMajorInputToMinorUnits("1500"))
        assertEquals(150_000_000L, CurrencyUtils.parseMajorInputToMinorUnits("1.500.000"))
        assertEquals(150_075L, CurrencyUtils.parseMajorInputToMinorUnits("1500,75"))
        assertEquals(150_075L, CurrencyUtils.parseMajorInputToMinorUnits("1500.75"))
        assertNull(CurrencyUtils.parseMajorInputToMinorUnits("not-a-number"))
    }

    @Test
    fun rawAmountAndFormattingUseExactMinorUnits() {
        val minor = CurrencyUtils.parseRawAmountToMinorUnits("25000.5")
        assertEquals(2_500_050L, minor)
        assertEquals("Rp1.900.000", CurrencyUtils.formatIdr(190_000_000L))
        assertEquals("−Rp25.000", CurrencyUtils.formatSignedIdr(2_500_000L, isIncome = false))
    }
}
