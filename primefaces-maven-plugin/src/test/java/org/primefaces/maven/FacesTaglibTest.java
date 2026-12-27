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

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The metadata of the Jakarta Faces and Jakarta Tags libraries must have the same structure as the generated
 * {@code primefaces.taglib.json}, so that tools can read all of them the same way.
 */
class FacesTaglibTest {

    private static final List<String> TAG_SECTIONS = List.of("components", "behaviors", "converters", "validators", "tagHandlers");
    private static final Set<String> ATTRIBUTE_KEYS = Set.of("aliasOf", "type", "required", "deprecated", "allowedValues");

    @ParameterizedTest
    @ValueSource(strings = {"jakarta.faces.core", "jakarta.faces.html", "jakarta.faces.facelets", "jakarta.faces.composite",
        "jakarta.tags.core", "jakarta.tags.functions"})
    void structure(String namespace) throws IOException {
        JSONObject taglib = read(namespace);
        assertEquals(namespace, taglib.getString("namespace"));
        assertFalse(taglib.getJSONArray("aliases").isEmpty());

        Set<String> tagNames = new HashSet<>();
        for (String section : TAG_SECTIONS) {
            JSONObject tags = taglib.getJSONObject(section);
            for (String tagName : tags.keySet()) {
                assertTrue(tagNames.add(tagName), tagName + " is defined twice");
                assertAttributes(tagName, tags.getJSONObject(tagName).optJSONObject("attributes", new JSONObject()));
            }
        }

        JSONObject functions = taglib.getJSONObject("functions");
        for (String function : functions.keySet()) {
            assertTrue(functions.getJSONObject(function).getString("signature").contains(" " + function + "("), function);
        }
        assertFalse(tagNames.isEmpty() && functions.isEmpty());
    }

    @Test
    void knownAttributes() throws IOException {
        JSONObject html = read("jakarta.faces.html").getJSONObject("components");
        assertTrue(html.getJSONObject("form").getJSONObject("attributes").getJSONObject("prependId").getBoolean("deprecated"));
        assertTrue(html.getJSONObject("message").getJSONObject("attributes").getJSONObject("for").getBoolean("required"));

        assertTrue(html.getJSONObject("messages").getJSONObject("attributes").has("successClass"));

        // not in the specification, but supported by Mojarra and MyFaces
        for (String tagName : html.keySet()) {
            JSONObject attributes = html.getJSONObject(tagName).optJSONObject("attributes", new JSONObject());
            assertEquals(attributes.has("styleClass"), attributes.has("class"), tagName);
        }

        JSONObject facelets = read("jakarta.faces.facelets").getJSONObject("tagHandlers");
        assertTrue(facelets.getJSONObject("include").getJSONObject("attributes").getJSONObject("src").getBoolean("required"));
    }

    @Test
    void facetsAndEvents() throws IOException {
        JSONObject html = read("jakarta.faces.html").getJSONObject("components");
        assertEquals(Set.of("caption", "colgroups", "footer", "header"), html.getJSONObject("dataTable").getJSONObject("facets").keySet());

        JSONObject inputEvents = html.getJSONObject("inputText").getJSONObject("events");
        assertTrue(inputEvents.keySet().containsAll(Set.of("blur", "keyup", "valueChange")));
        assertFalse(inputEvents.has("action"));
        assertTrue(inputEvents.getJSONObject("valueChange").getBoolean("default"));
        assertTrue(html.getJSONObject("commandButton").getJSONObject("events").getJSONObject("action").getBoolean("default"));
        assertFalse(html.getJSONObject("outputText").has("events"));
    }

    private static void assertAttributes(String tagName, JSONObject attributes) {
        for (String name : attributes.keySet()) {
            JSONObject attribute = attributes.getJSONObject(name);
            assertFalse(attribute.getString("type").isEmpty(), tagName + "." + name);
            assertTrue(ATTRIBUTE_KEYS.containsAll(attribute.keySet()), tagName + "." + name + ": " + attribute.keySet());
            assertTrue(!attribute.has("aliasOf") || attributes.has(attribute.getString("aliasOf")), tagName + "." + name);

            JSONArray allowedValues = attribute.optJSONArray("allowedValues");
            if (allowedValues != null) {
                assertEquals(allowedValues.length(), new HashSet<>(allowedValues.toList()).size(), tagName + "." + name);
            }
        }
    }

    private static JSONObject read(String namespace) throws IOException {
        try (InputStream is = FacesTaglibTest.class.getResourceAsStream("/META-INF/" + namespace + ".taglib.json")) {
            assertNotNull(is, namespace);
            return new JSONObject(new String(is.readAllBytes(), StandardCharsets.UTF_8));
        }
    }
}
