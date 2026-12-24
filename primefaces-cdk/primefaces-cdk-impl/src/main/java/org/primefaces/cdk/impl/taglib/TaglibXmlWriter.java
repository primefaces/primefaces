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
import org.primefaces.cdk.spi.taglib.Taglib;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.dom4j.Document;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;
import org.dom4j.io.OutputFormat;
import org.dom4j.io.XMLWriter;

/**
 * Writes the taglib as XML for Jakarta Faces, with everything that is supported by its schema.
 */
public final class TaglibXmlWriter {

    private static final Map<String, Class<?>> WRAPPERS = Map.of(
            "boolean", Boolean.class,
            "int", Integer.class,
            "long", Long.class,
            "double", Double.class,
            "float", Float.class,
            "short", Short.class,
            "byte", Byte.class,
            "char", Character.class,
            "void", Void.class
    );

    private TaglibXmlWriter() {
    }

    /**
     * @param namespace the namespace, as a file can only have one of the namespaces of the taglib
     */
    public static void write(File file, Taglib taglib, String namespace) throws IOException {
        Document document = DocumentHelper.createDocument();
        Element root = document.addElement("facelet-taglib", "https://jakarta.ee/xml/ns/jakartaee")
                .addNamespace("xsi", "http://www.w3.org/2001/XMLSchema-instance")
                .addAttribute("xsi:schemaLocation", "https://jakarta.ee/xml/ns/jakartaee https://jakarta.ee/xml/ns/jakartaee/web-facelettaglibrary_4_0.xsd")
                .addAttribute("version", "4.0");

        root.addElement("namespace").addText(namespace);
        root.addElement("short-name").addText(taglib.getShortName());
        root.addElement("display-name").addText(taglib.getDisplayName());
        addText(root, "description", taglib.getDescription());

        for (Function function : taglib.getFunctions()) {
            Element element = root.addElement("function");
            element.addElement("function-name").addText(function.getName());
            element.addElement("function-class").addText(function.getFunctionClass());
            element.addElement("function-signature").addText(function.getFunctionSignature());
            addText(element, "description", function.getDescription());
        }
        for (Tag tag : taglib.getTags()) {
            addTag(root, tag);
        }

        OutputFormat format = OutputFormat.createPrettyPrint();
        format.setNewLineAfterDeclaration(true);
        XMLWriter writer = new XMLWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8), format);
        try {
            writer.write(document);
        }
        finally {
            writer.close();
        }
    }

    private static void addTag(Element root, Tag tag) {
        Element element = root.addElement("tag");
        if (tag.getDescription() != null) {
            element.addElement("description").addCDATA(tag.getDescription());
        }
        element.addElement("tag-name").addText(tag.getTagName());

        switch (tag.getType()) {
            case COMPONENT -> {
                Element component = element.addElement("component");
                component.addElement("component-type").addText(tag.getComponentType());
                addText(component, "renderer-type", tag.getRendererType());
                addText(component, "handler-class", tag.getHandlerClass());
            }
            case BEHAVIOR -> {
                Element behavior = element.addElement("behavior");
                behavior.addElement("behavior-id").addText(tag.getBehaviorId());
                addText(behavior, "handler-class", tag.getHandlerClass());
                addText(behavior, "behavior-renderer-type", tag.getRendererType());
            }
            case CONVERTER -> {
                Element converter = element.addElement("converter");
                converter.addElement("converter-id").addText(tag.getConverterId());
                addText(converter, "handler-class", tag.getHandlerClass());
            }
            case VALIDATOR -> {
                Element validator = element.addElement("validator");
                validator.addElement("validator-id").addText(tag.getValidatorId());
                addText(validator, "handler-class", tag.getHandlerClass());
            }
            case TAG_HANDLER -> addText(element, "handler-class", tag.getHandlerClass());
        }

        for (TagAttribute attribute : tag.getAttributes()) {
            addAttribute(element, attribute);
        }
    }

    private static void addAttribute(Element tag, TagAttribute attribute) {
        String description = attribute.getDescription() == null ? "" : attribute.getDescription();
        if (attribute.getDefaultValue() != null && !attribute.getDefaultValue().isEmpty()) {
            description += "Default is " + attribute.getDefaultValue() + ".";
        }
        Class<?> wrapper = WRAPPERS.get(attribute.getType());

        Element element = tag.addElement("attribute");
        element.addElement("description").addCDATA(description);
        element.addElement("name").addText(attribute.getName());
        element.addElement("required").addText(String.valueOf(attribute.isRequired()));
        element.addElement("type").addText(wrapper == null ? attribute.getType() : wrapper.getName());
    }

    private static void addText(Element parent, String name, String text) {
        if (text != null && !text.isEmpty()) {
            parent.addElement(name).addText(text);
        }
    }
}
