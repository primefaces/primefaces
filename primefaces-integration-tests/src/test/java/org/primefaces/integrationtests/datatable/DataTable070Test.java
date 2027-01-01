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
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.DataTable;
import org.primefaces.selenium.component.Messages;
import org.primefaces.selenium.component.model.datatable.Row;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Lazy model is serialized on each postback, so the loaded page is gone and must be reloaded.
 */
@Tag("DataTable-edit")
@Tag("DataTable-lazy")
class DataTable070Test extends AbstractDataTableTest {

    @Test
    @Order(1)
    @DisplayName("DataTable: lazy + serialized model - edit row")
    void editRow(Page page) {
        // Arrange
        DataTable dataTable = page.dataTable;
        dataTable.selectPage(2);

        // Act
        Row row = dataTable.getRow(2);
        row.startEdit();
        row.getCell(1).getEditorInput().clear();
        row.getCell(1).getEditorInput().sendKeys("abc");
        row.saveEdit();

        // Assert
        assertEquals("Edited", page.messages.getMessage(0).getSummary());
        assertEquals("13: abc", page.messages.getMessage(0).getDetail());
        assertEquals("abc", dataTable.getRow(2).getCell(1).getText());

        // Act - reload page 2 in a new request
        dataTable.selectPage(1);
        dataTable.selectPage(2);

        // Assert
        assertEquals("abc", dataTable.getRow(2).getCell(1).getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("DataTable: lazy + serialized model - command in row")
    void commandInRow(Page page) {
        // Arrange
        DataTable dataTable = page.dataTable;
        dataTable.selectPage(3);

        // Act
        PrimeSelenium.createFragment(CommandButton.class, dataTable.getCell(4, 2).getWebElement(), By.tagName("button")).click();

        // Assert
        assertEquals("Selected", page.messages.getMessage(0).getSummary());
        assertEquals("25: Language 25", page.messages.getMessage(0).getDetail());
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:msgs")
        Messages messages;

        @FindBy(id = "form:datatable")
        DataTable dataTable;

        @Override
        public String getLocation() {
            return "datatable/dataTable070.xhtml";
        }
    }
}
