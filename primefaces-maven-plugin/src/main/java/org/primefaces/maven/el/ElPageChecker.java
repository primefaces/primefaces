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

import org.primefaces.cdk.spi.taglib.Tag;
import org.primefaces.cdk.spi.taglib.TagAttribute;
import org.primefaces.cdk.spi.taglib.TagEvent;
import org.primefaces.cdk.spi.taglib.TagType;
import org.primefaces.maven.CompositeTag;
import org.primefaces.maven.Names;
import org.primefaces.maven.PageChecker;
import org.primefaces.maven.PageElement;
import org.primefaces.maven.PageElement.Lines;
import org.primefaces.maven.Taglibs;
import org.primefaces.maven.el.ExpressionChecker.Usage;

import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.xml.sax.Attributes;

/**
 * Knows the variables which are declared by the tags of a page, and how its attributes use their EL expressions.
 */
class ElPageChecker extends PageChecker<ElPageChecker.ElElement> {

    /** The tags whose variable is an element of the value, with the name of the attribute with the value. */
    private static final Map<String, String> ITERATING_TAGS = Map.ofEntries(Map.entry("c:forEach", "items"), Map.entry("f:selectItems", "value"),
            Map.entry("h:dataTable", "value"), Map.entry("ui:repeat", "value"), Map.entry("p:accordionPanel", "value"),
            Map.entry("p:autoComplete", "completeMethod"),
            Map.entry("p:carousel", "value"), Map.entry("p:chronoline", "value"), Map.entry("p:columns", "value"),
            Map.entry("p:dataScroller", "value"), Map.entry("p:dataTable", "value"), Map.entry("p:dataView", "value"),
            Map.entry("p:galleria", "value"), Map.entry("p:orderList", "value"), Map.entry("p:pickList", "value"),
            Map.entry("p:selectCheckboxMenu", "value"), Map.entry("p:selectManyMenu", "value"), Map.entry("p:selectOneListbox", "value"),
            Map.entry("p:selectOneMenu", "value"), Map.entry("p:subTable", "value"), Map.entry("p:tabView", "value"),
            Map.entry("p:timeline", "value"), Map.entry("p:tree", "value"), Map.entry("p:treeTable", "value"));
    /** The iterating tags whose variable has the type of the value itself, as it is the selected element. */
    private static final Set<String> SINGLE_SELECTION_TAGS = Set.of("p:selectOneListbox", "p:selectOneMenu");
    /** The variables which always have the same type. */
    private static final Map<String, String> VARIABLE_CLASSES = Map.ofEntries(
            Map.entry("p:accordionPanel.varStatus", "org.primefaces.component.api.IterationStatus"),
            Map.entry("p:carousel.varStatus", "org.primefaces.component.api.IterationStatus"),
            Map.entry("p:columns.columnIndexVar", "java.lang.Integer"),
            Map.entry("p:dataScroller.rowIndexVar", "java.lang.Integer"),
            Map.entry("p:dataTable.rowIndexVar", "java.lang.Integer"),
            Map.entry("p:dataView.rowIndexVar", "java.lang.Integer"),
            Map.entry("p:dataView.varStatus", "org.primefaces.component.api.IterationStatus"),
            Map.entry("p:diagram.var", "org.primefaces.model.diagram.Element"),
            Map.entry("p:feedReader.var", "org.primefaces.model.feedreader.FeedItem"),
            Map.entry("p:galleria.varStatus", "org.primefaces.component.api.IterationStatus"),
            Map.entry("p:organigram.var", "org.primefaces.model.OrganigramNode"),
            Map.entry("p:tabView.varStatus", "org.primefaces.component.api.IterationStatus"));
    /** The tags whose variable is available in the rest of the page. */
    private static final Set<String> PAGE_VARIABLES = Set.of("c:set", "c:catch", "f:loadBundle", "f:importConstants", "p:importConstants",
            "p:importEnum");
    private static final Set<String> LISTENER_ATTRIBUTES = Set.of("actionListener", "validator", "valueChangeListener");
    /** The tags which only pass on a value. */
    private static final Set<String> PASSING_TAGS = Set.of("c:set", "f:attribute", "ui:param");
    /** The tags whose attribute {@code field} is evaluated as {@code #{var.field}}. */
    private static final Set<String> FIELD_TAGS = Set.of("p:column", "p:headerRow", "p:summaryRow");

    private final ProjectClasspath classpath;
    private final ExpressionChecker expressionChecker;
    private final Map<String, Type> pageVariables = new HashMap<>();
    /** The declared types of the attributes, if the page is a composite component. */
    private final Map<String, Type> compositeAttributes = new HashMap<>();

    ElPageChecker(Taglibs taglibs, ProjectClasspath classpath, ExpressionChecker expressionChecker, String path, byte[] content) {
        super(taglibs, path, content);
        this.classpath = classpath;
        this.expressionChecker = expressionChecker;
    }

    @Override
    protected ElElement createElement(Tag tag, String name, Attributes attributes, Lines lines, boolean transparent) {
        return new ElElement(tag, name, attributes, lines, transparent);
    }

    @Override
    protected void text(String text, int line) {
        expressionChecker.check(text, line, Usage.VALUE, this);
    }

    @Override
    protected void startElement(ElElement element) {
        Attributes attributes = element.getAttributes();
        String iterated = ITERATING_TAGS.get(element.getName());
        if (iterated != null && attributes.getValue(iterated) != null) {
            // the value cannot use the variables of its own element
            Type type = checkAttribute(element, attributes.getIndex(iterated));
            Type elementType = SINGLE_SELECTION_TAGS.contains(element.getName()) ? type : classpath.getElementType(type);
            element.rowVariable = attributes.getValue("var");
            element.declare(element.rowVariable, elementType);
            element.declare(attributes.getValue("nodeVar"), type);
            element.declare(attributes.getValue("varGroup"), classpath.getTimelineGroupType(type));
        }
        declareVariables(element);
        if ("cc:attribute".equals(element.getName())) {
            declareCompositeAttribute(element);
        }

        // the variables of an element are already available in its other attributes, e.g. rowKey
        elements.push(element);
        for (int i = 0; i < attributes.getLength(); i++) {
            if (!attributes.getQName(i).equals(iterated)) {
                checkAttribute(element, i);
            }
        }
        elements.pop();

        if (FIELD_TAGS.contains(element.getName())) {
            checkField(element);
        }
    }

    /**
     * Declares the variables whose type does not depend on a value.
     */
    private void declareVariables(ElElement element) {
        boolean param = "ui:param".equals(element.getName());
        Map<String, Type> variables = param || PAGE_VARIABLES.contains(element.getName()) ? pageVariables : element.variables;
        for (int i = 0; i < element.getAttributes().getLength(); i++) {
            String name = element.getAttributes().getLocalName(i);
            if ("var".equals(name) || "varStatus".equals(name) || (name.endsWith("Var") && !"widgetVar".equals(name)) || (param && "name".equals(name))) {
                String className = VARIABLE_CLASSES.get(element.getName() + "." + name);
                Class<?> clazz = className == null ? null : classpath.find(className);
                variables.putIfAbsent(element.getAttributes().getValue(i), clazz == null ? Object.class : clazz);
            }
        }
    }

    private void declareCompositeAttribute(ElElement element) {
        String name = element.getAttributes().getValue("name");
        String type = element.getAttributes().getValue("type");
        // a nested attribute describes a property of the value
        boolean nested = !elements.isEmpty() && "cc:attribute".equals(elements.peek().getName());
        if (name != null && type != null && !nested) {
            Class<?> clazz = classpath.find(type.trim());
            if (clazz != null) {
                compositeAttributes.put(name, clazz);
            }
        }
    }

    private void checkField(ElElement element) {
        String field = element.getAttributes().getValue("field");
        if (field != null && !field.isBlank() && isLiteral(field)) {
            // the variable of the table, not of a c:forEach
            elements.stream().filter(e -> e.rowVariable != null && !e.isTransparent()).findFirst().ifPresent(table ->
                    expressionChecker.check("#{" + table.rowVariable + "." + field + "}", element.getLine("field"), Usage.VALUE, this));
        }
    }

    private Type checkAttribute(ElElement element, int index) {
        String value = element.getAttributes().getValue(index);
        if (isLiteral(value)) {
            return null;
        }
        int line = element.getLine(element.getAttributes().getQName(index));
        return expressionChecker.check(value, line, getUsage(element, index), this);
    }

    private Usage getUsage(ElElement element, int index) {
        Tag tag = element.getTag();
        String name = element.getAttributes().getLocalName(index);
        TagAttribute attribute = tag == null || !element.getAttributes().getURI(index).isEmpty()
                ? null : Names.find(tag.getAttributes(), TagAttribute::getName, name);
        // the type is not known, or the value is passed on
        if (attribute == null || PASSING_TAGS.contains(element.getName())) {
            return Usage.VALUE_OR_METHOD;
        }
        if ("jakarta.el.MethodExpression".equals(attribute.getType())) {
            return Usage.method("p:ajax".equals(element.getName()) && "listener".equals(name) ? getEventTypes(element) : List.of());
        }
        if (tag instanceof CompositeTag && ("action".equals(name) || LISTENER_ATTRIBUTES.contains(name))) {
            return Usage.VALUE_OR_METHOD;
        }
        if (LISTENER_ATTRIBUTES.contains(name)) {
            return Usage.method(List.of());
        }
        return "value".equals(name) && isEditable(element) ? Usage.WRITABLE_VALUE : Usage.VALUE;
    }

    /**
     * The types of the argument for the listener of the current {@code p:ajax}; empty if they are unknown.
     */
    private List<Class<?>> getEventTypes(ElElement ajax) {
        // the current element is already on the stack
        ElElement component = elements.stream().skip(1).filter(e -> !e.isTransparent()).findFirst().orElse(null);
        if (component == null || component.getTag() == null || component.getTag().getType() != TagType.COMPONENT) {
            return List.of();
        }
        String event = ajax.getAttributes().getValue("event");
        String eventClass = component.getTag().getEvents().stream()
                .filter(e -> event == null || event.isEmpty() ? e.isDefaultEvent() : e.getName().equals(event))
                .map(TagEvent::getEventClass)
                .filter(Objects::nonNull)
                .findFirst().orElse(null);
        if (eventClass == null) {
            return List.of();
        }
        Class<?> ajaxEvent = classpath.load("jakarta.faces.event.AjaxBehaviorEvent");
        Class<?> customEvent = classpath.load(eventClass);
        return ajaxEvent == null || customEvent == null ? List.of() : List.of(ajaxEvent, customEvent);
    }

    /**
     * Whether an element is an input which sets its value.
     */
    private boolean isEditable(ElElement element) {
        return isInput(element) && isFalse(element.getAttributes().getValue("disabled")) && isFalse(element.getAttributes().getValue("readonly"));
    }

    private boolean isInput(ElElement element) {
        if (element.getTag().getComponentClass() == null) {
            return element.getName().startsWith("h:input") || element.getName().startsWith("h:select");
        }
        Class<?> input = classpath.load("jakarta.faces.component.EditableValueHolder");
        Class<?> component = classpath.load(element.getTag().getComponentClass());
        return input != null && component != null && input.isAssignableFrom(component);
    }

    /**
     * The type of a variable of the page: empty if it does not exist, and an optional with {@code Object} if the type is unknown.
     */
    Optional<Type> getVariable(String name) {
        for (ElElement element : elements) {
            if (element.variables.containsKey(name)) {
                return Optional.of(element.variables.get(name));
            }
        }
        return Optional.ofNullable(pageVariables.get(name));
    }

    /**
     * The declared type of an attribute, e.g. for {@code #{cc.attrs.value}}, or {@code null} if it is unknown.
     */
    Type getCompositeAttribute(String name) {
        return compositeAttributes.get(name);
    }

    /**
     * Whether a boolean attribute is {@code false}, which is the default; {@code false} if this is unknown because of an EL expression.
     */
    private static boolean isFalse(String value) {
        return value == null || (isLiteral(value) && !"true".equalsIgnoreCase(value.trim()));
    }

    static final class ElElement extends PageElement {

        /** The variables which are available inside of this element; the type is {@code Object} if it is unknown. */
        private final Map<String, Type> variables = new HashMap<>();
        /** The variable of an iterating component, or {@code null}. */
        private String rowVariable;

        private ElElement(Tag tag, String name, Attributes attributes, Lines lines, boolean transparent) {
            super(tag, name, attributes, lines, transparent);
        }

        /**
         * @param variable the name, or {@code null} if the variable is not used
         * @param type the type, or {@code null} if it is unknown
         */
        private void declare(String variable, Type type) {
            if (variable != null) {
                variables.put(variable, type == null ? Object.class : type);
            }
        }
    }
}
