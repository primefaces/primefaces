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
package org.primefaces.maven.el;

import java.lang.reflect.GenericArrayType;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Resolves generic types. {@code null} is used for unknown types.
 */
final class GenericTypes {

    private GenericTypes() {
    }

    static Class<?> toClass(Type type) {
        if (type instanceof Class<?> clazz) {
            return clazz;
        }
        return type instanceof ParameterizedType parameterized ? (Class<?>) parameterized.getRawType() : null;
    }

    /**
     * Resolves the type of a member, e.g. {@code T} to {@code Car} for a class which extends {@code Base<Car>}.
     */
    static Type resolve(Type type, Type owner) {
        Map<TypeVariable<?>, Type> variables = new HashMap<>();
        collectVariables(owner, variables);
        return replace(type, variables);
    }

    /**
     * A type argument of a generic superclass or interface, e.g. {@code Car} for {@code List<Car>} and {@code Iterable}.
     */
    static Type getTypeArgument(Type type, Class<?> generic, int index) {
        Class<?> clazz = toClass(type);
        if (clazz == null || !generic.isAssignableFrom(clazz) || generic.getTypeParameters().length <= index) {
            return null;
        }
        return resolve(generic.getTypeParameters()[index], type);
    }

    private static void collectVariables(Type type, Map<TypeVariable<?>, Type> variables) {
        if (type instanceof ParameterizedType parameterized) {
            TypeVariable<?>[] parameters = ((Class<?>) parameterized.getRawType()).getTypeParameters();
            for (int i = 0; i < parameters.length; i++) {
                variables.put(parameters[i], replace(parameterized.getActualTypeArguments()[i], variables));
            }
        }
        Class<?> clazz = toClass(type);
        if (clazz != null) {
            if (clazz.getGenericSuperclass() != null) {
                collectVariables(clazz.getGenericSuperclass(), variables);
            }
            for (Type parent : clazz.getGenericInterfaces()) {
                collectVariables(parent, variables);
            }
        }
    }

    private static Type replace(Type type, Map<TypeVariable<?>, Type> variables) {
        if (type instanceof TypeVariable<?> variable) {
            return variables.get(variable);
        }
        if (type instanceof WildcardType wildcard) {
            return replace(wildcard.getUpperBounds()[0], variables);
        }
        if (type instanceof ParameterizedType parameterized) {
            Type[] arguments = Arrays.stream(parameterized.getActualTypeArguments()).map(t -> replace(t, variables)).toArray(Type[]::new);
            return new Parameterized((Class<?>) parameterized.getRawType(), arguments);
        }
        if (type instanceof GenericArrayType array) {
            Class<?> component = toClass(replace(array.getGenericComponentType(), variables));
            return component == null ? null : component.arrayType();
        }
        return type;
    }

    private record Parameterized(Class<?> rawType, Type[] arguments) implements ParameterizedType {

        @Override
        public Type[] getActualTypeArguments() {
            return arguments;
        }

        @Override
        public Type getRawType() {
            return rawType;
        }

        @Override
        public Type getOwnerType() {
            return rawType.getDeclaringClass();
        }
    }
}
