package com.zhaoyuge.paymenttracker.service

import com.zhaoyuge.paymenttracker.domain.Category
import com.zhaoyuge.paymenttracker.domain.Money
import com.zhaoyuge.paymenttracker.domain.Payment
import com.zhaoyuge.paymenttracker.storage.PaymentRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.YearMonth

class PaymentServiceTest {

    /** In-memory fake repository — proves the service depends on the interface only. */
    private class FakeRepository : PaymentRepository {
        var stored: List<Payment> = emptyList()
        override fun load(): List<Payment> = stored
        override fun save(payments: List<Payment>) {
            stored = payments
        }
    }

    @Test
    fun `added payments are persisted and appear in reports`() {
        val repo = FakeRepository()
        val service = PaymentService(repo)
        service.add(Money.parse("25.00")!!, Category.FOOD, LocalDate.of(2026, 11, 15), "dinner")

        assertEquals(1, repo.stored.size)
        val report = service.report(YearMonth.of(2026, 11), limit = 5)
        assertEquals("25.00", report.total.toString())
        assertEquals(Category.FOOD, report.byCategory.first().category)
        assertEquals("dinner", report.topPayments.first().description)
    }

    @Test
    fun `list filters by month and category while delete persists removal`() {
        val repo = FakeRepository()
        val service = PaymentService(repo)
        val first = service.add(Money.parse("10.00")!!, Category.FOOD, LocalDate.of(2026, 11, 1), "a")
        service.add(Money.parse("20.00")!!, Category.HEALTH, LocalDate.of(2026, 12, 1), "b")

        assertEquals(1, service.list(YearMonth.of(2026, 11), null).size)
        assertEquals(1, service.list(null, Category.HEALTH).size)
        assertTrue(service.delete(first.id))
        assertEquals(1, repo.stored.size)
    }

    @Test
    fun `service reloads existing data at construction time`() {
        val repo = FakeRepository()
        repo.stored = listOf(
            Payment("existing", LocalDate.of(2026, 11, 1), Money.parse("7.00")!!, Category.FOOD)
        )
        val service = PaymentService(repo)
        assertEquals("7.00", service.report(YearMonth.of(2026, 11), 5).total.toString())
    }
}
