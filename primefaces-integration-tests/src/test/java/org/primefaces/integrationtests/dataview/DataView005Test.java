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
package org.primefaces.integrationtests.dataview;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.DataView;
import org.primefaces.selenium.component.Messages;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Lazy model is serialized on each postback, so the loaded page is gone and must be reloaded.
 */
class DataView005Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("DataView: lazy + serialized model - command in row")
    void commandInRow(Page page) {
        // Arrange
        page.list.selectPage(2);

        // Act
        PrimeSelenium.createFragment(CommandButton.class, page.list.getRowsWebElement().get(1), By.tagName("button")).click();

        // Assert
        assertEquals("Selected", page.messages.getMessage(0).getSummary());
        assertEquals("7: Language 7", page.messages.getMessage(0).getDetail());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("DataView: lazy + serialized model - input in row")
    void inputInRow(Page page) {
        // Arrange
        page.list.selectPage(2);
        WebElement input = page.list.getRowsWebElement().get(2).findElement(By.tagName("input"));

        // Act
        input.clear();
        input.sendKeys("abc");
        page.btnSubmit.click();

        // Assert
        assertEquals("Submitted", page.messages.getMessage(0).getSummary());
        List<WebElement> rows = page.list.getRowsWebElement();
        assertEquals("8: abc", rows.get(2).findElement(By.className("label")).getText());
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:msgs")
        Messages messages;

        @FindBy(id = "form:list")
        DataView list;

        @FindBy(id = "form:btnSubmit")
        CommandButton btnSubmit;

        @Override
        public String getLocation() {
            return "dataview/dataView005.xhtml";
        }
    }
}
