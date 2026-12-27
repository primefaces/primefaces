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

import org.primefaces.cdk.api.PrimeClientBehaviorEventKeys;
import org.primefaces.cdk.api.PrimeFacetKeys;
import org.primefaces.cdk.api.Property;
import org.primefaces.cdk.impl.container.BehaviorInfo;
import org.primefaces.cdk.impl.container.ComponentInfo;
import org.primefaces.cdk.impl.container.ConverterInfo;
import org.primefaces.cdk.impl.container.FunctionInfo;
import org.primefaces.cdk.impl.container.TagHandlerInfo;
import org.primefaces.cdk.impl.container.ValidatorInfo;
import org.primefaces.cdk.spi.taglib.Function;
import org.primefaces.cdk.spi.taglib.Tag;
import org.primefaces.cdk.spi.taglib.TagAttribute;
import org.primefaces.cdk.spi.taglib.TagEvent;
import org.primefaces.cdk.spi.taglib.TagFacet;
import org.primefaces.cdk.spi.taglib.TagType;
import org.primefaces.cdk.spi.taglib.Taglib;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.faces.component.behavior.ClientBehaviorHolder;
import jakarta.faces.event.AjaxBehaviorEvent;

/**
 * Creates the taglib model from the scanned classes.
 */
public final class TaglibFactory {

    private static final Logger LOG = Logger.getLogger(TaglibFactory.class.getName());

    private TaglibFactory() {
    }

    public static Taglib create(List<FunctionInfo> functions, List<ComponentInfo> components, List<BehaviorInfo> behaviors,
                                List<ConverterInfo> converters, List<ValidatorInfo> validators, List<TagHandlerInfo> tagHandlers) {
        List<Tag> tags = new ArrayList<>();
        components.forEach(info -> tags.add(createTag(info)));
        behaviors.forEach(info -> tags.add(createTag(info)));
        converters.forEach(info -> tags.add(createTag(info)));
        validators.forEach(info -> tags.add(createTag(info)));
        tagHandlers.forEach(info -> tags.add(createTag(info)));

        Taglib taglib = new Taglib();
        taglib.setTags(tags);
        taglib.setFunctions(functions.stream().map(TaglibFactory::createFunction).toList());
        return taglib;
    }

    private static Function createFunction(FunctionInfo info) {
        Function function = new Function();
        function.setName(info.getName());
        function.setFunctionClass(info.getClazz());
        function.setFunctionSignature(info.getSignature());
        function.setDescription(info.getDescription());
        function.setDeprecated(info.isDeprecated());
        return function;
    }

    private static Tag createTag(ComponentInfo info) {
        Tag tag = new Tag();
        tag.setType(TagType.COMPONENT);
        tag.setTagName(info.getTagName());
        tag.setDescription(info.getDescription());
        tag.setComponentType(info.getComponentType());
        tag.setComponentClass(getName(info.getComponentClass()));
        tag.setRendererType(info.getRendererType());
        tag.setFacets(getFacets(info.getComponentClass()));
        tag.setEvents(getEvents(info.getComponentClass()));
        tag.setHandlerClass(getName(info.getHandlerClass()));
        tag.setAttributes(getAttributes(info.getProperties()));
        return tag;
    }

    private static Tag createTag(BehaviorInfo info) {
        Tag tag = new Tag();
        tag.setType(TagType.BEHAVIOR);
        tag.setTagName(info.getTagName());
        tag.setDescription(info.getDescription());
        tag.setBehaviorId(info.getBehaviorId());
        tag.setBehaviorClass(getName(info.getBehaviorClass()));
        tag.setRendererType(info.getRendererType());
        tag.setHandlerClass(getName(info.getHandlerClass()));
        tag.setAttributes(getAttributes(info.getProperties()));
        return tag;
    }

    private static Tag createTag(ConverterInfo info) {
        Tag tag = new Tag();
        tag.setType(TagType.CONVERTER);
        tag.setTagName(info.getTagName());
        tag.setDescription(info.getDescription());
        tag.setConverterId(getName(info.getConverterClass()));
        tag.setConverterClass(getName(info.getConverterClass()));
        tag.setHandlerClass(getName(info.getHandlerClass()));
        tag.setAttributes(getAttributes(info.getProperties()));
        return tag;
    }

    private static Tag createTag(ValidatorInfo info) {
        Tag tag = new Tag();
        tag.setType(TagType.VALIDATOR);
        tag.setTagName(info.getTagName());
        tag.setDescription(info.getDescription());
        tag.setValidatorId(info.getValidatorId());
        tag.setValidatorClass(getName(info.getValidatorClass()));
        tag.setHandlerClass(getName(info.getHandlerClass()));
        tag.setAttributes(getAttributes(info.getProperties()));
        return tag;
    }

    private static Tag createTag(TagHandlerInfo info) {
        Tag tag = new Tag();
        tag.setType(TagType.TAG_HANDLER);
        tag.setTagName(info.getTagName());
        tag.setDescription(info.getDescription());
        tag.setHandlerClass(getName(info.getClazz()));
        tag.setAttributes(getAttributes(info.getProperties()));
        return tag;
    }

    private static String getName(Class<?> clazz) {
        return clazz == null ? null : clazz.getName();
    }

    private static List<TagAttribute> getAttributes(Map<String, Property> properties) {
        List<TagAttribute> attributes = new ArrayList<>();
        if (properties == null) {
            return attributes;
        }
        for (Map.Entry<String, Property> entry : properties.entrySet()) {
            Property property = entry.getValue();
            if (property.internal()) {
                continue;
            }

            attributes.add(createAttribute(entry.getKey(), property));
            if (!property.alias().isEmpty()) {
                TagAttribute alias = createAttribute(property.alias(), property);
                alias.setAliasOf(entry.getKey());
                attributes.add(alias);
            }
            if (!property.relocatedFrom().isEmpty()) {
                TagAttribute relocated = createAttribute(property.relocatedFrom(), property);
                relocated.setRelocatedTo(entry.getKey());
                relocated.setDeprecated(true);
                relocated.setDescription(property.description() + " Relocated to " + entry.getKey() + ".");
                attributes.add(relocated);
            }
        }
        attributes.sort(Comparator.comparing(TagAttribute::getName));
        for (int i = 1; i < attributes.size(); i++) {
            String name = attributes.get(i).getName();
            if (name.equals(attributes.get(i - 1).getName())) {
                throw new IllegalStateException("The name \"" + name + "\" is used by more than one property, check alias and relocatedFrom");
            }
        }
        return attributes;
    }

    private static TagAttribute createAttribute(String name, Property property) {
        String implicitDefaultValue = property.implicitDefaultValue();

        TagAttribute attribute = new TagAttribute();
        attribute.setName(name);
        attribute.setDescription(property.description());
        attribute.setType(property.type().getTypeName());
        attribute.setRequired(property.required());
        attribute.setDefaultValue(implicitDefaultValue == null || implicitDefaultValue.isEmpty() ? property.defaultValue() : implicitDefaultValue);
        attribute.setDeprecated(property.deprecated());
        attribute.setAllowedValues(List.of(property.allowedValues()));
        return attribute;
    }

    private static List<TagFacet> getFacets(Class<?> componentClass) {
        List<TagFacet> facets = new ArrayList<>();
        for (Object key : getEnumConstants(componentClass, "FacetKeys")) {
            if (key instanceof PrimeFacetKeys facetKey) {
                TagFacet facet = new TagFacet();
                facet.setName(facetKey.getName());
                facet.setDescription(facetKey.getDescription());
                facet.setDeprecated(facetKey.isDeprecated());
                facets.add(facet);
            }
        }
        return facets;
    }

    private static List<TagEvent> getEvents(Class<?> componentClass) {
        Object[] keys = getEnumConstants(componentClass, "ClientBehaviorEventKeys");
        if (keys.length == 0) {
            return getInheritedEvents(componentClass);
        }

        List<TagEvent> events = new ArrayList<>();
        for (Object key : keys) {
            if (key instanceof PrimeClientBehaviorEventKeys eventKey) {
                TagEvent event = new TagEvent();
                event.setName(eventKey.getName());
                event.setDescription(eventKey.getDescription());
                event.setEventClass(getName(eventKey.getType()));
                event.setDefaultEvent(eventKey.isDefaultEvent());
                event.setImplicit(eventKey.isImplicit());
                events.add(event);
            }
        }
        return events;
    }

    /**
     * Reads the events of components which do not declare any, but inherit them from a Faces component.
     */
    private static List<TagEvent> getInheritedEvents(Class<?> componentClass) {
        List<TagEvent> events = new ArrayList<>();
        if (!ClientBehaviorHolder.class.isAssignableFrom(componentClass)) {
            return events;
        }
        try {
            ClientBehaviorHolder component = (ClientBehaviorHolder) componentClass.getDeclaredConstructor().newInstance();
            Collection<String> names = component.getEventNames();
            if (names == null) {
                // the default of UIComponentBase
                return events;
            }
            for (String name : new TreeSet<>(names)) {
                TagEvent event = new TagEvent();
                event.setName(name);
                event.setEventClass(AjaxBehaviorEvent.class.getName());
                event.setDefaultEvent(name.equals(component.getDefaultEventName()));
                events.add(event);
            }
        }
        catch (ReflectiveOperationException e) {
            LOG.log(Level.WARNING, "Failed to get the events of " + componentClass.getName(), e);
        }
        return events;
    }

    /**
     * Reads the constants of a CDK generated key enum (declared in the generated BaseImpl superclass).
     */
    private static Object[] getEnumConstants(Class<?> clazz, String enumName) {
        for (Class<?> inner : clazz.getSuperclass().getDeclaredClasses()) {
            if (inner.getSimpleName().equals(enumName) && inner.getEnumConstants() != null) {
                return inner.getEnumConstants();
            }
        }
        return new Object[0];
    }
}
