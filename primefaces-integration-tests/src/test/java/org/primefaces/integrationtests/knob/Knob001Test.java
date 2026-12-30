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
package org.primefaces.integrationtests.knob;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.AbstractPrimePageTest;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

public class Knob001Test extends AbstractPrimePageTest {

    @Test
    @DisplayName("Knob: value is only updated when not disabled, even if the hidden input is manipulated")
    public void submit(Page page) {
        // Arrange
        setHiddenInput("form:knob_hidden", 30);
        setHiddenInput("form:knobDisabled_hidden", 40);

        // Act
        page.button.click();

        // Assert
        Assertions.assertEquals("30", page.value.getText());
        Assertions.assertEquals("20", page.disabledValue.getText());
        assertNoJavascriptErrors();
    }

    /** The hidden input of a disabled knob is disabled too, so it must be enabled to be submitted at all. */
    private void setHiddenInput(String id, int value) {
        PrimeSelenium.executeScript("var input = document.getElementById('" + id + "'); input.disabled = false; input.value = '" + value + "';");
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:value")
        WebElement value;

        @FindBy(id = "form:disabledValue")
        WebElement disabledValue;

        @FindBy(id = "form:button")
        CommandButton button;

        @Override
        public String getLocation() {
            return "knob/knob001.xhtml";
        }
    }
}
