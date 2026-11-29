package com.zhaoyuge.paymenttracker.cli

/**
 * Explicit result type for parsing: either a valid [Command] or a structured
 * error. Using a sealed type instead of exceptions makes every failure mode
 * visible in the signature and easy to test.
 */
sealed interface ParseResult {
    data class Ok(val command: Command) : ParseResult
    data class Error(val message: String) : ParseResult
}
