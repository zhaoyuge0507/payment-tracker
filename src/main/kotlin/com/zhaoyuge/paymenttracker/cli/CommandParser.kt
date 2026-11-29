package com.zhaoyuge.paymenttracker.cli

import com.zhaoyuge.paymenttracker.domain.Category
import com.zhaoyuge.paymenttracker.domain.Money
import com.zhaoyuge.paymenttracker.domain.Payment
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeParseException

/**
 * Hand-written argument parser — no third-party CLI dependency, so the build
 * has fewer pinned versions and parsing behaviour is fully under our control.
 *
 * Supported forms:
 *   add --amount 12.50 --category food --date 2026-11-29 [--description "lunch"]
 *   list [--month 2026-11] [--category food]
 *   report --month 2026-11 [--limit 5]
 *   delete --id <id>
 *   help
 */
class CommandParser {

    fun parse(args: Array<String>): ParseResult {
        if (args.isEmpty()) return ParseResult.Error("No command given. Try 'help'.")
        val parsed = parseOptions(args.drop(1))
        if (parsed is OptionsResult.Error) return ParseResult.Error(parsed.message)
        val options = (parsed as OptionsResult.Ok).options

        return when (args[0].lowercase()) {
            "help", "-h", "--help" -> ParseResult.Ok(Command.Help)
            "add" -> parseAdd(options)
            "list" -> parseList(options)
            "report" -> parseReport(options)
            "delete" -> parseDelete(options)
            else -> ParseResult.Error("Unknown command: ${args[0]}. Try 'help'.")
        }
    }

    private fun parseAdd(options: Map<String, String>): ParseResult {
        val amountRaw = options["amount"] ?: return ParseResult.Error("add requires --amount")
        val amount = Money.parse(amountRaw)
            ?: return ParseResult.Error("Invalid amount: '$amountRaw' (use a positive number with at most 2 decimals)")
        val categoryRaw = options["category"] ?: return ParseResult.Error("add requires --category")
        val category = Category.from(categoryRaw)
            ?: return ParseResult.Error("Unknown category '$categoryRaw'. Valid: ${Category.keys()}")
        val dateRaw = options["date"] ?: return ParseResult.Error("add requires --date (yyyy-MM-dd)")
        val date = parseDate(dateRaw) ?: return ParseResult.Error("Invalid date '$dateRaw' (expected yyyy-MM-dd)")
        val description = options["description"].orEmpty()
        if (description.length > Payment.MAX_DESCRIPTION_LENGTH) {
            return ParseResult.Error("Description too long (max ${Payment.MAX_DESCRIPTION_LENGTH} chars)")
        }
        return ParseResult.Ok(Command.Add(amount, category, date, description))
    }

    private fun parseList(options: Map<String, String>): ParseResult {
        val month = options["month"]?.let {
            parseMonth(it) ?: return ParseResult.Error("Invalid month '$it' (expected yyyy-MM)")
        }
        val category = options["category"]?.let {
            Category.from(it) ?: return ParseResult.Error("Unknown category '$it'. Valid: ${Category.keys()}")
        }
        return ParseResult.Ok(Command.ListPayments(month, category))
    }

    private fun parseReport(options: Map<String, String>): ParseResult {
        val monthRaw = options["month"] ?: return ParseResult.Error("report requires --month (yyyy-MM)")
        val month = parseMonth(monthRaw) ?: return ParseResult.Error("Invalid month '$monthRaw' (expected yyyy-MM)")
        val limit = options["limit"]?.let {
            it.toIntOrNull() ?: return ParseResult.Error("limit must be a positive integer, got '$it'")
        } ?: DEFAULT_LIMIT
        if (limit < 1) return ParseResult.Error("limit must be a positive integer")
        return ParseResult.Ok(Command.Report(month, limit))
    }

    private fun parseDelete(options: Map<String, String>): ParseResult {
        val id = options["id"] ?: return ParseResult.Error("delete requires --id")
        return ParseResult.Ok(Command.Delete(id))
    }

    private fun parseDate(value: String): LocalDate? = try {
        LocalDate.parse(value)
    } catch (e: DateTimeParseException) {
        null
    }

    private fun parseMonth(value: String): YearMonth? = try {
        YearMonth.parse(value)
    } catch (e: DateTimeParseException) {
        null
    }

    /** Turns [option1, value1, option2, value2, ...] into a map, validating shape. */
    private fun parseOptions(tokens: List<String>): OptionsResult {
        val result = mutableMapOf<String, String>()
        var i = 0
        while (i < tokens.size) {
            val token = tokens[i]
            if (!token.startsWith("--")) {
                return OptionsResult.Error("Unexpected argument '$token'")
            }
            val key = token.removePrefix("--")
            if (key.isEmpty()) return OptionsResult.Error("Empty option name")
            if (i + 1 >= tokens.size || tokens[i + 1].startsWith("--")) {
                return OptionsResult.Error("Option '--$key' requires a value")
            }
            result[key] = tokens[i + 1]
            i += 2
        }
        return OptionsResult.Ok(result)
    }

    companion object {
        const val DEFAULT_LIMIT = 5
    }

    /** Internal carrier: an option map or a parse error. Kept separate from ParseResult. */
    private sealed interface OptionsResult {
        data class Ok(val options: Map<String, String>) : OptionsResult
        data class Error(val message: String) : OptionsResult
    }
}
