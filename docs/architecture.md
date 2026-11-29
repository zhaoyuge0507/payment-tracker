# Architecture notes

This note records the design decisions behind `payment-tracker` and the alternatives that were
considered, as required by the assessment's "decisions justified rather than described" criterion.

## 1. Why a command-line application with CSV persistence

The brief asks for a small, non-trivial domain that persists its data. CSV was chosen over a
database because:

- it has no external dependency, so a clean clone builds and runs on a laboratory machine with
  nothing but a JDK;
- it is human-readable, which makes the persisted state inspectable during a demonstration;
- the volume of data is small, so a full load / full save cycle on each mutation is acceptable.

The trade-off is that concurrent writers are not supported. That is acceptable for a single-user
CLI and is stated here explicitly.

## 2. Money representation

`Money` wraps `BigDecimal` and normalises every value to two decimal places at construction.
`Double` was rejected because repeated additions of values such as `0.10` accumulate binary
floating-point error, which is unacceptable for financial data. `parse` rejects zero, negative
and over-precise input so invalid amounts never enter the domain.

## 3. Two indexes in PaymentLedger

The brief requires at least two non-trivial data structures used for a real purpose.

- **TreeMap by month** (`YearMonth` → payments). A flat list would require scanning every
  payment to answer "total for November". The TreeMap bucket gives the answer in O(k) for a
  month of k payments, and its sorted keys make `months()` chronological with no extra sort.
- **EnumMap by category** (`Category` → payments). Because the key set is a fixed, small enum,
  an EnumMap is more compact and faster than a HashMap and makes category totals a short
  iteration. Category is also the enum used by CLI validation, so the same vocabulary is used
  end to end.
- **PriorityQueue for top-N**. `topPayments(month, limit)` keeps a min-heap of at most `limit`
  elements, giving O(k log limit) instead of sorting all k payments. For the small data here the
  difference is minor, but it is a deliberate, documented choice of the right structure.

Both indexes reference the same immutable `Payment` objects; `add` and `remove` update all
indexes together so there is no duplicated mutable state.

## 4. Explicit result type instead of exceptions for parsing

`CommandParser.parse` returns `ParseResult.Ok | Error`. Exceptions were reserved for genuinely
exceptional conditions (a corrupt CSV file), while user input errors are ordinary, expected
events. This makes every failure mode visible in the type signature and lets the parser be
tested without asserting on exception messages.

## 5. Separation of service and persistence

`PaymentService` depends on the `PaymentRepository` interface, not on the CSV class. This keeps
domain logic independent of file format and allows a small in-memory fake repository in tests.
Writes are atomic: `CsvPaymentRepository` writes to a temp file and moves it into place, so an
interrupted run cannot leave a half-written file that would fail the next `load`.

## 6. Build and quality gate

- Gradle wrapper (8.9) and pinned dependency versions give a reproducible build.
- `test` is finalized by `jacocoTestReport`, so coverage evidence is produced on every build.
- `check` depends on Detekt, so `./gradlew build` fails on either a test failure or a static
  analysis finding. This single command is the quality gate used in the demonstration.

Alternatives considered: Maven (rejected — the brief specifies Gradle); a third-party CLI
library (rejected — unnecessary dependency and version to pin); an embedded database such as
SQLite (rejected — heavier setup, little benefit at this scale).
