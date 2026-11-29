package com.zhaoyuge.paymenttracker.service

import com.zhaoyuge.paymenttracker.domain.Category
import com.zhaoyuge.paymenttracker.domain.Money
import com.zhaoyuge.paymenttracker.domain.MonthReport
import com.zhaoyuge.paymenttracker.domain.Payment
import com.zhaoyuge.paymenttracker.domain.PaymentLedger
import com.zhaoyuge.paymenttracker.storage.PaymentRepository
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

/** Application service: coordinates the ledger and the persistence boundary. */
class PaymentService(private val repository: PaymentRepository) {

    private val ledger = PaymentLedger()

    init {
        repository.load().forEach { ledger.add(it) }
    }

    fun add(amount: Money, category: Category, date: LocalDate, description: String): Payment {
        val payment = Payment(
            id = UUID.randomUUID().toString(),
            date = date,
            amount = amount,
            category = category,
            description = description.trim()
        )
        ledger.add(payment)
        repository.save(ledger.all())
        return payment
    }

    fun list(month: YearMonth?, category: Category?): List<Payment> {
        val payments = if (month == null) ledger.all() else ledger.inMonth(month)
        return if (category == null) {
            payments
        } else {
            payments.filter { it.category == category }
        }
    }

    fun report(month: YearMonth, limit: Int): MonthReport = MonthReport(
        month = month,
        total = ledger.totalInMonth(month),
        byCategory = ledger.categoryTotals(month),
        topPayments = ledger.topPayments(month, limit)
    )

    fun delete(id: String): Boolean {
        val removed = ledger.remove(id)
        if (removed) repository.save(ledger.all())
        return removed
    }

    fun months(): List<YearMonth> = ledger.months()
}
