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
package org.primefaces.integrationtests.hotkey;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.AbstractPrimePageTest;
import org.primefaces.selenium.PrimeSelenium;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

public class Hotkey001Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("Hotkey: action is invoked")
    public void enabled(Page page) {
        // Act
        sendRequest("form:hotkey");

        // Assert
        Assertions.assertEquals("1", page.count.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("Hotkey: action is not invoked when disabled, even if the request is sent manually")
    public void disabled(Page page) {
        // Act
        sendRequest("form:hotkeyDisabled");

        // Assert
        Assertions.assertEquals("0", page.count.getText());
        assertNoJavascriptErrors();
    }

    /** Sends the same request as the hotkey, a disabled hotkey does not bind the key at all. */
    private void sendRequest(String clientId) {
        PrimeSelenium.executeScript(true, "PrimeFaces.ab({s:'" + clientId + "',f:'form',p:'" + clientId + "',u:'form:count'});");
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:count")
        WebElement count;

        @Override
        public String getLocation() {
            return "hotkey/hotkey001.xhtml";
        }
    }
}
