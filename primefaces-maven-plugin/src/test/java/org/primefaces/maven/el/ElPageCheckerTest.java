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

import org.primefaces.maven.Finding;
import org.primefaces.maven.Finding.Severity;
import org.primefaces.maven.Taglibs;
import org.primefaces.model.DualListModel;
import org.primefaces.model.TreeNode;
import org.primefaces.model.timeline.TimelineModel;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import jakarta.faces.component.UIComponent;
import jakarta.faces.component.behavior.Behavior;
import jakarta.faces.event.AjaxBehaviorEvent;
import jakarta.inject.Named;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ElPageCheckerTest {

    private Taglibs taglibs;
    private ProjectClasspath classpath;
    private ExpressionChecker expressionChecker;

    @BeforeEach
    void init() throws Exception {
        taglibs = new Taglibs();
        try (InputStream is = ElPageCheckerTest.class.getResourceAsStream("/META-INF/primefaces.taglib.json")) {
            taglibs.add(is);
        }
        File directory = new File(ElPageCheckerTest.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        classpath = new ProjectClasspath(ElPageCheckerTest.class.getClassLoader(), List.of(directory));
        expressionChecker = new ExpressionChecker(classpath, new Beans(classpath, List.of(directory)));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
            a #{shop.nmae}                    | Shop: unknown property "nmae" in "#{shop.nmae}", did you mean "name"?
            a #{1 + shop.nmae} b            | Shop: unknown property "nmae" in "#{1 + shop.nmae}", did you mean "name"?
            a #{shop['nmae']}                 | Shop: unknown property "nmae" in "#{shop['nmae']}", did you mean "name"?
            a #{shop.best.color}              | Car: unknown property "color" in "#{shop.best.color}"
            a #{shop.best.engine.pover}       | Engine: unknown property "pover" in "#{shop.best.engine.pover}", did you mean "power"?
            a #{shop.cars[0].color}           | Car: unknown property "color" in "#{shop.cars[0].color}"
            a #{shop.array[0].color}          | Car: unknown property "color" in "#{shop.array[0].color}"
            a #{shop.find(1).color}           | Car: unknown property "color" in "#{shop.find(1).color}"
            a #{shop.map.get('a').color}      | Car: unknown property "color" in "#{shop.map.get('a').color}"
            a #{shop.first.color}             | Car: unknown property "color" in "#{shop.first.color}"
            a #{shop.foo()}                   | Shop: unknown method "foo()" in "#{shop.foo()}"
            a #{shop.find()}                  | Shop: method "find()" cannot be called with 0 arguments in "#{shop.find()}"
            a #{other.find(shop.nmae)}        | Shop: unknown property "nmae" in "#{other.find(shop.nmae)}", did you mean "name"?
            a #{custom.color}                 | NamedBean: unknown property "color" in "#{custom.color}"
            a #{shop['find'](1).color}        | Car: unknown property "color" in "#{shop['find'](1).color}"
            a #{shop.anything.a(shop.nmae)}   | Shop: unknown property "nmae" in "#{shop.anything.a(shop.nmae)}", did you mean "name"?
            a #{shop.cars.stream().filter(c -> shop.foo)} | Shop: unknown property "foo" in "#{shop.cars.stream().filter(c -> shop.foo)}"
            a #{view.localee}                 | UIViewRoot: unknown property "localee" in "#{view.localee}", did you mean "locale"?
            a #{facesContext.viewRoot.locale.foo} | Locale: unknown property "foo" in "#{facesContext.viewRoot.locale.foo}"
            a #{shop.save}                    | Shop: unknown property "save" in "#{shop.save}"
            a #{p:foo()}                      | p:foo: unknown function
            a #{p:closestRef()}               | p:closestRef: function needs 1 arguments, but has 0
            a #{fn:length(shop.nmae)}         | Shop: unknown property "nmae" in "#{fn:length(shop.nmae)}", did you mean "name"?
            a #{shop.name                     | EL expression is not closed: "#{shop.name"
            """)
    void errorsInText(String text, String message) throws Exception {
        assertFinding(message, text);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
            <h:commandButton action="#{shop.save1}"/> | Shop: unknown method "save1()" in "#{shop.save1}", did you mean "save"?
            <h:commandButton action="#{shop.name}"/> | Shop: unknown method "name()" in "#{shop.name}"
            <h:inputText value="#{shop.id}"/> | Shop: property "id" has no setter in "#{shop.id}"
            <p:inputText value="#{shop.id}"/> | Shop: property "id" has no setter in "#{shop.id}"
            <p:inputText value="#{shop.id}" readonly="false"/> | Shop: property "id" has no setter in "#{shop.id}"
            <my:comp action="#{shop.foo}"/> | Shop: unknown property "foo" in "#{shop.foo}"
            <span title="#{shop.foo}"/> | Shop: unknown property "foo" in "#{shop.foo}"
            <p:dataTable value="#{shop.cars}" var="c">#{c.color}</p:dataTable> | Car: unknown property "color" in "#{c.color}"
            <ui:repeat value="#{shop.array}" var="c">#{c.color}</ui:repeat> | Car: unknown property "color" in "#{c.color}"
            <c:forEach items="#{shop.cars}" var="c">#{c.color}</c:forEach> | Car: unknown property "color" in "#{c.color}"
            <f:selectItems value="#{shop.cars}" var="c" itemLabel="#{c.color}"/> | Car: unknown property "color" in "#{c.color}"
            <p:dataTable value="#{shop.cars}" var="c"><p:column field="color"/></p:dataTable> | Car: unknown property "color" in "#{c.color}"
            <p:dataTable value="#{shop.cars}" var="c"><p:column field="engine.foo"/></p:dataTable> | Engine: unknown property "foo" in "#{c.engine.foo}"
            <p:dataTable><p:ajax event="rowSelect" listener="#{shop.onDay}"/></p:dataTable>|Shop: method "onDay()" does not accept RowEvent in "#{shop.onDay}"
            """)
    void errorsInAttributes(String page, String message) throws Exception {
        assertFinding(message, page);
    }

    @Test
    void syntax() throws Exception {
        List<Finding> findings = check("#{shop..name}");
        assertEquals(1, findings.size());
        assertTrue(findings.get(0).message().startsWith("invalid EL expression \"#{shop..name}\": Encountered"), findings::toString);
    }

    @Test
    void deprecatedFunction() throws Exception {
        List<Finding> findings = check("#{p:closestWidgetVar(component)}");
        assertEquals(1, findings.size());
        assertEquals(Severity.DEPRECATION, findings.get(0).severity());
        assertEquals("Deprecated function \"p:closestWidgetVar\"", findings.get(0).message());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "#{shop.name} #{shop.best.engine.power} ${shop.name}",
        "#{empty shop.name ? shop.id : shop.name.length()}",
        "#{shop.name.substring(1, 2)}",
        "#{shop.join('a', 'b', 'c')}",
        "#{shop.cars.size()} #{shop.cars.stream().filter(c -> c.color eq 1).toList()}",
        "#{p:language()} #{p:closestRef(component)}",
        "\\#{shop.nmae}",
        // allowed by some EL implementations
        "#{shop.class.name}",
        "#{shop[shop.name](1)}",
        "#{shop.inherited()} #{shop.optional.anything.foo} #{shop.optional.anything()}",
        "<p:dataTable value='#{shop.cars}' var='c'><c:forEach items='#{shop.engines}' var='e'><p:column field='engine'/></c:forEach></p:dataTable>",
        "$('#a') # { }",
        "#{'}'}",
        "<!-- #{shop.nmae} -->",
        "<ui:remove>#{shop.nmae}</ui:remove>",
        "<h:commandButton action='#{shop.save}'/>",
        "<h:commandButton action='#{shop.save()}'/>",
        "<my:comp action='#{shop.save}' value='#{shop.name}'/>",
        "<ui:param name='action' value='#{shop.save}'/>",
        "<p:inputText value='#{shop.name}'/>",
        "<p:inputText value='#{shop.id}' disabled='true'/>",
        "<p:inputText value='#{shop.id}' readonly='#{shop.name}'/>",
        "<p:dataTable value='#{shop.cars}' var='c'><p:column field='engine.power'/></p:dataTable>",
        "<p:dataTable><p:ajax event='rowSelect' listener='#{shop.onRow}'/></p:dataTable>",
        "<p:dataTable><p:ajax event='rowSelect' listener='#{shop.onAjax}'/></p:dataTable>",
        "<p:dataTable><p:ajax event='rowSelect' listener='#{shop.save}'/></p:dataTable>"
    })
    void valid(String page) throws Exception {
        assertEquals(List.of(), check(page));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "#{foo.bar}",
        "#{cc.attrs.foo}",
        // the classes at runtime can have more properties
        "#{component.foo} #{facesContext.foo} #{resource['css:main.css']}",
        "#{param.foo} #{flash.foo} #{viewScope.foo.bar}",
        "#{shop.map.foo}",
        "#{shop.anything.foo}",
        // the object may be an instance of a subclass
        "#{shop.vehicle.color}",
        "#{shop.base.special}",
        // variables of the page hide beans
        "<c:set var='shop' value='#{foo}'/>#{shop.nmae}",
        "<ui:param name='shop' value='#{foo}'/>#{shop.nmae}",
        "<my:comp var='shop'>#{shop.nmae}</my:comp>",
        // two beans with the same name
        "#{twice.foo}"
    })
    void unknownTypes(String page) throws Exception {
        assertEquals(List.of(), check(page));
        assertTrue(expressionChecker.getPartiallyCheckedCount() > 0);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
            <p:autoComplete completeMethod="#{shop.complete}" var="c" itemLabel="#{c.color}"/>
            <p:pickList value="#{shop.dualList}" var="c">#{c.color}</p:pickList>
            <p:timeline value="#{shop.timeline}" var="c">#{c.color}</p:timeline>
            <p:selectCheckboxMenu value="#{shop.array}" var="c">#{c.color}</p:selectCheckboxMenu>
            <p:selectManyMenu value="#{shop.cars}" var="c">#{c.color}</p:selectManyMenu>
            <p:selectOneListbox value="#{shop.best}" var="c">#{c.color}</p:selectOneListbox>
            <p:selectOneMenu value="#{shop.best}" var="c">#{c.color}</p:selectOneMenu>
            <p:tree value="#{shop.tree}" var="c">#{c.color}</p:tree>
            """)
    void variableIsCar(String page) throws Exception {
        assertFinding("Car: unknown property \"color\" in \"#{c.color}\"", page);
        assertEquals(List.of(), check(page.replace("c.color", "c.engine.power")));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
            <p:timeline value="#{shop.timeline}" varGroup="g">#{g.foo}</p:timeline>       | Engine: unknown property "foo" in "#{g.foo}"
            <p:galleria value="#{shop.cars}" varStatus="s">#{s.index} #{s.foo}</p:galleria> | IterationStatus: unknown property "foo" in "#{s.foo}"
            <p:dataTable value="#{shop.cars}" rowIndexVar="i">#{i + 1} #{i.foo}</p:dataTable> | Integer: unknown property "foo" in "#{i.foo}"
            """)
    void otherVariables(String page, String message) throws Exception {
        assertFinding(message, page);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        // without a generic type
        "<p:tree value='#{shop.rawTree}' var='c' nodeVar='n'>#{c.foo} #{n.data.foo}</p:tree>",
        "<p:selectOneMenu var='c'>#{c.foo}</p:selectOneMenu>",
        "<p:selectOneMenu value='#{shop.id}' var='c'>#{c.foo}</p:selectOneMenu>",
        "<p:autoComplete completeMethod='#{shop.completeMap}' var='c' itemLabel='#{c.foo}'/>",
        // implemented by Faces
        "<ui:repeat value='#{shop.cars}' var='c' varStatus='s'>#{s.foo}</ui:repeat>",
        // the groups can have other values
        "<p:cascadeSelect value='#{shop.best}' var='c'>#{c.color}</p:cascadeSelect>"
    })
    void variableOfUnknownType(String page) throws Exception {
        assertEquals(List.of(), check(page));
    }

    @Test
    void variableIsOnlyKnownInsideOfTheTable() throws Exception {
        List<Finding> findings = check("<p:dataTable value='#{shop.cars}' var='shop'>#{shop.engine}</p:dataTable>#{shop.engine}");
        assertEquals(1, findings.size());
        assertEquals("shop.engine", findings.get(0).key());
    }

    @Test
    void tagsAreNotChecked() throws Exception {
        assertEquals(List.of(), check("<p:buton/><p:button foo='a'/><p:defaultCommand/>"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
            #{cc.attrs.shop.nmae}             | Shop: unknown property "nmae" in "#{cc.attrs.shop.nmae}", did you mean "name"?
            #{cc.attrs['shop'].nmae}          | Shop: unknown property "nmae" in "#{cc.attrs['shop'].nmae}", did you mean "name"?
            #{cc['attrs'].shop.best.color}    | Car: unknown property "color" in "#{cc['attrs'].shop.best.color}"
            #{cc.attrs.shop.find()}           | Shop: method "find()" cannot be called with 0 arguments in "#{cc.attrs.shop.find()}"
            #{cc.attrs.untyped.a(shop.nmae)}  | Shop: unknown property "nmae" in "#{cc.attrs.untyped.a(shop.nmae)}", did you mean "name"?
            <h:inputText value="#{cc.attrs.shop.id}"/> | Shop: property "id" has no setter in "#{cc.attrs.shop.id}"
            <h:commandButton action="#{cc.attrs.shop.foo}"/> | Shop: unknown method "foo()" in "#{cc.attrs.shop.foo}"
            <p:dataTable value="#{cc.attrs.shop.cars}" var="c">#{c.color}</p:dataTable> | Car: unknown property "color" in "#{c.color}"
            <ui:repeat value="#{cc.attrs.cars}" var="c">#{c.color}</ui:repeat> | Car: unknown property "color" in "#{c.color}"
            """)
    void errorsInComposite(String implementation, String message) throws Exception {
        assertFinding(message, composite(implementation));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "#{cc.attrs.shop.name} #{cc.attrs['shop'].best.engine.power} #{cc.attrs.shop}",
        "<h:inputText value='#{cc.attrs.shop.name}'/><h:inputText value='#{cc.attrs.name}'/>",
        "<h:commandButton action='#{cc.attrs.save}'/><h:commandButton action='#{cc.attrs.shop.save}'/>",
        // the type is unknown
        "#{cc.attrs.untyped.foo} #{cc.attrs.undeclared.foo} #{cc.attrs.missing.foo} #{cc.attrs[shop.name].foo}",
        "<p:dataTable value='#{cc.attrs.list}' var='c'>#{c.foo}</p:dataTable>",
        // describes a property of another attribute
        "#{cc.attrs.nested.foo}",
        "#{cc.clientId} #{cc.attrs} #{cc.parent.attrs.shop.foo} #{cc.facets.foo}"
    })
    void validComposite(String implementation) throws Exception {
        assertEquals(List.of(), check(composite(implementation)));
    }

    /**
     * The attributes of a composite component are only known in its own page.
     */
    @Test
    void attributesOfOtherComposite() throws Exception {
        assertFinding("Shop: unknown property \"foo\" in \"#{cc.attrs.shop.foo}\"", composite("#{cc.attrs.shop.foo}"));
        assertEquals(List.of(), check("#{cc.attrs.shop.foo}"));
    }

    private static String composite(String implementation) {
        return """
                <cc:interface xmlns:cc="jakarta.faces.composite">
                    <cc:attribute name="shop" type="%1$s$Shop" required="true"/>
                    <cc:attribute name="cars" type="[L%1$s$Car;"/>
                    <cc:attribute name="name" type="java.lang.String"/>
                    <cc:attribute name="list" type="java.util.List"/>
                    <cc:attribute name="missing" type="com.example.Missing"/>
                    <cc:attribute name="save" method-signature="void save()"/>
                    <cc:attribute name="untyped">
                        <cc:attribute name="nested" type="%1$s$Shop"/>
                    </cc:attribute>
                </cc:interface>
                <cc:implementation xmlns:cc="jakarta.faces.composite">
                """.formatted(ElPageCheckerTest.class.getName()) + implementation + "</cc:implementation>";
    }

    @Test
    void compositeAttributes(@TempDir Path root) throws Exception {
        Path library = Files.createDirectories(root.resolve("resources/my"));
        Files.writeString(library.resolve("comp.xhtml"), "<html xmlns:cc='jakarta.faces.composite'><cc:interface><cc:attribute name='value'/>"
                + "<cc:attribute name='save' method-signature='void save()'/><cc:attribute name='action'/></cc:interface></html>");
        taglibs.add(root.toFile());
        assertEquals(List.of(), check("<my:comp value='#{shop.name}' save='#{shop.save}' action='#{shop.save}'/>"));
        assertFinding("Shop: unknown property \"save\" in \"#{shop.save}\"", "<my:comp value='#{shop.save}'/>");
        assertFinding("Shop: unknown method \"name()\" in \"#{shop.name}\"", "<my:comp save='#{shop.name}'/>");
    }

    @Test
    void lines() throws Exception {
        List<Finding> findings = check("\n<span\n title='#{shop.foo}'>a\n#{shop.foo} <!-- \n --> \n#{shop.foo}</span>\n#{shop.foo}");
        assertEquals(List.of(3, 4, 6, 7), findings.stream().map(Finding::line).toList());
    }

    private void assertFinding(String message, String page) throws Exception {
        List<Finding> findings = check(page);
        assertEquals(1, findings.size(), findings::toString);
        assertEquals(message, findings.get(0).message());
        assertEquals(Severity.ERROR, findings.get(0).severity());
    }

    private List<Finding> check(String page) throws Exception {
        String content = "<html xmlns='http://www.w3.org/1999/xhtml' xmlns:c='jakarta.tags.core' xmlns:f='jakarta.faces.core' xmlns:fn='jakarta.tags.functions'"
                + " xmlns:h='jakarta.faces.html' xmlns:my='jakarta.faces.composite/my' xmlns:p='primefaces' xmlns:ui='jakarta.faces.facelets'>"
                + page + "</html>";
        return new ElPageChecker(taglibs, classpath, expressionChecker, "a.xhtml", content.getBytes(StandardCharsets.UTF_8)).check();
    }

    static class NotPublic {

        public void inherited() {
        }
    }

    public static class Base<T> extends NotPublic {

        public T getFirst() {
            return null;
        }
    }

    @Named
    public static class Shop extends Base<Car> {

        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public int getId() {
            return 1;
        }

        public Car getBest() {
            return null;
        }

        public List<Car> getCars() {
            return null;
        }

        public Car[] getArray() {
            return null;
        }

        public Map<String, Car> getMap() {
            return null;
        }

        public List<Car> complete(String query) {
            return null;
        }

        public Map<String, List<Car>> completeMap(String query) {
            return null;
        }

        public DualListModel<Car> getDualList() {
            return null;
        }

        public TimelineModel<Car, Engine> getTimeline() {
            return null;
        }

        public TreeNode<Car> getTree() {
            return null;
        }

        @SuppressWarnings("rawtypes")
        public TreeNode getRawTree() {
            return null;
        }

        public Optional<Car> getOptional() {
            return null;
        }

        public List<Engine> getEngines() {
            return null;
        }

        public Object getAnything() {
            return null;
        }

        public Vehicle getVehicle() {
            return null;
        }

        public Part getBase() {
            return null;
        }

        public Car find(int id) {
            return null;
        }

        public String join(String... values) {
            return "";
        }

        public void save() {
        }

        public void onRow(RowEvent event) {
        }

        public void onAjax(AjaxBehaviorEvent event) {
        }

        public void onDay(Date event) {
        }
    }

    @Named("other")
    public static class OtherShop extends Shop {
    }

    @Named("custom")
    public static class NamedBean {
    }

    @Named("twice")
    public static class Twice1 {
    }

    @Named("twice")
    public static class Twice2 {
    }

    public interface Vehicle {
    }

    public static class Car implements Vehicle {

        public Engine getEngine() {
            return null;
        }
    }

    public record Engine(int power) {
    }

    public static class Part {
    }

    public static class SpecialPart extends Part {

        public String getSpecial() {
            return "";
        }
    }

    public static class RowEvent extends AjaxBehaviorEvent {

        private static final long serialVersionUID = 1L;

        public RowEvent(UIComponent component, Behavior behavior) {
            super(component, behavior);
        }
    }
}
