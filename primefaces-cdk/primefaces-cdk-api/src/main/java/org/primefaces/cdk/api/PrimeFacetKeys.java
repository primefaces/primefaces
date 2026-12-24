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
package org.primefaces.cdk.api;

/**
 * Interface for facet key enums.
 *
 * <p>Generated FacetKeys enums for components with {@link Facet} annotations
 * implement this interface to provide type-safe access to facet names.</p>
 *
 * <p>Example generated enum:</p>
 * <pre>{@code
 * public enum FacetKeys implements PrimeFacetKeys {
 *     header,
 *     footer
 * }
 * }</pre>
 *
 * @see Facet
 */
public interface PrimeFacetKeys {
    /**
     * Returns the facet name.
     *
     * <p>Default implementation returns the enum constant name via toString().</p>
     *
     * @return the facet name
     */
    String getName();

    /**
     * Description of the facet for documentation.
     *
     * @return the facet description
     */
    String getDescription();

    default boolean isDeprecated() {
        return false;
    }
}