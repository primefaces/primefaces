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

import java.lang.annotation.Annotation;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.enterprise.util.AnnotationLiteral;

/**
 * Marks abstract getter methods to generate component property implementations.
 *
 * <p>Used on abstract getter methods in component base classes. The CDK annotation
 * processor generates concrete implementations that use StateHelper for state management.</p>
 *
 * <p>Example:</p>
 * <pre>{@code
 * @FacesComponentBase
 * public abstract class DataTableBase extends UIData {
 *
 *     @Property(description = "Number of rows per page", defaultValue = "10")
 *     public abstract int getRows();
 *
 *     @Property(description = "Enable pagination", required = true)
 *     public abstract boolean isPaginator();
 *     public abstract void setPaginator(boolean paginator);
 * }
 * }</pre>
 *
 * @see FacesComponentBase
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.METHOD})
public @interface Property {

    /**
     * Description of the property for documentation and taglib generation.
     *
     * @return the property description
     */
    String description() default "";

    /**
     * Whether the property is required.
     *
     * @return true if required, false otherwise
     */
    boolean required() default false;

    /**
     * Default value for the property.
     *
     * <p>For primitives, a default is automatically provided if not specified
     * (e.g., false for boolean, 0 for int).</p>
     *
     * @return the default value as a string
     */
    String defaultValue() default "";

    /**
     * Implicit default value for the property.
     * {@link #defaultValue()} is used to generate the default value for the {@link jakarta.faces.component.StateHelper}, whereas
     * the implicit default value is just for documentation purpose, as the defaults are set "implicit" in javascript.
     *
     * @return the implicit default value as a string
     */
    String implicitDefaultValue() default "";

    /**
     * Whether a getter/setter should be generated.
     *
     * @return true if a getter/setter should NOT be generated
     */
    boolean skipAccessors() default false;

    /**
     * Manually overrides the property type used in taglib generation.
     *
     * <p>For Components and Behaviors the type is automatically extracted from the getter
     * return type and this attribute can be left at its default. For TagHandlers, where no
     * getter return type is available, the type must be specified explicitly.</p>
     *
     * @return the explicit property type, or {@code Object.class} to use the inferred type
     */
    Class<?> type() default Object.class;

    /**
     * Whether this property should handled as internal and be omitted from the generated taglib.
     *
     * <p>Internal properties are still fully generated (getter, setter, StateHelper entry),
     * but are excluded from taglib output.</p>
     *
     * @return true if the property should be omitted from the taglib, false otherwise
     */
    boolean internal() default false;

    /**
     * Whether the property is deprecated. The replacement belongs into the {@link #description()}.
     *
     * @return true if deprecated, false otherwise
     */
    boolean deprecated() default false;

    /**
     * The complete list of values the property accepts, e.g. {@code {"small", "large"}}.
     *
     * <p>Leave it empty if any other value is possible, as tools report all other values as an error.</p>
     *
     * @return the allowed values, empty if not restricted
     */
    String[] allowedValues() default {};


    public static final class Literal extends AnnotationLiteral<Property> implements Property {

        private final String description;
        private final boolean required;
        private final String defaultValue;
        private final String implicitDefaultValue;
        private final boolean skipAccessors;
        private final Class<?> type;
        private final boolean internal;
        private final boolean deprecated;
        private final String[] allowedValues;

        private Literal(String description, boolean required, String defaultValue, String implicitDefaultValue, boolean skipAccessors,
                               Class<?> type, boolean internal, boolean deprecated, String[] allowedValues) {
            this.description = description;
            this.required = required;
            this.defaultValue = defaultValue;
            this.implicitDefaultValue = implicitDefaultValue;
            this.skipAccessors = skipAccessors;
            this.type = type;
            this.internal = internal;
            this.deprecated = deprecated;
            this.allowedValues = allowedValues.clone();
        }

        public static Literal of(Property property) {
            return new Literal(property.description(), property.required(), property.defaultValue(),
                    property.implicitDefaultValue(), property.skipAccessors(), property.type(), property.internal(),
                    property.deprecated(), property.allowedValues());
        }

        public static Literal of(String description, boolean required, String defaultValue, String implicitDefaultValue, boolean skipAccessors,
                                 Class<?> type, boolean internal) {
            return of(description, required, defaultValue, implicitDefaultValue, skipAccessors, type, internal, false, new String[0]);
        }

        public static Literal of(String description, boolean required, String defaultValue, String implicitDefaultValue, boolean skipAccessors,
                                 Class<?> type, boolean internal, boolean deprecated, String[] allowedValues) {
            return new Literal(description, required, defaultValue, implicitDefaultValue, skipAccessors, type, internal, deprecated, allowedValues);
        }

        public static Literal of(PrimePropertyKeys key) {
            return new Literal(key.getDescription(), key.isRequired(), key.getDefaultValue(),
                    key.getImplicitDefaultValue(), false, key.getType(), key.isHidden(),
                    key.isDeprecated(), key.getAllowedValues());
        }

        @Override
        public String description() {
            return description;
        }

        @Override
        public boolean required() {
            return required;
        }

        @Override
        public String defaultValue() {
            return defaultValue;
        }

        @Override
        public String implicitDefaultValue() {
            return implicitDefaultValue;
        }

        @Override
        public boolean skipAccessors() {
            return skipAccessors;
        }

        @Override
        public Class<?> type() {
            return type;
        }

        @Override
        public boolean internal() {
            return internal;
        }

        @Override
        public boolean deprecated() {
            return deprecated;
        }

        @Override
        public String[] allowedValues() {
            return allowedValues.clone();
        }

        @Override
        public Class<? extends Annotation> annotationType() {
            return Property.class;
        }

        @Override
        public String toString() {
            return "PropertyLiteral{" +
                    "description='" + description + '\'' +
                    ", required=" + required +
                    ", defaultValue='" + defaultValue + '\'' +
                    ", implicitDefaultValue='" + implicitDefaultValue + '\'' +
                    ", callSuper=" + skipAccessors +
                    ", type=" + type +
                    ", hide=" + internal +
                    ", deprecated=" + deprecated +
                    ", allowedValues=" + String.join(",", allowedValues) +
                    '}';
        }
    }
}