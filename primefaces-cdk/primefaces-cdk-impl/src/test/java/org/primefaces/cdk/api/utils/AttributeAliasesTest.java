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
package org.primefaces.cdk.api.utils;

import org.primefaces.cdk.api.PrimePropertyKeys;
import org.primefaces.cdk.api.Property;
import org.primefaces.cdk.api.behavior.PrimeClientBehavior;
import org.primefaces.cdk.api.behavior.PrimeClientBehaviorHandler;
import org.primefaces.cdk.api.taghandler.PrimeTagHandler;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import jakarta.faces.component.UIComponent;
import jakarta.faces.view.Location;
import jakarta.faces.view.facelets.BehaviorConfig;
import jakarta.faces.view.facelets.FaceletContext;
import jakarta.faces.view.facelets.FaceletHandler;
import jakarta.faces.view.facelets.MetaRule;
import jakarta.faces.view.facelets.MetaRuleset;
import jakarta.faces.view.facelets.Metadata;
import jakarta.faces.view.facelets.Tag;
import jakarta.faces.view.facelets.TagAttribute;
import jakarta.faces.view.facelets.TagConfig;

import com.sun.faces.facelets.tag.TagAttributeImpl;
import com.sun.faces.facelets.tag.TagAttributesImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Each test uses the property "text" with the alias "label" and the old name "oldText".
 */
class AttributeAliasesTest {

    /** Components, converters and validators. */
    @Test
    void ruleset() {
        RecordingRuleset ruleset = new RecordingRuleset();
        AttributeAliases.apply(ruleset, WithAlias.class, createTag("label"));
        assertEquals(Map.of("label", "text", "oldText", "text"), ruleset.aliases);
        assertEquals(Set.of(), ruleset.ignored);
    }

    /** Faces uses the last one if both are set. */
    @Test
    void ruleset_aliasWinsOverOldName() {
        RecordingRuleset ruleset = new RecordingRuleset();
        AttributeAliases.apply(ruleset, WithAlias.class, createTag("label", "oldText"));
        assertEquals(List.of("oldText", "label"), List.copyOf(ruleset.aliases.keySet()));
    }

    @Test
    void ruleset_propertyWins() {
        RecordingRuleset ruleset = new RecordingRuleset();
        AttributeAliases.apply(ruleset, WithAlias.class, createTag("label", "oldText", "text"));
        assertEquals(Map.of(), ruleset.aliases);
        assertEquals(Set.of("label", "oldText"), ruleset.ignored);
    }

    @ParameterizedTest
    @CsvSource({"text, text", "label, label", "oldText, oldText", "oldText label, label", "label oldText text, text", "other, "})
    void tagHandler(String attributes, String expected) {
        TagAttribute attribute = new SubTagHandler(createConfig(attributes.split(" "))).text;
        assertEquals(expected, attribute == null ? null : attribute.getLocalName());
    }

    @Test
    void tagHandler_withoutAlias() {
        assertNull(new SubTagHandler(createConfig("label")).plain);
        assertEquals("plain", new SubTagHandler(createConfig("plain")).plain.getLocalName());
    }

    @Test
    void tagHandler_unknownProperty() {
        AliasTagHandler handler = new AliasTagHandler(createConfig());
        assertThrows(IllegalArgumentException.class, () -> handler.getAttributeOrAlias("unknown"));
    }

    @ParameterizedTest
    @CsvSource({"text, text", "label, label", "oldText, oldText", "oldText label, label", "label oldText text, text", "other, "})
    void behavior(String attributes, String expected) {
        TestBehavior behavior = new TestBehavior();
        new TestBehaviorHandler(createConfig(attributes.split(" "))).init(null, behavior, null, null);
        assertEquals(expected, behavior.getStateHelper().get("text"));
        assertNull(behavior.getStateHelper().get("label"));
    }

    private static Tag createTag(String... attributes) {
        Location location = new Location("test.xhtml", 1, 1);
        return new Tag(location, "test", "test", "test", new TagAttributesImpl(Stream.of(attributes)
                .map(name -> new TagAttributeImpl(location, "", name, name, name))
                .toArray(TagAttribute[]::new)));
    }

    private static BehaviorConfig createConfig(String... attributes) {
        Tag tag = createTag(attributes);
        return new BehaviorConfig() {
            @Override
            public String getBehaviorId() {
                return "test";
            }

            @Override
            public FaceletHandler getNextHandler() {
                return null;
            }

            @Override
            public Tag getTag() {
                return tag;
            }

            @Override
            public String getTagId() {
                return "test";
            }
        };
    }

    static class WithAlias {

        enum PropertyKeys implements PrimePropertyKeys {
            text;

            @Override
            public Class<?> getType() {
                return String.class;
            }

            @Override
            public String getName() {
                return name();
            }

            @Override
            public String getDescription() {
                return "";
            }

            @Override
            public boolean isRequired() {
                return false;
            }

            @Override
            public String getDefaultValue() {
                return "";
            }

            @Override
            public String getImplicitDefaultValue() {
                return "";
            }

            @Override
            public boolean isHidden() {
                return false;
            }

            @Override
            public String getAlias() {
                return "label";
            }

            @Override
            public String getRelocatedFrom() {
                return "oldText";
            }
        }
    }

    static class TestBehavior extends PrimeClientBehavior {

        @Override
        public PrimePropertyKeys[] getPropertyKeys() {
            return WithAlias.PropertyKeys.values();
        }
    }

    static class TestBehaviorHandler extends PrimeClientBehaviorHandler<TestBehavior> {

        TestBehaviorHandler(BehaviorConfig config) {
            super(config);
        }

        @Override
        protected void init(FaceletContext ctx, TestBehavior behavior, String eventName, UIComponent parent) {
            super.init(ctx, behavior, eventName, parent);
        }
    }

    static class AliasTagHandler extends PrimeTagHandler {

        @Property(alias = "label", relocatedFrom = "oldText")
        protected final TagAttribute text;

        AliasTagHandler(TagConfig config) {
            super(config);
            text = getAttributeOrAlias("text");
        }

        @Override
        public void apply(FaceletContext context, UIComponent parent) {
            // not used
        }

        @Override
        protected TagAttribute getAttributeOrAlias(String name) {
            return super.getAttributeOrAlias(name);
        }
    }

    /** The alias of the superclass must be found. */
    static class SubTagHandler extends AliasTagHandler {

        @Property
        private final TagAttribute plain;

        SubTagHandler(TagConfig config) {
            super(config);
            plain = getAttributeOrAlias("plain");
        }
    }

    static class RecordingRuleset extends MetaRuleset {

        private final Map<String, String> aliases = new LinkedHashMap<>();
        private final Set<String> ignored = new HashSet<>();

        @Override
        public MetaRuleset ignore(String attribute) {
            ignored.add(attribute);
            return this;
        }

        @Override
        public MetaRuleset ignoreAll() {
            return this;
        }

        @Override
        public MetaRuleset alias(String attribute, String property) {
            aliases.put(attribute, property);
            return this;
        }

        @Override
        public MetaRuleset add(Metadata metadata) {
            return this;
        }

        @Override
        public MetaRuleset addRule(MetaRule rule) {
            return this;
        }

        @Override
        public Metadata finish() {
            return null;
        }
    }
}
