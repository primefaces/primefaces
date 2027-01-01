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

import org.primefaces.cdk.api.Property;
import org.primefaces.cdk.api.behavior.PrimeClientBehaviorHandler;
import org.primefaces.cdk.api.component.PrimeComponentHandler;
import org.primefaces.cdk.api.taghandler.PrimeTagHandler;
import org.primefaces.cdk.impl.container.ComponentInfo;
import org.primefaces.cdk.spi.taglib.Tag;
import org.primefaces.cdk.spi.taglib.TagAttribute;
import org.primefaces.cdk.spi.taglib.TagEvent;
import org.primefaces.cdk.spi.taglib.TagType;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import jakarta.faces.component.UIInput;
import jakarta.faces.component.behavior.ClientBehaviorHolder;
import jakarta.faces.view.facelets.BehaviorHandler;
import jakarta.faces.view.facelets.ComponentHandler;
import jakarta.faces.view.facelets.TagHandler;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaglibFactoryTest {

    @Test
    void inheritedEvents() {
        List<TagEvent> events = createTag(WithEvents.class).getEvents();
        assertEquals(List.of("blur", "change"), events.stream().map(TagEvent::getName).toList());
        assertEquals(List.of(false, true), events.stream().map(TagEvent::isDefaultEvent).toList());
    }

    @Test
    void withoutEventNames() {
        // UIComponentBase returns null
        assertTrue(createTag(WithoutEvents.class).getEvents().isEmpty());
    }

    @Test
    void alias() {
        Property styleClass = Property.Literal.of("Style class.", false, "", "", false, String.class, false).withNames("class", "");
        Property header = Property.Literal.of("Header.", false, "", "", false, String.class, false);
        List<TagAttribute> attributes = createTag(WithoutEvents.class, Map.of("styleClass", styleClass, "header", header)).getAttributes();

        assertEquals(List.of("class", "header", "styleClass"), attributes.stream().map(TagAttribute::getName).toList());
        assertEquals("Style class.", attributes.get(0).getDescription());
        assertEquals("styleClass", attributes.get(0).getAliasOf());
        assertFalse(attributes.get(0).isDeprecated());
        assertEquals("Style class.", attributes.get(2).getDescription());
        assertNull(attributes.get(2).getAliasOf());
        assertNull(attributes.get(0).getRelocatedTo());
    }

    @Test
    void relocated() {
        Property panelClass = Property.Literal.of("Panel class.", false, "", "", false, String.class, false).withNames("", "panelStyleClass");
        List<TagAttribute> attributes = createTag(WithoutEvents.class, Map.of("panelClass", panelClass)).getAttributes();

        assertEquals(List.of("panelClass", "panelStyleClass"), attributes.stream().map(TagAttribute::getName).toList());
        assertEquals(List.of(false, true), attributes.stream().map(TagAttribute::isDeprecated).toList());
        assertEquals("panelClass", attributes.get(1).getRelocatedTo());
        assertNull(attributes.get(1).getAliasOf());
        assertEquals("Panel class. Relocated to panelClass.", attributes.get(1).getDescription());
    }

    @Test
    void duplicateName() {
        Property property = Property.Literal.of("Panel class.", false, "", "", false, String.class, false);
        Map<String, Property> properties = Map.of("panelClass", Property.Literal.of(property).withNames("", "oldClass"), "oldClass", property);
        assertThrows(IllegalStateException.class, () -> createTag(WithoutEvents.class, properties));
    }

    @Test
    void aliasHandlerMissing() {
        Property.Literal property = Property.Literal.of("Style class.", false, "", "", false, String.class, false);
        Map<String, Property> properties = Map.of("styleClass", property.withNames("class", ""),
                "panelClass", property.withNames("", "panelStyleClass"));

        assertTrue(TaglibUtils.isAliasHandlerMissing(TagType.COMPONENT, null, properties));
        assertTrue(TaglibUtils.isAliasHandlerMissing(TagType.COMPONENT, ComponentHandler.class, properties));
        assertFalse(TaglibUtils.isAliasHandlerMissing(TagType.COMPONENT, PrimeComponentHandler.class, properties));

        assertTrue(TaglibUtils.isAliasHandlerMissing(TagType.BEHAVIOR, BehaviorHandler.class, properties));
        assertFalse(TaglibUtils.isAliasHandlerMissing(TagType.BEHAVIOR, PrimeClientBehaviorHandler.class, properties));

        assertTrue(TaglibUtils.isAliasHandlerMissing(TagType.TAG_HANDLER, TagHandler.class, properties));
        assertFalse(TaglibUtils.isAliasHandlerMissing(TagType.TAG_HANDLER, PrimeTagHandler.class, properties));

        // only mapped by Faces for components
        Map<String, Property> classAlias = Map.of("styleClass", property.withNames("class", ""));
        assertFalse(TaglibUtils.isAliasHandlerMissing(TagType.COMPONENT, null, classAlias));
        assertTrue(TaglibUtils.isAliasHandlerMissing(TagType.TAG_HANDLER, TagHandler.class, classAlias));
        assertFalse(TaglibUtils.isAliasHandlerMissing(TagType.TAG_HANDLER, TagHandler.class, Map.of("styleClass", property)));
    }

    private static Tag createTag(Class<?> componentClass) {
        return createTag(componentClass, Map.of());
    }

    private static Tag createTag(Class<?> componentClass, Map<String, Property> properties) {
        ComponentInfo info = new ComponentInfo(componentClass, "", "test", null, "test", null);
        info.setProperties(properties);
        return TaglibFactory.create(List.of(), List.of(info), List.of(), List.of(), List.of(), List.of()).getTags().get(0);
    }

    public static class WithoutEvents extends UIInput implements ClientBehaviorHolder {
    }

    public static class WithEvents extends UIInput implements ClientBehaviorHolder {

        @Override
        public Collection<String> getEventNames() {
            return List.of("change", "blur");
        }

        @Override
        public String getDefaultEventName() {
            return "change";
        }
    }
}
