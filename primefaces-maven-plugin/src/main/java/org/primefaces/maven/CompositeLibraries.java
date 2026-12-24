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

import org.primefaces.cdk.spi.taglib.Function;
import org.primefaces.cdk.spi.taglib.Tag;
import org.primefaces.cdk.spi.taglib.Taglib;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.xml.sax.Attributes;
import org.xml.sax.SAXException;

/**
 * Finds the composite components of the project and its dependencies. If there is more than one with the same name, the first one is used.
 */
final class CompositeLibraries {

    static final Set<String> NAMESPACES = Set.of("jakarta.faces.composite", "http://xmlns.jcp.org/jsf/composite", "http://java.sun.com/jsf/composite");

    private static final String RESOURCES = "META-INF/resources/";
    private static final String PAGE = ".xhtml";
    private static final String TAGLIB = ".taglib.xml";
    private static final Pattern COMPOSITE = Pattern.compile("<[\\w.-]+:(?:interface|implementation)\\b");
    /** The version of a resource library, e.g. {@code my/1_0}. */
    private static final Pattern VERSION = Pattern.compile("/\\d+(?:_\\d+)*$");

    private final Map<String, Map<String, Tag>> libraries = new HashMap<>();
    /** The tag libraries which define their own namespace for a library. */
    private final Map<String, TaglibParser> taglibs = new HashMap<>();

    /**
     * Adds the composite components of a jar.
     */
    void add(JarFile jar) throws IOException {
        // the latest version of a library first
        for (JarEntry entry : jar.stream().sorted(Comparator.comparing(JarEntry::getName).reversed()).toList()) {
            String name = entry.getName();
            boolean page = name.startsWith(RESOURCES) && name.endsWith(PAGE);
            if (page || (name.startsWith("META-INF/") && name.endsWith(TAGLIB))) {
                try (InputStream is = jar.getInputStream(entry)) {
                    if (page) {
                        addPage(name.substring(RESOURCES.length()), is.readAllBytes());
                    }
                    else {
                        addTaglib(is.readAllBytes());
                    }
                }
            }
        }
    }

    /**
     * Adds the composite components of a directory: the web root, resources or classes.
     */
    void add(File directory) throws IOException {
        for (String resources : List.of("resources", RESOURCES)) {
            Path root = new File(directory, resources).toPath();
            for (Path file : find(root, Integer.MAX_VALUE, PAGE)) {
                addPage(root.relativize(file).toString().replace(File.separatorChar, '/'), Files.readAllBytes(file));
            }
        }
        for (String taglibs : List.of("WEB-INF", "META-INF")) {
            for (Path file : find(new File(directory, taglibs).toPath(), 1, TAGLIB)) {
                addTaglib(Files.readAllBytes(file));
            }
        }
    }

    private static List<Path> find(Path directory, int depth, String suffix) throws IOException {
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        try (Stream<Path> files = Files.walk(directory, depth)) {
            return files.filter(file -> file.toString().endsWith(suffix)).sorted(Comparator.reverseOrder()).toList();
        }
    }

    private void addPage(String path, byte[] content) throws IOException {
        int separator = path.lastIndexOf('/');
        if (separator > 0 && COMPOSITE.matcher(new String(content, StandardCharsets.ISO_8859_1)).find()) {
            String name = path.substring(separator + 1, path.length() - PAGE.length());
            String library = VERSION.matcher(path.substring(0, separator)).replaceFirst("");
            Map<String, Tag> tags = libraries.computeIfAbsent(library, key -> new TreeMap<>());
            if (!tags.containsKey(name)) {
                tags.put(name, CompositeParser.parse(name, content));
            }
        }
    }

    private void addTaglib(byte[] content) throws IOException {
        TaglibParser taglib = new TaglibParser();
        try {
            taglib.parse(PageSource.decode(content));
        }
        catch (SAXException e) {
            // not usable for Faces either
            return;
        }
        if (taglib.namespace != null && taglib.library != null) {
            taglibs.putIfAbsent(taglib.namespace, taglib);
        }
    }

    /**
     * The composite components of a namespace, or {@code null} if there are none.
     */
    Taglib get(String namespace) {
        TaglibParser custom = taglibs.get(namespace);
        String library = custom == null ? getLibrary(namespace) : custom.library;
        if (!libraries.containsKey(library)) {
            return null;
        }

        Map<String, Tag> tags = new TreeMap<>(libraries.get(library));
        Taglib taglib = new Taglib();
        taglib.setNamespace(namespace);
        taglib.setPrefix(library);
        if (custom != null) {
            custom.tags.forEach(tag -> tags.put(tag.getTagName(), tag));
            taglib.setFunctions(custom.functions);
        }
        taglib.setTags(List.copyOf(tags.values()));
        return taglib;
    }

    private static String getLibrary(String namespace) {
        return NAMESPACES.stream().filter(prefix -> namespace.startsWith(prefix + "/"))
                .map(prefix -> namespace.substring(prefix.length() + 1))
                .findFirst().orElse("");
    }

    /**
     * Reads a {@code *.taglib.xml} with a {@code composite-library-name}, which can also contain tags and functions.
     */
    private static final class TaglibParser extends XmlParser {

        private final StringBuilder text = new StringBuilder();
        private final List<Tag> tags = new ArrayList<>();
        private final List<Function> functions = new ArrayList<>();
        private String namespace;
        private String library;
        private String functionName;

        @Override
        public void startElement(String uri, String localName, String qName, Attributes attributes) {
            text.setLength(0);
        }

        @Override
        public void characters(char[] ch, int start, int length) {
            text.append(ch, start, length);
        }

        @Override
        public void endElement(String uri, String localName, String qName) {
            String value = text.toString().trim();
            switch (localName) {
                case "namespace" -> namespace = value;
                case "composite-library-name" -> library = value;
                case "tag-name" -> {
                    // its attributes are often not declared
                    CompositeTag tag = new CompositeTag();
                    tag.setTagName(value);
                    tag.setLenient(true);
                    tags.add(tag);
                }
                case "function-name" -> functionName = value;
                case "function-signature" -> {
                    Function function = new Function();
                    function.setName(functionName);
                    function.setFunctionSignature(value);
                    functions.add(function);
                }
                default -> {
                    // nothing to do
                }
            }
        }
    }
}
