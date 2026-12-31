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
package org.primefaces.integrationtests.orderlist;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.AbstractPrimePageTest;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

public class OrderList002Test extends AbstractPrimePageTest {

    @Test
    @DisplayName("OrderList: values are only updated when not disabled, even if the hidden select is manipulated")
    public void submit(Page page) {
        // Arrange
        setHiddenSelect("form:orderList_values");
        setHiddenSelect("form:orderListDisabled_values");

        // Act
        page.button.click();

        // Assert
        Assertions.assertEquals("[C, X]", page.values.getText());
        Assertions.assertEquals("[A, B, C]", page.disabledValues.getText());
        assertNoJavascriptErrors();
    }

    private void setHiddenSelect(String id) {
        PrimeSelenium.executeScript("var select = document.getElementById('" + id + "'); select.options.length = 0;"
                + "select.add(new Option('C', 'C', true, true)); select.add(new Option('X', 'X', true, true));");
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:values")
        WebElement values;

        @FindBy(id = "form:disabledValues")
        WebElement disabledValues;

        @FindBy(id = "form:button")
        CommandButton button;

        @Override
        public String getLocation() {
            return "orderlist/orderList002.xhtml";
        }
    }
}
