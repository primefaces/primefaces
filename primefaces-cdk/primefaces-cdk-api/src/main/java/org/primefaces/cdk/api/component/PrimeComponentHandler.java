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
package org.primefaces.cdk.api.component;

import org.primefaces.cdk.api.PrimePropertyKeys;
import org.primefaces.cdk.api.Property;
import org.primefaces.cdk.api.utils.ReflectionUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.faces.view.facelets.ComponentConfig;
import jakarta.faces.view.facelets.ComponentHandler;
import jakarta.faces.view.facelets.MetaRuleset;

/**
 * Maps the {@link Property#alias() alias} and the {@link Property#relocatedFrom() old name} of the attributes to their property.
 */
public class PrimeComponentHandler extends ComponentHandler {

    private static final ClassValue<Map<String, String>> ALIASES = new ClassValue<>() {
        @Override
        protected Map<String, String> computeValue(Class<?> type) {
            Map<String, String> aliases = new HashMap<>();
            for (PrimePropertyKeys key : ReflectionUtils.getPropertyKeys(type)) {
                for (String alias : List.of(key.getAlias(), key.getRelocatedFrom())) {
                    if (!alias.isEmpty()) {
                        aliases.putIfAbsent(alias, key.getName());
                    }
                }
            }
            return aliases;
        }
    };

    public PrimeComponentHandler(ComponentConfig config) {
        super(config);
    }

    @SuppressWarnings("unchecked")
    @Override
    protected MetaRuleset createMetaRuleset(Class type) {
        MetaRuleset metaRuleset = super.createMetaRuleset(type);
        ALIASES.get(type).forEach((alias, property) -> {
            if (getAttribute(property) == null) {
                metaRuleset.alias(alias, property);
            }
            else {
                metaRuleset.ignore(alias);
            }
        });
        return metaRuleset;
    }
}
