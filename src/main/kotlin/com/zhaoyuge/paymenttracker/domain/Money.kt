package com.zhaoyuge.paymenttracker.domain

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * A monetary amount, always stored with exactly two decimal places.
 *
 * BigDecimal is used instead of Double so that adding thousands of payments does
 * not accumulate floating-point error; every value is normalised on creation.
 */
class Money private constructor(val amount: BigDecimal) : Comparable<Money> {

    override fun compareTo(other: Money): Int = amount.compareTo(other.amount)

    operator fun plus(other: Money): Money = from(amount.add(other.amount))

    operator fun minus(other: Money): Money = from(amount.subtract(other.amount))

    operator fun times(factor: Int): Money = from(amount.multiply(BigDecimal.valueOf(factor.toLong())))

    override fun equals(other: Any?): Boolean = other is Money && amount.compareTo(other.amount) == 0

    override fun hashCode(): Int = amount.stripTrailingZeros().hashCode()

    override fun toString(): String = amount.toPlainString()

    companion object {
        val ZERO: Money = Money(BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY))

        /** Normalises any BigDecimal to two decimal places, rounding half-up. */
        fun from(value: BigDecimal): Money =
            Money(value.setScale(2, RoundingMode.HALF_UP))

        /**
         * Parses CLI / CSV input. Returns null when the text is not a valid
         * positive decimal amount, so callers can report a validation error.
         */
        fun parse(raw: String): Money? {
            val value = raw.trim().toBigDecimalOrNull() ?: return null
            if (value <= BigDecimal.ZERO || value.scale() > 2) return null
            return from(value)
        }
    }
}
