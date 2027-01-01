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
package org.primefaces.integrationtests.core;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.*;

class AttributeAlias002Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("Attribute alias: DataTable and Column, evaluated per row")
    void dataTable(Page page) {
        assertTable();
    }

    @Test
    @Order(2)
    @DisplayName("Attribute alias: inside of ui:repeat")
    void repeat(Page page) {
        assertCount(1, ".p-tag.tag-A");
        assertCount(1, ".p-tag.tag-B");
    }

    @Test
    @Order(3)
    @DisplayName("Attribute alias: attributes for parts of the component")
    void parts(Page page) {
        assertCount(1, "[id='form:tabView'] .my-title");
        assertCount(1, ".my-menu");
        assertCount(1, ".my-button");
        assertCount(1, ".my-menu .my-item");
        assertCount(1, ".my-menu .my-container");
        assertCount(1, ".my-box .my-content");
    }

    @Test
    @Order(4)
    @DisplayName("Attribute alias: kept on postback")
    void postback(Page page) {
        page.update.click();

        assertTable();
        assertCount(1, ".p-tag.tag-B");
        assertCount(1, "[id='form:tabView'] .my-title");
        assertNoJavascriptErrors();
    }

    private void assertTable() {
        assertCount(1, "[id='form:table'].my-table");
        assertCount(1, "[id='form:table'] table.my-inner-table");
        assertCount(1, "[id='form:table'] th .my-filter");
        assertCount(1, "[id='form:table'] tr.row-A td.cell-A");
        assertCount(1, "[id='form:table'] tr.row-B td.cell-B");
    }

    private void assertCount(int expected, String selector) {
        assertEquals(expected, getWebDriver().findElements(By.cssSelector(selector)).size(), selector);
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:update")
        CommandButton update;

        @Override
        public String getLocation() {
            return "core/attributeAlias002.xhtml";
        }
    }
}
