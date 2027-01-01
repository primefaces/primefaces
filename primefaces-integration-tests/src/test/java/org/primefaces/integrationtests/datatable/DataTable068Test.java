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
package org.primefaces.integrationtests.datatable;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.DataTable;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DataTable068Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("DataTable: GitHub #9990 filterValue binding is read again when the model behind it changes")
    void filterValuePerModel(Page page) {
        // Arrange
        assertTable(page, List.of("Java", "Kotlin", "Python", "Ruby"), "");

        // Act + Assert - filter asset 1, the setter of the binding gets the value
        page.dataTable.filterAtOnce("Name", "Java");
        assertTable(page, List.of("Java"), "Java");
        assertEquals("Java|Rust", page.filters.getText());

        // switch to asset 2 without processing the table, its own filter is applied
        page.asset2.click();
        assertTable(page, List.of("Rust"), "Rust");

        // clear the filter of asset 2
        page.dataTable.filterAtOnce("Name", "");
        assertTable(page, List.of("Go", "Rust", "Scala", "Swift"), "");
        assertEquals("Java|", page.filters.getText());

        // back to asset 1, its filter is restored
        page.asset1.click();
        assertTable(page, List.of("Java"), "Java");

        // and asset 2 is still unfiltered
        page.asset2.click();
        assertTable(page, List.of("Go", "Rust", "Scala", "Swift"), "");

        assertNoJavascriptErrors();
    }

    private void assertTable(Page page, List<String> expectedRows, String expectedFilter) {
        DataTable dataTable = page.dataTable;
        List<String> rows = dataTable.getRows().stream()
                .map(row -> row.getCellTexts().get(0))
                .collect(Collectors.toList());
        assertEquals(expectedRows, rows);
        assertEquals(expectedFilter, dataTable.getHeader().getCell("Name").orElseThrow().getColumnFilter().getAttribute("value"));
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:datatable")
        DataTable dataTable;

        // the CommandButton fragment waits until the button is enabled again: it stays disabled for
        // PrimeFaces.ajax.minLoadAnimation (500ms) after its request started, longer than the guarded AJAX takes
        @FindBy(id = "form:asset1")
        CommandButton asset1;

        @FindBy(id = "form:asset2")
        CommandButton asset2;

        @FindBy(id = "form:filters")
        WebElement filters;

        @Override
        public String getLocation() {
            return "datatable/dataTable068.xhtml";
        }
    }
}
