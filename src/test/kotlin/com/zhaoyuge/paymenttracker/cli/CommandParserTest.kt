package com.zhaoyuge.paymenttracker.cli

import com.zhaoyuge.paymenttracker.domain.Category
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.YearMonth

class CommandParserTest {

    private val parser = CommandParser()

    private fun errorMessage(args: Array<String>): String {
        val result = parser.parse(args)
        assertTrue(result is ParseResult.Error, "Expected an error for ${args.toList()}")
        return (result as ParseResult.Error).message
    }

    @Test
    fun `valid add command is parsed`() {
        val result = parser.parse(
            arrayOf("add", "--amount", "12.50", "--category", "food", "--date", "2026-11-29", "--description", "lunch")
        )
        assertTrue(result is ParseResult.Ok)
        val command = (result as ParseResult.Ok).command as Command.Add
        assertEquals("12.50", command.amount.toString())
        assertEquals(Category.FOOD, command.category)
        assertEquals(LocalDate.of(2026, 11, 29), command.date)
        assertEquals("lunch", command.description)
    }

    @Test
    fun `add without required options reports the missing option`() {
        assertTrue(errorMessage(arrayOf("add")).contains("--amount"))
        assertTrue(errorMessage(arrayOf("add", "--amount", "5")).contains("--category"))
    }

    @Test
    fun `invalid amount category and date are reported clearly`() {
        val invalidAmount = errorMessage(
            arrayOf("add", "--amount", "-1", "--category", "food", "--date", "2026-11-29")
        )
        val invalidCategory = errorMessage(
            arrayOf("add", "--amount", "1", "--category", "nope", "--date", "2026-11-29")
        )
        val invalidDate = errorMessage(
            arrayOf("add", "--amount", "1", "--category", "food", "--date", "29-11-2026")
        )
        assertTrue(invalidAmount.contains("Invalid amount"))
        assertTrue(invalidCategory.contains("Unknown category"))
        assertTrue(invalidDate.contains("Invalid date"))
    }

    @Test
    fun `list accepts optional filters and rejects bad month`() {
        val result = parser.parse(arrayOf("list", "--month", "2026-11", "--category", "transport"))
        val command = (result as ParseResult.Ok).command as Command.ListPayments
        assertEquals(YearMonth.of(2026, 11), command.month)
        assertEquals(Category.TRANSPORT, command.category)

        assertTrue(errorMessage(arrayOf("list", "--month", "not-a-month")).contains("Invalid month"))
    }

    @Test
    fun `report validates month and limit`() {
        val result = parser.parse(arrayOf("report", "--month", "2026-11", "--limit", "3"))
        val command = (result as ParseResult.Ok).command as Command.Report
        assertEquals(3, command.limit)

        assertTrue(errorMessage(arrayOf("report", "--month", "2026-11", "--limit", "0")).contains("positive"))
        assertTrue(errorMessage(arrayOf("report", "--month", "2026-11", "--limit", "abc")).contains("positive"))
    }

    @Test
    fun `malformed option sequences and unknown commands are rejected`() {
        assertTrue(errorMessage(arrayOf("add", "--amount")).contains("requires a value"))
        assertTrue(errorMessage(arrayOf("add", "stray", "--amount", "1")).contains("Unexpected argument"))
        assertTrue(errorMessage(arrayOf("frobnicate")).contains("Unknown command"))
        assertTrue(errorMessage(emptyArray()).contains("No command"))
    }

    @Test
    fun `help variants succeed`() {
        assertTrue(parser.parse(arrayOf("help")) is ParseResult.Ok)
        assertTrue(parser.parse(arrayOf("--help")) is ParseResult.Ok)
    }

    @Test
    fun `description longer than the domain limit is rejected at parse time`() {
        val tooLong = "x".repeat(121)
        val args = arrayOf(
            "add", "--amount", "1", "--category", "food",
            "--date", "2026-11-29", "--description", tooLong
        )
        assertTrue(errorMessage(args).contains("Description too long"))
    }
}
