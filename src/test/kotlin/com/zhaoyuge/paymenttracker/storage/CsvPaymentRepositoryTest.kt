package com.zhaoyuge.paymenttracker.storage

import com.zhaoyuge.paymenttracker.domain.Category
import com.zhaoyuge.paymenttracker.domain.Money
import com.zhaoyuge.paymenttracker.domain.Payment
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.time.LocalDate

class CsvPaymentRepositoryTest {

    @TempDir
    lateinit var tempDir: Path

    @Test
    fun `save then load round-trips payments`() {
        val repo = CsvPaymentRepository(tempDir.resolve("payments.csv"))
        val payments = listOf(
            Payment("a", LocalDate.of(2026, 11, 1), Money.parse("10.50")!!, Category.FOOD, "lunch"),
            Payment("b", LocalDate.of(2026, 11, 2), Money.parse("3.00")!!, Category.TRANSPORT, "bus, return")
        )

        repo.save(payments)
        val loaded = repo.load()

        assertEquals(payments, loaded)
    }

    @Test
    fun `loading a missing file returns an empty list`() {
        val repo = CsvPaymentRepository(tempDir.resolve("does-not-exist.csv"))
        assertEquals(emptyList<Payment>(), repo.load())
    }

    @Test
    fun `malformed rows are rejected with a line number`() {
        val file = tempDir.resolve("bad.csv")
        file.toFile().writeText("${CsvPaymentRepository.HEADER}\nbad,row,only,three\n")
        val repo = CsvPaymentRepository(file)

        val error = org.junit.jupiter.api.Assertions.assertThrows(java.io.IOException::class.java) { repo.load() }
        assertEquals(true, error.message?.contains("line 2"))
    }
}
