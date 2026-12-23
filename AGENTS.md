# AGENTS.md / CLAUDE.md

This file provides guidance to Coding Agents like Claude Code (claude.ai/code) or Codex when working with code in this repository.

## Project Overview

PrimeFaces is a JSF/Faces component library for Java web applications. It is a multi-module Maven project combining Java backend components and TypeScript/JavaScript frontend code. Current version is `16.0.0-SNAPSHOT` (`org.primefaces:primefaces-parent`).

## Module Structure

| Module | Purpose |
|---|---|
| `primefaces` | Core library — Java Faces components + TypeScript/CSS frontend |
| `primefaces-themes` | SASS theme compilation (Nova, Saga, etc.) via dart-sass |
| `primefaces-cdk` | Component Development Kit — annotation processor and Maven plugin for code generation |
| `primefaces-showcase` | Demo WAR application |
| `primefaces-selenium` | Reusable Selenium test framework (base classes for component testing) |
| `primefaces-integration-tests` | Selenium-based browser integration tests |
| `primefaces-cli` | Command-line utilities |
| `primefaces-coverage` | Code coverage aggregation (JaCoCo) |

See [`primefaces-selenium\AGENTS.md`](primefaces-selenium/AGENTS.md) and [`primefaces-integration-tests\AGENTS.md`](primefaces-integration-tests/AGENTS.md) for details on how to write tests.

## Documentation

The current docs of all versions live in `docs/` on `master`. Document changes of this branch there, in `docs/16_0_0`,
never in this branch.

## Instructions for Agents

### Goal

Help with this repository by making the smallest correct change that solves the
requested task.

### Defaults

- Stay within the requested scope
- Prefer the simplest working fix over broad rewrites
- Match existing code style and project structure
- Do not edit unrelated files just because they could be improved
- Ask before destructive or irreversible actions
- Do not claim tests passed unless you actually ran them
- Do not invent requirements, endpoints, configs, or results

### Working style

- Restate the task briefly before major edits
- Surface assumptions when they affect behavior
- Show what changed and why
- Keep diffs easy to review
- Stop and ask if the task expands into a refactor or redesign

### Uncertainty

- Flag low-confidence conclusions explicitly
- Prefer "I need to verify X" over guessing
- When there are multiple reasonable paths, present the trade-off

### Memory

- TODO / not defined yet

[//]: # (some ideas here )

[//]: # (- Read `DECISIONS.md` before making architectural changes)

[//]: # (- Read `KNOWN_ISSUES.md` before debugging recurring failures)

[//]: # (- Update `SESSION.md` with current status when work stops mid-task)

[//]: # (- Treat pinned project facts as constraints, not suggestions)

### Guardrails

- Never hide uncertainty behind polished wording
- Never change public contracts without calling it out
- Never mix requested work with opportunistic cleanup unless asked

## Build Commands

```bash
# Standard build (runs tests)
mvn clean install

# Fast build — skips tests, javadoc, checkstyle
mvn clean install -Pquick

# Parallel + minified production build
mvn clean install -T1C -Pminify

# Build only the core library module
mvn clean install -f primefaces/pom.xml
```

## Testing

**Unit tests** (JUnit 5 + Mockito, located in `primefaces/src/test/java`):
```bash
mvn clean test -f primefaces/pom.xml
```

**Integration tests** (Selenium + Embedded Tomcat + Weld):
```bash
# Run all integration tests (headless Chrome, Mojarra 4.0)
mvn clean verify -f primefaces-integration-tests/pom.xml -Pintegration-tests,parallel-execution,headless,chrome,mojarra-4.0

# Run a single integration test class
mvn verify -f primefaces-integration-tests/pom.xml -Pintegration-tests,parallel-execution,mojarra-4.0 -Dit.test=DatePicker001Test

# Run integration tests as a live web app for manual debugging
mvn clean jetty:run -Pmojarra-4.0 -f primefaces-integration-tests/pom.xml
# Then open http://localhost:8080/integrationtests/
```

**Integration test profiles:**
- Faces impl: `mojarra-4.0`, `mojarra-4.1`, `myfaces-4.0`, `myfaces-4.1`
- Browser: `chrome`, `firefox`, `safari`
- Options: `headless`, `csp` (Content Security Policy), `client-state-saving`
- Screenshots on failure are written to `/tmp/pf_it/` (override with `SCREENSHOT_DIRECTORY`)

**Showcase** (manual testing):
- Start: `mvn -B -f primefaces-showcase/pom.xml clean jetty:run -Pnon-ee,mojarra-4.0`, URL `http://localhost:8080/showcase/`
  (16.X still uses the context path `/showcase`, only master was changed to `/`).
- Port 8080 is shared with the master showcase and the integration tests' `jetty:run` (`/integrationtests/`); only one
  of them can run. Check `curl -s -o /dev/null -w "%{http_code}" http://localhost:8080/showcase/index.xhtml`
  (200/302 = up) before starting it, never stop a running one.
- Changes in `primefaces/` need `mvn -B -o install -Pquick -f primefaces/pom.xml` first and a showcase restart
  (no automatic redeployment).

## Linting & Code Style

```bash
# Run Checkstyle validation (bound to the validate phase)
mvn validate
```

- Rules: `conf/checkstyle.xml` (main), `conf/checkstyle-tests.xml` (tests)
- Max line length: 160 characters; indentation: 4 spaces (no tabs)
- MIT license header required in all source files (`conf/header.txt`), enforced by `license-maven-plugin`
- No compilation warnings allowed (`showWarnings`/`showDeprecation` are on); all sources must be in English
- `biome.json` configures Biome for the JS/TS sources

## Frontend (TypeScript/JavaScript)

**Location:** `primefaces/src/main/frontend/`

**Toolchain:** Yarn 4 + ESBuild + TypeScript — Node.js and Yarn are downloaded automatically by `frontend-maven-plugin` during the Maven build (Node v22, Yarn v1.22).

```bash
# From primefaces/src/main/frontend/
yarn install
yarn run build:bundle   # ESBuild bundle
yarn tsc -b             # TypeScript type check only
```

**Architecture:**
- Source is organized under `packages/` — one TypeScript package per output `.js`/`.css` file bundled into the JAR.
- TypeScript project references manage inter-package dependencies.
- Packages share state via `window` globals (intentional pattern for JSF resource loading).
- ESBuild plugins rewrite CSS image references to JSF EL resource expressions.
- Set `NODE_ENV=production` for minified output; default is `development`.

**Third-party JS/CSS is listed in a shipped SBOM.** `build/scripts/sbom.mjs` writes `META-INF/sbom/primefaces-frontend.cdx.json` (CycloneDX) into the jar from what esbuild bundled: npm packages via PnP, plus files copied into `packages/`, which must be listed in `build/vendored-dependencies.json`. With `-Pcyclonedx`/`-Prelease` the same components are merged (`yarn run build:sbom:merge`) into the Maven SBOM `primefaces/target/bom.json`, which is deployed to Maven Central with classifier `cyclonedx`. Follow `.claude/skills/updating-third-party-libraries/SKILL.md` when you add, upgrade, patch or remove a library.

Key frontend dependencies: jQuery 4, jQuery UI 1.14, Chart.js 4, FullCalendar 5, Moment.js, Quill 2.

## Code Generation (CDK)

The `primefaces-cdk` annotation processor runs at compile time to generate `*Impl` classes and taglib XMLs from annotations on component classes (annotations live in `primefaces-cdk/primefaces-cdk-api`):
- `@FacesComponentBase`, `@FacesBehaviorBase` — mark base classes
- `@Property`, `@Facet` — declare component attributes and facets

Do not edit generated `*Impl` files directly; edit the annotated base class instead. Note that `maven-compiler-plugin` runs with `<proc>full</proc>` (annotation processing on).

## Architecture Notes

- **Java target:** 11 (source and bytecode); project builds under Java 11–25.
- **Faces compatibility:** Jakarta Faces 4.0 / 4.1 (Mojarra and MyFaces both supported).
- The main library JAR bundles all frontend resources; no separate CDN step is needed for development.
- The showcase WAR (`primefaces-showcase`) is the canonical example of component usage.
- Release/publishing is handled via `jreleaser-maven-plugin` (Maven Central / Sonatype); the `release` profile stages to `target/staging-deploy`.

## CI

- **Build CI:** see `.github/workflows/build.yml` for details (Continuous Integration; triggered on push/PR)
- **Nightly integration tests:** see `.github/workflows/nightly.yml` for details (daily at 06:00 UTC, broader matrix over Java versions, Faces impls, browsers, and theme combinations)
