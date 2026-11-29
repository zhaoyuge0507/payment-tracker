# Static analysis configuration and suppressions

Tool: **Detekt 1.23.6**, wired into the Gradle `check` task.
Config: `config/detekt/detekt.yml` (based on the default rule set, `buildUponDefaultConfig = true`).

## Rules tuned for this project

- Per-source-set tasks `detektMain` and `detektTest` are disabled because the plugin also creates
  an aggregate `detekt` task; keeping all three would analyse the same sources twice. `check`
  depends on the aggregate task.
- `MaximumLineLength` / `MaxLineLength` = 120 characters.
- `TooManyFunctions`, `MagicNumber`, `ReturnCount`, `ThrowsCount` are disabled for test/support
  code where they add noise without improving this small codebase.
- `WildcardImport`, `MayBeConst` and `DataClassContainsFunctions` are disabled as they conflict
  with idiomatic Kotlin for value objects here.

## Suppressions

There are currently **no `@Suppress` annotations and no per-rule exclusions in source code**.
Every Detekt finding raised during development was fixed rather than suppressed:

- `UseRequire` in `PaymentLedger.add` — replaced a hand-thrown `IllegalArgumentException` with
  Kotlin's `require`.
- `UseOrEmpty` in `CommandParser` and `PaymentLedger` — replaced `?: ""` / `?: emptyList()` with
  `.orEmpty()`.
- Formatting findings in tests (`ArgumentListWrapping`, `MaximumLineLength`, unused imports) —
  reformatted the affected lines.

If a future finding must be suppressed, it will be recorded here with the rule name, the exact
location and the justification, as required by the assessment brief. Do not add a suppression
without documenting it in this file.
