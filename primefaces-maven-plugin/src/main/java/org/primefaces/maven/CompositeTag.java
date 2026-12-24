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

import org.primefaces.cdk.spi.taglib.Tag;
import org.primefaces.cdk.spi.taglib.TagType;

import java.util.Set;

/**
 * The tag of a composite component.
 */
public class CompositeTag extends Tag {

    private Set<String> requiredFacets = Set.of();
    private boolean lenient;

    public CompositeTag() {
        setType(TagType.COMPONENT);
    }

    public Set<String> getRequiredFacets() {
        return requiredFacets;
    }

    void setRequiredFacets(Set<String> requiredFacets) {
        this.requiredFacets = requiredFacets;
    }

    /**
     * Whether unknown attributes and facets are not reported, e.g. because they may be read by a Java class.
     */
    public boolean isLenient() {
        return lenient;
    }

    void setLenient(boolean lenient) {
        this.lenient = lenient;
    }
}
