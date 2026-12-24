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

import org.primefaces.cdk.spi.taglib.Function;
import org.primefaces.cdk.spi.taglib.Taglib;
import org.primefaces.maven.Finding.Severity;
import org.primefaces.maven.Names;
import org.primefaces.maven.el.ProjectClasspath.Property;

import java.io.StringReader;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import jakarta.el.ELException;

import org.apache.el.parser.AstBracketSuffix;
import org.apache.el.parser.AstChoice;
import org.apache.el.parser.AstDotSuffix;
import org.apache.el.parser.AstFunction;
import org.apache.el.parser.AstIdentifier;
import org.apache.el.parser.AstLambdaExpression;
import org.apache.el.parser.AstMethodParameters;
import org.apache.el.parser.AstString;
import org.apache.el.parser.AstValue;
import org.apache.el.parser.ELParser;
import org.apache.el.parser.Node;
import org.apache.el.parser.ParseException;
import org.apache.el.parser.TokenMgrError;

/**
 * Finds the EL expressions in a text and checks them against the types of the beans. If a type is unknown, the rest of the expression is skipped.
 */
final class ExpressionChecker {

    /** The objects which are resolved by Faces before the beans, with their classes. */
    private static final Map<String, String> IMPLICIT_OBJECTS = Map.ofEntries(
            Map.entry("application", "jakarta.servlet.ServletContext"),
            Map.entry("applicationScope", "java.util.Map"),
            Map.entry("cc", "jakarta.faces.component.UIComponent"),
            Map.entry("component", "jakarta.faces.component.UIComponent"),
            Map.entry("cookie", "java.util.Map"),
            Map.entry("externalContext", "jakarta.faces.context.ExternalContext"),
            Map.entry("facesContext", "jakarta.faces.context.FacesContext"),
            Map.entry("flash", "jakarta.faces.context.Flash"),
            Map.entry("flowScope", "java.util.Map"),
            Map.entry("header", "java.util.Map"),
            Map.entry("headerValues", "java.util.Map"),
            Map.entry("initParam", "java.util.Map"),
            Map.entry("param", "java.util.Map"),
            Map.entry("paramValues", "java.util.Map"),
            Map.entry("request", "jakarta.servlet.http.HttpServletRequest"),
            Map.entry("requestScope", "java.util.Map"),
            Map.entry("resource", "jakarta.faces.application.ResourceHandler"),
            Map.entry("session", "jakarta.servlet.http.HttpSession"),
            Map.entry("sessionScope", "java.util.Map"),
            Map.entry("view", "jakarta.faces.component.UIViewRoot"),
            Map.entry("viewScope", "java.util.Map"));

    private final ProjectClasspath classpath;
    private final Beans beans;
    private int expressionCount;
    private int partiallyCheckedCount;

    ExpressionChecker(ProjectClasspath classpath, Beans beans) {
        this.classpath = classpath;
        this.beans = beans;
    }

    int getExpressionCount() {
        return expressionCount;
    }

    int getPartiallyCheckedCount() {
        return partiallyCheckedCount;
    }

    /**
     * Checks all expressions of a text or an attribute.
     *
     * @param line the line of the text for the findings
     * @param usage how the value is used, if it only consists of a single expression
     * @param page the page, which knows the variables and tag libraries
     * @return the type of the value if it only consists of a single expression, or {@code null} if it is unknown
     */
    Type check(String text, int line, Usage usage, ElPageChecker page) {
        Type type = null;
        int start = 0;
        while ((start = findStart(text, start)) >= 0) {
            int expressionLine = line + (int) text.substring(0, start).chars().filter(c -> c == '\n').count();
            int end = findEnd(text, start + 2);
            if (end < 0) {
                page.add(Severity.ERROR, expressionLine, "el", "EL expression is not closed: \"" + text.substring(start).lines().findFirst().orElse("") + "\"");
                return null;
            }
            boolean single = text.trim().length() == end - start;
            Type result = checkExpression(text.substring(start, end), expressionLine, single ? usage : Usage.VALUE, page);
            type = single ? result : null;
            start = end;
        }
        return type;
    }

    /**
     * The start of the next expression, or {@code -1}.
     */
    private static int findStart(String value, int from) {
        for (int i = from; i < value.length() - 1; i++) {
            char c = value.charAt(i);
            if (c == '\\') {
                i++;
            }
            else if ((c == '#' || c == '$') && value.charAt(i + 1) == '{') {
                return i;
            }
        }
        return -1;
    }

    /**
     * The end of an expression, or {@code -1} if it is not closed.
     *
     * @param from the position after the opening bracket
     */
    private static int findEnd(String value, int from) {
        int depth = 1;
        char quote = 0;
        for (int i = from; i < value.length(); i++) {
            char c = value.charAt(i);
            if (quote != 0) {
                if (c == '\\') {
                    i++;
                }
                else if (c == quote) {
                    quote = 0;
                }
            }
            else if (c == '"' || c == '\'') {
                quote = c;
            }
            else if (c == '{') {
                depth++;
            }
            else if (c == '}' && --depth == 0) {
                return i + 1;
            }
        }
        return -1;
    }

    private Type checkExpression(String expression, int line, Usage usage, ElPageChecker page) {
        expressionCount++;
        Node root;
        try {
            root = new ELParser(new StringReader(expression)).CompositeExpression();
        }
        catch (ParseException | TokenMgrError e) {
            page.add(Severity.ERROR, line, "el", "invalid EL expression \"" + expression + "\": " + e.getMessage().lines().findFirst().orElse(""));
            return null;
        }
        catch (ELException e) {
            // Tomcat does not allow Java keywords, e.g. bean.class, but other implementations do
            partiallyCheckedCount++;
            return null;
        }
        Evaluation evaluation = new Evaluation(expression, line, page);
        Type type = null;
        try {
            type = evaluation.evaluate(root.jjtGetChild(0).jjtGetChild(0), usage);
        }
        catch (TypeNotPresentException e) {
            // e.g. the type argument of a list, only noticed when the generic type is read
            classpath.addNotLoadable(e.typeName());
            evaluation.incomplete = true;
        }
        if (evaluation.incomplete) {
            partiallyCheckedCount++;
        }
        return type;
    }

    /**
     * Determines the type of an expression step by step.
     */
    private final class Evaluation {

        private final String expression;
        private final int line;
        private final ElPageChecker page;
        private final Deque<Set<String>> lambdaParameters = new ArrayDeque<>();
        /** Whether a part was skipped, as a type is unknown. */
        private boolean incomplete;

        private Evaluation(String expression, int line, ElPageChecker page) {
            this.expression = expression;
            this.line = line;
            this.page = page;
        }

        private Type evaluate(Node node, Usage usage) {
            if (node instanceof AstValue) {
                return evaluateValue(node, usage);
            }
            if (node instanceof AstIdentifier) {
                return evaluateIdentifier(node.getImage());
            }
            if (node instanceof AstString) {
                return String.class;
            }
            if (node instanceof AstFunction function) {
                checkFunction(function);
                evaluateChildren(node);
                return null;
            }
            if (node instanceof AstLambdaExpression) {
                Node parameters = node.jjtGetChild(0);
                lambdaParameters.push(children(parameters).stream().map(Node::getImage).collect(Collectors.toSet()));
                children(node).stream().skip(1).forEach(child -> evaluate(child, Usage.VALUE));
                lambdaParameters.pop();
                return null;
            }
            if (node instanceof AstChoice) {
                evaluate(node.jjtGetChild(0), Usage.VALUE);
                Type first = evaluate(node.jjtGetChild(1), Usage.VALUE);
                Type second = evaluate(node.jjtGetChild(2), Usage.VALUE);
                return Objects.equals(first, second) ? first : null;
            }
            evaluateChildren(node);
            return null;
        }

        private void evaluateChildren(Node node) {
            children(node).forEach(child -> evaluate(child, Usage.VALUE));
        }

        private Type evaluateIdentifier(String name) {
            Type type = null;
            if (lambdaParameters.stream().noneMatch(parameters -> parameters.contains(name))) {
                Optional<Type> variable = page.getVariable(name);
                if (variable.isPresent()) {
                    type = variable.get();
                }
                else {
                    String implicitObject = IMPLICIT_OBJECTS.get(name);
                    type = implicitObject == null ? beans.get(name) : classpath.find(implicitObject);
                }
            }
            if (type == null || type == Object.class) {
                return unknown();
            }
            return type;
        }

        private Type unknown() {
            incomplete = true;
            return null;
        }

        private Type evaluateValue(Node node, Usage usage) {
            Node root = node.jjtGetChild(0);
            Type type = evaluate(root, Usage.VALUE);
            StringBuilder path = new StringBuilder(root instanceof AstIdentifier ? root.getImage() : "el");

            int count = node.jjtGetNumChildren();
            int next = 1;
            if ("cc".equals(path.toString()) && count > 2 && "attrs".equals(getName(node.jjtGetChild(1))) && getName(node.jjtGetChild(2)) != null) {
                String attribute = getName(node.jjtGetChild(2));
                path.append(".attrs.").append(attribute);
                type = page.getCompositeAttribute(attribute);
                incomplete |= type == null;
                next = 3;
            }
            while (next < count) {
                Node suffix = node.jjtGetChild(next++);
                evaluateChildren(suffix);
                Node parameters = null;
                if (next < count && node.jjtGetChild(next) instanceof AstMethodParameters) {
                    parameters = node.jjtGetChild(next++);
                    evaluateChildren(parameters);
                }

                String name = getName(suffix);
                if (name == null) {
                    type = parameters == null ? getElementType(type) : unknown();
                }
                else {
                    path.append('.').append(name);
                    if (parameters != null) {
                        type = invoke(type, name, parameters.jjtGetNumChildren(), path.toString());
                    }
                    else {
                        type = read(type, name, path.toString(), next == count ? usage : Usage.VALUE);
                    }
                }
                if (type == null) {
                    // the parameters of the other methods can still be checked
                    incomplete |= next < count;
                    while (next < count) {
                        evaluateChildren(node.jjtGetChild(next++));
                    }
                }
            }
            return type;
        }

        private Type getElementType(Type type) {
            Class<?> clazz = GenericTypes.toClass(type);
            Type element = clazz != null && clazz.isArray() ? clazz.getComponentType() : GenericTypes.getTypeArgument(type, List.class, 0);
            return element == null ? unknown() : element;
        }

        private Type read(Type type, String name, String path, Usage usage) {
            Class<?> clazz = GenericTypes.toClass(type);
            if (clazz == null || hasDynamicProperties(clazz)) {
                return unknown();
            }
            Map<String, Property> properties = classpath.getProperties(clazz);
            List<Method> methods = classpath.getMethods(clazz);
            if (properties == null || methods == null) {
                return unknown();
            }

            Property property = properties.get(name);
            boolean isMethod = methods.stream().anyMatch(method -> method.getName().equals(name));
            if (usage.kind() == Usage.Kind.METHOD) {
                if (isMethod) {
                    checkEventType(clazz, methods, name, path, usage.eventTypes());
                    return getReturnType(methods.stream().filter(method -> method.getName().equals(name)).toList(), type);
                }
                // a property with a MethodExpression or a listener
                if (property == null || !isFacesType(property)) {
                    return missingMethod(clazz, methods, name, path);
                }
            }
            else if (property == null) {
                return isMethod && usage.kind() == Usage.Kind.VALUE_OR_METHOD ? null : missingProperty(clazz, properties, name, path, usage);
            }

            if (usage.kind() == Usage.Kind.WRITABLE_VALUE && !property.writable()) {
                if (classpath.mayHaveMember(clazz, c -> hasProperty(c, name, true))) {
                    incomplete = true;
                }
                else {
                    add(clazz, path, "property \"" + name + "\" has no setter", "");
                }
            }
            return GenericTypes.resolve(property.type(), type);
        }

        private Type missingProperty(Class<?> clazz, Map<String, Property> properties, String name, String path, Usage usage) {
            if (classpath.mayHaveMember(clazz, c -> hasProperty(c, name, false)
                    || (usage.kind() == Usage.Kind.VALUE_OR_METHOD && hasMethod(c, method -> method.getName().equals(name))))) {
                return unknown();
            }
            add(clazz, path, "unknown property \"" + name + "\"", Names.didYouMean(name, properties.keySet()));
            return null;
        }

        private Type missingMethod(Class<?> clazz, List<Method> methods, String name, String path) {
            if (classpath.mayHaveMember(clazz, c -> hasMethod(c, method -> method.getName().equals(name)))) {
                return unknown();
            }
            Set<String> names = methods.stream().map(Method::getName).collect(Collectors.toSet());
            add(clazz, path, "unknown method \"" + name + "()\"", Names.didYouMean(name, names));
            return null;
        }

        private Type invoke(Type type, String name, int arguments, String path) {
            Class<?> clazz = GenericTypes.toClass(type);
            // stream() is a method of the EL
            if (clazz == null || clazz == Object.class || clazz == Optional.class || clazz.isArray() || clazz.isPrimitive()
                    || (Collection.class.isAssignableFrom(clazz) && "stream".equals(name))) {
                return unknown();
            }
            List<Method> methods = classpath.getMethods(clazz);
            if (methods == null) {
                return unknown();
            }

            List<Method> matches = methods.stream().filter(method -> accepts(method, name, arguments)).toList();
            if (!matches.isEmpty()) {
                return getReturnType(matches, type);
            }
            if (methods.stream().noneMatch(method -> method.getName().equals(name))) {
                return missingMethod(clazz, methods, name, path);
            }
            if (classpath.mayHaveMember(clazz, c -> hasMethod(c, method -> accepts(method, name, arguments)))) {
                return unknown();
            }
            add(clazz, path, "method \"" + name + "()\" cannot be called with " + arguments + " arguments", "");
            return null;
        }

        /**
         * The type which is returned by all of the methods, or {@code null} if they return different types.
         */
        private Type getReturnType(List<Method> methods, Type owner) {
            List<Type> types = methods.stream().map(Method::getGenericReturnType).distinct().toList();
            return types.size() == 1 ? GenericTypes.resolve(types.get(0), owner) : null;
        }

        private void checkEventType(Class<?> clazz, List<Method> methods, String name, String path, List<Class<?>> eventTypes) {
            boolean accepted = eventTypes.isEmpty() || methods.stream()
                    .filter(method -> method.getName().equals(name))
                    .anyMatch(method -> method.isVarArgs() || method.getParameterCount() == 0 || (method.getParameterCount() == 1
                            && eventTypes.stream().anyMatch(event -> method.getParameterTypes()[0].isAssignableFrom(event))));
            if (!accepted) {
                Class<?> event = eventTypes.get(eventTypes.size() - 1);
                add(clazz, path, "method \"" + name + "()\" does not accept " + event.getSimpleName(), "");
            }
        }

        private void checkFunction(AstFunction function) {
            Taglib taglib = function.getPrefix().isEmpty() ? null : page.getTaglib(function.getPrefix());
            if (taglib == null) {
                incomplete |= !function.getPrefix().isEmpty();
                return;
            }
            String name = taglib.getPrefix() + ":" + function.getLocalName();
            Function definition = Names.find(taglib.getFunctions(), Function::getName, function.getLocalName());
            if (definition == null) {
                page.add(Severity.ERROR, line, name, name + ": unknown function" + Names.didYouMean(function.getLocalName(),
                        Names.names(taglib.getFunctions(), Function::getName)));
                return;
            }
            int arguments = function.jjtGetChild(0).jjtGetNumChildren();
            String signature = definition.getFunctionSignature().replaceFirst(".*\\((.*)\\)", "$1").trim();
            int parameters = signature.isEmpty() ? 0 : signature.split(",").length;
            if (arguments != parameters) {
                page.add(Severity.ERROR, line, name, name + ": function needs " + parameters + " arguments, but has " + arguments);
            }
            if (definition.isDeprecated()) {
                page.add(Severity.DEPRECATION, line, name, "Deprecated function \"" + name + "\"");
            }
        }

        private void add(Class<?> clazz, String path, String message, String suggestion) {
            page.add(Severity.ERROR, line, path, clazz.getSimpleName() + ": " + message + " in \"" + expression + "\"" + suggestion);
        }
    }

    /**
     * Also {@code true} if the class cannot be read.
     */
    private boolean hasProperty(Class<?> clazz, String name, boolean writable) {
        Map<String, Property> properties = classpath.getProperties(clazz);
        return properties == null || (properties.containsKey(name) && (!writable || properties.get(name).writable()));
    }

    /**
     * Also {@code true} if the class cannot be read.
     */
    private boolean hasMethod(Class<?> clazz, Predicate<Method> condition) {
        List<Method> methods = classpath.getMethods(clazz);
        return methods == null || methods.stream().anyMatch(condition);
    }

    private static boolean accepts(Method method, String name, int arguments) {
        return method.getName().equals(name)
                && (method.getParameterCount() == arguments || (method.isVarArgs() && arguments >= method.getParameterCount() - 1));
    }

    private static boolean isFacesType(Property property) {
        Class<?> clazz = GenericTypes.toClass(property.type());
        return clazz == null || clazz.getName().startsWith("jakarta.");
    }

    /**
     * Whether the names of the properties are not known at build time.
     */
    private static boolean hasDynamicProperties(Class<?> clazz) {
        return clazz == Object.class || clazz.isPrimitive() || clazz.isArray() || Map.class.isAssignableFrom(clazz)
                || Collection.class.isAssignableFrom(clazz) || clazz == Optional.class || ResourceBundle.class.isAssignableFrom(clazz);
    }

    /**
     * The name of the property or method, or {@code null} if it is not known at build time.
     */
    private static String getName(Node suffix) {
        if (suffix instanceof AstDotSuffix) {
            return suffix.getImage();
        }
        return suffix instanceof AstBracketSuffix && suffix.jjtGetChild(0) instanceof AstString string ? string.getString() : null;
    }

    private static List<Node> children(Node node) {
        return IntStream.range(0, node.jjtGetNumChildren()).mapToObj(node::jjtGetChild).toList();
    }

    /**
     * How the result of an expression is used.
     *
     * @param eventTypes the types of the argument a method is called with; empty if they are unknown
     */
    record Usage(Kind kind, List<Class<?>> eventTypes) {

        static final Usage VALUE = new Usage(Kind.VALUE, List.of());
        static final Usage WRITABLE_VALUE = new Usage(Kind.WRITABLE_VALUE, List.of());
        static final Usage VALUE_OR_METHOD = new Usage(Kind.VALUE_OR_METHOD, List.of());

        static Usage method(List<Class<?>> eventTypes) {
            return new Usage(Kind.METHOD, eventTypes);
        }

        enum Kind {
            VALUE,
            /** The value is also set, e.g. by an input. */
            WRITABLE_VALUE,
            /** A reference to a method, e.g. {@code #{bean.save}}. */
            METHOD,
            VALUE_OR_METHOD
        }
    }
}
