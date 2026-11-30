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
import org.primefaces.selenium.component.DataTable;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("DataTable-scrolling")
@Tag("DataTable-lazy")
class DataTable067Test extends AbstractPrimePageTest {

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        "btnThis; 0; load(first=0, size=5)", "btnThis; 6; load(first=5, size=5)", "btnThis; 12; ''",
        "btnForm; 0; load(first=0, size=5)", "btnForm; 6; load(first=5, size=5)", "btnForm; 12; ''"
    })
    @Order(1)
    @DisplayName("DataTable: GitHub #13882 row action after lazy live scroll must use the data of its own row")
    void buttonActionAfterLiveScroll(String button, int rowIndex, String expectedLoads) {
        // Arrange - load 3 chunks of 5 rows, only the last one (10-14) is kept by the model
        goToAndScroll(2);

        // Act
        PrimeSelenium.guardAjax(element("form:datatable:" + rowIndex + ":" + button)).click();

        // Assert - only the chunk of the clicked row is loaded, never all scrolled rows
        assertEquals("Language " + (rowIndex + 1), element("form:selected").getText());
        assertEquals(expectedLoads, element("form:loads").getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("DataTable: GitHub #13882 menuitem action after lazy live scroll must use the data of its own row")
    void menuItemActionAfterLiveScroll() {
        // Arrange
        goToAndScroll(2);

        // Act
        element("form:datatable:0:menu_button").click();
        PrimeSelenium.guardAjax(element("form:datatable:0:item")).click();

        // Assert
        assertEquals("Language 1", element("form:selected").getText());
        assertEquals("load(first=0, size=5)", element("form:loads").getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("DataTable: GitHub #13882 consecutive row actions in different chunks after lazy live scroll")
    void consecutiveActionsInDifferentChunks() {
        // Arrange
        goToAndScroll(2);

        // Act + Assert
        PrimeSelenium.guardAjax(element("form:datatable:1:btnThis")).click();
        assertEquals("Language 2", element("form:selected").getText());

        PrimeSelenium.guardAjax(element("form:datatable:13:btnForm")).click();
        assertEquals("Language 14", element("form:selected").getText());

        PrimeSelenium.guardAjax(element("form:datatable:7:btnThis")).click();
        assertEquals("Language 8", element("form:selected").getText());

        assertEquals("load(first=0, size=5) | load(first=10, size=5) | load(first=5, size=5)", element("form:loads").getText());
        assertNoJavascriptErrors();
    }

    private void goToAndScroll(int times) {
        goTo("datatable/dataTable067.xhtml");
        for (int i = 0; i < times; i++) {
            PrimeSelenium.executeScript(true, "PF('dtComponent').loadLiveRows()");
        }
        DataTable dataTable = PrimeSelenium.createFragment(DataTable.class, By.id("form:datatable"));
        assertEquals(5 * (times + 1), dataTable.getRows().size());
        PrimeSelenium.executeScript(true, "resetLoads()");
    }

    private WebElement element(String id) {
        return getWebDriver().findElement(By.id(id));
    }
}
