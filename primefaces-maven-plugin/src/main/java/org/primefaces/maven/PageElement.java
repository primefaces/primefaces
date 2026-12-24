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

import java.util.Map;

import org.xml.sax.Attributes;

/**
 * An element of a page.
 */
public class PageElement {

    private final Tag tag;
    private final String name;
    private final Attributes attributes;
    private final Lines lines;
    private final boolean transparent;

    protected PageElement(Tag tag, String name, Attributes attributes, Lines lines, boolean transparent) {
        this.tag = tag;
        this.name = name;
        this.attributes = attributes;
        this.lines = lines;
        this.transparent = transparent;
    }

    /**
     * The tag, or {@code null} if it is unknown.
     */
    public Tag getTag() {
        return tag;
    }

    /**
     * The name with the prefix of the taglib, e.g. {@code p:dialog}, or an empty string if the tag is unknown.
     */
    public String getName() {
        return name;
    }

    public Attributes getAttributes() {
        return attributes;
    }

    /**
     * Whether tags inside of this element belong to the parent component, e.g. for HTML and {@code c:if}.
     */
    public boolean isTransparent() {
        return transparent;
    }

    public int getLine() {
        return lines.tag();
    }

    /**
     * @param attribute the qualified name of the attribute
     */
    public int getLine(String attribute) {
        return lines.attributes().getOrDefault(attribute, lines.tag());
    }

    /**
     * The lines of a tag and its attributes.
     */
    public record Lines(int tag, Map<String, Integer> attributes) {
    }
}
