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
package org.primefaces.integrationtests.autoupdate;

import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * GitHub #13501: autoUpdate inside of iterating components.
 */
class AutoUpdate003Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("AutoUpdate: GitHub #13501 ui:repeat - update all rows without an event")
    void global() {
        // Arrange
        open();

        // Act
        click("btnGlobal");

        // Assert
        assertTexts("global", "initial", "initial", "initial", "initial");
    }

    @Test
    @Order(2)
    @DisplayName("AutoUpdate: GitHub #13501 ui:repeat - update all rows subscribed to the event")
    void row() {
        // Arrange
        open();

        // Act
        click("btnRow");

        // Assert
        assertTexts("row", "row", "initial", "initial", "initial");
    }

    @Test
    @Order(3)
    @DisplayName("AutoUpdate: GitHub #13501 ui:repeat - disabled is evaluated per row")
    void disabled() {
        // Arrange
        open();

        // Act
        click("btnDisabled");

        // Assert
        assertNoJavascriptErrors();
        assertEquals("a-disabled", text("form:repeat:0:disabled"));
        assertEquals("b-initial", text("form:repeat:1:disabled"));
        assertEquals("c-disabled", text("form:repeat:2:disabled"));
        assertEquals("initial", text("static"));
    }

    @Test
    @Order(4)
    @DisplayName("AutoUpdate: GitHub #13501 nested ui:repeat")
    void nested() {
        // Arrange
        open();

        // Act
        click("btnNested");

        // Assert
        assertTexts("nested", "initial", "initial", "nested", "initial");
    }

    @Test
    @Order(5)
    @DisplayName("AutoUpdate: GitHub #13501 p:dataTable - update a component in all rows")
    void table() {
        // Arrange
        open();

        // Act
        click("btnTable");

        // Assert
        assertTexts("table", "initial", "initial", "initial", "table");
    }

    @Test
    @Order(6)
    @DisplayName("AutoUpdate: GitHub #13501 update the rows again after their parent was updated")
    void wrapperThenRow() {
        // Arrange
        open();

        // Act
        click("btnWrapper");

        // Assert
        assertEquals("wrapper", text("static"));
        assertRows("row", "wrapper");

        // Act
        click("btnRow");

        // Assert
        assertNoJavascriptErrors();
        assertEquals("wrapper", text("static"));
        assertRows("row", "row");
    }

    private void open() {
        goTo("autoupdate/autoUpdate003.xhtml");
        assertTexts("initial", "initial", "initial", "initial", "initial");
    }

    private void click(String id) {
        PrimeSelenium.createFragment(CommandButton.class, By.id("form:" + id)).click();
    }

    private void assertTexts(String global, String row, String disabled, String nested, String table) {
        assertNoJavascriptErrors();
        assertEquals("initial", text("static"));
        assertRows("global", global);
        assertRows("row", row);
        assertRows("disabled", disabled);
        List<String> items = Arrays.asList("a", "b", "c");
        for (int i = 0; i < items.size(); i++) {
            for (int j = 0; j < items.size(); j++) {
                assertEquals(items.get(i) + items.get(j) + "-" + nested, text("form:repeat:" + i + ":inner:" + j + ":nested"));
            }
            assertEquals(items.get(i) + "-" + table, text("form:table:" + i + ":cell"));
        }
    }

    private void assertRows(String id, String expected) {
        assertEquals("a-" + expected, text("form:repeat:0:" + id));
        assertEquals("b-" + expected, text("form:repeat:1:" + id));
        assertEquals("c-" + expected, text("form:repeat:2:" + id));
    }

    private String text(String clientId) {
        return getWebDriver().findElement(By.id(clientId)).getText();
    }
}
