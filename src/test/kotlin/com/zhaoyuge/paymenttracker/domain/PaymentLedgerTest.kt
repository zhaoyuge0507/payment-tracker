package com.zhaoyuge.paymenttracker.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.YearMonth

class PaymentLedgerTest {

    private fun payment(id: String, date: String, amount: String, category: Category) = Payment(
        id = id,
        date = LocalDate.parse(date),
        amount = Money.parse(amount)!!,
        category = category
    )

    @Test
    fun `monthly totals aggregate only the requested month`() {
        val ledger = PaymentLedger()
        ledger.add(payment("1", "2026-11-01", "10.00", Category.FOOD))
        ledger.add(payment("2", "2026-11-20", "5.50", Category.TRANSPORT))
        ledger.add(payment("3", "2026-10-31", "99.00", Category.FOOD))

        assertEquals("15.50", ledger.totalInMonth(YearMonth.of(2026, 11)).toString())
        assertEquals("99.00", ledger.totalInMonth(YearMonth.of(2026, 10)).toString())
        assertEquals(Money.ZERO, ledger.totalInMonth(YearMonth.of(2026, 9)))
    }

    @Test
    fun `category totals are sorted by amount descending`() {
        val ledger = PaymentLedger()
        ledger.add(payment("1", "2026-11-01", "10.00", Category.FOOD))
        ledger.add(payment("2", "2026-11-02", "30.00", Category.SHOPPING))
        ledger.add(payment("3", "2026-11-03", "5.00", Category.FOOD))

        val totals = ledger.categoryTotals(YearMonth.of(2026, 11))
        assertEquals(Category.SHOPPING, totals.first().category)
        assertEquals("30.00", totals.first().total.toString())
        assertEquals("15.00", totals.last().total.toString())
    }

    @Test
    fun `top payments returns the largest n in an ordered month`() {
        val ledger = PaymentLedger()
        ledger.add(payment("1", "2026-11-01", "10.00", Category.FOOD))
        ledger.add(payment("2", "2026-11-02", "50.00", Category.SHOPPING))
        ledger.add(payment("3", "2026-11-03", "30.00", Category.HEALTH))
        ledger.add(payment("4", "2026-11-04", "20.00", Category.FOOD))

        val top = ledger.topPayments(YearMonth.of(2026, 11), 2)
        assertEquals(listOf("2", "3"), top.map { it.id })
    }

    @Test
    fun `months are chronologically ordered`() {
        val ledger = PaymentLedger()
        ledger.add(payment("1", "2026-12-01", "1.00", Category.FOOD))
        ledger.add(payment("2", "2025-01-01", "1.00", Category.FOOD))
        ledger.add(payment("3", "2026-06-01", "1.00", Category.FOOD))

        assertEquals(
            listOf(YearMonth.of(2025, 1), YearMonth.of(2026, 6), YearMonth.of(2026, 12)),
            ledger.months()
        )
    }

    @Test
    fun `duplicate ids are rejected and removal updates all indexes`() {
        val ledger = PaymentLedger()
        val p = payment("dup", "2026-11-01", "1.00", Category.FOOD)
        ledger.add(p)
        assertThrows(IllegalArgumentException::class.java) { ledger.add(p) }

        assertTrue(ledger.remove("dup"))
        assertFalse(ledger.remove("dup"))
        assertEquals(0, ledger.size)
        assertTrue(ledger.inMonth(YearMonth.of(2026, 11)).isEmpty())
    }

    @Test
    fun `inclusive month range selects sorted buckets and rejects reversed bounds`() {
        val ledger = PaymentLedger()
        ledger.add(payment("1", "2026-09-30", "10.00", Category.FOOD))
        ledger.add(payment("2", "2026-10-01", "20.00", Category.FOOD))
        ledger.add(payment("3", "2026-11-01", "30.00", Category.FOOD))
        ledger.add(payment("4", "2026-12-01", "40.00", Category.FOOD))

        val from = YearMonth.of(2026, 10)
        val to = YearMonth.of(2026, 11)
        assertEquals(listOf("2", "3"), ledger.inRange(from, to).map { it.id })
        assertEquals("50.00", ledger.totalInRange(from, to).toString())
        assertThrows(IllegalArgumentException::class.java) {
            ledger.inRange(to, from)
        }
    }
}
