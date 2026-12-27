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
 * Interface for property key enums.
 *
 * <p>Generated PropertyKeys enums for components with {@link Property} annotations
 * implement this interface to provide type-safe access to property names and types.</p>
 *
 * <p>Example generated enum:</p>
 * <pre>{@code
 * public enum PropertyKeys implements PrimePropertyKeys {
 *     rows(Integer.class),
 *     paginator(Boolean.class);
 *
 *     private final Class<?> type;
 *
 *     PropertyKeys(Class<?> type) {
 *         this.type = type;
 *     }
 *
 *     public Class<?> getType() {
 *         return type;
 *     }
 * }
 * }</pre>
 *
 * @see Property
 */
public interface PrimePropertyKeys {

    /**
     * Returns the type for this property.
     *
     * <p>This type should be used when converting tag attribute values via
     * {@link jakarta.faces.view.facelets.TagAttribute#getObject(jakarta.faces.view.facelets.FaceletContext, Class)}.</p>
     *
     * @return the object type for this property
     */
    Class<?> getType();

    /**
     * Returns the property name.
     *
     * <p>Default implementation returns the enum constant name via toString().</p>
     *
     * @return the property name
     */
    String getName();

    /**
     * Description of the property for documentation and taglib generation.
     *
     * @return the property description
     */
    String getDescription();

    /**
     * Whether the property is required.
     *
     * @return true if required, false otherwise
     */
    boolean isRequired();

    /**
     * Default value for the property.
     *
     * <p>For primitives, a default is automatically provided if not specified
     * (e.g., false for boolean, 0 for int).</p>
     *
     * @return the default value as a string
     */
    String getDefaultValue();

    /**
     * Implicit default value for the property.
     * {@link #getDefaultValue()} is used to generate the default value for the {@link jakarta.faces.component.StateHelper}, whereas
     * the implicit default value is just for documentation purpose, as the defaults are set "implicit" in javascript.
     *
     * @return the implicit default value as a string
     */
    String getImplicitDefaultValue();

    /**
     * Whether this property is hidden from the generated taglib.
     *
     * <p>Hidden properties are still fully generated (getter, setter, StateHelper entry),
     * but are excluded from taglib output.</p>
     *
     * @return true if the property should be omitted from the taglib, false otherwise
     */
    boolean isHidden();

    default boolean isDeprecated() {
        return false;
    }

    /**
     * An additional name of the attribute in a page, see {@link Property#alias()}.
     *
     * @return the alias, empty if there is none
     */
    default String getAlias() {
        return "";
    }

    /**
     * The old name of the attribute, see {@link Property#relocatedFrom()}.
     *
     * @return the old name, empty if there is none
     */
    default String getRelocatedFrom() {
        return "";
    }

    default String[] getAllowedValues() {
        return new String[0];
    }


    public static final class Literal implements PrimePropertyKeys {

        private final Class<?> type;
        private final String name;
        private final String description;
        private final boolean required;
        private final String defaultValue;
        private final String implicitDefaultValue;
        private final boolean hidden;

        public Literal(Class<?> type, String name, String description, boolean required, String defaultValue,
                       String implicitDefaultValue, boolean hidden) {
            this.type = type;
            this.name = name;
            this.description = description;
            this.required = required;
            this.defaultValue = defaultValue;
            this.implicitDefaultValue = implicitDefaultValue;
            this.hidden = hidden;
        }

        public static Literal of(String name, Property property) {
            return new Literal(property.type(), name, property.description(),
                    property.required(), property.defaultValue(), property.implicitDefaultValue(), false);
        }

        @Override
        public Class<?> getType() {
            return type;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public String getDescription() {
            return description;
        }

        @Override
        public boolean isRequired() {
            return required;
        }

        @Override
        public String getDefaultValue() {
            return defaultValue;
        }

        @Override
        public String getImplicitDefaultValue() {
            return implicitDefaultValue;
        }

        @Override
        public boolean isHidden() {
            return hidden;
        }
    }

}