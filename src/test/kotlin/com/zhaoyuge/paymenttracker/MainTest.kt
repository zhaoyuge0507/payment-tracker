package com.zhaoyuge.paymenttracker

import com.zhaoyuge.paymenttracker.service.PaymentService
import com.zhaoyuge.paymenttracker.storage.PaymentRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.io.PrintStream

class MainTest {

    private class FakeRepository : PaymentRepository {
        var stored = listOf<com.zhaoyuge.paymenttracker.domain.Payment>()
        override fun load() = stored
        override fun save(payments: List<com.zhaoyuge.paymenttracker.domain.Payment>) {
            stored = payments
        }
    }

    @Test
    fun `runCommand returns exit code 2 for invalid input`() {
        val service = PaymentService(FakeRepository())
        assertEquals(2, runCommand(arrayOf("add", "--amount", "bad"), service))
    }

    @Test
    fun `runCommand adds a payment and returns zero`() {
        val service = PaymentService(FakeRepository())
        val code = runCommand(
            arrayOf("add", "--amount", "9.99", "--category", "food", "--date", "2026-11-29"),
            service
        )
        assertEquals(0, code)
        assertEquals(1, service.list(null, null).size)
    }

    @Test
    fun `help prints usage to stdout`() {
        val service = PaymentService(FakeRepository())
        val original = System.out
        val buffer = ByteArrayOutputStream()
        try {
            System.setOut(PrintStream(buffer))
            assertEquals(0, runCommand(arrayOf("help"), service))
        } finally {
            System.setOut(original)
        }
        val output = buffer.toString("UTF-8")
        assertEquals(true, output.contains("payment-tracker"))
        assertEquals(true, output.contains("report --month"))
    }

    @Test
    fun `delete of unknown id returns exit code 1`() {
        val service = PaymentService(FakeRepository())
        assertEquals(1, runCommand(arrayOf("delete", "--id", "missing"), service))
    }

    @Test
    fun `extractDataOption removes the global option and keeps command arguments`() {
        val result = extractDataOption(arrayOf("--data", "C:\\tmp\\p.csv", "add", "--amount", "1"))
        assertEquals("C:\\tmp\\p.csv", result.first)
        assertEquals(listOf("add", "--amount", "1"), result.second.toList())
    }

    @Test
    fun `extractDataOption leaves a missing value for the parser to reject`() {
        val result = extractDataOption(arrayOf("help", "--data"))
        assertNull(result.first)
        assertEquals(listOf("help", "--data"), result.second.toList())
    }
}
