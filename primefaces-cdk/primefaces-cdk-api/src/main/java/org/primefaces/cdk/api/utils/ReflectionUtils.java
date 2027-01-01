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

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ReflectionUtils {

    private ReflectionUtils() {

    }

    public static boolean isClassAvailable(String name) {
        return tryToLoadClassForName(name) != null;
    }

    public static <T> Class<T> tryToLoadClassForName(String name) {
        try {
            return loadClassForName(name);
        }
        catch (ClassNotFoundException e) {
            return null;
        }
    }

    public static Method tryToLoadMethodForName(Class<?> clazz, String name, Class<?>... args) {
        try {
            return clazz.getDeclaredMethod(name, args);
        }
        catch (NoSuchMethodException e) {
            return null;
        }
    }

    public static <T> Class<T> loadClassForName(String name) throws ClassNotFoundException {
        try {
            return (Class<T>) Class.forName(name, false, ReflectionUtils.class.getClassLoader());
        }
        catch (ClassNotFoundException e) {
            return (Class<T>) Class.forName(name, false, getContextClassLoader());
        }
    }

    public static ClassLoader getContextClassLoader() {
        return Thread.currentThread().getContextClassLoader();
    }

    public static ClassLoader getCurrentClassLoader(Class<?> clazz) {
        ClassLoader cl = getContextClassLoader();

        if (cl == null && clazz != null) {
            cl = clazz.getClassLoader();
        }

        return cl;
    }

    /**
     * Finds the generated property keys of a class and its superclasses, the keys of the subclass come first.
     */
    public static List<PrimePropertyKeys> getPropertyKeys(Class<?> clazz) {
        List<PrimePropertyKeys> keys = new ArrayList<>();
        for (Class<?> current = clazz; current != null; current = current.getSuperclass()) {
            for (Class<?> inner : current.getDeclaredClasses()) {
                // the enums of Faces itself only contain internal state
                if (inner.isEnum() && "PropertyKeys".equals(inner.getSimpleName()) && PrimePropertyKeys.class.isAssignableFrom(inner)) {
                    for (Object constant : inner.getEnumConstants()) {
                        keys.add((PrimePropertyKeys) constant);
                    }
                }
            }
        }
        return keys;
    }

    /**
     * Finds the {@link Property} fields of a tag handler class and its superclasses by their name, a field of the subclass wins.
     */
    public static Map<String, Property> getProperties(Class<?> clazz) {
        Map<String, Property> properties = new HashMap<>();
        for (Class<?> current = clazz; current != null; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                Property property = field.getAnnotation(Property.class);
                if (property != null) {
                    properties.putIfAbsent(field.getName(), property);
                }
            }
        }
        return properties;
    }

}
