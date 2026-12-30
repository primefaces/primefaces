/*
 * The MIT License
 *
 * Copyright (c) 2009-2025 PrimeTek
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
package org.primefaces.integrationtests.autocomplete;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.AbstractPrimePageTest;
import org.primefaces.selenium.component.AutoComplete;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

public class AutoComplete006Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("AutoComplete: groupBy heading is escaped in the list layout")
    public void escapedList(Page page) {
        assertEscaped(page.list);
    }

    @Test
    @Order(2)
    @DisplayName("AutoComplete: groupBy heading is escaped in the table layout")
    public void escapedTable(Page page) {
        assertEscaped(page.table);
    }

    @Test
    @Order(3)
    @DisplayName("AutoComplete: groupBy heading renders markup with escape=false")
    public void unescaped(Page page) {
        WebElement heading = searchHeading(page.unescaped);

        Assertions.assertEquals("R&D x", heading.getText());
        Assertions.assertEquals(1, heading.findElements(By.className("injected")).size());
        assertNoJavascriptErrors();
    }

    private void assertEscaped(AutoComplete autoComplete) {
        WebElement heading = searchHeading(autoComplete);

        Assertions.assertEquals("R&D <b class=\"injected\">x</b>", heading.getText());
        Assertions.assertTrue(heading.findElements(By.className("injected")).isEmpty());
        assertNoJavascriptErrors();
    }

    private WebElement searchHeading(AutoComplete autoComplete) {
        autoComplete.search("abc");
        autoComplete.wait4Panel();
        return autoComplete.getPanel().findElement(By.className("ui-autocomplete-group"));
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:list")
        AutoComplete list;

        @FindBy(id = "form:table")
        AutoComplete table;

        @FindBy(id = "form:unescaped")
        AutoComplete unescaped;

        @Override
        public String getLocation() {
            return "autocomplete/autoComplete006.xhtml";
        }
    }
}
