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
import org.primefaces.maven.Taglibs;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CompositeTest {

    @TempDir
    private Path root;
    private Taglibs taglibs;

    @BeforeEach
    void init() throws IOException {
        write("resources/my/comp.xhtml", """
                <ui:component xmlns:ui="jakarta.faces.facelets" xmlns:cc="jakarta.faces.composite">
                    <cc:interface>
                        <cc:attribute name="value" required="true"><cc:attribute name="city" required="true"/></cc:attribute>
                        <cc:attribute name="size" required="true" default="1"/>
                        <cc:facet name="header" required="true"/>
                        <cc:facet name="footer"/>
                        <cc:clientBehavior name="select" event="change" targets="a"/>
                    </cc:interface>
                    <cc:implementation>
                        #{cc.attrs.styleClass} #{cc.attrs['title']} #{cc.attrs.value.toString()} #{cc.facets.extra}<cc:renderFacet name="content"/>
                    </cc:implementation>
                </ui:component>
                """);
        write("resources/my/java.xhtml", composite("<cc:interface componentType='a'><cc:attribute name='value' required='true'/></cc:interface>"));
        write("resources/my/dynamic.xhtml", composite("<cc:interface/><cc:implementation>#{cc.attrs[a.name]}</cc:implementation>"));
        write("resources/my/attributes.xhtml", composite("<cc:interface/><cc:implementation>#{cc.attributes['title']}</cc:implementation>"));
        write("resources/my/including.xhtml", composite("<cc:interface/><cc:implementation>"
                + "<ui:include xmlns:ui='jakarta.faces.facelets' src='b.xhtml'/></cc:implementation>"));
        write("resources/my/include.xhtml", "<ui:composition xmlns:ui='jakarta.faces.facelets'/>");
        write("resources/my/sub/nested.xhtml", composite("<cc:interface><cc:attribute name='value' required='true'/></cc:interface>"));
        write("WEB-INF/my.taglib.xml", "<facelet-taglib><!-- <namespace>x</namespace> --><namespace>http://example.com/my</namespace>"
                + "<composite-library-name>my</composite-library-name></facelet-taglib>");
        write("WEB-INF/mixed.taglib.xml", "<facelet-taglib><namespace>http://example.com/mixed</namespace>"
                + "<composite-library-name>my</composite-library-name><tag><tag-name>other</tag-name></tag></facelet-taglib>");
        write("resources/versioned/1_0/comp.xhtml", composite("<cc:interface/><cc:implementation>#{cc.getFacet('footer')}</cc:implementation>"));
        write("resources/versioned/2_0/comp.xhtml", composite("<cc:implementation>#{cc.getFacet('header')}</cc:implementation>"));
        taglibs = new Taglibs();
        taglibs.add(root.toFile());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
            <my:comp><f:facet name="header"/></my:comp>                                | my:comp: missing required attribute "value"
            <my:comp value="a"/>                                                       | my:comp: missing required facet "header"
            <my:comp value="a" valeu="b"><f:facet name="header"/></my:comp>            | my:comp: unknown attribute "valeu", did you mean "value"?
            <my:comp value="a"><f:facet name="header"/><f:facet name="foter"/></my:comp> | my:comp: unknown facet "foter", did you mean "footer"?
            <my:comp value="a"><f:facet name="header"/><f:ajax event="selct"/></my:comp> | my:comp: unknown event "selct" in f:ajax, did you mean "select"?
            <my:java/>                                                                 | my:java: missing required attribute "value"
            <my:cmp/>                                                                  | my:cmp: unknown tag, did you mean "comp"?
            <my:include/>                                                              | my:include: unknown tag
            <x:comp xmlns:x="http://example.com/my"><f:facet name="header"/></x:comp>  | my:comp: missing required attribute "value"
            <x:comp xmlns:x="http://java.sun.com/jsf/composite/my" value=""/>          | my:comp: missing required facet "header"
            <x:nested xmlns:x="jakarta.faces.composite/my/sub"/>                       | my/sub:nested: missing required attribute "value"
            """)
    void findings(String page, String message) throws IOException {
        assertEquals(List.of(message), check(page).stream().map(Finding::message).toList());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "<my:comp id='a' rendered='true' binding='#{a.b}' value='#{a.b}' size='2'><f:facet name='header'/></my:comp>",
        // only used by the implementation
        "<my:comp value='a' styleClass='b' title='c'><f:facet name='header'/><f:facet name='content'/><f:facet name='extra'/></my:comp>",
        "<my:comp><f:attribute name='value' value='a'/><f:facet name='header'/></my:comp>",
        "<my:comp value='a'><f:facet name='header'/><f:ajax event='select'/></my:comp>",
        // the facet may be set by the other page
        "<my:comp value='a'><ui:include src='b.xhtml'/></my:comp>",
        // the attributes may be read by a class
        "<my:java value='a' foo='b'><f:facet name='foo'/></my:java>",
        "<my:dynamic foo='a'/>",
        "<my:attributes title='a'/>",
        // the attribute may be used by the other page
        "<my:including foo='a'/>",
        // the facet is passed on
        "<my:comp value='a'><cc:insertFacet name='header'/></my:comp>",
        "<my:comp value='a'><ui:composition><f:facet name='header'/></ui:composition></my:comp>",
        // a tag of the taglib itself
        "<x:other xmlns:x='http://example.com/mixed' foo='a'/>",
        "<x:comp xmlns:x='jakarta.faces.composite/versioned'><f:facet name='header'/></x:comp>",
        "<other:foo xmlns:other='jakarta.faces.composite/other'/>"
    })
    void valid(String page) throws IOException {
        assertEquals(List.of(), check(page));
    }

    @Test
    void firstOneWins() throws IOException {
        Path other = Files.createDirectories(root.resolve("other/META-INF/resources/my"));
        Files.writeString(other.resolve("java.xhtml"), composite("<cc:interface/>"));
        Files.writeString(other.resolve("added.xhtml"), composite("<cc:interface/>"));
        taglibs.add(root.resolve("other").toFile());
        assertEquals(1, check("<my:java/><my:added/>").size());
    }

    private List<Finding> check(String page) throws IOException {
        String content = "<html xmlns:f='jakarta.faces.core' xmlns:cc='jakarta.faces.composite' xmlns:my='jakarta.faces.composite/my'"
                + " xmlns:ui='jakarta.faces.facelets'>" + page + "</html>";
        return new TagPageChecker(taglibs, name -> true, "a.xhtml", content.getBytes(StandardCharsets.UTF_8)).check();
    }

    private static String composite(String content) {
        return "<html xmlns:cc='jakarta.faces.composite'>" + content + "</html>";
    }

    private void write(String path, String content) throws IOException {
        Path file = root.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }
}
