package com.zhaoyuge.paymenttracker.domain

import java.time.YearMonth

/** Aggregated view of one month, produced for the `report` command. */
data class MonthReport(
    val month: YearMonth,
    val total: Money,
    val byCategory: List<PaymentLedger.CategoryTotal>,
    val topPayments: List<Payment>
)
