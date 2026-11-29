package com.zhaoyuge.paymenttracker

import com.zhaoyuge.paymenttracker.cli.Command
import com.zhaoyuge.paymenttracker.cli.CommandParser
import com.zhaoyuge.paymenttracker.cli.ParseResult
import com.zhaoyuge.paymenttracker.service.PaymentService
import com.zhaoyuge.paymenttracker.storage.CsvPaymentRepository
import java.nio.file.Path

/**
 * Entry point for the payment tracker CLI.
 *
 * The file location can be overridden with the PAYMENT_TRACKER_DATA environment
 * variable, which keeps tests and normal use from touching the same data file.
 */
fun main(args: Array<String>) {
    val dataFile = System.getenv("PAYMENT_TRACKER_DATA")
        ?.let { Path.of(it) }
        ?: Path.of(System.getProperty("user.home"), ".payment-tracker", "payments.csv")

    val service = PaymentService(CsvPaymentRepository(dataFile))
    exitCode(runCommand(args, service))
}

/** Separated from main so the runner can be exercised without System.exit. */
fun runCommand(args: Array<String>, service: PaymentService): Int {
    val parseResult = CommandParser().parse(args)
    if (parseResult is ParseResult.Error) {
        System.err.println("error: ${parseResult.message}")
        return 2
    }
    val command = (parseResult as ParseResult.Ok).command

    return when (command) {
        Command.Help -> {
            printHelp()
            0
        }
        is Command.Add -> {
            val payment = service.add(command.amount, command.category, command.date, command.description)
            println("Added ${payment.id}: ${payment.amount} ${payment.category.key} on ${payment.date}")
            0
        }
        is Command.ListPayments -> {
            val payments = service.list(command.month, command.category)
            if (payments.isEmpty()) {
                println("No payments found.")
            } else {
                payments.forEach { println(it) }
            }
            0
        }
        is Command.Report -> {
            printReport(service, command)
            0
        }
        is Command.Delete -> {
            if (service.delete(command.id)) {
                println("Deleted ${command.id}")
                0
            } else {
                System.err.println("error: no payment with id '${command.id}'")
                1
            }
        }
    }
}

private fun printReport(service: PaymentService, command: Command.Report) {
    val report = service.report(command.month, command.limit)
    println("Report for ${report.month}: total ${report.total}")
    println("By category:")
    report.byCategory.forEach { println("  ${it.category.displayName}: ${it.total}") }
    println("Top ${command.limit} payments:")
    report.topPayments.forEach {
        println("  ${it.amount}  ${it.category.key.padEnd(14)} ${it.date}  ${it.description}")
    }
}

private fun printHelp() {
    println(
        """
        payment-tracker — a small command-line expense tracker

        Usage:
          add --amount <number> --category <name> --date <yyyy-MM-dd> [--description <text>]
          list [--month <yyyy-MM>] [--category <name>]
          report --month <yyyy-MM> [--limit <n>]
          delete --id <uuid>
          help

        Categories: ${com.zhaoyuge.paymenttracker.domain.Category.keys()}
        Data file:  override with PAYMENT_TRACKER_DATA environment variable
        """.trimIndent()
    )
}

/** Kept as a function so the exit code is explicit and testable in one place. */
private fun exitCode(code: Int) {
    if (code != 0) kotlin.system.exitProcess(code)
}
