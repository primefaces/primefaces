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
import org.primefaces.selenium.AbstractPrimePageTest;
import org.primefaces.selenium.component.DataTable;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("DataTable-rendering")
class DataTable069Test extends AbstractPrimePageTest {

    private static final String RESIZER = "ui-column-resizer";

    @Test
    @Order(1)
    @DisplayName("DataTable: GitHub #15642 column resizing works when the container is sized after the table was rendered")
    void resizeAfterContainerSized(Page page) {
        // Arrange
        WebElement firstHeader = page.dataTable.getHeader().getCell(0).getWebElement();
        int containerWidth = page.container.getSize().getWidth();
        int before = firstHeader.getSize().getWidth();

        // Act - drag the resizer of the first column 100px to the right
        WebElement resizer = firstHeader.findElement(By.className(RESIZER));
        new Actions(page.getWebDriver()).clickAndHold(resizer).moveByOffset(50, 0).moveByOffset(50, 0).release().perform();

        // Assert - the column grows by the dragged distance and the table stays inside its container
        int after = firstHeader.getSize().getWidth();
        int growth = after - before;
        assertTrue(growth >= 80 && growth <= 120, "first column must grow by about 100px, but grew from " + before + " to " + after);
        int tableWidth = page.dataTable.findElement(By.tagName("table")).getSize().getWidth();
        assertTrue(tableWidth <= containerWidth + 1, "table (" + tableWidth + ") must fit its container (" + containerWidth + ")");
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:datatable")
        DataTable dataTable;

        @FindBy(id = "container")
        WebElement container;

        @Override
        public String getLocation() {
            return "datatable/dataTable069.xhtml";
        }
    }
}
