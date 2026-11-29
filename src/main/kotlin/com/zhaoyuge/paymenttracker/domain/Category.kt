package com.zhaoyuge.paymenttracker.domain

/**
 * Spending categories for the expense tracker.
 *
 * The stable [key] is what the CLI accepts and what is persisted in CSV, so the
 * display name may be changed without breaking stored data.
 */
enum class Category(val key: String, val displayName: String) {
    FOOD("food", "Food"),
    TRANSPORT("transport", "Transport"),
    HOUSING("housing", "Housing"),
    UTILITIES("utilities", "Utilities"),
    SHOPPING("shopping", "Shopping"),
    ENTERTAINMENT("entertainment", "Entertainment"),
    HEALTH("health", "Health"),
    EDUCATION("education", "Education"),
    OTHER("other", "Other");

    companion object {
        /** Case-insensitive lookup by either the persisted key or the enum name. */
        fun from(value: String): Category? =
            entries.firstOrNull { it.key.equals(value, ignoreCase = true) || it.name.equals(value, ignoreCase = true) }

        fun keys(): String = entries.joinToString(", ") { it.key }
    }
}
