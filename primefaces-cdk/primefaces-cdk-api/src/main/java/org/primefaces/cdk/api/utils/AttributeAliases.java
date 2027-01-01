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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.faces.view.facelets.MetaRuleset;
import jakarta.faces.view.facelets.Tag;
import jakarta.faces.view.facelets.TagAttribute;

/**
 * Maps the {@link Property#alias() alias} and the {@link Property#relocatedFrom() old name} of the attributes to their property.
 */
public final class AttributeAliases {

    private static final ClassValue<Map<String, String>> ALIASES = new ClassValue<>() {
        @Override
        protected Map<String, String> computeValue(Class<?> type) {
            // Faces uses the last one if both are set, so the alias wins over the old name
            Map<String, String> aliases = new LinkedHashMap<>();
            for (PrimePropertyKeys key : ReflectionUtils.getPropertyKeys(type)) {
                for (String alias : List.of(key.getRelocatedFrom(), key.getAlias())) {
                    if (!alias.isEmpty()) {
                        aliases.putIfAbsent(alias, key.getName());
                    }
                }
            }
            return aliases;
        }
    };

    private AttributeAliases() {

    }

    /**
     * Adds the aliases of a component, converter or validator class to the ruleset of its handler. If both names are set, the property wins.
     */
    public static void apply(MetaRuleset metaRuleset, Class<?> type, Tag tag) {
        ALIASES.get(type).forEach((alias, property) -> {
            if (tag.getAttributes().get(property) == null) {
                metaRuleset.alias(alias, property);
            }
            else {
                metaRuleset.ignore(alias);
            }
        });
    }

    /**
     * Finds the attribute of a property for handlers without a ruleset. If both names are set, the property wins.
     *
     * @return the attribute or null if none of the names is set
     */
    public static TagAttribute getAttribute(Tag tag, String property, String alias, String relocatedFrom) {
        TagAttribute attribute = tag.getAttributes().get(property);
        if (attribute == null && !alias.isEmpty()) {
            attribute = tag.getAttributes().get(alias);
        }
        if (attribute == null && !relocatedFrom.isEmpty()) {
            attribute = tag.getAttributes().get(relocatedFrom);
        }
        return attribute;
    }
}
