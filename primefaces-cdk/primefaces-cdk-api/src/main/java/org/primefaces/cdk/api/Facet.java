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

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks abstract getter methods to generate component facet implementations.
 *
 * <p>Used on abstract getter methods that return UIComponent facets. The CDK
 * annotation processor generates implementations that use the component's
 * FacetKeys enum for type-safe facet access.</p>
 *
 * <p>Example:</p>
 * <pre>{@code
 * @FacesComponentBase
 * public abstract class DataTableBase extends UIData {
 *
 *     @Facet(description = "Header content for the table")
 *     public abstract UIComponent getHeaderFacet();
 *
 *     @Facet(description = "Footer content for the table")
 *     public abstract UIComponent getFooterFacet();
 * }
 * }</pre>
 *
 * @see Property
 * @see FacesComponentBase
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.METHOD})
public @interface Facet {

    /**
     * Description of the facet for documentation and taglib generation.
     *
     * @return the facet description
     */
    String description() default "";

    /**
     * Whether the facet is deprecated. The replacement belongs into the {@link #description()}.
     *
     * @return true if deprecated, false otherwise
     */
    boolean deprecated() default false;
}