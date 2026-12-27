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
package org.primefaces.maven.tags;

import org.primefaces.maven.Finding;
import org.primefaces.maven.Finding.Severity;
import org.primefaces.maven.Taglibs;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TagPageCheckerTest {

    private static Taglibs taglibs;

    @BeforeAll
    static void init() throws IOException {
        taglibs = new Taglibs();
        try (InputStream is = TagPageCheckerTest.class.getResourceAsStream("/META-INF/primefaces.taglib.json")) {
            taglibs.add(is);
        }
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
            <p:buton/>                                                          | p:buton: unknown tag, did you mean "button"?
            <p:button class="a"/>                                               | p:button: unknown attribute "class", did you mean "styleClass"?
            <p:button styleClas="a"/>                                           | p:button: unknown attribute "styleClas", did you mean "styleClass"?
            <p:button foo="a"/>                                                 | p:button: unknown attribute "foo"
            <cc:inputTextWrapper/>                                              | cc:inputTextWrapper: unknown tag
            <p:defaultCommand/>                                                 | p:defaultCommand: missing required attribute "target"
            <ui:include/>                                                       | ui:include: missing required attribute "src"
            <p:button size="lage"/>                                             | p:button: invalid value "lage" for "size", allowed: small, large
            <p:importEnum type="com.example.Colour"/>                           | p:importEnum: class "com.example.Colour" not found
            """)
    void errors(String page, String message) throws IOException {
        assertFinding(Severity.ERROR, message, page);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
            <p:dataTable><f:facet name="heder"/></p:dataTable>                  | p:dataTable: unknown facet "heder", did you mean "header"?
            <p:button><f:facet name="confirmMessage"/></p:button>               | p:button: unknown facet "confirmMessage"
            <h:inputText class="a" styleClass="b"/> | h:inputText: "class" and "styleClass" are the same attribute, only set "class"
            <p:splitButton class="a" styleClass="b"/> | p:splitButton: "class" and "styleClass" are the same attribute, only set "class"
            <p:dataTable><p:ajax event="rowSelct"/></p:dataTable>               | p:dataTable: unknown event "rowSelct" in p:ajax, did you mean "rowSelect"?
            <h:inputText><f:ajax event="action"/></h:inputText>                 | h:inputText: unknown event "action" in f:ajax
            <p:dataTable><c:if test="#{a}"><p:ajax event="x"/></c:if></p:dataTable>  | p:dataTable: unknown event "x" in p:ajax
            """)
    void warnings(String page, String message) throws IOException {
        assertFinding(Severity.WARNING, message, page);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
            <p:button widgetVar="a"/>                                           | Deprecated attribute "widgetVar" of p:button
            <p:splitButton menuStyleClass="a"/> | Attribute "menuStyleClass" of p:splitButton has been relocated to "menuClass"
            <p:oldPanel/>                                                       | Deprecated tag "p:oldPanel"
            <p:outputPanel><f:facet name="loading"/></p:outputPanel>            | Deprecated facet "loading" of p:outputPanel
            """)
    void deprecations(String page, String message) throws IOException {
        assertFinding(Severity.DEPRECATION, message, page);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "<p:button styleClass='a' size='small' pt:data-x='1'/>",
        "<p:splitButton class='a' menuClass='b'/>",
        "<p:button size='#{a.size}'/>",
        "<p:button size=''/>",
        "<p:defaultCommand target='a'/>",
        "<p:defaultCommand><f:attribute name='target' value='a'/></p:defaultCommand>",
        "<p:defaultCommand><c:if test='#{a}'><f:attribute name='target' value='a'/></c:if></p:defaultCommand>",
        "<p:defaultCommand><f:attributes value='#{a.map}'/></p:defaultCommand>",
        "<p:importEnum type='com.example.Color'/>",
        "<h:panelGroup class='a'/>",
        "<p:importEnum type='#{a.type}'/>",
        "<p:dataTable><f:facet name='header'>a</f:facet></p:dataTable>",
        "<p:dataTable><f:facet name='#{a.facet}'/></p:dataTable>",
        "<p:button><f:facet name='confirmMessage'/><p:confirm message='a'/></p:button>",
        "<p:dataTable><p:ajax event='rowSelect'/><p:ajax/></p:dataTable>",
        // the events are not known
        "<p:selectOneRadio><p:ajax event='change'/></p:selectOneRadio>",
        // the target of f:ajax is the component inside
        "<p:dataTable><f:ajax event='click'><p:button/></f:ajax></p:dataTable>",
        // the div is a component
        "<p:dataTable><div xmlns:jsf='jakarta.faces' jsf:id='a'><p:ajax event='click'/></div></p:dataTable>",
        // the parent is unknown
        "<my:comp><p:ajax event='foo'/><f:facet name='foo'/></my:comp>",
        "<p:validateFile sizeLimit='1' for='file'/>",
        "<ui:remove><p:buton class='a'/></ui:remove>",
        "<!-- <p:buton/> -->",
        "<span class='a'/>",
        // checked by the other goal
        "<p:button styleClass='#{foo..bar}'>#{foo</p:button>"
    })
    void valid(String page) throws IOException {
        assertEquals(List.of(), check(page));
    }

    @Test
    void relocatedInAttributeTag() throws IOException {
        assertFinding(Severity.WARNING, "p:splitButton: \"menuStyleClass\" is ignored in f:attribute, it has been relocated to \"menuClass\"",
                "<p:splitButton><f:attribute name='menuStyleClass' value='a'/></p:splitButton>");
    }

    @Test
    void relocatedAndNewName() throws IOException {
        List<String> messages = check("<p:splitButton menuStyleClass='a' menuClass='b'/>").stream().map(Finding::message).toList();
        assertEquals(List.of("Attribute \"menuStyleClass\" of p:splitButton has been relocated to \"menuClass\"",
                "p:splitButton: \"menuStyleClass\" and \"menuClass\" are the same attribute, only set \"menuClass\""), messages);
    }

    @Test
    void namespaces() throws IOException {
        for (String namespace : List.of("primefaces", "http://primefaces.org/ui")) {
            assertEquals(1, checkPage("<x:buton xmlns:x='" + namespace + "'/>").size());
        }
        assertEquals(1, checkPage("<h:foo xmlns:h='http://java.sun.com/jsf/html'/>").size());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "<?xml version='1.0' encoding='UTF-8'?>\n<!DOCTYPE html PUBLIC '-//W3C//DTD XHTML 1.0 Transitional//EN' "
            + "'http://www.w3.org/TR/xhtml1/DTD/xhtml1-transitional.dtd'>",
        "\uFEFF<!DOCTYPE html PUBLIC 'a' 'b'>"
    })
    void prolog(String prolog) throws IOException {
        assertEquals(List.of(), checkPage(prolog + "<html xmlns='http://www.w3.org/1999/xhtml'>&nbsp;\u00e4</html>"));
    }

    /**
     * Faces cannot parse this page either.
     */
    @Test
    void undeclaredEntity() throws IOException {
        List<Finding> findings = checkPage("<!DOCTYPE html>\n<html>&nbsp;</html>");
        assertEquals(List.of("xml"), findings.stream().map(Finding::key).toList());
    }

    @Test
    void lines() throws IOException {
        List<Finding> findings = checkPage("<div xmlns:p='primefaces'>\r\n<p:button styleClass='class=1'\r\n  title=\"a\"\r\n"
                + "  class='b' /> <p:buton\r\n/></div>");
        assertEquals(List.of(3, 4, 4), findings.stream().map(Finding::line).toList());
        assertEquals("a.xhtml:3", findings.get(0).getLocation());
    }

    @Test
    void invalidXml() throws IOException {
        List<Finding> findings = checkPage("<div>\n<b></div>");
        assertEquals(1, findings.size());
        assertEquals(2, findings.get(0).line());
        assertEquals(Severity.ERROR, findings.get(0).severity());
    }

    private static void assertFinding(Severity severity, String message, String page) throws IOException {
        List<Finding> findings = check(page);
        assertEquals(1, findings.size(), findings::toString);
        assertEquals(message, findings.get(0).message());
        assertEquals(severity, findings.get(0).severity());
    }

    private static List<Finding> check(String page) throws IOException {
        return checkPage("<html xmlns='http://www.w3.org/1999/xhtml' xmlns:c='jakarta.tags.core' xmlns:cc='jakarta.faces.composite'"
                + " xmlns:f='jakarta.faces.core' xmlns:h='jakarta.faces.html' xmlns:my='jakarta.faces.composite/my' xmlns:p='primefaces'"
                + " xmlns:pt='jakarta.faces.passthrough' xmlns:ui='jakarta.faces.facelets'>" + page + "</html>");
    }

    private static List<Finding> checkPage(String page) throws IOException {
        return new TagPageChecker(taglibs, "com.example.Color"::equals, "a.xhtml", page.getBytes(StandardCharsets.UTF_8)).check();
    }
}
