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
package org.primefaces.cdk.spi.taglib;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

public class TaglibXmlParser {

    public Taglib parse(InputStream inputStream) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(false);
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.parse(inputStream);
        doc.getDocumentElement().normalize();

        Element root = doc.getDocumentElement();

        String namespace = getChildText(root, "namespace");
        String shortName = getChildText(root, "short-name");
        String displayName = getChildText(root, "display-name");

        List<Tag> tags = new ArrayList<>();
        NodeList tagNodes = root.getElementsByTagName("tag");
        for (int i = 0; i < tagNodes.getLength(); i++) {
            Element tagElement = (Element) tagNodes.item(i);
            tags.add(parseTag(tagElement));
        }

        List<Function> functions = new ArrayList<>();
        NodeList functionNodes = root.getElementsByTagName("function");
        for (int i = 0; i < functionNodes.getLength(); i++) {
            Element functionElement = (Element) functionNodes.item(i);
            functions.add(parseFunction(functionElement));
        }

        Taglib taglib = new Taglib();
        taglib.setNamespace(namespace);
        taglib.setShortName(shortName);
        taglib.setDisplayName(displayName);
        taglib.setTags(tags);
        taglib.setFunctions(functions);
        return taglib;
    }

    private Tag parseTag(Element tagElement) {
        Element component = getDirectChild(tagElement, "component");
        Element validator = getDirectChild(tagElement, "validator");
        Element converter = getDirectChild(tagElement, "converter");
        Element behavior = getDirectChild(tagElement, "behavior");

        Tag tag = new Tag();
        if (component != null) {
            tag.setType(TagType.COMPONENT);
            tag.setComponentType(getChildText(component, "component-type"));
            tag.setHandlerClass(getChildText(component, "handler-class"));
            tag.setRendererType(getChildText(component, "renderer-type"));
        }
        else if (validator != null) {
            tag.setType(TagType.VALIDATOR);
            tag.setValidatorId(getChildText(validator, "validator-id"));
            tag.setHandlerClass(getChildText(validator, "handler-class"));
        }
        else if (converter != null) {
            tag.setType(TagType.CONVERTER);
            tag.setConverterId(getChildText(converter, "converter-id"));
            tag.setHandlerClass(getChildText(converter, "handler-class"));
        }
        else if (behavior != null) {
            tag.setType(TagType.BEHAVIOR);
            tag.setBehaviorId(getChildText(behavior, "behavior-id"));
            tag.setHandlerClass(getChildText(behavior, "handler-class"));
            tag.setRendererType(getChildText(behavior, "behavior-renderer-type"));
        }
        else {
            tag.setType(TagType.TAG_HANDLER);
            tag.setHandlerClass(getChildText(tagElement, "handler-class"));
        }

        List<TagAttribute> attributes = new ArrayList<>();
        NodeList attrNodes = tagElement.getElementsByTagName("attribute");

        for (int i = 0; i < attrNodes.getLength(); i++) {
            Element attrElement = (Element) attrNodes.item(i);
            attributes.add(parseAttribute(attrElement));
        }

        tag.setTagName(getChildText(tagElement, "tag-name"));
        tag.setDescription(getChildText(tagElement, "description"));
        tag.setAttributes(attributes);
        return tag;
    }

    private Element getDirectChild(Element parent, String tagName) {
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (node instanceof Element element && tagName.equals(node.getNodeName())) {
                return element;
            }
        }
        return null;
    }

    private TagAttribute parseAttribute(Element attrElement) {
        String name        = getChildText(attrElement, "name");
        String description = getChildText(attrElement, "description");
        String requiredStr = getChildText(attrElement, "required");
        String type        = getChildText(attrElement, "type");

        boolean required = "true".equalsIgnoreCase(requiredStr);
        TagAttribute attribute = new TagAttribute();
        attribute.setName(name);
        attribute.setDescription(description);
        attribute.setRequired(required);
        attribute.setType(type);
        return attribute;
    }

    private Function parseFunction(Element functionElement) {
        String name = getChildText(functionElement, "function-name");
        String functionClass = getChildText(functionElement, "function-class");
        String signature = getChildText(functionElement, "function-signature");
        String description = getChildText(functionElement, "description");

        Function function = new Function();
        function.setName(name);
        function.setFunctionClass(functionClass);
        function.setFunctionSignature(signature);
        function.setDescription(description);
        return function;
    }

    private String getChildText(Element parent, String childTagName) {
        NodeList children = parent.getElementsByTagName(childTagName);
        if (children.getLength() == 0) {
            return null;
        }
        // Make sure we're getting a direct child, not a deeply nested one
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child.getParentNode() == parent) {
                return child.getTextContent().strip();
            }
        }
        return null;
    }

}
