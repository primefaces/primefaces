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

import org.primefaces.cdk.api.PrimePropertyKeys;
import org.primefaces.cdk.api.Property;

import java.util.Map;
import java.util.Set;

import jakarta.faces.component.FacesComponent;
import jakarta.faces.component.UIData;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TaglibUtilsTest {

    /**
     * The properties of all superclasses belong to the component, but not the internal state of Faces.
     */
    @Test
    void inheritedProperties() throws Exception {
        Map<String, Property> properties = TaglibUtils.getComponentInfo(Editor.class).getProperties();
        assertEquals(Set.of("ref", "value", "width"), properties.keySet());
        assertEquals("inline", properties.get("width").description());
    }

    public static class CommonBaseImpl extends UIData {

        enum PropertyKeys implements PrimePropertyKeys {
            value, width;

            @Override
            public String getDescription() {
                return "common";
            }

            @Override
            public Class<?> getType() {
                return String.class;
            }

            @Override
            public String getName() {
                return name();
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
        }
    }

    public static class InlineBaseImpl extends CommonBaseImpl {

        enum PropertyKeys implements PrimePropertyKeys {
            ref, width;

            @Override
            public String getDescription() {
                return "inline";
            }

            @Override
            public Class<?> getType() {
                return String.class;
            }

            @Override
            public String getName() {
                return name();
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
        }
    }

    @FacesComponent("test.Editor")
    public static class Editor extends InlineBaseImpl {
    }
}
