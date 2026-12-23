# AGENTS.md / CLAUDE.md

This file provides guidance to Coding Agents like Claude Code (claude.ai/code) or Codex when working with code in this
repository (branch `15.X`, maintenance of PrimeFaces 15.0.x).

`CLAUDE.md` is a symlink to `AGENTS.md`, so both toolchains read the same text — always edit `AGENTS.md`.

## Project Overview

PrimeFaces 15.0.x is a JSF component library (`org.primefaces:primefaces-parent`, version in the root `pom.xml`). It is a
long-running maintenance branch: fixes are usually backports from `master`, keep them minimal and keep public API
(protected renderer methods included) binary compatible.

| Module | Purpose |
|---|---|
| `primefaces` | Core library — Java components + JavaScript/CSS resources |
| `primefaces-themes` | SASS themes (Saga, Nova, etc.), compiled via dart-sass |
| `primefaces-showcase` | Demo WAR application (Jakarta) |
| `primefaces-selenium` | Reusable Selenium test framework |
| `primefaces-integration-tests` | Selenium integration tests, JSF 2.3 (`javax`) |
| `primefaces-integration-tests-jakarta` | Small separate subset of the tests for Jakarta Faces 4.0 (own sources, not generated) |
| `primefaces-cli` | Command-line migration helpers |
| `primefaces-coverage` | Code coverage aggregation (JaCoCo) |

## Differences to master

- `javax.faces` (JSF 2.3); the Jakarta jar is built from the same sources as the `jakarta` classifier.
- Java source/target 11, CI builds with Java 11 and 21.
- No frontend build: widgets are plain JavaScript in `primefaces/src/main/resources/META-INF/resources/primefaces/<component>/`.
- Classic `ui-*` CSS classes and SASS themes in `primefaces-themes` (no design tokens, no `p-*` classes).
- No CDK: components are `*Base` + component classes written by hand.

## Build Commands

```bash
mvn clean install                                   # standard build (runs tests)
mvn clean install -Pquick                           # fast build (the profile only exists in primefaces/pom.xml)
mvn -o install -DskipTests -f primefaces/pom.xml    # only the core library
```

## Testing

```bash
# Unit tests
mvn clean test -f primefaces/pom.xml

# Single integration test class (javax, Mojarra 2.3)
mvn verify -f primefaces-integration-tests/pom.xml -Pintegration-tests,headless,chrome,mojarra-2.3 -Dit.test=Panel001Test
```

- Integration test Faces profiles: `mojarra-2.3`, `myfaces-2.3`, `myfaces-next-2.3`
  (`primefaces-integration-tests-jakarta`: `mojarra-4.0`, `myfaces-4.0`); `mojarra-4.0` does not exist in the javax module.
- Other profiles: `parallel-execution`, `headless`, `chrome`, `firefox`, `safari`, `csp`, `client-state-saving`,
  `theme-nova`, `theme-saga` (CI: `theme-saga,csp`).
- Integration tests use the installed PrimeFaces jar: run the core install above after changes in `primefaces/`.
- CI runs at most 4 integration test jobs on maintenance branches (Maven Central rate limit), don't extend the matrix.

**Showcase** (manual testing):
- Start: `mvn -B -f primefaces-showcase/pom.xml clean jetty:run -Pnon-ee,mojarra-4.0`, URL `http://localhost:8080/showcase/`.
- Port 8080 is shared with the showcases of the other branches and the integration tests' `jetty:run`; only one of them can run.
- Changes in `primefaces/` need the core install and a showcase restart.

## Documentation

The current docs of all versions live in `docs/` on `master`. Document changes of this branch there, in `docs/15_0_0`,
never in this branch.

## Code Style

- Checkstyle (`mvn validate`): `conf/checkstyle.xml` (main), `conf/checkstyle-tests.xml` (tests); max line length 160,
  4 spaces, MIT license header in all sources.
- All sources in English; match the existing style of the file.
