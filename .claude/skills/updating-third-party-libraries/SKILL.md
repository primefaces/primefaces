---
name: updating-third-party-libraries
description: Use when adding, upgrading, patching or removing a third-party JavaScript/CSS library bundled by PrimeFaces (an npm dependency in primefaces/src/main/frontend/package.json, a Yarn patch in .yarn/patches, a file copied into packages/, or an asset inlined by bundle.mjs), when changing how the SBOM is built, or when the build fails with "[SBOM]"-style errors such as "of vendored component ... is not bundled", "No npm package found for bundled file", "Duplicate components in SBOM", "Maven SBOM ... not found" or "Root component ... is not".
---

# Updating third-party JavaScript/CSS libraries

## Overview

The `primefaces` jar ships a CycloneDX 1.6 SBOM of the third-party JavaScript/CSS it bundles into `META-INF/resources`:

| File | Written by | When |
|---|---|---|
| `META-INF/sbom/primefaces-frontend.cdx.json` (in the jar) | `writeSbom` in `primefaces/src/main/frontend/build/scripts/sbom.mjs`, called by `bundle.mjs` | every build, `generate-resources` (`yarn run build:bundle`) |
| `primefaces/target/bom.json` (Maven Central, classifier `cyclonedx`) | cyclonedx-maven-plugin (`makeBom`, `prepare-package`), then `mergeSbom` (`sbom-merge` execution, `package`) | only with `-Pcyclonedx` or `-Prelease` (`cyclonedx.skip` is `true` by default) |

cyclonedx-maven-plugin only sees the Java dependencies. The `sbom-merge` execution of frontend-maven-plugin runs
`yarn run build:sbom:merge --merge <frontend.cdx.json> --into target/bom.json`, so the SBOM deployed to Maven Central
lists both. Only `bom.json` is produced; a `bom.xml` would lack the frontend components. Applications (for example
Quarkus) merge the jar's frontend file into their own SBOM, and scanners use both to report CVEs. A wrong version
causes missed CVEs or false alarms, so **never guess a version**: read it from the file banner, the npm package or the
upstream tag.

The frontend SBOM is built from what esbuild **actually bundled** (the inputs of the merged metafile), not from
`package.json`. Code reaches a bundle in one of these ways:

1. **npm packages** (`primefaces/src/main/frontend/package.json`, Yarn 4 PnP). Name, version, license, homepage and
   repository come from the package's own `package.json`, transitive dependencies and the dependency graph from PnP.
   Nothing to list by hand. Packages that are only build tooling or `@types/*` never appear because esbuild never
   bundles them.
2. **Yarn patches** (`.yarn/patches/*.patch`, referenced as `patch:` in `package.json`). Still npm packages; they get a
   `pedigree` note "Patched by PrimeFaces". Each patch has a `*.patch.md` that explains why it exists.
3. **Assets inlined without being an esbuild input** (for example SVG icons turned into data URIs by a
   plugin in `bundle.mjs`; there are none on 16.X). The plugin that inlines them must add the package name to `InlinedPackages`, or it is missing from
   the SBOM.
4. **Files copied into `packages/`** instead of installed from npm (jquery.hotkeys, idletimer, juxtapose, cycle,
   keypad, jquery.print, ...). Each must be listed in `primefaces/src/main/frontend/build/vendored-dependencies.json`.

The build fails when a `files` entry of `vendored-dependencies.json` is not bundled (removed or moved file). It does
**not** notice a newly copied third-party file that is missing from that list, so adding one is on you.

## Upgrading or adding an npm library

1. From `primefaces/src/main/frontend/`: `yarn up <package>@<version>` (or `yarn add`). Commit `package.json` and
   `yarn.lock`.
2. If the package is patched, recreate the patch for the new version (`yarn patch <package>`, `yarn patch-commit`),
   update its `*.patch.md`, and drop the patch if upstream fixed it.
3. If the package has no `license` in its `package.json`, it appears without one: check its LICENSE file and mention
   it in the PR.
4. Nothing to change in the SBOM files.

## Upgrading a copied (vendored) library

1. Replace the file under `packages/...` and keep the path, or update `files` if it moves.
2. Reapply PrimeFaces changes to the file, if any (diff the old file against its upstream release first).
3. In `vendored-dependencies.json`, update `version` **and** the version inside `purl`.

## Adding a copied library

Prefer an npm dependency. If the code must be copied, add an entry to `vendored-dependencies.json`:

```json
{
    "name": "jquery.print",
    "version": "1.6.2",
    "purl": "pkg:github/doersguild/jquery.print@1.6.2",
    "license": "CC-BY-3.0",
    "url": "https://github.com/DoersGuild/jQuery.print",
    "files": ["packages/printer/printer/src/jquery.print.js"]
}
```

- `purl`: `pkg:npm/<name>@<version>` when the code is published on npm (scope `@` written `%40`), otherwise
  `pkg:github/<owner>/<repo>@<tag>`, lowercase.
- `license`: an SPDX id or expression (`MIT OR GPL-2.0-only`), read from the file header or the upstream LICENSE.
- `files`: paths relative to `primefaces/src/main/frontend`, exactly as esbuild reports them as inputs. Each one must
  be bundled.

## Removing a library

Remove it from `package.json` (`yarn remove`) or delete the copied file and its `vendored-dependencies.json` entry.
Delete its Yarn patch too.

## Verify

```sh
mvn -pl primefaces -Pcyclonedx package -DskipTests
```

Then check that the component you changed shows the new version and license, and that the merged SBOM is consistent:

```sh
cd primefaces
node -e '
const b = require("./target/bom.json"), f = require("./target/classes/META-INF/sbom/primefaces-frontend.cdx.json");
const refs = new Set(b.components.map(c => c["bom-ref"]));
const dangling = b.dependencies.flatMap(d => [d.ref, ...(d.dependsOn ?? [])])
    .filter(r => r !== b.metadata.component["bom-ref"] && !refs.has(r));
console.log("frontend", f.components.length, "merged", b.components.length,
    "duplicates", b.components.length - refs.size, "dangling", dangling.length);'
```

`duplicates` and `dangling` must be 0, and `merged` must be the number of Java components plus `frontend`.
