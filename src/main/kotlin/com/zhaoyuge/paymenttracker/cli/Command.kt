package com.zhaoyuge.paymenttracker.cli

import com.zhaoyuge.paymenttracker.domain.Category
import com.zhaoyuge.paymenttracker.domain.Money
import java.time.LocalDate
import java.time.YearMonth

/** Parsed, validated commands. The CLI never passes raw strings to the service. */
sealed interface Command {
    data class Add(
        val amount: Money,
        val category: Category,
        val date: LocalDate,
        val description: String
    ) : Command

    data class ListPayments(val month: YearMonth?, val category: Category?) : Command

    data class Report(val month: YearMonth, val limit: Int) : Command

    data class Delete(val id: String) : Command

    data object Help : Command
}
