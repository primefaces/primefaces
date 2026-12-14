// Generates the JavaScript API docs (TypeDoc) for the client-side PrimeFaces API.
//
// The client-side API is not exported from a single module. Each package adds to the
// global `PrimeFaces` namespace instead:
//
// - components are registered with the `PrimeFaces.ComponentRegistry` interface
//   (`DataTable: typeof DataTable;`) and are available as `PrimeFaces.component.<Name>`
// - core services are re-exported as global types, e.g.
//   `namespace PrimeFaces.ajax { export type Ajax = import("./src/core/core.ajax.js").Ajax; }`
//
// This script collects both, writes entry modules that mirror the global namespaces
// (`component`, `ajax`, `validation`, ...) and runs TypeDoc on them. The resulting pages
// follow the global names, e.g. `PrimeFaces.component.DataTable` is documented at
// `classes/component.DataTable.html`.
//
// Output: <repo>/docs/<major>_0_0/jsdocs (e.g. docs/17_0_0/jsdocs), the documentation
// folder of the major version, so the API docs live next to the user guide and VDL docs.
//
// Usage: yarn run build:jsdocs [--out <dir>]

import * as path from "node:path";
import * as fs from "node:fs/promises";

import { Application } from "typedoc";

import { Env } from "./common.mjs";

/** Directory for the generated entry modules, git-ignored. */
const EntryDir = path.resolve(Env.RootDir, "build", "jsdocs");

/** The namespace the components are documented in, as in `PrimeFaces.component.DataTable`. */
const ComponentNamespace = "component";

main().catch(e => {
    console.error(e);
    process.exit(1);
});

async function main() {
    const outDir = await resolveOutDir();
    const exports = await collectExports();
    const components = [...exports.get(ComponentNamespace)?.keys() ?? []].filter(name => !name.endsWith("Cfg")).length;
    if (components === 0) {
        throw new Error("No components found in any PrimeFaces.ComponentRegistry declaration");
    }

    const entryFile = await writeEntryModules(exports);

    console.log(`Generating JSDocs for ${components} components into ${outDir}`);
    const app = await Application.bootstrapWithPlugins({
        options: path.resolve(Env.RootDir, "typedoc.json"),
        tsconfig: entryFile.tsconfig,
        entryPoints: [toPosix(entryFile.index)],
        out: outDir,
    });
    const project = await app.convert();
    if (!project) {
        throw new Error("TypeDoc failed to convert the project");
    }
    app.validate(project);
    if (app.logger.hasErrors()) {
        throw new Error("TypeDoc reported errors");
    }
    await app.generateDocs(project, outDir);
}

/**
 * @returns {Promise<string>} The output directory, either given with `--out` or
 * derived from the major version: 17.0.0-SNAPSHOT or 17.0.3 -> docs/17_0_0/jsdocs.
 */
async function resolveOutDir() {
    const outIndex = process.argv.indexOf("--out");
    const out = outIndex >= 0 ? process.argv[outIndex + 1] : undefined;
    if (out) {
        return path.resolve(out);
    }
    const packageJson = JSON.parse(await fs.readFile(Env.PackageJsonPath, "utf8"));
    const version = process.env.PRIMEFACES_VERSION || packageJson.version;
    const match = /^(\d+)\./.exec(version);
    if (!match) {
        throw new Error(`Cannot derive the docs version from ${version}`);
    }
    const repoRoot = path.resolve(Env.MavenRootDir, "..");
    return path.resolve(repoRoot, "docs", `${match[1]}_0_0`, "jsdocs");
}

/**
 * A symbol to re-export in the docs: either an export of a source file (`file`,
 * `importedName`) or a member of a global namespace (`global`, e.g. `PrimeFaces.ajax.Configuration`).
 * @typedef {{ name: string, importedName?: string, file?: string, global?: string }} DocExport
 */

/**
 * Collects the global API from all package index files.
 * @returns {Promise<Map<string, Map<string, DocExport>>>} Namespace below `PrimeFaces`
 * ("" for `PrimeFaces` itself) -> exported name -> symbol.
 */
async function collectExports() {
    /** @type {Map<string, Map<string, DocExport>>} */
    const exports = new Map();
    const add = (/** @type {string} */ namespace, /** @type {DocExport} */ e) => {
        const map = exports.get(namespace) ?? new Map();
        map.set(e.name, e);
        exports.set(namespace, map);
    };

    /** @type {{ namespace: string, name: string, global: string }[]} */
    const globals = [];

    // The global PrimeFaces object
    const coreFile = path.resolve(Env.PackagesDir, "core", "src", "core", "core.ts");
    add("", { name: "Core", importedName: "Core", file: coreFile });

    for (const sourceFile of await findSourceFiles()) {
        const source = await fs.readFile(sourceFile, "utf8");
        const dir = path.dirname(sourceFile);

        // Components: interface ComponentRegistry { DataTable: typeof DataTable; }
        const imports = parseImports(source, dir);
        for (const registry of source.matchAll(/interface\s+ComponentRegistry\s*\{([\s\S]*?)\n\s*\}/g)) {
            for (const entry of (registry[1] ?? "").matchAll(/^\s*(\w+)\s*:\s*typeof\s+(\w+)\s*;/gm)) {
                const name = entry[1] ?? "";
                const imported = imports.get(entry[2] ?? "");
                if (!imported) {
                    console.warn(`Skipping component ${name}: no import found for ${entry[2]} in ${sourceFile}`);
                    continue;
                }
                add(ComponentNamespace, { name, ...imported });
                // The configuration of the component, e.g. DataTableCfg
                const cfgName = `${imported.importedName}Cfg`;
                const componentSource = await fs.readFile(imported.file, "utf8");
                if (new RegExp(`export\\s+interface\\s+${cfgName}\\b`).test(componentSource)) {
                    add(ComponentNamespace, { name: `${name}Cfg`, importedName: cfgName, file: imported.file });
                }
            }
        }

        // Global re-exports: namespace PrimeFaces.ajax { export type Ajax = import("...").Ajax; }
        const namespaces = [...source.matchAll(/\bnamespace\s+([\w.]+)\s*\{/g)]
            .map(m => ({ index: m.index, name: m[1] ?? "" }));
        for (const reexport of source.matchAll(/export\s+type\s+(\w+)\s*=\s*import\(\s*"([^"]+)"\s*\)\.(\w+)\s*;/g)) {
            const owner = namespaces.filter(n => n.index < reexport.index).at(-1)?.name ?? "";
            const nsMatch = /^PrimeFaces(?:\.(\w+))?$/.exec(owner);
            if (!nsMatch) {
                continue;
            }
            add(nsMatch[1] ?? "", {
                name: reexport[1] ?? "",
                importedName: reexport[3] ?? "",
                file: resolveSpecifier(dir, reexport[2] ?? ""),
            });
        }

        // Types declared directly in a global namespace:
        // namespace PrimeFaces.ajax { export interface Configuration { ... } }
        for (const block of findNamespaceBlocks(source)) {
            const nsMatch = /^PrimeFaces(?:\.(\w+))?$/.exec(block.name);
            if (nsMatch) {
                for (const name of block.members) {
                    globals.push({ namespace: nsMatch[1] ?? "", name, global: `${block.name}.${name}` });
                }
            }
        }
    }

    // Global members only where no source export of the same name exists
    for (const g of globals) {
        if (!exports.get(g.namespace)?.has(g.name)) {
            add(g.namespace, { name: g.name, global: g.global });
        }
    }

    // The services of the PrimeFaces object, e.g. PrimeFaces.effects. core.ts imports each
    // as `import { effects, type Effects } from "./core.effects.js"`. Skip those that are
    // already documented in their own namespace, e.g. ajax.Ajax.
    const documented = new Set([...exports.values()].flatMap(map => [...map.keys()]));
    const coreSource = await fs.readFile(coreFile, "utf8");
    for (const m of coreSource.matchAll(/import\s*\{\s*(\w+)\s*,\s*type\s+(\w+)\s*\}\s*from\s*"(\.[^"]+)"/g)) {
        const name = m[2] ?? "";
        if (!documented.has(name)) {
            add("", { name, importedName: name, file: resolveSpecifier(path.dirname(coreFile), m[3] ?? "") });
        }
    }
    return exports;
}

/**
 * Finds the `namespace X.Y { ... }` blocks of a source file and the names their direct
 * children export, ignoring type-only re-exports (`export type A = import("...").A`),
 * which {@link collectExports} handles separately.
 * @param {string} source
 * @returns {{ name: string, members: string[] }[]}
 */
function findNamespaceBlocks(source) {
    const blocks = [];
    for (const header of source.matchAll(/\bnamespace\s+([\w.]+)\s*\{/g)) {
        const start = header.index + header[0].length;
        const body = source.slice(start, findClosingBrace(source, start));
        const members = [];
        let depth = 0;
        for (const token of tokenize(body)) {
            if (token === "{") depth++;
            else if (token === "}") depth--;
            else if (depth === 0) {
                const m = /^\s*export\s+(?:declare\s+)?(?:interface|type|class|enum|const|let|function)\s+(\w+)(\s*=\s*import\()?/.exec(token);
                if (m?.[1] && !m[2]) {
                    members.push(m[1]);
                }
            }
        }
        blocks.push({ name: header[1] ?? "", members });
    }
    return blocks;
}

/**
 * @param {string} source
 * @param {number} start Index just after an opening brace.
 * @returns {number} Index of the matching closing brace.
 */
function findClosingBrace(source, start) {
    let depth = 1;
    let index = start;
    for (const token of tokenize(source.slice(start))) {
        index += token.length;
        if (token === "{") depth++;
        else if (token === "}" && --depth === 0) return index - 1;
    }
    return source.length;
}

/**
 * Splits source code into braces, comments, strings and statement-like chunks. Just
 * enough to find braces outside of comments and strings, and declarations at the
 * start of a chunk.
 * @param {string} source
 * @returns {Generator<string>}
 */
function* tokenize(source) {
    const pattern = /\/\*[\s\S]*?\*\/|\/\/[^\n]*|"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|`(?:\\.|[^`\\])*`|[{}]|[^{}"'`\/]+|\//g;
    for (const m of source.matchAll(pattern)) {
        const token = m[0];
        if (token.startsWith("/*") || token.startsWith("//")) {
            yield " ".repeat(token.length);
        } else if (token === "{" || token === "}") {
            yield token;
        } else {
            // split chunks into lines so that each declaration starts a token
            yield* token.split(/(?<=\n)/);
        }
    }
}

/**
 * @returns {Promise<string[]>} All TypeScript sources of the packages, excluding build output.
 */
async function findSourceFiles() {
    const entries = await fs.readdir(Env.PackagesDir, { recursive: true, withFileTypes: true });
    return entries
        .filter(e => e.isFile() && e.name.endsWith(".ts") && !e.name.endsWith(".d.ts"))
        .map(e => path.resolve(e.parentPath, e.name))
        .filter(f => !f.split(path.sep).some(part => part === "dist" || part === "node_modules"))
        .sort();
}

/**
 * @param {string} source Content of an index.ts file.
 * @param {string} dir Directory of that file.
 * @returns {Map<string, { importedName: string, file: string }>} Local binding -> imported symbol.
 */
function parseImports(source, dir) {
    const imports = new Map();
    for (const statement of source.matchAll(/import\s+(?:type\s+)?\{([^}]*)\}\s*from\s*"([^"]+)"/g)) {
        const specifier = statement[2] ?? "";
        if (!specifier.startsWith(".")) {
            continue;
        }
        const file = resolveSpecifier(dir, specifier);
        for (const part of (statement[1] ?? "").split(",")) {
            const m = /^\s*(?:type\s+)?(\w+)(?:\s+as\s+(\w+))?\s*$/.exec(part);
            if (m?.[1]) {
                imports.set(m[2] ?? m[1], { importedName: m[1], file });
            }
        }
    }
    return imports;
}

/**
 * @param {string} dir
 * @param {string} specifier A relative import such as `./src/core/core.js`.
 * @returns {string} The absolute path of the TypeScript source file.
 */
function resolveSpecifier(dir, specifier) {
    return path.resolve(dir, specifier.replace(/\.js$/, ".ts"));
}

/**
 * Writes one module per namespace, an index module that ties them together, and
 * a tsconfig that includes all package sources.
 * @param {Map<string, Map<string, DocExport>>} exports
 * @returns {Promise<{ index: string, tsconfig: string }>}
 */
async function writeEntryModules(exports) {
    await fs.rm(EntryDir, { recursive: true, force: true });
    await fs.mkdir(EntryDir, { recursive: true });

    const header = "// Generated by build/scripts/jsdocs.mjs, do not edit.\n";
    const namespaces = [...exports.keys()].filter(ns => ns !== "").sort();

    for (const ns of namespaces) {
        await fs.writeFile(path.resolve(EntryDir, `${ns}.ts`),
            header + renderExports(exports.get(ns) ?? new Map()));
    }

    const index = path.resolve(EntryDir, "index.ts");
    await fs.writeFile(index, [
        header,
        "/**",
        " * The client-side API of PrimeFaces.",
        " *",
        " * - {@link Core} is the type of the global `PrimeFaces` object.",
        ` * - {@link ${ComponentNamespace}} contains the component classes, available at runtime as`,
        ` *   \`PrimeFaces.${ComponentNamespace}.<Name>\`, e.g. \`PrimeFaces.${ComponentNamespace}.DataTable\`.`,
        " *   Use `PF(\"widgetVar\")` to get the component instance of a widget variable.",
        " * - The other namespaces mirror the global namespaces, e.g. {@link ajax} for `PrimeFaces.ajax`.",
        " *",
        " * @module PrimeFaces",
        " */",
        renderExports(exports.get("") ?? new Map()),
        ...namespaces.map(ns => `export * as ${ns} from "./${ns}.js";`),
        "",
    ].join("\n"));

    const tsconfig = path.resolve(EntryDir, "tsconfig.json");
    await fs.writeFile(tsconfig, JSON.stringify({
        extends: "../../tsconfig-base.json",
        compilerOptions: {
            noEmit: true,
            isolatedDeclarations: false,
            noUnusedLocals: false,
            types: [],
        },
        include: ["*.ts", "../../packages/**/*.ts"],
        exclude: ["../../packages/**/dist/**"],
    }, null, 4) + "\n");

    return { index, tsconfig };
}

/**
 * @param {Map<string, DocExport>} exports
 * @returns {string} The export statements, sorted by name.
 */
function renderExports(exports) {
    return [...exports.values()]
        .sort((a, b) => a.name.localeCompare(b.name))
        .map(e => {
            if (e.global) {
                return `export import ${e.name} = ${e.global};`;
            }
            const symbol = e.importedName === e.name ? e.name : `${e.importedName} as ${e.name}`;
            const specifier = toPosix(path.relative(EntryDir, e.file ?? "")).replace(/\.ts$/, ".js");
            return `export { ${symbol} } from "./${specifier}";`;
        })
        .join("\n") + "\n";
}

/**
 * @param {string} p
 * @returns {string} The path with forward slashes, as TypeDoc and import specifiers expect.
 */
function toPosix(p) {
    return p.split(path.sep).join("/");
}
