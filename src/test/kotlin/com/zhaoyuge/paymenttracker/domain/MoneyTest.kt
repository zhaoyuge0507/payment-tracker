package com.zhaoyuge.paymenttracker.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class MoneyTest {

    @Test
    fun `parse accepts positive amounts with at most two decimals`() {
        val money = Money.parse("12.5")
        assertEquals("12.50", money.toString())
    }

    @Test
    fun `parse rejects non-numeric, zero, negative and over-precise values`() {
        assertNull(Money.parse("abc"))
        assertNull(Money.parse("0"))
        assertNull(Money.parse("-3"))
        assertNull(Money.parse("1.234"))
    }

    @Test
    fun `addition keeps fixed scale and exact decimal value`() {
        val sum = Money.parse("0.10")!! + Money.parse("0.20")!!
        assertEquals(BigDecimal("0.30"), sum.amount)
        assertEquals("0.30", sum.toString())
    }

    @Test
    fun `money is comparable and equality is scale-insensitive`() {
        assertTrue(Money.parse("2")!! > Money.parse("1.99")!!)
        assertEquals(Money.parse("1.5"), Money.parse("1.50"))
    }
}
