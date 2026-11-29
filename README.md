# payment-tracker

A small but non-trivial **command-line expense tracker** written in Kotlin, built with Gradle.
It is the individual assessment (Assignment 1) for *Software Development Tools* at NUIST–SETU.
The application records payments, groups them by category, and produces monthly reports, while
the repository demonstrates a professional single-developer toolchain: a written branching model,
pull requests, a reproducible Gradle build, automated tests with coverage, and static analysis.

## Purpose

Track personal spending from the terminal:

- **add** a payment (amount, category, date, optional description);
- **list** payments, optionally filtered by month and/or category;
- **report** a month with category totals and the largest payments;
- **delete** a payment by id.

Data is persisted to a local CSV file, so it survives between runs. All monetary arithmetic uses
`BigDecimal` (via the `Money` value object), never floating point.

## Build and run

Requirements: JDK 17+ (the build pins the toolchain to 17). No separate Kotlin or Gradle
installation is needed — the Gradle wrapper downloads Gradle 8.9 on first use.

```bash
# Build, run tests and static analysis in one command (the assessment quality gate)
./gradlew build

# Generate coverage report separately (also produced automatically after `test`)
./gradlew jacocoTestReport

# Run the CLI directly from the built distribution
./gradlew installDist
./build/install/payment-tracker/bin/payment-tracker add --amount 12.50 --category food --date 2026-11-03 --description lunch
./build/install/payment-tracker/bin/payment-tracker report --month 2026-11 --limit 5
./build/install/payment-tracker/bin/payment-tracker list --month 2026-11
./build/install/payment-tracker/bin/payment-tracker delete --id <uuid>
./build/install/payment-tracker/bin/payment-tracker help
```

On Windows use `gradlew.bat` and `build\install\payment-tracker\bin\payment-tracker.bat`.

The data file defaults to `~/.payment-tracker/payments.csv`. Override it with the
`PAYMENT_TRACKER_DATA` environment variable (useful in tests and demonstrations).

### Windows note: username containing an apostrophe

On a Windows account whose home path contains an apostrophe (e.g. `C:\Users\k'k`), Java's
`@argfile` parsing of the Gradle test classpath can fail with
`ClassNotFoundException: GradleWorkerMain`. This is an environment quirk, not a project fault.
If it happens, point the Gradle user home at a path without an apostrophe:

```powershell
$env:GRADLE_USER_HOME = 'C:\GradleHome'
.\gradlew.bat build
```

## Architecture

```
com.zhaoyuge.paymenttracker
├── Main.kt                  CLI entry, command dispatch, exit codes, output formatting
├── cli/
│   ├── Command.kt           sealed Command hierarchy (Add/List/Report/Delete/Help)
│   ├── ParseResult.kt       sealed ParseResult (Ok / Error) — explicit parse failures
│   └── CommandParser.kt     hand-written option parser + validation
├── domain/
│   ├── Money.kt             BigDecimal value object, fixed 2dp, parse/compare/add
│   ├── Category.kt          enum with stable persisted key + display name
│   ├── Payment.kt           immutable record with invariants
│   ├── PaymentLedger.kt     in-memory store with two purpose-built indexes (see below)
│   └── MonthReport.kt       read model for the `report` command
├── storage/
│   ├── PaymentRepository.kt persistence interface (fakeable in tests)
│   └── CsvPaymentRepository.kt CSV implementation with atomic writes and RFC-4180 quoting
└── service/
    └── PaymentService.kt    application service coordinating ledger + repository
```

Layering: `cli → service → domain / storage`. Domain types never depend on the CLI or on CSV
formatting; the service is the only place that mutates state and triggers persistence.

### Data structures used for a real purpose

`PaymentLedger` deliberately uses two indexes rather than one flat list:

1. **`TreeMap<YearMonth, MutableList<Payment>>`** — keeps months in chronological order and
   makes a monthly report an O(k) lookup of one bucket instead of an O(n) scan of all payments;
   `months()` is naturally sorted for free.
2. **`EnumMap<Category, MutableList<Payment>>`** — compact, fast keying for a fixed enum domain;
   powers the category-totals view used by `report`.

Additionally, `topPayments(month, limit)` uses a fixed-size **min-heap (`PriorityQueue`)** so
the top-N payments cost O(k log limit) rather than sorting every payment O(k log k).

See [`docs/architecture.md`](docs/architecture.md) for decisions and alternatives considered.

## Testing and analysis results

- **26 JUnit 5 tests** covering domain logic (money arithmetic, month/category aggregation,
  ordering, duplicate ids), CLI parsing (valid commands, missing/invalid options, malformed
  input), CSV round-trip and corruption handling, service behaviour and exit codes.
- **`./gradlew test`** runs tests; `jacocoTestReport` is wired as a `finalizedBy` task, so a
  normal `build` always generates coverage.
- **JaCoCo coverage** (last verified run): **83.4% instructions (1957/2346)** and
  **74.2% branches (135/182)**. Reports: `build/reports/jacoco/test/html/index.html`.
- **Detekt 1.23.6** static analysis runs as part of `check` with the project config in
  `config/detekt/detekt.yml`; zero findings at submission. Suppressions, if any, are documented
  in [`docs/static-analysis.md`](docs/static-analysis.md).

## Reflection: what the toolchain changed

Working through a real toolchain changed the way the work was done in four concrete ways:

1. **The wrapper made the build reproducible.** Committing `gradlew` and pinning every version
   (Kotlin 1.9.24, JUnit 5.10.2, Detekt 1.23.6, JaCoCo via Gradle) meant the same build ran on
   two different machines without "works on my machine" surprises.
2. **Tests came before the final implementation.** Writing parser and ledger tests forced the
   error cases (bad amount, unknown category, missing option) to be designed explicitly via
   `ParseResult`, instead of being discovered by manual trial and error.
3. **Static analysis caught style and API issues early.** Detekt flagged a hand-thrown
   `IllegalArgumentException` (replaced with `require`) and two `?: empty` idioms (replaced with
   `orEmpty`), improving the code without subjective review.
4. **The quality gate is automatic.** `check` depends on both tests and Detekt, so `./gradlew
   build` is a single command that answers "is this ready to submit?"

## Branching, PRs and project record

See [`BRANCHING.md`](BRANCHING.md) for the written branching model and the four feature branches
merged through pull requests. See [`PROJECT_RECORD.md`](PROJECT_RECORD.md) for the weekly record
of decisions and toolchain state.

## References

- Kotlin language documentation — https://kotlinlang.org/docs/home.html
- Gradle user guide (wrapper, toolchains, JaCoCo) — https://docs.gradle.org/current/userguide/
- JUnit 5 user guide — https://junit.org/junit5/docs/current/user-guide/
- Detekt documentation — https://detekt.dev/docs/introduction/
- JaCoCo documentation — https://www.jacoco.org/jacoco/trunk/doc/
