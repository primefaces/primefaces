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

import java.beans.Introspector;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.annotation.Annotation;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Finds the {@code @Named} beans of the project and its dependencies.
 */
final class Beans {

    private static final Set<String> BEAN_ANNOTATIONS = Set.of("jakarta.inject.Named", "jakarta.enterprise.inject.Model");
    /** The annotations of scopes and stereotypes. */
    private static final Set<String> SCOPE_ANNOTATIONS = Set.of("jakarta.enterprise.context.NormalScope", "jakarta.enterprise.inject.Stereotype");

    private final ProjectClasspath classpath;
    private final Map<String, Class<?>> beans = new HashMap<>();
    /** The names used by more than one class, e.g. alternatives. */
    private final Set<String> ambiguous = new HashSet<>();

    Beans(ProjectClasspath classpath, List<File> entries) throws IOException {
        this.classpath = classpath;
        classpath.getProjectClasses().forEach(clazz -> add(clazz, false));
        for (File entry : entries) {
            if (entry.isFile() && entry.getName().endsWith(".jar")) {
                readJar(entry);
            }
        }
    }

    /**
     * The class of a bean, or {@code null} if it is unknown.
     */
    Class<?> get(String name) {
        return ambiguous.contains(name) ? null : beans.get(name);
    }

    private void readJar(File file) throws IOException {
        try (JarFile jar = new JarFile(file)) {
            boolean hasBeansXml = jar.getEntry("META-INF/beans.xml") != null;
            for (JarEntry entry : Collections.list(jar.entries())) {
                // do not load all classes, as they may need optional dependencies
                if (ProjectClasspath.isClassFile(entry.getName()) && containsBeanAnnotation(jar, entry)) {
                    Class<?> clazz = classpath.load(ProjectClasspath.toClassName(entry.getName()));
                    if (clazz != null) {
                        // without a beans.xml, CDI only finds classes with a scope
                        add(clazz, !hasBeansXml);
                    }
                }
            }
        }
    }

    private static boolean containsBeanAnnotation(JarFile jar, JarEntry entry) throws IOException {
        try (InputStream is = jar.getInputStream(entry)) {
            String content = new String(is.readAllBytes(), StandardCharsets.ISO_8859_1);
            return BEAN_ANNOTATIONS.stream().anyMatch(annotation -> content.contains(annotation.replace('.', '/')));
        }
    }

    private static boolean hasScope(Class<?> clazz) {
        return Arrays.stream(clazz.getAnnotations()).map(Annotation::annotationType)
                .anyMatch(type -> "jakarta.enterprise.context.Dependent".equals(type.getName())
                        || Arrays.stream(type.getAnnotations()).anyMatch(a -> SCOPE_ANNOTATIONS.contains(a.annotationType().getName())));
    }

    private void add(Class<?> clazz, boolean needsScope) {
        try {
            String name = clazz.isInterface() || Modifier.isAbstract(clazz.getModifiers()) ? null : getName(clazz);
            if (name != null && (!needsScope || hasScope(clazz))) {
                Class<?> previous = beans.put(name, clazz);
                if (previous != null && previous != clazz) {
                    ambiguous.add(name);
                }
            }
        }
        catch (LinkageError | TypeNotPresentException | SecurityException e) {
            classpath.addNotLoadable(clazz.getName());
        }
    }

    private static String getName(Class<?> clazz) {
        for (Annotation annotation : clazz.getDeclaredAnnotations()) {
            if (BEAN_ANNOTATIONS.contains(annotation.annotationType().getName())) {
                String name = "";
                try {
                    name = (String) annotation.annotationType().getMethod("value").invoke(annotation);
                }
                catch (ReflectiveOperationException e) {
                    // no explicit name
                }
                return name.isEmpty() ? Introspector.decapitalize(clazz.getSimpleName()) : name;
            }
        }
        return null;
    }
}
