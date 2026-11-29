# Branching model

The remote repository on GitHub is the authoritative copy. `main` is always green: every change
reaches it through a pull request whose checks (`./gradlew build`: compile + tests + Detekt) pass.

## Branches

| Branch | Purpose |
| --- | --- |
| `main` | Protected, always buildable. Tagged for submission (`v1.1.0`); `v1.0.0` marks the initial baseline. |
| `feature/build-baseline` | Gradle wrapper, pinned dependencies, toolchain, `.gitignore`. |
| `feature/domain-and-storage` | Domain model (`Money`, `Category`, `Payment`, `PaymentLedger`) and CSV persistence. |
| `feature/cli-and-service` | Command parser, result types, service layer and `Main` entry point. |
| `feature/tests-and-docs` | JUnit test suite, JaCoCo wiring, Detekt config, README and architecture notes. |

## Workflow

1. Create a feature branch from `main`: `git switch -c feature/<name>`.
2. Commit in small, narrative steps (e.g. `add Money value object`, `wire JaCoCo into build`).
   The commit history must read as a story of the work, not as one final dump.
3. Push the branch and open a pull request. The PR description states what changed and why.
4. Run `./gradlew build` locally; the same command is the CI quality gate.
5. Merge the PR into `main` (squash or merge commit, with a clear message).
6. Tag the submission commit: `git tag -a v1.1.0 -m "Assignment 1 submission" && git push --tags`.

## Pull requests actually delivered

The brief was issued late, so the four PRs were completed in a compressed session on 2026-11-29
rather than spread across four separate weeks. Each branch started from `main`, carried one
coherent change, passed the local `build` command, and was merged through a pull request. See
`PROJECT_RECORD.md` for the full commit map.

| PR | Branch | Commit | Change |
| --- | --- | --- | --- |
| 1 | `feature/build-baseline` | `cd66826` | CI workflow running `./gradlew build` on push and PR |
| 2 | `feature/domain-and-storage` | `e682700` | Month-range queries via `TreeMap.subMap`, with tests |
| 3 | `feature/cli-and-service` | `05f712a` | Global `--data <path>` option, help text and tests |
| 4 | `feature/tests-and-docs` | this branch | Honest record, PR map, README updates and final tag |

## Quality gate

`build` = compile + `test` (JUnit 5) + `jacocoTestReport` + `detekt`. A PR whose build fails is
not merged. This mirrors the assessment requirement that the submitted tag builds and tests
successfully on a laboratory machine.

## Demonstration script (10 minutes)

1. `git log --oneline --graph` — narrate the four feature branches and their PRs.
2. Clean-clone check: `git clone <url>` then `./gradlew build` — show reproducible build.
3. `./gradlew test` — show the 26 tests passing and open the JaCoCo HTML report.
4. `./gradlew detekt` — show zero findings.
5. Live CLI: `add` two payments, `report --month 2026-11`, `list`, `delete` — show persistence
   by reading the CSV between commands.
