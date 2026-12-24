/*
 * The MIT License
 *
 * Copyright (c) 2009-2026 PrimeFaces
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package org.primefaces.maven;

import org.primefaces.maven.Finding.Severity;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.jar.JarFile;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.apache.maven.artifact.Artifact;
import org.apache.maven.model.Resource;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.project.MavenProject;
import org.codehaus.plexus.util.DirectoryScanner;

/**
 * Base of the goals which check the XHTML pages of the project.
 */
public abstract class AbstractCheckMojo extends AbstractMojo {

    private static final int MAX_LISTED = 3;

    @Parameter(defaultValue = "${project}", readonly = true, required = true)
    private MavenProject project;

    /**
     * Skips the check.
     */
    @Parameter(property = "primefaces.check.skip", defaultValue = "false")
    private boolean skip;

    /**
     * Fails the build on errors. Warnings never fail the build.
     */
    @Parameter(property = "primefaces.check.failOnError", defaultValue = "false")
    private boolean failOnError;

    /**
     * The directories with the pages, {@code src/main/webapp} and the resource directories of the project by default.
     */
    @Parameter
    private List<File> directories;

    /**
     * Patterns of the pages to skip, relative to their directory, e.g. {@code admin/**}.
     */
    @Parameter(property = "primefaces.check.excludes")
    private List<String> excludes;

    /**
     * Findings to ignore, with {@code *} as wildcard: the tag and the attribute, facet or event, e.g. {@code *.widgetVar},
     * or for EL expressions the path of the property or method, e.g. {@code carView.*}.
     */
    @Parameter(property = "primefaces.check.ignore")
    private List<String> ignore;

    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        if (skip) {
            getLog().info("Skipped");
            return;
        }
        try {
            List<File> pages = findPages();
            if (pages.isEmpty()) {
                getLog().info("No pages found");
                return;
            }

            report(check(pages), pages.size());
        }
        catch (IOException e) {
            throw new MojoExecutionException("Cannot check the pages: " + e.getMessage(), e);
        }
    }

    /**
     * Prepares the check of the pages.
     *
     * @param classLoader loads the classes of the classpath
     * @param classpath the classes of the project and its dependencies
     * @param compiled whether there are compiled classes of the project
     */
    protected abstract void init(ClassLoader classLoader, List<File> classpath, boolean compiled) throws IOException;

    protected abstract PageChecker<?> createChecker(Taglibs taglibs, String path, byte[] content);

    /**
     * Logs details after all pages are checked.
     */
    protected void reportDetails() {
        // nothing to do
    }

    private List<File> findPages() {
        List<File> roots = directories == null || directories.isEmpty() ? getDefaultDirectories() : directories;
        Set<File> pages = new LinkedHashSet<>();
        for (File root : roots) {
            if (root.isDirectory()) {
                DirectoryScanner scanner = new DirectoryScanner();
                scanner.setBasedir(root);
                scanner.setIncludes(new String[]{"**/*.xhtml"});
                scanner.setExcludes(excludes == null ? null : excludes.toArray(new String[0]));
                scanner.scan();
                for (String page : new TreeSet<>(List.of(scanner.getIncludedFiles()))) {
                    pages.add(new File(root, page));
                }
            }
        }
        return new ArrayList<>(pages);
    }

    private List<File> getDefaultDirectories() {
        List<File> result = new ArrayList<>();
        result.add(new File(project.getBasedir(), "src/main/webapp"));
        for (Resource resource : project.getResources()) {
            result.add(new File(resource.getDirectory()));
        }
        return result;
    }

    private List<Finding> check(List<File> pages) throws IOException {
        List<File> classpath = getClasspath();
        Taglibs taglibs = readTaglibs(classpath);
        List<Pattern> ignored = ignore == null ? List.of() : ignore.stream()
                .map(pattern -> Pattern.compile(Pattern.quote(pattern.trim()).replace("*", "\\E.*\\Q")))
                .toList();

        List<Finding> findings = new ArrayList<>();
        try (URLClassLoader classLoader = createClassLoader(classpath)) {
            init(classLoader, classpath, isCompiled());
            for (File page : pages) {
                checkPage(taglibs, page).stream()
                        .filter(finding -> ignored.stream().noneMatch(pattern -> pattern.matcher(finding.key()).matches()))
                        .forEach(findings::add);
            }
            reportDetails();
        }
        return findings;
    }

    /**
     * A single page must not abort the check, e.g. because of an incompatible dependency.
     */
    private List<Finding> checkPage(Taglibs taglibs, File page) throws IOException {
        try {
            return createChecker(taglibs, getPath(page), Files.readAllBytes(page.toPath())).check();
        }
        catch (RuntimeException | LinkageError e) {
            getLog().warn(getPath(page) + " cannot be checked: " + e);
            getLog().debug(e);
            return List.of();
        }
    }

    private List<File> getClasspath() {
        List<File> classpath = new ArrayList<>();
        classpath.add(new File(project.getBuild().getOutputDirectory()));
        for (Artifact artifact : project.getArtifacts()) {
            if (artifact.getFile() != null && isReadable(artifact.getFile())) {
                classpath.add(artifact.getFile());
            }
        }
        return classpath;
    }

    private boolean isReadable(File file) {
        if (file.isFile() && file.getName().endsWith(".jar")) {
            try (JarFile jar = new JarFile(file)) {
                return true;
            }
            catch (IOException e) {
                getLog().warn(file + " cannot be read and is skipped: " + e.getMessage());
                return false;
            }
        }
        return true;
    }

    private Taglibs readTaglibs(List<File> classpath) throws IOException {
        // the composite components of the project win
        Set<File> locations = new LinkedHashSet<>(getDefaultDirectories());
        if (directories != null) {
            locations.addAll(directories);
        }
        locations.addAll(classpath);

        Taglibs taglibs = new Taglibs();
        for (File location : locations) {
            taglibs.add(location);
        }
        return taglibs;
    }

    private static URLClassLoader createClassLoader(List<File> classpath) throws IOException {
        URL[] urls = new URL[classpath.size()];
        for (int i = 0; i < urls.length; i++) {
            urls[i] = classpath.get(i).toURI().toURL();
        }
        return new URLClassLoader(urls, ClassLoader.getPlatformClassLoader());
    }

    /**
     * The output directory also exists if only the resources were copied.
     */
    private boolean isCompiled() throws IOException {
        Path classes = Path.of(project.getBuild().getOutputDirectory());
        if (!Files.isDirectory(classes)) {
            return false;
        }
        try (Stream<Path> files = Files.walk(classes)) {
            return files.anyMatch(file -> file.toString().endsWith(".class"));
        }
    }

    /**
     * The path of a page for the findings, relative to the project if possible.
     */
    private String getPath(File page) {
        Path basedir = project.getBasedir().toPath();
        Path path = page.toPath().toAbsolutePath();
        // another drive on Windows
        boolean relative = Objects.equals(basedir.getRoot(), path.getRoot());
        return (relative ? basedir.relativize(path) : path).toString().replace('\\', '/');
    }

    private void report(List<Finding> findings, int pages) throws MojoFailureException {
        int errors = 0;
        Map<String, List<Finding>> deprecations = new TreeMap<>();
        for (Finding finding : findings) {
            if (finding.severity() == Severity.DEPRECATION) {
                deprecations.computeIfAbsent(finding.message(), key -> new ArrayList<>()).add(finding);
            }
            else if (finding.severity() == Severity.ERROR) {
                errors++;
                getLog().error(finding.getLocation() + " " + finding.message());
            }
            else {
                getLog().warn(finding.getLocation() + " " + finding.message());
            }
        }
        deprecations.forEach((message, usages) -> {
            long files = usages.stream().map(Finding::path).distinct().count();
            getLog().warn(message + ", " + usages.size() + " usages in " + files + " files: "
                    + abbreviate(usages.stream().map(Finding::getLocation).toList()));
        });

        String summary = pages + " files checked, " + errors + " errors, " + (findings.size() - errors) + " warnings";
        getLog().info(summary);
        if (errors > 0 && failOnError) {
            throw new MojoFailureException("The pages contain errors: " + summary);
        }
    }

    /**
     * Joins the first values.
     */
    protected static String abbreviate(Collection<String> values) {
        return values.stream().limit(MAX_LISTED).collect(Collectors.joining(", ")) + (values.size() > MAX_LISTED ? ", ..." : "");
    }
}
