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

import org.primefaces.cdk.spi.taglib.Tag;
import org.primefaces.cdk.spi.taglib.Taglib;
import org.primefaces.maven.Finding.Severity;
import org.primefaces.maven.PageElement.Lines;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.xml.sax.Attributes;
import org.xml.sax.Locator;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import org.xml.sax.helpers.AttributesImpl;

/**
 * Goes through the elements of a page and collects the findings of the actual check. Tags of unknown namespaces are ignored.
 *
 * @param <E> the elements with the data which is needed by the check
 */
public abstract class PageChecker<E extends PageElement> {

    private static final Set<String> HTML_NAMESPACES = Set.of("", "http://www.w3.org/1999/xhtml");

    /** The open elements, starting with the innermost one. */
    protected final Deque<E> elements = new ArrayDeque<>();

    private final Taglibs taglibs;
    private final String path;
    private final PageSource source;
    /** The namespaces by prefix, starting with the innermost declaration. */
    private final Map<String, Deque<String>> namespaces = new HashMap<>();
    private final List<Finding> findings = new ArrayList<>();

    /**
     * @param path the path of the page for the findings
     */
    protected PageChecker(Taglibs taglibs, String path, byte[] content) {
        this.taglibs = taglibs;
        this.path = path;
        this.source = new PageSource(content);
    }

    protected abstract E createElement(Tag tag, String name, Attributes attributes, Lines lines, boolean transparent);

    /**
     * Checks a start tag; its parents are in {@link #elements}.
     */
    protected abstract void startElement(E element);

    /**
     * Checks an element after its content; its parents are in {@link #elements}.
     */
    protected void endElement(E element) {
        // nothing to do
    }

    protected void unknownTag(Taglib taglib, String tagName, int line) {
        // nothing to do
    }

    /**
     * Checks the text between two tags.
     */
    protected void text(String text, int line) {
        // nothing to do
    }

    public List<Finding> check() throws IOException {
        try {
            new PageHandler().parse(source.getText());
        }
        catch (SAXParseException e) {
            add(Severity.ERROR, e.getLineNumber(), "xml", "invalid XML: " + e.getMessage());
        }
        catch (SAXException e) {
            throw new IOException("Cannot parse " + path, e);
        }
        return findings;
    }

    public void add(Severity severity, int line, String key, String message) {
        findings.add(new Finding(severity, path, line, key, message));
    }

    /**
     * The innermost open element which is a component, or {@code null}.
     */
    protected E getComponent() {
        return elements.stream().filter(e -> !e.isTransparent()).findFirst().orElse(null);
    }

    /**
     * The tag library of a prefix at the current position in the page, or {@code null}.
     */
    public Taglib getTaglib(String prefix) {
        Deque<String> uris = namespaces.get(prefix);
        return uris == null || uris.isEmpty() ? null : taglibs.get(uris.peek());
    }

    protected static boolean isLiteral(String value) {
        return !value.contains("#{") && !value.contains("${");
    }

    private final class PageHandler extends XmlParser {

        private Locator locator;
        /** The depth inside of {@code ui:remove}, whose content is not part of the page. */
        private int removedDepth;
        private final StringBuilder text = new StringBuilder();
        private int textLine = 1;

        @Override
        public void setDocumentLocator(Locator locator) {
            this.locator = locator;
        }

        @Override
        public void startPrefixMapping(String prefix, String uri) {
            namespaces.computeIfAbsent(prefix, key -> new ArrayDeque<>()).push(uri);
        }

        @Override
        public void endPrefixMapping(String prefix) {
            namespaces.get(prefix).pop();
        }

        @Override
        public void characters(char[] ch, int start, int length) {
            if (removedDepth == 0) {
                text.append(ch, start, length);
            }
        }

        @Override
        public void comment(char[] ch, int start, int length) {
            finishText();
        }

        /**
         * Checks the text before the current tag or comment, the next text starts after it.
         */
        private void finishText() {
            if (!text.isEmpty()) {
                PageChecker.this.text(text.toString(), textLine);
                text.setLength(0);
            }
            textLine = locator.getLineNumber();
        }

        @Override
        public void startElement(String uri, String localName, String qName, Attributes attributes) {
            finishText();
            Taglib taglib = taglibs.get(uri);
            String name = taglib == null ? "" : taglib.getPrefix() + ":" + localName;
            if (removedDepth > 0 || "ui:remove".equals(name)) {
                removedDepth++;
                return;
            }

            Lines lines = source.findLines(qName, locator.getLineNumber(), locator.getColumnNumber());
            Tag tag = taglib == null ? null : Names.find(taglib.getTags(), Tag::getTagName, localName);
            if (taglib != null && tag == null) {
                unknownTag(taglib, localName, lines.tag());
            }

            // the parser reuses the attributes
            E element = createElement(tag, tag == null ? "" : name, new AttributesImpl(attributes), lines, isTransparent(uri, taglib, attributes));
            PageChecker.this.startElement(element);
            elements.push(element);
        }

        @Override
        public void endElement(String uri, String localName, String qName) {
            finishText();
            if (removedDepth > 0) {
                removedDepth--;
            }
            else {
                PageChecker.this.endElement(elements.pop());
            }
        }

        private boolean isTransparent(String uri, Taglib taglib, Attributes attributes) {
            if (taglib != null) {
                return "c".equals(taglib.getPrefix());
            }
            if (!HTML_NAMESPACES.contains(uri) || attributes.getIndex("jsfc") >= 0) {
                return false;
            }
            // attributes with a namespace, e.g. jsf:id, turn a HTML element into a component
            for (int i = 0; i < attributes.getLength(); i++) {
                if (!attributes.getURI(i).isEmpty()) {
                    return false;
                }
            }
            return true;
        }
    }
}
