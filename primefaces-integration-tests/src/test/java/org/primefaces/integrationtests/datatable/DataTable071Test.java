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
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.DataTable;
import org.primefaces.selenium.component.model.datatable.Row;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.ui.Select;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * GitHub #13119: a column with field gets the filter for its type, a select for boolean and enum, a date input for
 * LocalDate.
 */
@Tag("DataTable-filter")
@Tag("DataTable-lazy")
class DataTable071Test extends AbstractDataTableTest {

    @Test
    @Order(1)
    @DisplayName("DataTable: GitHub #13119 boolean column gets All / Yes / No, its cells Yes / No")
    void booleanFilter(Page page) {
        assertBooleanFilter(page.languages, page.languagesSelectable);
    }

    @Test
    @Order(2)
    @DisplayName("DataTable: GitHub #13119 boolean column of a LazyDataModel gets a Boolean filter value")
    void booleanFilterLazy(Page page) {
        assertBooleanFilter(page.lazy, page.lazySelectable);
    }

    private void assertBooleanFilter(DataTable dataTable, WebElement filter) {
        // Arrange
        assertEquals(List.of("All", "Yes", "No"), options(filter));
        assertEquals(List.of("Yes", "No", "Yes", "No", "Yes"), column(dataTable, 2));

        // Act
        select(filter, "true");

        // Assert
        assertEquals(List.of("Java", "JavaScript", "Python"), column(dataTable, 0));

        // Act
        select(filter, "false");

        // Assert
        assertEquals(List.of("C#", "TypeScript"), column(dataTable, 0));

        // Act
        select(filter, "");

        // Assert
        assertEquals(5, dataTable.getRows().size());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("DataTable: GitHub #13119 enum column gets All and its constants, clearFilters resets it")
    void enumFilter(Page page) {
        // Arrange
        assertEquals(List.of("All", "COMPILED", "INTERPRETED"), options(page.languagesType));

        // Act
        select(page.languagesType, "INTERPRETED");

        // Assert
        assertEquals(List.of("JavaScript", "TypeScript", "Python"), column(page.languages, 0));
        assertEquals("INTERPRETED", new Select(page.languagesType).getFirstSelectedOption().getText());

        // Act
        page.languages.clearFilters();

        // Assert
        assertEquals(5, page.languages.getRows().size());
        assertEquals("All", new Select(page.languagesType).getFirstSelectedOption().getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(4)
    @DisplayName("DataTable: GitHub #13119 LocalDate column gets a date input")
    void localDateFilter(Page page) {
        // Arrange
        assertEquals("date", page.employeesBirthDate.getAttribute("type"));

        // Act
        select(page.employeesBirthDate, "1980-05-01");

        // Assert
        assertEquals(List.of("Susan"), column(page.employees, 0));
        assertEquals("1980-05-01", page.employeesBirthDate.getAttribute("value"));

        // Act
        select(page.employeesBirthDate, "");

        // Assert
        assertEquals(8, page.employees.getRows().size());
        assertNoJavascriptErrors();
    }

    /**
     * Sets the value of a select or date input like the user does, the change event filters the table.
     */
    private static void select(WebElement filter, String value) {
        PrimeSelenium.guardAjax("arguments[0].value = arguments[1]; arguments[0].dispatchEvent(new Event('change', {bubbles: true}));",
                filter, value);
    }

    private static List<String> options(WebElement select) {
        return new Select(select).getOptions().stream().map(WebElement::getText).collect(Collectors.toList());
    }

    private static List<String> column(DataTable dataTable, int index) {
        return dataTable.getRows().stream().map(Row::getCells).map(cells -> cells.get(index).getText()).collect(Collectors.toList());
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:languages")
        DataTable languages;

        @FindBy(id = "form:languages:type:filter")
        WebElement languagesType;

        @FindBy(id = "form:languages:selectable:filter")
        WebElement languagesSelectable;

        @FindBy(id = "form:lazy")
        DataTable lazy;

        @FindBy(id = "form:lazy:selectable:filter")
        WebElement lazySelectable;

        @FindBy(id = "form:employees")
        DataTable employees;

        @FindBy(id = "form:employees:birthDate:filter")
        WebElement employeesBirthDate;

        @Override
        public String getLocation() {
            return "datatable/dataTable071.xhtml";
        }
    }
}
