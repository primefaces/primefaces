/** @import { Metafile } from "esbuild" */
/** @import { PackageLocator } from "pnpapi" */

import * as fsSync from "node:fs";
import * as fs from "node:fs/promises";
import { createRequire } from "node:module";
import * as path from "node:path";
import { pathToFileURL } from "node:url";

import { Env } from "./common.mjs";

// Run as a script: node sbom.mjs --merge <frontend.cdx.json> --into <target/bom.json>
if (process.argv[1] !== undefined && import.meta.url === pathToFileURL(path.resolve(process.argv[1])).href) {
    try {
        const args = process.argv.slice(2);
        const option = name => {
            const index = args.indexOf(`--${name}`);
            if (index < 0 || index + 1 >= args.length) {
                throw new Error(`Missing option --${name}. Usage: node sbom.mjs --merge <frontend.cdx.json> --into <bom.json>`);
            }
            return args[index + 1];
        };
        mergeSbom(path.resolve(option("merge")), path.resolve(option("into")));
    } catch (e) {
        console.error(e);
        process.exit(1);
    }
}

/**
 * Writes a CycloneDX SBOM of the third-party code bundled into the resources of PrimeFaces, see
 * {@link Env.TargetSbomPath}. cyclonedx-maven-plugin only sees the Java dependencies, the JavaScript and CSS
 * libraries bundled into `META-INF/resources` are invisible to it. Tools that build the SBOM of an application (e.g.
 * Quarkus) can add the components of this file to it, and {@link mergeSbom} adds them to the Maven SBOM deployed to
 * Maven Central.
 *
 * The components are taken from what esbuild actually bundled (the inputs of the meta file), not from the
 * `package.json`: this includes transitive dependencies and excludes build tooling. Code copied into `packages/`
 * instead of installed from npm is listed in `build/vendored-dependencies.json`.
 *
 * @param {Metafile} metaFile The merged meta file of all bundles.
 * @param {Iterable<string>} extraPackages Names of npm packages bundled without being an esbuild input, e.g. icons
 * inlined as data URIs.
 */
export async function writeSbom(metaFile, extraPackages) {
    console.log("Creating SBOM of bundled third-party code...");
    const pnp = createRequire(Env.PackageJsonPath)("pnpapi");

    /** @type {Map<string, NpmPackage>} packageLocation -> package */
    const packagesByLocation = new Map();

    /**
     * @param {PackageLocator} locator
     * @returns {NpmPackage | undefined}
     */
    const toPackage = locator => {
        if (locator === null || locator.name === null || locator.reference.startsWith("workspace:")) {
            return undefined;
        }
        const info = pnp.getPackageInformation(locator);
        let pkg = packagesByLocation.get(info.packageLocation);
        if (pkg === undefined) {
            const json = JSON.parse(fsSync.readFileSync(path.join(info.packageLocation, "package.json"), "utf8"));
            pkg = {
                name: json.name ?? locator.name,
                version: json.version,
                license: readLicense(json),
                homepage: typeof json.homepage === "string" ? json.homepage : undefined,
                repository: readRepository(json),
                patched: locator.reference.includes("patch:"),
                locator,
                bomRef: npmPurl(json.name ?? locator.name, json.version),
            };
            packagesByLocation.set(info.packageLocation, pkg);
        }
        return pkg;
    };

    // Packages of the files esbuild bundled
    const inputs = new Set(Object.values(metaFile.outputs).flatMap(output => Object.keys(output.inputs)));
    for (const input of inputs) {
        if (!input.includes("node_modules/")) {
            continue;
        }
        const pkg = toPackage(pnp.findPackageLocator(path.resolve(Env.RootDir, input)));
        if (pkg === undefined) {
            throw new Error(`No npm package found for bundled file <${input}>`);
        }
    }
    const rootLocator = pnp.findPackageLocator(Env.PackageJsonPath);
    for (const name of extraPackages) {
        const reference = pnp.getPackageInformation(rootLocator).packageDependencies.get(name);
        if (typeof reference !== "string") {
            throw new Error(`Package <${name}> is not a dependency of <${Env.PackageJsonPath}>`);
        }
        toPackage({ name, reference });
    }

    const bundled = [...packagesByLocation.values()];
    const bundledLocations = new Set(packagesByLocation.keys());

    /**
     * @param {PackageLocator} locator
     * @returns {string[]} The bom-refs of the bundled dependencies of the package.
     */
    const bundledDependencies = locator => {
        const refs = new Set();
        for (const [name, reference] of pnp.getPackageInformation(locator).packageDependencies) {
            if (reference === null || name === locator.name) {
                continue;
            }
            const dependency = Array.isArray(reference) ? { name: reference[0], reference: reference[1] } : { name, reference };
            const location = pnp.getPackageInformation(dependency).packageLocation;
            if (bundledLocations.has(location)) {
                refs.add(packagesByLocation.get(location).bomRef);
            }
        }
        return [...refs].sort();
    };

    const vendored = await readVendoredComponents(inputs);

    const projectVersion = process.env.PRIMEFACES_VERSION || JSON.parse(await fs.readFile(Env.PackageJsonPath, "utf8")).version;
    const rootRef = `pkg:maven/org.primefaces/primefaces@${projectVersion}?type=jar`;

    const components = [
        ...bundled.map(pkg => npmComponent(pkg)),
        ...vendored.map(component => vendoredComponent(component)),
    ].sort((a, b) => a["bom-ref"].localeCompare(b["bom-ref"]));
    const uniqueRefs = new Set(components.map(c => c["bom-ref"]));
    if (uniqueRefs.size !== components.length) {
        throw new Error("Duplicate components in SBOM: the same package is bundled in different locations");
    }

    const dependencies = [
        {
            ref: rootRef,
            dependsOn: [
                ...bundledDependencies(rootLocator),
                ...[...extraPackages].map(name => bundled.find(pkg => pkg.name === name).bomRef),
                ...vendored.map(component => component.purl),
            ].filter((ref, index, refs) => refs.indexOf(ref) === index).sort(),
        },
        ...bundled.map(pkg => ({ ref: pkg.bomRef, dependsOn: bundledDependencies(pkg.locator) })),
        ...vendored.map(component => ({ ref: component.purl, dependsOn: [] })),
    ].sort((a, b) => a.ref === rootRef ? -1 : b.ref === rootRef ? 1 : a.ref.localeCompare(b.ref));

    // No timestamp or serial number: the file is the same for the same sources (reproducible builds)
    const sbom = {
        bomFormat: "CycloneDX",
        specVersion: "1.6",
        version: 1,
        metadata: {
            component: {
                type: "library",
                "bom-ref": rootRef,
                group: "org.primefaces",
                name: "primefaces",
                version: projectVersion,
                purl: rootRef,
            },
            properties: [
                { name: "primefaces:sbom:scope", value: "Third-party code bundled into META-INF/resources" },
            ],
        },
        components,
        dependencies,
    };

    await fs.mkdir(path.dirname(Env.TargetSbomPath), { recursive: true });
    await fs.writeFile(Env.TargetSbomPath, JSON.stringify(sbom, null, 2) + "\n", "utf8");
    console.log(`SBOM with ${components.length} components written to <${path.relative(Env.MavenRootDir, Env.TargetSbomPath)}>`);
}

/**
 * Adds the components and dependencies of the frontend SBOM ({@link writeSbom}) to the Maven SBOM that
 * cyclonedx-maven-plugin wrote, in place, so that the SBOM deployed to Maven Central (classifier `cyclonedx`) lists
 * the JavaScript/CSS libraries too. Both files must have the same root component (bom-ref) and CycloneDX version; the
 * dependencies of the root are joined. Components already in the Maven SBOM (same bom-ref) are kept as they are, the
 * serial number and metadata of the Maven SBOM are kept.
 * @param {string} frontendPath The frontend SBOM, `META-INF/sbom/primefaces-frontend.cdx.json`.
 * @param {string} mavenPath The Maven SBOM, `target/bom.json`.
 */
export function mergeSbom(frontendPath, mavenPath) {
    if (!fsSync.existsSync(frontendPath)) {
        throw new Error(`Frontend SBOM <${frontendPath}> not found: the frontend build (build:bundle) must run before the merge`);
    }
    if (!fsSync.existsSync(mavenPath)) {
        throw new Error(`Maven SBOM <${mavenPath}> not found: cyclonedx-maven-plugin must run before the merge`);
    }
    const frontend = JSON.parse(fsSync.readFileSync(frontendPath, "utf8"));
    const maven = JSON.parse(fsSync.readFileSync(mavenPath, "utf8"));
    const rootRef = maven.metadata?.component?.["bom-ref"];
    const frontendRootRef = frontend.metadata?.component?.["bom-ref"];
    if (rootRef !== frontendRootRef) {
        throw new Error(`Root component <${frontendRootRef}> of <${frontendPath}> is not <${rootRef}> of <${mavenPath}>`);
    }
    if (maven.specVersion !== frontend.specVersion) {
        throw new Error(`CycloneDX ${frontend.specVersion} of <${frontendPath}> does not match ${maven.specVersion} of <${mavenPath}>`);
    }

    maven.components = maven.components ?? [];
    const refs = new Set(maven.components.map(component => component["bom-ref"]));
    let added = 0;
    for (const component of frontend.components ?? []) {
        if (!refs.has(component["bom-ref"])) {
            refs.add(component["bom-ref"]);
            maven.components.push(component);
            added++;
        }
    }

    maven.dependencies = maven.dependencies ?? [];
    /** @type {Map<string, {ref: string, dependsOn?: string[]}>} */
    const dependencies = new Map(maven.dependencies.map(dependency => [dependency.ref, dependency]));
    for (const dependency of frontend.dependencies ?? []) {
        const existing = dependencies.get(dependency.ref);
        if (existing) {
            existing.dependsOn = [...new Set([...(existing.dependsOn ?? []), ...(dependency.dependsOn ?? [])])];
        } else {
            dependencies.set(dependency.ref, dependency);
            maven.dependencies.push(dependency);
        }
    }

    fsSync.writeFileSync(mavenPath, JSON.stringify(maven, null, 2) + "\n", "utf8");
    console.log(`SBOM <${mavenPath}>: ${added} components merged from <${frontendPath}>`);
}

/**
 * Reads `build/vendored-dependencies.json` and checks that each listed file is bundled, so that the list cannot
 * silently go stale when a file is removed or moved.
 * @param {Set<string>} inputs The inputs of all bundles, relative to {@link Env.RootDir}.
 * @returns {Promise<VendoredComponent[]>}
 */
async function readVendoredComponents(inputs) {
    /** @type {{ components: VendoredComponent[] }} */
    const json = JSON.parse(await fs.readFile(Env.VendoredDependenciesPath, "utf8"));
    for (const component of json.components) {
        for (const file of component.files) {
            if (!inputs.has(file)) {
                throw new Error(`<${file}> of vendored component <${component.name}> is not bundled, update <${Env.VendoredDependenciesPath}>`);
            }
        }
    }
    return json.components;
}

/**
 * @param {NpmPackage} pkg
 * @returns {Record<string, unknown>} A CycloneDX component.
 */
function npmComponent(pkg) {
    const slash = pkg.name.startsWith("@") ? pkg.name.indexOf("/") : -1;
    /** @type {Record<string, unknown>} */
    const component = {
        type: "library",
        "bom-ref": pkg.bomRef,
        ...(slash > 0 ? { group: pkg.name.substring(0, slash) } : {}),
        name: slash > 0 ? pkg.name.substring(slash + 1) : pkg.name,
        version: pkg.version,
        purl: pkg.bomRef,
    };
    if (pkg.license !== undefined) {
        component.licenses = cycloneDxLicenses(pkg.license);
    }
    const externalReferences = [
        ...(pkg.homepage !== undefined ? [{ type: "website", url: pkg.homepage }] : []),
        ...(pkg.repository !== undefined ? [{ type: "vcs", url: pkg.repository }] : []),
    ];
    if (externalReferences.length > 0) {
        component.externalReferences = externalReferences;
    }
    if (pkg.patched) {
        component.pedigree = { notes: "Patched by PrimeFaces, see primefaces/src/main/frontend/.yarn/patches" };
    }
    return component;
}

/**
 * @param {VendoredComponent} vendored
 * @returns {Record<string, unknown>} A CycloneDX component.
 */
function vendoredComponent(vendored) {
    return {
        type: "library",
        "bom-ref": vendored.purl,
        name: vendored.name,
        version: vendored.version,
        purl: vendored.purl,
        licenses: cycloneDxLicenses(vendored.license),
        externalReferences: [{ type: "vcs", url: vendored.url }],
        pedigree: { notes: `Copied into the PrimeFaces sources: ${vendored.files.join(", ")}` },
    };
}

/**
 * @param {string} license A SPDX license id or expression from a `package.json`.
 * @returns {Record<string, unknown>[]} The CycloneDX licenses.
 */
function cycloneDxLicenses(license) {
    if (/^[A-Za-z0-9.+-]+$/.test(license)) {
        return [{ license: { id: license } }];
    }
    if (/\s(OR|AND|WITH)\s/.test(license)) {
        return [{ expression: license.replace(/^\((.*)\)$/, "$1") }];
    }
    return [{ license: { name: license } }];
}

/**
 * @param {Record<string, unknown>} json A `package.json`.
 * @returns {string | undefined} The license, also from the deprecated `licenses` array.
 */
function readLicense(json) {
    if (typeof json.license === "string") {
        return json.license;
    }
    if (typeof json.license === "object" && json.license !== null && typeof json.license.type === "string") {
        return json.license.type;
    }
    if (Array.isArray(json.licenses)) {
        const types = json.licenses.map(l => typeof l === "string" ? l : l?.type).filter(t => typeof t === "string");
        return types.length > 0 ? types.join(" OR ") : undefined;
    }
    return undefined;
}

/**
 * @param {Record<string, unknown>} json A `package.json`.
 * @returns {string | undefined} The URL of the repository.
 */
function readRepository(json) {
    const url = typeof json.repository === "string" ? json.repository : json.repository?.url;
    if (typeof url !== "string") {
        return undefined;
    }
    return url.replace(/^git\+/, "").replace(/^git:\/\//, "https://").replace(/^github:/, "https://github.com/");
}

/**
 * @param {string} name An npm package name, e.g. `@fullcalendar/core`.
 * @param {string} version The version of the package.
 * @returns {string} The package URL, e.g. `pkg:npm/%40fullcalendar/core@5.11.5`.
 */
function npmPurl(name, version) {
    const encoded = name.split("/").map(encodeURIComponent).join("/");
    return `pkg:npm/${encoded}@${encodeURIComponent(version)}`;
}

/**
 * @typedef {Object} NpmPackage
 * @property {string} name
 * @property {string} version
 * @property {string | undefined} license
 * @property {string | undefined} homepage
 * @property {string | undefined} repository
 * @property {boolean} patched Whether PrimeFaces patches the package (`.yarn/patches`).
 * @property {PackageLocator} locator
 * @property {string} bomRef The package URL, also used as bom-ref.
 */
undefined;

/**
 * An entry of `build/vendored-dependencies.json`.
 * @typedef {Object} VendoredComponent
 * @property {string} name
 * @property {string} version
 * @property {string} purl
 * @property {string} license SPDX license id or expression.
 * @property {string} url
 * @property {string[]} files Paths relative to the frontend root, each must be bundled.
 */
undefined;
