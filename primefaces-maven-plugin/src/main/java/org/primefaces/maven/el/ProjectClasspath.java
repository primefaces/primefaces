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

import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;

/**
 * Loads the classes of the project and its dependencies, and reads their properties and methods.
 */
final class ProjectClasspath {

    /** The classes whose first type argument is the type of the elements. */
    private static final List<String> GENERIC_COLLECTIONS = List.of("java.lang.Iterable", "org.primefaces.model.DualListModel",
            "org.primefaces.model.TreeNode", "org.primefaces.model.timeline.TimelineModel");

    private final ClassLoader classLoader;
    private final List<Class<?>> projectClasses = new ArrayList<>();
    private final Map<File, List<Class<?>>> jarClasses = new HashMap<>();
    private final Map<Class<?>, Map<String, Property>> properties = new HashMap<>();
    private final Set<String> notLoadable = new TreeSet<>();

    /**
     * @param classLoader loads the classes, they are not initialized
     * @param entries the jars, and the directories with the classes of the project
     */
    ProjectClasspath(ClassLoader classLoader, List<File> entries) throws IOException {
        this.classLoader = classLoader;
        for (File entry : entries) {
            if (entry.isDirectory()) {
                Path directory = entry.toPath();
                try (Stream<Path> files = Files.walk(directory)) {
                    files.map(file -> directory.relativize(file).toString().replace(File.separatorChar, '/'))
                            .filter(ProjectClasspath::isClassFile)
                            .map(file -> load(toClassName(file)))
                            .filter(Objects::nonNull)
                            .forEach(projectClasses::add);
                }
            }
        }
    }

    static boolean isClassFile(String file) {
        return file.endsWith(".class") && !file.startsWith("META-INF/") && !file.endsWith("-info.class");
    }

    static String toClassName(String file) {
        return file.substring(0, file.length() - ".class".length()).replace('/', '.');
    }

    /**
     * The classes in directories.
     */
    List<Class<?>> getProjectClasses() {
        return projectClasses;
    }

    /**
     * The classes which are needed but cannot be loaded, e.g. because of a missing dependency.
     */
    Set<String> getNotLoadable() {
        return notLoadable;
    }

    void addNotLoadable(String name) {
        notLoadable.add(name);
    }

    /**
     * Loads a class which should exist, or returns {@code null}.
     */
    Class<?> load(String name) {
        Class<?> clazz = find(name);
        if (clazz == null) {
            notLoadable.add(name);
        }
        return clazz;
    }

    /**
     * Loads a class which may be missing, or returns {@code null}.
     */
    Class<?> find(String name) {
        try {
            return Class.forName(name, false, classLoader);
        }
        catch (ClassNotFoundException | LinkageError | SecurityException e) {
            return null;
        }
    }

    /**
     * The properties as seen by the EL, or {@code null} if the class cannot be read.
     */
    Map<String, Property> getProperties(Class<?> clazz) {
        if (!properties.containsKey(clazz)) {
            Map<String, Property> result = null;
            try {
                result = readProperties(clazz);
            }
            catch (IntrospectionException | LinkageError | TypeNotPresentException | SecurityException e) {
                addNotLoadable(clazz.getName());
            }
            properties.put(clazz, result);
        }
        return properties.get(clazz);
    }

    private static Map<String, Property> readProperties(Class<?> clazz) throws IntrospectionException {
        Map<String, Property> result = new HashMap<>();
        for (PropertyDescriptor descriptor : Introspector.getBeanInfo(clazz).getPropertyDescriptors()) {
            Method getter = descriptor.getReadMethod();
            Method setter = descriptor.getWriteMethod();
            if (getter != null) {
                result.put(descriptor.getName(), new Property(getter.getGenericReturnType(), setter != null));
            }
            else if (setter != null) {
                result.put(descriptor.getName(), new Property(setter.getGenericParameterTypes()[0], true));
            }
        }

        // depending on the Java version, inherited methods of interfaces are missing
        Method[] methods = clazz.getMethods();
        for (Method method : methods) {
            if (method.getDeclaringClass().isInterface() && method.getParameterCount() == 0 && !Modifier.isStatic(method.getModifiers())) {
                String name = method.getName();
                int prefix = name.startsWith("get") ? 3 : name.startsWith("is") && method.getReturnType() == boolean.class ? 2 : 0;
                if (prefix > 0 && name.length() > prefix && method.getReturnType() != void.class) {
                    String setter = "set" + name.substring(prefix);
                    boolean writable = Arrays.stream(methods).anyMatch(m -> m.getName().equals(setter) && m.getParameterCount() == 1);
                    result.putIfAbsent(Introspector.decapitalize(name.substring(prefix)), new Property(method.getGenericReturnType(), writable));
                }
            }
        }
        // supported since EL 6
        if (clazz.isRecord()) {
            for (RecordComponent component : clazz.getRecordComponents()) {
                result.putIfAbsent(component.getName(), new Property(component.getGenericType(), false));
            }
        }
        return result;
    }

    /**
     * The public methods, or {@code null} if the class cannot be read.
     */
    List<Method> getMethods(Class<?> clazz) {
        try {
            List<Method> result = new ArrayList<>(List.of(clazz.getMethods()));
            if (clazz.isInterface()) {
                result.addAll(List.of(Object.class.getMethods()));
            }
            // the compiler also uses bridges for public methods which are inherited from a class that is not public
            result.removeIf(method -> method.isBridge() && result.stream().anyMatch(other -> !other.isBridge()
                    && other.getName().equals(method.getName()) && other.getParameterCount() == method.getParameterCount()));
            return result;
        }
        catch (LinkageError | SecurityException e) {
            addNotLoadable(clazz.getName());
            return null;
        }
    }

    /**
     * Whether an object of this type may have a member at runtime, as it can be an instance of a subclass.
     * Subclasses are searched in the project and in the jar of the class.
     *
     * @param hasMember checks if a subclass has the member
     */
    boolean mayHaveMember(Class<?> clazz, Predicate<Class<?>> hasMember) {
        return clazz.isInterface() || Modifier.isAbstract(clazz.getModifiers())
                || Stream.concat(projectClasses.stream(), getClassesOfSameJar(clazz).stream())
                        .anyMatch(c -> c != clazz && clazz.isAssignableFrom(c) && hasMember.test(c));
    }

    private List<Class<?>> getClassesOfSameJar(Class<?> clazz) {
        CodeSource source = clazz.getProtectionDomain().getCodeSource();
        if (source == null) {
            // part of the JDK
            return List.of();
        }
        File file = new File(URI.create(source.getLocation().toString()));
        return file.isFile() ? jarClasses.computeIfAbsent(file, this::readJar) : List.of();
    }

    private List<Class<?>> readJar(File file) {
        try (JarFile jar = new JarFile(file)) {
            List<Class<?>> result = new ArrayList<>();
            for (JarEntry entry : Collections.list(jar.entries())) {
                // other classes of the jar may need optional dependencies
                Class<?> clazz = isClassFile(entry.getName()) ? find(toClassName(entry.getName())) : null;
                if (clazz != null) {
                    result.add(clazz);
                }
            }
            return result;
        }
        catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * The type of the elements of a collection, an array or a model of PrimeFaces, or {@code null} if it is unknown.
     */
    Type getElementType(Type collection) {
        try {
            return readElementType(collection);
        }
        catch (TypeNotPresentException e) {
            addNotLoadable(e.typeName());
            return null;
        }
    }

    /**
     * The type of the data of the groups, or {@code null} if it is unknown or the model is not a timeline.
     */
    Type getTimelineGroupType(Type model) {
        try {
            return readTypeArgument(model, "org.primefaces.model.timeline.TimelineModel", 1);
        }
        catch (TypeNotPresentException e) {
            addNotLoadable(e.typeName());
            return null;
        }
    }

    private Type readElementType(Type collection) {
        Class<?> clazz = GenericTypes.toClass(collection);
        if (clazz != null && clazz.isArray()) {
            return clazz.getComponentType();
        }
        return GENERIC_COLLECTIONS.stream().map(name -> readTypeArgument(collection, name, 0)).filter(Objects::nonNull).findFirst().orElse(null);
    }

    private Type readTypeArgument(Type type, String genericClass, int index) {
        Class<?> generic = find(genericClass);
        return generic == null ? null : GenericTypes.getTypeArgument(type, generic, index);
    }

    record Property(Type type, boolean writable) {
    }
}
