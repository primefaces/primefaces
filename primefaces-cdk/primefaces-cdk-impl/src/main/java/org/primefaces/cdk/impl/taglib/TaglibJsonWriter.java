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

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Writes the taglib as a compact, LLM/tooling friendly JSON document.
 *
 * <p>Tags, attributes, facets and events are objects keyed by name, so a single tag can be looked up directly.
 * Empty values and {@code false} flags are omitted. The output is deterministic (sorted, {@code \n} line endings),
 * so it can be checked into source control.</p>
 */
public final class TaglibJsonWriter {

    private final String uri;
    private final String shortName;
    private final String prefix;
    private final String displayName;
    private final String description;

    public TaglibJsonWriter(String uri, String shortName, String prefix, String displayName, String description) {
        this.uri = uri;
        this.shortName = shortName;
        this.prefix = prefix;
        this.displayName = displayName;
        this.description = description;
    }

    public void write(File file, List<FunctionInfo> functions, List<ComponentInfo> components, List<BehaviorInfo> behaviors,
                      List<ConverterInfo> converters, List<ValidatorInfo> validators, List<TagHandlerInfo> tagHandlers)
            throws IOException {

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("namespace", uri);
        put(root, "prefix", prefix);
        root.put("shortName", shortName);
        root.put("displayName", displayName);
        put(root, "description", description);

        Map<String, Object> componentsJson = new LinkedHashMap<>();
        for (ComponentInfo info : components) {
            Map<String, Object> tag = new LinkedHashMap<>();
            put(tag, "description", info.getDescription());
            tag.put("componentType", info.getComponentType());
            tag.put("componentClass", info.getComponentClass().getName());
            put(tag, "rendererType", info.getRendererType());
            put(tag, "handlerClass", info.getHandlerClass());
            put(tag, "attributes", attributes(info.getProperties()));
            put(tag, "facets", facets(info.getComponentClass()));
            put(tag, "events", events(info.getComponentClass()));
            componentsJson.put(info.getTagName(), tag);
        }
        root.put("components", componentsJson);

        Map<String, Object> behaviorsJson = new LinkedHashMap<>();
        for (BehaviorInfo info : behaviors) {
            Map<String, Object> tag = new LinkedHashMap<>();
            put(tag, "description", info.getDescription());
            tag.put("behaviorId", info.getBehaviorId());
            tag.put("behaviorClass", info.getBehaviorClass().getName());
            put(tag, "rendererType", info.getRendererType());
            put(tag, "handlerClass", info.getHandlerClass());
            put(tag, "attributes", attributes(info.getProperties()));
            behaviorsJson.put(info.getTagName(), tag);
        }
        root.put("behaviors", behaviorsJson);

        Map<String, Object> convertersJson = new LinkedHashMap<>();
        for (ConverterInfo info : converters) {
            Map<String, Object> tag = new LinkedHashMap<>();
            put(tag, "description", info.getDescription());
            tag.put("converterClass", info.getConverterClass().getName());
            put(tag, "handlerClass", info.getHandlerClass());
            put(tag, "attributes", attributes(info.getProperties()));
            convertersJson.put(info.getTagName(), tag);
        }
        root.put("converters", convertersJson);

        Map<String, Object> validatorsJson = new LinkedHashMap<>();
        for (ValidatorInfo info : validators) {
            Map<String, Object> tag = new LinkedHashMap<>();
            put(tag, "description", info.getDescription());
            tag.put("validatorId", info.getValidatorId());
            tag.put("validatorClass", info.getValidatorClass().getName());
            put(tag, "handlerClass", info.getHandlerClass());
            put(tag, "attributes", attributes(info.getProperties()));
            validatorsJson.put(info.getTagName(), tag);
        }
        root.put("validators", validatorsJson);

        Map<String, Object> tagHandlersJson = new LinkedHashMap<>();
        for (TagHandlerInfo info : tagHandlers) {
            Map<String, Object> tag = new LinkedHashMap<>();
            put(tag, "description", info.getDescription());
            tag.put("handlerClass", info.getClazz().getName());
            put(tag, "attributes", attributes(info.getProperties()));
            tagHandlersJson.put(info.getTagName(), tag);
        }
        root.put("tagHandlers", tagHandlersJson);

        Map<String, Object> functionsJson = new LinkedHashMap<>();
        for (FunctionInfo info : functions) {
            Map<String, Object> function = new LinkedHashMap<>();
            put(function, "description", info.getDescription());
            function.put("class", info.getClazz());
            function.put("signature", info.getSignature());
            if (info.isDeprecated()) {
                function.put("deprecated", true);
            }
            functionsJson.put(info.getName(), function);
        }
        root.put("functions", functionsJson);

        StringBuilder sb = new StringBuilder();
        writeValue(sb, root, 0);
        sb.append('\n');

        File parent = file.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        Files.writeString(file.toPath(), sb.toString(), StandardCharsets.UTF_8);
    }

    private static Map<String, Object> attributes(Map<String, Property> properties) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (properties == null) {
            return result;
        }
        for (Map.Entry<String, Property> entry : properties.entrySet()) {
            Property property = entry.getValue();
            if (property.internal()) {
                continue;
            }

            Map<String, Object> attribute = new LinkedHashMap<>();
            put(attribute, "description", property.description());
            attribute.put("type", typeName(property.type()));
            if (property.required()) {
                attribute.put("required", true);
            }
            String defaultValue = isEmpty(property.implicitDefaultValue()) ? property.defaultValue() : property.implicitDefaultValue();
            put(attribute, "default", defaultValue);
            if (property.deprecated()) {
                attribute.put("deprecated", true);
            }
            if (property.allowedValues().length > 0) {
                attribute.put("allowedValues", List.of(property.allowedValues()));
            }
            result.put(entry.getKey(), attribute);
        }
        return result;
    }

    private static Map<String, Object> facets(Class<?> componentClass) {
        Map<String, Object> result = new LinkedHashMap<>();
        Object[] keys = enumConstants(componentClass, "FacetKeys");
        for (Object key : keys) {
            if (key instanceof PrimeFacetKeys facetKey) {
                Map<String, Object> facet = new LinkedHashMap<>();
                put(facet, "description", facetKey.getDescription());
                if (facetKey.isDeprecated()) {
                    facet.put("deprecated", true);
                }
                result.put(facetKey.getName(), facet);
            }
        }
        return result;
    }

    private static Map<String, Object> events(Class<?> componentClass) {
        Map<String, Object> result = new LinkedHashMap<>();
        Object[] keys = enumConstants(componentClass, "ClientBehaviorEventKeys");
        for (Object key : keys) {
            if (key instanceof PrimeClientBehaviorEventKeys eventKey) {
                Map<String, Object> event = new LinkedHashMap<>();
                put(event, "description", eventKey.getDescription());
                if (eventKey.getType() != null) {
                    event.put("eventClass", eventKey.getType().getName());
                }
                if (eventKey.isDefaultEvent()) {
                    event.put("default", true);
                }
                if (eventKey.isImplicit()) {
                    event.put("implicit", true);
                }
                result.put(eventKey.getName(), event);
            }
        }
        return result;
    }

    /**
     * Reads the constants of a CDK generated key enum (declared in the generated BaseImpl superclass).
     */
    private static Object[] enumConstants(Class<?> clazz, String enumName) {
        Class<?> superclass = clazz.getSuperclass();
        if (superclass == null) {
            return new Object[0];
        }
        for (Class<?> inner : superclass.getDeclaredClasses()) {
            if (inner.getSimpleName().equals(enumName) && inner.getEnumConstants() != null) {
                return inner.getEnumConstants();
            }
        }
        return new Object[0];
    }

    private static String typeName(Class<?> type) {
        if (type == null) {
            return Object.class.getSimpleName();
        }
        if (type.isArray()) {
            return typeName(type.getComponentType()) + "[]";
        }
        if ("java.lang".equals(type.getPackageName())) {
            return type.getSimpleName();
        }
        return type.getName();
    }

    private static void put(Map<String, Object> json, String key, Object value) {
        if (value instanceof Class<?> clazz) {
            value = clazz.getName();
        }
        if (value == null
                || value instanceof String s && s.isEmpty()
                || value instanceof Map<?, ?> m && m.isEmpty()) {
            return;
        }
        json.put(key, value);
    }

    private static boolean isEmpty(String value) {
        return value == null || value.isEmpty();
    }

    private static void writeValue(StringBuilder sb, Object value, int indent) {
        if (value instanceof Map<?, ?> map) {
            writeObject(sb, map, indent);
        }
        else if (value instanceof List<?> list) {
            writeArray(sb, list, indent);
        }
        else if (value instanceof Boolean || value instanceof Number) {
            sb.append(value);
        }
        else {
            writeString(sb, String.valueOf(value));
        }
    }

    private static void writeObject(StringBuilder sb, Map<?, ?> map, int indent) {
        if (map.isEmpty()) {
            sb.append("{}");
            return;
        }
        sb.append("{\n");
        int i = 0;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            indent(sb, indent + 1);
            writeString(sb, String.valueOf(entry.getKey()));
            sb.append(": ");
            writeValue(sb, entry.getValue(), indent + 1);
            if (++i < map.size()) {
                sb.append(',');
            }
            sb.append('\n');
        }
        indent(sb, indent);
        sb.append('}');
    }

    private static void writeArray(StringBuilder sb, List<?> list, int indent) {
        sb.append('[');
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            writeValue(sb, list.get(i), indent);
        }
        sb.append(']');
    }

    private static void indent(StringBuilder sb, int indent) {
        sb.append("  ".repeat(indent));
    }

    private static void writeString(StringBuilder sb, String value) {
        sb.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    }
                    else {
                        sb.append(c);
                    }
            }
        }
        sb.append('"');
    }
}
