package com.zhaoyuge.paymenttracker.domain

import java.time.YearMonth
import java.util.EnumMap
import java.util.PriorityQueue
import java.util.TreeMap

/**
 * In-memory ledger backed by two purpose-built indexes.
 *
 * Why two data structures (rather than one flat list):
 *  1. [byMonth] is a TreeMap keyed by YearMonth. Alphabetical/chronological
 *     ordering is free, and `subMap` gives O(log n + k) range reports for a
 *     month or a span of months without scanning every payment.
 *  2. [byCategory] is an EnumMap keyed by Category. For a fixed, small enum
 *     domain an EnumMap is more compact and faster than a HashMap, and it
 *     makes the "top spending by category" query a simple iteration.
 *
 * Both indexes point at the same immutable [Payment] objects, so there is no
 * duplicated state to keep in sync beyond add/remove operations.
 */
class PaymentLedger {

    private val byMonth: TreeMap<YearMonth, MutableList<Payment>> = TreeMap()
    private val byCategory: EnumMap<Category, MutableList<Payment>> = EnumMap(Category::class.java)
    private val byId: MutableMap<String, Payment> = LinkedHashMap()

    val size: Int get() = byId.size

    fun add(payment: Payment) {
        require(!byId.containsKey(payment.id)) { "Duplicate payment id: ${payment.id}" }
        byId[payment.id] = payment
        byMonth.computeIfAbsent(YearMonth.from(payment.date)) { mutableListOf() }.add(payment)
        byCategory.computeIfAbsent(payment.category) { mutableListOf() }.add(payment)
    }

    fun remove(id: String): Boolean {
        val payment = byId.remove(id) ?: return false
        byMonth[YearMonth.from(payment.date)]?.remove(payment)
        byCategory[payment.category]?.remove(payment)
        if (byMonth[YearMonth.from(payment.date)]?.isEmpty() == true) {
            byMonth.remove(YearMonth.from(payment.date))
        }
        return true
    }

    fun all(): List<Payment> = byId.values.toList()

    fun find(id: String): Payment? = byId[id]

    /** All payments in a given calendar month, in insertion order. */
    fun inMonth(month: YearMonth): List<Payment> = byMonth[month]?.toList().orEmpty()

    /**
     * Payments in an inclusive month range. The TreeMap's `subMap` view selects only the
     * relevant month buckets, so this costs O(log n + k) instead of scanning every payment.
     */
    fun inRange(from: YearMonth, to: YearMonth): List<Payment> {
        require(!from.isAfter(to)) { "from month must not be after to month" }
        return byMonth.subMap(from, true, to, true).values.flatten()
    }

    /** Total amount across an inclusive month range, reusing the sorted index. */
    fun totalInRange(from: YearMonth, to: YearMonth): Money =
        inRange(from, to).fold(Money.ZERO) { acc, payment -> acc + payment.amount }

    /** Total in a month; uses the TreeMap index directly, O(k) in month size. */
    fun totalInMonth(month: YearMonth): Money =
        inMonth(month).fold(Money.ZERO) { acc, payment -> acc + payment.amount }

    /**
     * Category totals for a month, sorted by amount descending.
     * Iterates the EnumMap (fixed small key set) and aggregates with Money.
     */
    fun categoryTotals(month: YearMonth): List<CategoryTotal> {
        val totals: EnumMap<Category, Money> = EnumMap(Category::class.java)
        inMonth(month).forEach { payment ->
            totals[payment.category] = (totals[payment.category] ?: Money.ZERO) + payment.amount
        }
        return totals.entries
            .map { CategoryTotal(it.key, it.value) }
            .sortedByDescending { it.total }
    }

    /**
     * The [limit] largest payments in a month, using a min-heap of fixed size.
     * O(k log limit) instead of O(k log k) for a full sort — a real use of a
     * priority queue when k is large and only the top few are wanted.
     */
    fun topPayments(month: YearMonth, limit: Int): List<Payment> {
        require(limit > 0) { "limit must be positive" }
        val minHeap = PriorityQueue(compareBy<Payment> { it.amount }.thenBy { it.id })
        for (payment in inMonth(month)) {
            if (minHeap.size < limit) {
                minHeap.add(payment)
            } else if (payment.amount > minHeap.peek().amount) {
                minHeap.poll()
                minHeap.add(payment)
            }
        }
        return minHeap.toList().sortedByDescending { it.amount }
    }

    /** Months present in the ledger, in chronological order (TreeMap ordering). */
    fun months(): List<YearMonth> = byMonth.keys.toList()

    data class CategoryTotal(val category: Category, val total: Money)
}
