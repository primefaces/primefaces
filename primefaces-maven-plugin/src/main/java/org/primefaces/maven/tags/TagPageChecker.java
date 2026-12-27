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
package org.primefaces.maven.tags;

import org.primefaces.cdk.spi.taglib.Tag;
import org.primefaces.cdk.spi.taglib.TagAttribute;
import org.primefaces.cdk.spi.taglib.TagEvent;
import org.primefaces.cdk.spi.taglib.TagFacet;
import org.primefaces.cdk.spi.taglib.TagType;
import org.primefaces.cdk.spi.taglib.Taglib;
import org.primefaces.maven.CompositeTag;
import org.primefaces.maven.Finding.Severity;
import org.primefaces.maven.Names;
import org.primefaces.maven.PageChecker;
import org.primefaces.maven.PageElement;
import org.primefaces.maven.PageElement.Lines;
import org.primefaces.maven.Taglibs;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import org.xml.sax.Attributes;

/**
 * Checks the tags, attributes, facets and events of a page against the tag libraries.
 */
class TagPageChecker extends PageChecker<TagPageChecker.TagElement> {

    private static final Set<String> CLASS_ATTRIBUTES = Set.of("p:importConstants.type", "p:importEnum.type", "f:importConstants.type");

    private final Predicate<String> classExists;

    /**
     * @param classExists checks whether a class is on the classpath of the project
     */
    TagPageChecker(Taglibs taglibs, Predicate<String> classExists, String path, byte[] content) {
        super(taglibs, path, content);
        this.classExists = classExists;
    }

    @Override
    protected TagElement createElement(Tag tag, String name, Attributes attributes, Lines lines, boolean transparent) {
        return new TagElement(tag, name, attributes, lines, transparent);
    }

    @Override
    protected void unknownTag(Taglib taglib, String tagName, int line) {
        String name = taglib.getPrefix() + ":" + tagName;
        add(Severity.ERROR, line, name, name + ": unknown tag" + Names.didYouMean(tagName, Names.names(taglib.getTags(), Tag::getTagName)));
    }

    @Override
    protected void startElement(TagElement element) {
        TagElement parent = elements.peek();
        if (parent != null) {
            parent.hasChildren = true;
        }
        if (element.getTag() == null) {
            return;
        }

        if (element.getTag().isDeprecated()) {
            add(Severity.DEPRECATION, element.getLine(), element.getName(), "Deprecated tag \"" + element.getName() + "\"");
        }
        for (int i = 0; i < element.getAttributes().getLength(); i++) {
            if (element.getAttributes().getURI(i).isEmpty()) {
                String name = element.getAttributes().getLocalName(i);
                element.attributeNames.add(name);
                checkAttribute(element, name, element.getAttributes().getValue(i));
            }
        }
    }

    @Override
    protected void endElement(TagElement element) {
        if (element.getTag() == null) {
            return;
        }

        TagElement component = getComponent();
        if (component != null && component.getTag() != null) {
            applyToComponent(element, component);
            checkEvent(element, component);
        }
        checkRequiredAttributes(element);
        if (element.getTag().getType() == TagType.COMPONENT) {
            element.facets.forEach((name, line) -> checkFacet(element, name, line));
            checkRequiredFacets(element);
        }
    }

    private void checkAttribute(TagElement element, String name, String value) {
        Tag tag = element.getTag();
        int line = element.getLine(name);
        String key = element.getName() + "." + name;

        TagAttribute attribute = Names.find(tag.getAttributes(), TagAttribute::getName, name);
        if (attribute == null) {
            // handled by Faces to attach them inside of a composite component
            boolean attachedFor = "for".equals(name) && (tag.getType() == TagType.VALIDATOR || tag.getType() == TagType.CONVERTER);
            if (!attachedFor && !isLenient(tag)) {
                add(Severity.ERROR, line, key, element.getName() + ": unknown attribute \"" + name + "\""
                        + Names.didYouMean(name, Names.names(tag.getAttributes(), TagAttribute::getName)));
            }
            return;
        }
        if (attribute.isDeprecated()) {
            add(Severity.DEPRECATION, line, key, attribute.getRelocatedTo() == null
                    ? "Deprecated attribute \"" + name + "\" of " + element.getName()
                    : "Attribute \"" + name + "\" of " + element.getName() + " has been relocated to \"" + attribute.getRelocatedTo() + "\"");
        }
        String property = attribute.getRelocatedTo() == null ? attribute.getAliasOf() : attribute.getRelocatedTo();
        if (property != null && element.getAttributes().getIndex("", property) >= 0) {
            add(Severity.WARNING, line, key, element.getName() + ": \"" + name + "\" and \"" + property
                    + "\" are the same attribute, only set \"" + (attribute.getRelocatedTo() == null ? name : property) + "\"");
        }
        if (value.isEmpty() || !isLiteral(value)) {
            return;
        }
        if (!attribute.getAllowedValues().isEmpty() && !attribute.getAllowedValues().contains(value)) {
            add(Severity.ERROR, line, key, element.getName() + ": invalid value \"" + value + "\" for \"" + name
                    + "\", allowed: " + String.join(", ", attribute.getAllowedValues()));
        }
        if (CLASS_ATTRIBUTES.contains(key) && !classExists.test(value.trim())) {
            add(Severity.ERROR, line, key, element.getName() + ": class \"" + value + "\" not found");
        }
    }

    /**
     * Handles the tags which change or extend the component they are in.
     */
    private void applyToComponent(TagElement element, TagElement component) {
        String name = element.getAttributes().getValue("name");
        boolean literalName = name != null && isLiteral(name);
        switch (element.getName()) {
            case "f:attribute" -> {
                if (literalName) {
                    component.attributeNames.add(name);
                    checkRelocated(element, component, name);
                }
                else {
                    component.hasUnknownAttributes = true;
                }
            }
            case "f:attributes" -> component.hasUnknownAttributes = true;
            // cc:insertFacet passes on a facet of the composite component
            case "f:facet", "cc:insertFacet" -> {
                if (literalName) {
                    component.facets.putIfAbsent(name, element.getLine());
                }
                else {
                    component.hasUnknownFacets = true;
                }
            }
            case "p:confirm" -> component.hasConfirm = true;
            // may contain facets
            case "ui:composition", "ui:decorate", "ui:include", "ui:insert" -> component.hasUnknownFacets = true;
            default -> {
                // nothing to do
            }
        }
    }

    /**
     * {@code f:attribute} bypasses the tag of the component, which maps the old names.
     */
    private void checkRelocated(TagElement element, TagElement component, String name) {
        TagAttribute attribute = Names.find(component.getTag().getAttributes(), TagAttribute::getName, name);
        if (attribute != null && attribute.getRelocatedTo() != null) {
            add(Severity.WARNING, element.getLine(), component.getName() + "." + name, component.getName() + ": \"" + name
                    + "\" is ignored in f:attribute, it has been relocated to \"" + attribute.getRelocatedTo() + "\"");
        }
    }

    private void checkEvent(TagElement element, TagElement component) {
        // f:ajax with children applies to the components inside of it
        boolean behavior = element.getTag().getType() == TagType.BEHAVIOR || ("f:ajax".equals(element.getName()) && !element.hasChildren);
        String event = element.getAttributes().getValue("event");
        if (!behavior || event == null || event.isEmpty() || !isLiteral(event)) {
            return;
        }
        Set<String> events = Names.names(component.getTag().getEvents(), TagEvent::getName);
        if (!events.isEmpty() && !events.contains(event)) {
            add(Severity.WARNING, element.getLine(), component.getName() + "." + event,
                    component.getName() + ": unknown event \"" + event + "\" in " + element.getName() + Names.didYouMean(event, events));
        }
    }

    private void checkRequiredAttributes(TagElement element) {
        if (element.hasUnknownAttributes) {
            return;
        }
        element.getTag().getAttributes().stream()
                .filter(attribute -> attribute.isRequired() && !element.attributeNames.contains(attribute.getName()))
                .map(TagAttribute::getName)
                .sorted()
                .forEach(name -> add(Severity.ERROR, element.getLine(), element.getName() + "." + name,
                        element.getName() + ": missing required attribute \"" + name + "\""));
    }

    private void checkFacet(TagElement element, String name, int line) {
        String key = element.getName() + "." + name;
        TagFacet facet = Names.find(element.getTag().getFacets(), TagFacet::getName, name);
        if (facet == null) {
            // p:confirm reads its message from the component it is attached to
            boolean confirmMessage = element.hasConfirm && "confirmMessage".equals(name);
            if (!confirmMessage && !isLenient(element.getTag())) {
                add(Severity.WARNING, line, key, element.getName() + ": unknown facet \"" + name + "\""
                        + Names.didYouMean(name, Names.names(element.getTag().getFacets(), TagFacet::getName)));
            }
        }
        else if (facet.isDeprecated()) {
            add(Severity.DEPRECATION, line, key, "Deprecated facet \"" + name + "\" of " + element.getName());
        }
    }

    private void checkRequiredFacets(TagElement element) {
        if (!element.hasUnknownFacets && element.getTag() instanceof CompositeTag composite) {
            composite.getRequiredFacets().stream()
                    .filter(name -> !element.facets.containsKey(name))
                    .forEach(name -> add(Severity.ERROR, element.getLine(), element.getName() + "." + name,
                            element.getName() + ": missing required facet \"" + name + "\""));
        }
    }

    private static boolean isLenient(Tag tag) {
        return tag instanceof CompositeTag composite && composite.isLenient();
    }

    static final class TagElement extends PageElement {

        /** The names of the attributes, including the ones set by {@code f:attribute}. */
        private final Set<String> attributeNames = new HashSet<>();
        /** The lines of the facets by their name. */
        private final Map<String, Integer> facets = new LinkedHashMap<>();
        /** Whether there are attributes whose names are not known at build time. */
        private boolean hasUnknownAttributes;
        /** Whether there may be more facets, e.g. in an included page. */
        private boolean hasUnknownFacets;
        private boolean hasConfirm;
        private boolean hasChildren;

        private TagElement(Tag tag, String name, Attributes attributes, Lines lines, boolean transparent) {
            super(tag, name, attributes, lines, transparent);
        }
    }
}
