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
package org.primefaces.cdk.api.taghandler;

import org.primefaces.cdk.api.Property;
import org.primefaces.cdk.api.utils.AttributeAliases;
import org.primefaces.cdk.api.utils.ReflectionUtils;

import java.util.Map;

import jakarta.faces.view.facelets.TagAttribute;
import jakarta.faces.view.facelets.TagConfig;
import jakarta.faces.view.facelets.TagHandler;

/**
 * Base class for tag handlers with {@link Property} fields, which supports the {@link Property#alias() alias} and the
 * {@link Property#relocatedFrom() old name} of the attributes.
 */
public abstract class PrimeTagHandler extends TagHandler {

    private static final ClassValue<Map<String, Property>> PROPERTIES = new ClassValue<>() {
        @Override
        protected Map<String, Property> computeValue(Class<?> type) {
            return ReflectionUtils.getProperties(type);
        }
    };

    protected PrimeTagHandler(TagConfig config) {
        super(config);
    }

    /**
     * Gets the attribute of a {@link Property} field by its name, its alias or its old name.
     * Use it instead of {@link #getAttribute(String)}, which only knows the name.
     *
     * @param name the name of the field
     * @return the attribute or null if it is not set
     */
    protected TagAttribute getAttributeOrAlias(String name) {
        Property property = PROPERTIES.get(getClass()).get(name);
        if (property == null) {
            throw new IllegalArgumentException("No @Property field \"" + name + "\" in " + getClass().getName());
        }
        return AttributeAliases.getAttribute(tag, name, property.alias(), property.relocatedFrom());
    }
}
