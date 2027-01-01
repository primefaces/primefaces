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
package org.primefaces.cdk.impl.taglib;

import org.primefaces.cdk.spi.taglib.Function;
import org.primefaces.cdk.spi.taglib.Tag;
import org.primefaces.cdk.spi.taglib.TagAttribute;
import org.primefaces.cdk.spi.taglib.TagEvent;
import org.primefaces.cdk.spi.taglib.TagFacet;
import org.primefaces.cdk.spi.taglib.TagType;
import org.primefaces.cdk.spi.taglib.Taglib;
import org.primefaces.cdk.spi.taglib.TaglibJsonParser;
import org.primefaces.cdk.spi.taglib.TaglibXmlParser;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Writes a taglib and reads it again.
 */
class TaglibWriterTest {

    @TempDir
    private Path directory;

    @Test
    void json() throws Exception {
        File file = directory.resolve("a.taglib.json").toFile();
        TaglibJsonWriter.write(file, createTaglib());
        Taglib taglib;
        try (InputStream is = new FileInputStream(file)) {
            taglib = TaglibJsonParser.parse(is);
        }

        assertEquals("short", taglib.getNamespace());
        assertEquals(List.of("http://example.com/long"), taglib.getAliases());
        assertEquals("t", taglib.getPrefix());
        assertCommon(taglib);

        Tag tag = taglib.getTags().get(0);
        TagAttribute attribute = tag.getAttributes().get(0);
        assertEquals("String", attribute.getType());
        assertEquals("a", attribute.getDefaultValue());
        assertTrue(attribute.isDeprecated());
        assertEquals(List.of("a", "b"), attribute.getAllowedValues());
        assertEquals("header", tag.getFacets().get(0).getName());
        assertEquals("select", tag.getEvents().get(0).getName());
        assertTrue(tag.getEvents().get(0).isDefaultEvent());

        // the result does not change
        File copy = directory.resolve("b.taglib.json").toFile();
        TaglibJsonWriter.write(copy, taglib);
        assertEquals(Files.readString(file.toPath()), Files.readString(copy.toPath()));
    }

    @Test
    void xml() throws Exception {
        for (String namespace : List.of("short", "http://example.com/long")) {
            File file = directory.resolve("a.taglib.xml").toFile();
            TaglibXmlWriter.write(file, createTaglib(), namespace);
            Taglib taglib;
            try (InputStream is = new FileInputStream(file)) {
                taglib = new TaglibXmlParser().parse(is);
            }

            assertEquals(namespace, taglib.getNamespace());
            assertCommon(taglib);
            assertEquals("java.lang.String", taglib.getTags().get(0).getAttributes().get(0).getType());
        }
    }

    @Test
    void functionSignatureShort() {
        Function function = new Function();
        function.setName("dir");
        function.setFunctionSignature("java.lang.String currentDir()");
        assertEquals("String dir()", function.getFunctionSignatureShort());

        function.setName("find");
        function.setFunctionSignature("boolean findIt(java.lang.String,jakarta.faces.component.UIComponent)");
        assertEquals("boolean find(String, UIComponent)", function.getFunctionSignatureShort());
    }

    private static void assertCommon(Taglib taglib) {
        assertEquals("test", taglib.getShortName());
        Tag tag = taglib.getTags().get(0);
        assertEquals(TagType.COMPONENT, tag.getType());
        assertEquals("panel", tag.getTagName());
        assertEquals("<b>Panel</b> & more", tag.getDescription());
        assertEquals("example.Panel", tag.getComponentType());
        assertEquals("size", tag.getAttributes().get(0).getName());
        assertTrue(tag.getAttributes().get(0).isRequired());

        Function function = taglib.getFunctions().get(0);
        assertEquals("find", function.getName());
        assertEquals("example.Functions", function.getFunctionClass());
        assertEquals("java.lang.String find(java.lang.String)", function.getFunctionSignature());
    }

    private static Taglib createTaglib() {
        TagAttribute attribute = new TagAttribute();
        attribute.setName("size");
        attribute.setType("java.lang.String");
        attribute.setRequired(true);
        attribute.setDefaultValue("a");
        attribute.setDeprecated(true);
        attribute.setAllowedValues(List.of("a", "b"));

        TagFacet facet = new TagFacet();
        facet.setName("header");

        TagEvent event = new TagEvent();
        event.setName("select");
        event.setDefaultEvent(true);

        Tag tag = new Tag();
        tag.setType(TagType.COMPONENT);
        tag.setTagName("panel");
        tag.setDescription("<b>Panel</b> & more");
        tag.setComponentType("example.Panel");
        tag.setAttributes(List.of(attribute));
        tag.setFacets(List.of(facet));
        tag.setEvents(List.of(event));

        Function function = new Function();
        function.setName("find");
        function.setFunctionClass("example.Functions");
        function.setFunctionSignature("java.lang.String find(java.lang.String)");

        Taglib taglib = new Taglib();
        taglib.setNamespace("short");
        taglib.setAliases(List.of("http://example.com/long"));
        taglib.setPrefix("t");
        taglib.setShortName("test");
        taglib.setDisplayName("Test");
        taglib.setTags(List.of(tag));
        taglib.setFunctions(List.of(function));
        return taglib;
    }
}
