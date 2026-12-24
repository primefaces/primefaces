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

import org.primefaces.cdk.impl.container.ComponentInfo;
import org.primefaces.cdk.spi.taglib.Tag;
import org.primefaces.cdk.spi.taglib.TagEvent;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import jakarta.faces.component.UIInput;
import jakarta.faces.component.behavior.ClientBehaviorHolder;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    private static Tag createTag(Class<?> componentClass) {
        ComponentInfo info = new ComponentInfo(componentClass, "", "test", null, "test", null);
        info.setProperties(Map.of());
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
