package com.zhaoyuge.paymenttracker.domain

import java.time.LocalDate

/**
 * Immutable payment record. [description] is free text; [category] drives grouping.
 */
data class Payment(
    val id: String,
    val date: LocalDate,
    val amount: Money,
    val category: Category,
    val description: String = ""
) {
    init {
        require(id.isNotBlank()) { "Payment id must not be blank" }
        require(description.length <= MAX_DESCRIPTION_LENGTH) {
            "Description must be at most $MAX_DESCRIPTION_LENGTH characters"
        }
    }

    companion object {
        const val MAX_DESCRIPTION_LENGTH = 120
    }
}
