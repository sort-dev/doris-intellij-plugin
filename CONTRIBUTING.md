# Contributing

Thanks for helping out. Bug reports with real-world SQL are the most useful thing you can send.
Please anonymize table and schema names first.

## Setup

- JDK 25 (`mise install` picks up the version from `mise.toml`).
- Nothing else. Gradle downloads the patched IntelliJ IDEA 2026.3 SDK (263.7307.353) on the first build.
- You don't need a Doris server for the normal test suite.

## Everyday commands

```bash
./gradlew buildPlugin          # zip in build/distributions/
./gradlew test                 # headless test suite
./gradlew test --rerun-tasks   # force a rerun when Gradle says "up-to-date"
./gradlew verifyPlugin         # binary compatibility check against patched 2026.3 IDEs and EAP
./gradlew runIde               # sandbox IDE with the plugin installed
```

Run `verifyPlugin` before touching anything near the database metadata model. It must report zero
compatibility problems. One plugin zip serves IDE 2026.3 (since-build 263, until-build 263.*),
running on the IDE's Java 25. `test263` runs the suite on the patched 263 runtime. Older IDE
lines are not release targets. The regular
suite runs without Kotlin loaded; `-Ptest.kotlin=absent` selects that lane explicitly.

Other useful options:

- `-Pgolden.record=true` re-records the golden parse trees. Review the diff before committing.
- `-Ptest.kotlin=present` also runs the Kotlin-host tests for
  [Brikk-house editing](dev-docs/BRIKK-HOUSE.md).
- `scripts/doris-live.sh` starts a throwaway Doris container in Docker and runs the live
  introspection tests against it.
- `runIdeNoCatalogs`, `runIdeNoReplay` and friends start the sandbox IDE with a feature flag off.

## How the plugin works

Doris speaks the MySQL protocol, so the dialect builds on the IDE's MySQL support and fixes what
MySQL gets wrong.

1. **Lexer masking.** Doris-only tokens that would confuse the MySQL grammar (`* EXCEPT(…)`,
   `INSERT OVERWRITE`, `LARGEINT`, …) are masked in the lexer so statement boundaries stay right.
2. **Golden corpus.** `src/test/resources/corpus/` holds real SQL constructs. For each one we
   record the IDE's own parse tree in `src/test/resources/golden/` as the expected result. This
   proves ordinary SQL keeps parsing the way the IDE parses it.
3. **Shadow replay.** Statements are parsed with Doris's own ANTLR grammar and replayed onto the
   IDE's parse tree. Anything it can't type cleanly falls back to the lenient path.

Multi-catalog introspection, table function completion, query cancel and PIPE sit on top. These
VM options switch features off:

| VM option | Effect |
|---|---|
| `-Ddoris.catalogs.experimental=false` | Flat MySQL-style tree instead of the catalog tree |
| `-Ddoris.cancel.experimental=false` | The IDE's stock Stop button behavior |
| `-Ddoris.replay.poc=false` | No shadow replay; lenient parsing only |
| `-Ddoris.pipes=false` | PIPE off everywhere, whatever the project setting says |

Toggling the catalog flag clears each Doris data source's cached model once on the next IDE start.

### Libraries

- Doris PIPE translation and the Doris function catalog come from the `dev.brikk.house:brikk-sql-*`
  libraries on Maven Central. Baseline versions live in `build-logic/gradle/libs.versions.toml`;
   plugin-specific library and IDE version overrides live in `settings.gradle.kts` so the vendored build stays pristine.
- Doris's SQL parser isn't published upstream, so we vendor a pinned build in `vendor/lib/`.
  [vendor/README.md](vendor/README.md) has the commit and rebuild steps.
- The shared build setup in `build-logic/` is vendored from the conventions repo. See
  `build-logic/VENDORED-FROM`.

## Conventions

- Use made-up identifiers (`acme_*`) in tests, corpus files and issues, never real company or
  schema names.
- New parser behavior needs a corpus file with its golden recorded. If it affects statement
  boundaries or resolution, add a regression test too.
- New features go behind a flag. With the flag off, behavior must match what already shipped.

## Releasing

Maintainers only.

1. Set the version in `build.gradle.kts` and commit to `main`.
2. Create a `release/<version>` branch from that commit and push it. If the commit has `[skip ci]`,
   start the workflow by hand with `gh workflow run release.yml --ref release/<version>`.
3. The workflow builds with `-Prelease=true`, which keeps the version as-is and refuses snapshot
   libraries. It also runs API verification on the patched 263 stable and EAP targets declared
   by `intellij-verifier-ides` in `settings.gradle.kts`. The local release workflow reads that
   list rather than using the shared workflow's older hardcoded IDE targets.
4. New internal or experimental IDE API usages fail the release unless they're listed in
   `api-usage-approvals.txt` with owner approval.
5. The owner uploads to the JetBrains Marketplace. Passing verification doesn't mean Marketplace
   will accept the plugin.

GitHub release 1.6.1 was withdrawn. Its local zips and tag are kept as audit evidence only.

## Developer docs

- [`dev-docs/`](dev-docs/) has design research, the
  [PIPE execution contract](dev-docs/PIPE-EXECUTION-CONTRACT.md) for other plugin authors, and
  IDE compatibility notes.
- [`dev-docs/archive/`](dev-docs/archive/) keeps old reviews, upgrade reports and dogfood notes.
