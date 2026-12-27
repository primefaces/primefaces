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

    private TaglibJsonWriter() {
    }

    public static void write(File file, Taglib taglib) throws IOException {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("namespace", taglib.getNamespace());
        put(root, "aliases", taglib.getAliases());
        put(root, "prefix", taglib.getPrefix());
        root.put("shortName", taglib.getShortName());
        root.put("displayName", taglib.getDisplayName());
        put(root, "description", taglib.getDescription());

        root.put("components", tags(taglib, TagType.COMPONENT));
        root.put("behaviors", tags(taglib, TagType.BEHAVIOR));
        root.put("converters", tags(taglib, TagType.CONVERTER));
        root.put("validators", tags(taglib, TagType.VALIDATOR));
        root.put("tagHandlers", tags(taglib, TagType.TAG_HANDLER));
        root.put("functions", functions(taglib.getFunctions()));

        StringBuilder sb = new StringBuilder();
        writeValue(sb, root, 0);
        sb.append('\n');

        File parent = file.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        Files.writeString(file.toPath(), sb.toString(), StandardCharsets.UTF_8);
    }

    private static Map<String, Object> tags(Taglib taglib, TagType type) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Tag tag : taglib.getTags()) {
            if (tag.getType() != type) {
                continue;
            }
            result.put(tag.getTagName(), tag(tag));
        }
        return result;
    }

    private static Map<String, Object> tag(Tag tag) {
        Map<String, Object> json = new LinkedHashMap<>();
        put(json, "description", tag.getDescription());
        put(json, "componentType", tag.getComponentType());
        put(json, "componentClass", tag.getComponentClass());
        put(json, "behaviorId", tag.getBehaviorId());
        put(json, "behaviorClass", tag.getBehaviorClass());
        put(json, "converterClass", tag.getConverterClass());
        put(json, "validatorId", tag.getValidatorId());
        put(json, "validatorClass", tag.getValidatorClass());
        put(json, "rendererType", tag.getRendererType());
        put(json, "handlerClass", tag.getHandlerClass());
        put(json, "deprecated", tag.isDeprecated());
        put(json, "attributes", attributes(tag.getAttributes()));
        put(json, "facets", facets(tag.getFacets()));
        put(json, "events", events(tag.getEvents()));
        return json;
    }

    private static Map<String, Object> attributes(List<TagAttribute> attributes) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (TagAttribute attribute : attributes) {
            Map<String, Object> json = new LinkedHashMap<>();
            put(json, "description", attribute.getDescription());
            put(json, "type", typeName(attribute.getType()));
            put(json, "required", attribute.isRequired());
            put(json, "default", attribute.getDefaultValue());
            put(json, "deprecated", attribute.isDeprecated());
            put(json, "allowedValues", attribute.getAllowedValues());
            put(json, "aliasOf", attribute.getAliasOf());
            put(json, "relocatedTo", attribute.getRelocatedTo());
            result.put(attribute.getName(), json);
        }
        return result;
    }

    private static Map<String, Object> facets(List<TagFacet> facets) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (TagFacet facet : facets) {
            Map<String, Object> json = new LinkedHashMap<>();
            put(json, "description", facet.getDescription());
            put(json, "deprecated", facet.isDeprecated());
            result.put(facet.getName(), json);
        }
        return result;
    }

    private static Map<String, Object> events(List<TagEvent> events) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (TagEvent event : events) {
            Map<String, Object> json = new LinkedHashMap<>();
            put(json, "description", event.getDescription());
            put(json, "eventClass", event.getEventClass());
            put(json, "default", event.isDefaultEvent());
            put(json, "implicit", event.isImplicit());
            result.put(event.getName(), json);
        }
        return result;
    }

    private static Map<String, Object> functions(List<Function> functions) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Function function : functions) {
            Map<String, Object> json = new LinkedHashMap<>();
            put(json, "description", function.getDescription());
            json.put("class", function.getFunctionClass());
            json.put("signature", function.getFunctionSignature());
            put(json, "deprecated", function.isDeprecated());
            result.put(function.getName(), json);
        }
        return result;
    }

    /**
     * The simple name for classes of {@code java.lang}.
     */
    private static String typeName(String type) {
        String simpleName = type.substring(type.lastIndexOf('.') + 1);
        return ("java.lang." + simpleName).equals(type) ? simpleName : type;
    }

    private static void put(Map<String, Object> json, String key, Object value) {
        if (value == null
                || Boolean.FALSE.equals(value)
                || value instanceof String s && s.isEmpty()
                || value instanceof List<?> l && l.isEmpty()
                || value instanceof Map<?, ?> m && m.isEmpty()) {
            return;
        }
        json.put(key, value);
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
