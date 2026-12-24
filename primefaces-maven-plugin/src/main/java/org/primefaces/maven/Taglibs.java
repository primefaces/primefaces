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

import org.primefaces.cdk.spi.taglib.Taglib;
import org.primefaces.cdk.spi.taglib.TaglibJsonParser;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.regex.Pattern;

import org.json.JSONException;

/**
 * The tag libraries by namespace, read from the {@code *.taglib.json} files, and the composite components.
 */
public class Taglibs {

    private static final Pattern FILE = Pattern.compile("META-INF/[^/]+\\.taglib\\.json");

    private final Map<String, Taglib> byNamespace = new HashMap<>();
    private final CompositeLibraries composites = new CompositeLibraries();

    /**
     * Creates the tag libraries of Jakarta Faces and Jakarta Tags, which are part of this plugin.
     */
    public Taglibs() throws IOException {
        try {
            add(new File(Taglibs.class.getProtectionDomain().getCodeSource().getLocation().toURI()));
        }
        catch (URISyntaxException e) {
            throw new IOException(e);
        }
    }

    /**
     * Adds the tag libraries and composite components of a jar or a directory: the web root, resources or classes.
     */
    public final void add(File entry) throws IOException {
        if (entry.isDirectory()) {
            composites.add(entry);
            File[] files = new File(entry, "META-INF").listFiles((dir, name) -> name.endsWith(".taglib.json"));
            if (files != null) {
                for (File file : files) {
                    try (InputStream is = Files.newInputStream(file.toPath())) {
                        add(is);
                    }
                }
            }
        }
        else if (entry.isFile() && entry.getName().endsWith(".jar")) {
            try (JarFile jar = new JarFile(entry)) {
                composites.add(jar);
                List<JarEntry> files = jar.stream().filter(e -> FILE.matcher(e.getName()).matches()).toList();
                for (JarEntry file : files) {
                    try (InputStream is = jar.getInputStream(file)) {
                        add(is);
                    }
                }
            }
        }
    }

    /**
     * Adds a tag library, unless there is already one with the same namespace.
     */
    public final void add(InputStream is) throws IOException {
        Taglib taglib;
        try {
            taglib = TaglibJsonParser.parse(is);
        }
        catch (JSONException e) {
            // a file of another tool
            return;
        }
        if (byNamespace.containsKey(taglib.getNamespace())) {
            return;
        }

        byNamespace.put(taglib.getNamespace(), taglib);
        for (String alias : taglib.getAliases()) {
            byNamespace.putIfAbsent(alias, taglib);
        }
    }

    /**
     * The tag library of a namespace, or {@code null}. To be called after everything is added.
     */
    public Taglib get(String namespace) {
        if (!byNamespace.containsKey(namespace)) {
            byNamespace.put(namespace, composites.get(namespace));
        }
        return byNamespace.get(namespace);
    }
}
