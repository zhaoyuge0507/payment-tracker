# Project record

Updated weekly as work progresses. The remote repository is the authoritative copy; this record
is kept *in* the repository so decisions and toolchain state can be read alongside the commits.

## Week 2 — domain assigned, repository and branching model

- **Decision:** domain = expense tracker with categories and monthly totals ("payment tracker"),
  one of the three domains offered in the brief.
- **Decision:** language Kotlin, build tool Gradle 8.9 (wrapper committed), JDK 17 toolchain.
- **Decision:** written branching model with four feature branches merged via pull requests;
  `main` never receives direct commits. See `BRANCHING.md`.
- **Evidence:** repository created; `BRANCHING.md` added.

## Week 3 — build baseline

- **Decision:** all versions pinned in `build.gradle.kts` (Kotlin 1.9.24, JUnit 5.10.2,
  Detekt 1.23.6); repositories centralised in `settings.gradle.kts` with
  `FAIL_ON_PROJECT_REPOS`.
- **Decision:** `test` finalized by `jacocoTestReport`; `check` depends on Detekt, so a single
  `./gradlew build` is the quality gate.
- **Evidence:** clean-clone `./gradlew build` succeeds.

## Week 4 — domain model, CLI and persistence

- **Decision:** `Money` wraps `BigDecimal`, fixed two decimals; `Double` rejected for accuracy.
- **Decision:** CSV persistence with atomic writes and RFC-4180 quoting; no external database.
- **Decision:** two indexes in `PaymentLedger` (TreeMap by month, EnumMap by category) plus a
  min-heap for top-N, each chosen for a concrete query. See `docs/architecture.md`.
- **Evidence:** working CLI with `add`, `list`, `report`, `delete`, `help`.

## Week 5 — tests and static analysis

- **Decision:** explicit `ParseResult` sealed type for parser failures; exceptions reserved for
  corrupt persisted data.
- **Decision:** Detekt default rule set with a small, documented config; no source suppressions
  — findings were fixed instead. See `docs/static-analysis.md`.
- **Evidence:** 26 tests pass; JaCoCo 83.4% instructions / 74.2% branches; Detekt zero findings.

## Week 6 — submission and demonstration

- **Decision:** tag the submission commit `v1.0.0`; submit PDF exported from this Markdown plus
  the repository URL and tag.
- **Evidence:** report, tag, live demonstration of build → tests → analysis → CLI.
