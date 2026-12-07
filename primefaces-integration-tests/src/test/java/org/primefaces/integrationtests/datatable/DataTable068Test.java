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

import org.primefaces.selenium.AbstractPrimePageTest;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.DataTable;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DataTable068Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("DataTable: GitHub #9990 filterValue binding is read again when the model behind it changes")
    void filterValuePerModel() {
        // Arrange
        goTo("datatable/dataTable068.xhtml");
        assertTable(List.of("Java", "Kotlin", "Python", "Ruby"), "");

        // Act + Assert - filter asset 1, the setter of the binding gets the value
        dataTable().filterAtOnce("Name", "Java");
        assertTable(List.of("Java"), "Java");
        assertEquals("Java|Rust", element("form:filters").getText());

        // switch to asset 2 without processing the table, its own filter is applied
        button("form:asset2").click();
        assertTable(List.of("Rust"), "Rust");

        // clear the filter of asset 2
        dataTable().filterAtOnce("Name", "");
        assertTable(List.of("Go", "Rust", "Scala", "Swift"), "");
        assertEquals("Java|", element("form:filters").getText());

        // back to asset 1, its filter is restored
        button("form:asset1").click();
        assertTable(List.of("Java"), "Java");

        // and asset 2 is still unfiltered
        button("form:asset2").click();
        assertTable(List.of("Go", "Rust", "Scala", "Swift"), "");

        assertNoJavascriptErrors();
    }

    private void assertTable(List<String> expectedRows, String expectedFilter) {
        DataTable dataTable = dataTable();
        List<String> rows = dataTable.getRows().stream()
                .map(row -> row.getCellTexts().get(0))
                .collect(Collectors.toList());
        assertEquals(expectedRows, rows);
        assertEquals(expectedFilter, dataTable.getHeader().getCell("Name").orElseThrow().getColumnFilter().getAttribute("value"));
    }

    private DataTable dataTable() {
        return PrimeSelenium.createFragment(DataTable.class, By.id("form:datatable"));
    }

    // the fragment waits until the button is enabled again: it stays disabled for PrimeFaces.ajax.minLoadAnimation (500ms)
    // after its request started, longer than the guarded AJAX takes
    private CommandButton button(String id) {
        return PrimeSelenium.createFragment(CommandButton.class, By.id(id));
    }

    private WebElement element(String id) {
        return getWebDriver().findElement(By.id(id));
    }
}
