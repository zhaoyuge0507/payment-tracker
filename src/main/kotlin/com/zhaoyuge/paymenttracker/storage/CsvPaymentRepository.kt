package com.zhaoyuge.paymenttracker.storage

import com.zhaoyuge.paymenttracker.domain.Category
import com.zhaoyuge.paymenttracker.domain.Money
import com.zhaoyuge.paymenttracker.domain.Payment
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * CSV persistence layer.
 *
 * Format: id,date(ISO yyyy-MM-dd),amount,category,description
 * The header line is fixed and a description containing a comma is quoted.
 * Writes are atomic: we write to a temp file in the same directory and then
 * move it into place, so a crash cannot leave a half-written CSV.
 */
class CsvPaymentRepository(private val file: Path) : PaymentRepository {

    override fun load(): List<Payment> {
        if (!Files.exists(file)) return emptyList()
        val result = mutableListOf<Payment>()
        Files.readAllLines(file, StandardCharsets.UTF_8).forEachIndexed { index, line ->
            if (index == 0 && line.startsWith(HEADER)) return@forEachIndexed
            if (line.isBlank()) return@forEachIndexed
            val fields = parseCsvLine(line)
            if (fields.size != FIELD_COUNT) {
                throw IOException("Malformed CSV on line ${index + 1}: expected $FIELD_COUNT fields")
            }
            val date = try {
                LocalDate.parse(fields[1])
            } catch (e: DateTimeParseException) {
                throw IOException("Invalid date on line ${index + 1}: ${fields[1]}", e)
            }
            val amount = Money.parse(fields[2])
                ?: throw IOException("Invalid amount on line ${index + 1}: ${fields[2]}")
            val category = Category.from(fields[3])
                ?: throw IOException("Unknown category on line ${index + 1}: ${fields[3]}")
            result.add(Payment(fields[0], date, amount, category, fields[4]))
        }
        return result
    }

    override fun save(payments: List<Payment>) {
        val parent = file.toAbsolutePath().parent
        if (!Files.exists(parent)) Files.createDirectories(parent)
        val tmp = Files.createTempFile(parent, "payments-", ".tmp")
        try {
            val lines = buildList {
                add(HEADER)
                payments.forEach { payment ->
                    add(
                        listOf(
                            payment.id,
                            payment.date.toString(),
                            payment.amount.toString(),
                            payment.category.key,
                            payment.description
                        ).joinToString(",") { escape(it) }
                    )
                }
            }
            Files.write(tmp, lines, StandardCharsets.UTF_8)
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (e: IOException) {
            Files.deleteIfExists(tmp)
            throw e
        }
    }

    private fun escape(value: String): String =
        if (value.contains(',') || value.contains('"')) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }

    /** Minimal RFC-4180 style parser: handles quoted fields and doubled quotes. */
    private fun parseCsvLine(line: String): List<String> {
        val fields = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    current.append('"')
                    i++
                }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> {
                    fields.add(current.toString())
                    current.clear()
                }
                else -> current.append(c)
            }
            i++
        }
        fields.add(current.toString())
        return fields
    }

    companion object {
        const val HEADER = "id,date,amount,category,description"
        const val FIELD_COUNT = 5
    }
}
