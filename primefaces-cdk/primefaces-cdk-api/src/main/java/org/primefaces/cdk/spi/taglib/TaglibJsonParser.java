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

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Parses the {@code *.taglib.json}, which is written by the goal {@code generate-taglib} of the PrimeFaces CDK.
 */
public final class TaglibJsonParser {

    private TaglibJsonParser() {
    }

    public static Taglib parse(InputStream is) throws IOException {
        JSONObject json = new JSONObject(new String(is.readAllBytes(), StandardCharsets.UTF_8));

        List<Tag> tags = new ArrayList<>();
        tags.addAll(parseList(json, "components", TaglibJsonParser::parseComponent));
        tags.addAll(parseList(json, "behaviors", TaglibJsonParser::parseBehavior));
        tags.addAll(parseList(json, "converters", TaglibJsonParser::parseConverter));
        tags.addAll(parseList(json, "validators", TaglibJsonParser::parseValidator));
        tags.addAll(parseList(json, "tagHandlers", (name, tag) -> parseTag(TagType.TAG_HANDLER, name, tag)));

        Taglib taglib = new Taglib();
        taglib.setNamespace(json.getString("namespace"));
        taglib.setAliases(parseStrings(json, "aliases"));
        taglib.setShortName(json.getString("shortName"));
        taglib.setPrefix(json.optString("prefix", taglib.getShortName()));
        taglib.setDisplayName(json.optString("displayName", null));
        taglib.setDescription(json.optString("description", null));
        taglib.setTags(tags);
        taglib.setFunctions(parseList(json, "functions", TaglibJsonParser::parseFunction));
        return taglib;
    }

    private static Tag parseComponent(String name, JSONObject json) {
        Tag tag = parseTag(TagType.COMPONENT, name, json);
        tag.setComponentType(json.optString("componentType", null));
        tag.setComponentClass(json.optString("componentClass", null));
        tag.setRendererType(json.optString("rendererType", null));
        tag.setFacets(parseList(json, "facets", TaglibJsonParser::parseFacet));
        tag.setEvents(parseList(json, "events", TaglibJsonParser::parseEvent));
        return tag;
    }

    private static Tag parseBehavior(String name, JSONObject json) {
        Tag tag = parseTag(TagType.BEHAVIOR, name, json);
        tag.setBehaviorId(json.optString("behaviorId", null));
        tag.setBehaviorClass(json.optString("behaviorClass", null));
        tag.setRendererType(json.optString("rendererType", null));
        return tag;
    }

    private static Tag parseConverter(String name, JSONObject json) {
        Tag tag = parseTag(TagType.CONVERTER, name, json);
        tag.setConverterId(json.optString("converterClass", null));
        tag.setConverterClass(json.optString("converterClass", null));
        return tag;
    }

    private static Tag parseValidator(String name, JSONObject json) {
        Tag tag = parseTag(TagType.VALIDATOR, name, json);
        tag.setValidatorId(json.optString("validatorId", null));
        tag.setValidatorClass(json.optString("validatorClass", null));
        return tag;
    }

    private static Tag parseTag(TagType type, String name, JSONObject json) {
        Tag tag = new Tag();
        tag.setType(type);
        tag.setTagName(name);
        tag.setDescription(json.optString("description", null));
        tag.setHandlerClass(json.optString("handlerClass", null));
        tag.setDeprecated(json.optBoolean("deprecated"));
        tag.setAttributes(parseList(json, "attributes", TaglibJsonParser::parseAttribute));
        return tag;
    }

    private static TagAttribute parseAttribute(String name, JSONObject json) {
        TagAttribute attribute = new TagAttribute();
        attribute.setName(name);
        attribute.setDescription(json.optString("description", null));
        attribute.setType(json.optString("type", null));
        attribute.setRequired(json.optBoolean("required"));
        attribute.setDefaultValue(json.optString("default", null));
        attribute.setDeprecated(json.optBoolean("deprecated"));
        attribute.setAllowedValues(parseStrings(json, "allowedValues"));
        attribute.setAliasOf(json.optString("aliasOf", null));
        attribute.setRelocatedTo(json.optString("relocatedTo", null));
        return attribute;
    }

    private static TagFacet parseFacet(String name, JSONObject json) {
        TagFacet facet = new TagFacet();
        facet.setName(name);
        facet.setDescription(json.optString("description", null));
        facet.setDeprecated(json.optBoolean("deprecated"));
        return facet;
    }

    private static TagEvent parseEvent(String name, JSONObject json) {
        TagEvent event = new TagEvent();
        event.setName(name);
        event.setDescription(json.optString("description", null));
        event.setEventClass(json.optString("eventClass", null));
        event.setDefaultEvent(json.optBoolean("default"));
        event.setImplicit(json.optBoolean("implicit"));
        return event;
    }

    private static Function parseFunction(String name, JSONObject json) {
        Function function = new Function();
        function.setName(name);
        function.setDescription(json.optString("description", null));
        function.setFunctionClass(json.optString("class", null));
        function.setFunctionSignature(json.getString("signature"));
        function.setDeprecated(json.optBoolean("deprecated"));
        return function;
    }

    /**
     * Parses an object whose keys are the names of the elements. The list is modifiable, so that e.g. a DataTable can sort it.
     */
    private static <T> List<T> parseList(JSONObject json, String key, BiFunction<String, JSONObject, T> parser) {
        JSONObject elements = json.optJSONObject(key, new JSONObject());
        return elements.keySet().stream().sorted().map(name -> parser.apply(name, elements.getJSONObject(name))).collect(Collectors.toList());
    }

    private static List<String> parseStrings(JSONObject json, String key) {
        return json.optJSONArray(key, new JSONArray()).toList().stream().map(String.class::cast).toList();
    }
}
