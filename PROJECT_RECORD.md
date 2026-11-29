# Project record

The remote repository on GitHub is the authoritative copy. This record lives in the repository so
decisions can be read next to the commits that implemented them.

## Timeline note — read first

The assessment brief was released late and the submission window was short, so a literal
“week 2 → week 6” pull-request cadence was not possible. The work was carried out in a compressed
session on **2026-11-29**. This record describes what actually happened: an initial implementation
series on `main`, followed by four genuine feature branches, each delivered through its own pull
request. No commit or PR dates were back-dated, and no history was rewritten to imitate a weekly
workflow.

## Initial implementation — 2026-11-29 (commits `119fbf9` … `e0d1966`)

| Commit | Content |
| --- | --- |
| `119fbf9` | Gradle 8.9 wrapper, pinned Kotlin/JUnit/Detekt versions, JDK 17 toolchain, `.gitignore` |
| `b65d859` | Domain model: `Money`, `Category`, `Payment`, indexed `PaymentLedger` |
| `b6687ce` | CSV persistence with atomic writes and RFC-4180 quoting |
| `b9eb554` | Hand-written CLI parser, `ParseResult`, service layer, `Main` entry point |
| `9622ae8` | JUnit suite for domain, CLI, storage, service and exit codes |
| `e0d1966` | README, architecture note, static-analysis note, branching model, this record |

Decisions made in this series:

- **Domain:** expense tracker with categories and monthly totals (“payment tracker”), one of the
  three domains offered in the brief.
- **Language and build:** Kotlin + Gradle 8.9 wrapper + JDK 17 toolchain; all dependency versions
  pinned; repositories centralised in `settings.gradle.kts` with `FAIL_ON_PROJECT_REPOS`.
- **Money:** `BigDecimal` inside a `Money` value object, fixed two decimals; floating point rejected.
- **Persistence:** local CSV with atomic writes; no external database, so a clean clone has no
  setup step.
- **Data structures:** `TreeMap` by month, `EnumMap` by category, and a fixed-size min-heap for
  top-N payments. Each exists for a concrete query, not for decoration.
- **Quality gate:** `check` depends on tests and Detekt; `test` is finalized by `jacocoTestReport`;
  therefore one `./gradlew build` answers “is this ready to submit?”
- **Initial tag:** `v1.0.0` on `e0d1966`, kept as the record of the initial implementation.

## Feature-branch round — 2026-11-29

Each branch was created from `main`, carried one coherent change, was verified with the local
`build` command, and was merged through a pull request. The order below is the merge order.

| PR | Branch | Commit | Change |
| --- | --- | --- | --- |
| 1 | `feature/build-baseline` | `cd66826` | GitHub Actions workflow running `./gradlew build` on push and PR |
| 2 | `feature/domain-and-storage` | `e682700` | `inRange` / `totalInRange` using `TreeMap.subMap`, with tests |
| 3 | `feature/cli-and-service` | `05f712a` | Global `--data <path>` option, help text and tests |
| 4 | `feature/tests-and-docs` | this branch | Honest project record, PR map, README updates and final tag |

## Final state

- **Final tag:** `v1.1.0` on the last merged commit; `v1.0.0` remains as the initial baseline.
- **Verification after the PRs:** 30 JUnit tests pass; JaCoCo 83.6% instructions (2084/2494) and
  74.2% branches (147/198); Detekt reports zero findings. This was checked locally by merging all
  four branches into a temporary verification branch before the PRs were merged on GitHub.
- **Branch protection:** `BRANCHING.md` documents `main` as protected. Enabling the rule under
  GitHub **Settings → Branches** is the last manual repository step; the PR flow itself was
  followed for all four merges.
