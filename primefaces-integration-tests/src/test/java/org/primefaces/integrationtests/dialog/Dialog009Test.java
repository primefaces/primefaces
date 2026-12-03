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
package org.primefaces.integrationtests.dialog;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.AbstractPrimePageTest;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.*;

class Dialog009Test extends AbstractPrimePageTest {

    /**
     * Describes the focused element, following the focus into the dialog framework iframe.
     */
    private static final String FOCUSED_ELEMENT = "var el = document.activeElement;"
            + "while (el && el.tagName === 'IFRAME') { el = el.contentDocument.activeElement; }"
            + "return el ? (el.id || el.className) : null;";

    @Test
    @Order(1)
    @DisplayName("Dialog Framework: #10394 focus the first input of the iframe, not the close icon")
    void focusFirstInput(Page page) {
        page.open.click();

        PrimeSelenium.waitGui().until(d -> "form:first".equals(PrimeSelenium.executeScript(FOCUSED_ELEMENT)));
        assertEquals("form:first", PrimeSelenium.executeScript(FOCUSED_ELEMENT));
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:open")
        CommandButton open;

        @Override
        public String getLocation() {
            return "dialog/dialog009.xhtml";
        }
    }
}
