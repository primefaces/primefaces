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

import org.primefaces.cdk.spi.taglib.TagAttribute;
import org.primefaces.cdk.spi.taglib.TagEvent;
import org.primefaces.cdk.spi.taglib.TagFacet;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

import org.xml.sax.Attributes;
import org.xml.sax.SAXException;

/**
 * Reads the interface of a composite component. Attributes and facets which are only used by the implementation are supported at runtime too.
 */
final class CompositeParser extends XmlParser {

    /** The attributes of every component. */
    private static final List<String> COMMON_ATTRIBUTES = List.of("binding", "id", "rendered");
    private static final Set<String> FACELETS_NAMESPACES = Set.of("jakarta.faces.facelets", "http://xmlns.jcp.org/jsf/facelets",
            "http://java.sun.com/jsf/facelets");
    private static final Pattern ATTRS = Pattern.compile("\\bcc\\.(?:attrs|attributes)\\b(?:\\.(\\w+)(?!\\w*\\()|\\[\\s*['\"]([^'\"]+)['\"]\\s*])?");
    private static final Pattern FACETS = Pattern.compile("\\bcc\\.(?:facets\\b(?:\\.(\\w+)(?!\\w*\\()|\\[\\s*['\"]([^'\"]+)['\"]\\s*])?"
            + "|getFacet\\(\\s*['\"]([^'\"]+)['\"])");

    private final Map<String, TagAttribute> attributes = new TreeMap<>();
    private final Map<String, TagFacet> facets = new TreeMap<>();
    private final List<TagEvent> events = new ArrayList<>();
    private final Set<String> requiredFacets = new TreeSet<>();
    private final CompositeTag tag = new CompositeTag();
    private boolean isInterface;
    /** The depth inside of a {@code cc:attribute}, which can describe the properties of its value, or a {@code cc:extension}. */
    private int ignoredDepth;

    private CompositeParser() {
    }

    static CompositeTag parse(String name, byte[] content) throws IOException {
        CompositeParser parser = new CompositeParser();
        String source = PageSource.decode(content);
        try {
            parser.parse(source);
        }
        catch (SAXException e) {
            // reported by the check of the page itself
            parser.tag.setLenient(true);
        }
        parser.readUsages(source, ATTRS, parser::addAttribute);
        parser.readUsages(source, FACETS, parser::addFacet);
        COMMON_ATTRIBUTES.forEach(parser::addAttribute);

        parser.tag.setTagName(name);
        parser.tag.setAttributes(List.copyOf(parser.attributes.values()));
        parser.tag.setFacets(List.copyOf(parser.facets.values()));
        parser.tag.setEvents(parser.events);
        parser.tag.setRequiredFacets(parser.requiredFacets);
        return parser.tag;
    }

    private void readUsages(String source, Pattern pattern, Consumer<String> consumer) {
        Matcher matcher = pattern.matcher(source);
        while (matcher.find()) {
            Optional<String> name = IntStream.rangeClosed(1, matcher.groupCount()).mapToObj(matcher::group).filter(Objects::nonNull).findFirst();
            // e.g. cc.attrs[name]
            name.ifPresentOrElse(consumer, () -> tag.setLenient(true));
        }
    }

    @Override
    public void startElement(String uri, String localName, String qName, Attributes values) {
        if (ignoredDepth > 0) {
            ignoredDepth++;
            return;
        }
        if (!CompositeLibraries.NAMESPACES.contains(uri)) {
            if (FACELETS_NAMESPACES.contains(uri) && ("include".equals(localName) || "decorate".equals(localName))) {
                // the other page can use the attributes and facets
                tag.setLenient(true);
            }
            return;
        }

        String name = values.getValue("name");
        switch (localName) {
            case "interface" -> {
                isInterface = true;
                if (values.getValue("componentType") != null) {
                    tag.setLenient(true);
                }
            }
            case "attribute" -> {
                ignoredDepth++;
                if (isInterface && name != null) {
                    readAttribute(name, values);
                }
            }
            case "extension" -> ignoredDepth++;
            case "facet" -> {
                if (isInterface && name != null) {
                    addFacet(name);
                    if ("true".equals(values.getValue("required"))) {
                        requiredFacets.add(name);
                    }
                }
            }
            case "clientBehavior" -> {
                if (isInterface && name != null) {
                    TagEvent event = new TagEvent();
                    event.setName(name);
                    event.setDefaultEvent("true".equals(values.getValue("default")));
                    events.add(event);
                }
            }
            case "renderFacet", "insertFacet" -> {
                if (name != null && PageChecker.isLiteral(name)) {
                    addFacet(name);
                }
                else {
                    tag.setLenient(true);
                }
            }
            default -> {
                // nothing to do
            }
        }
    }

    @Override
    public void endElement(String uri, String localName, String qName) {
        if (ignoredDepth > 0) {
            ignoredDepth--;
        }
        else if (CompositeLibraries.NAMESPACES.contains(uri) && "interface".equals(localName)) {
            isInterface = false;
        }
    }

    private void readAttribute(String name, Attributes values) {
        addAttribute(name);
        TagAttribute attribute = attributes.get(name);
        attribute.setRequired("true".equals(values.getValue("required")) && values.getValue("default") == null);
        attribute.setDefaultValue(values.getValue("default"));
        attribute.setType(values.getValue("method-signature") == null ? values.getValue("type") : "jakarta.el.MethodExpression");
    }

    private void addAttribute(String name) {
        attributes.computeIfAbsent(name, key -> {
            TagAttribute attribute = new TagAttribute();
            attribute.setName(name);
            return attribute;
        });
    }

    private void addFacet(String name) {
        facets.computeIfAbsent(name, key -> {
            TagFacet facet = new TagFacet();
            facet.setName(name);
            return facet;
        });
    }
}
