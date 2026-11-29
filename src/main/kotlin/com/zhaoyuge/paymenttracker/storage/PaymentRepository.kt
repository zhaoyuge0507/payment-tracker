package com.zhaoyuge.paymenttracker.storage

import com.zhaoyuge.paymenttracker.domain.Payment

/** Persistence boundary for the ledger. Kept small so it can be faked in tests. */
interface PaymentRepository {
    fun load(): List<Payment>
    fun save(payments: List<Payment>)
}
