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
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.*;

class Dialog010Test extends AbstractPrimePageTest {

    /**
     * Describes the focused element, following the focus into the dialog framework iframe.
     */
    private static final String FOCUSED_ELEMENT = "var el = document.activeElement;"
            + "while (el && el.tagName === 'IFRAME') { el = el.contentDocument.activeElement; }"
            + "return el ? (el.id || el.className) : null;";

    /**
     * Whether the focused element of the main document is inside a dialog, e.g. the close icon or the iframe.
     */
    private static final String FOCUS_INSIDE_DIALOG = "return !!document.activeElement.closest('.p-dialog');";

    @Test
    @Order(1)
    @DisplayName("Dialog Framework: #10394 focus the first input of the iframe, not the close icon")
    void focusFirstInput(Page page) {
        page.open.click();

        PrimeSelenium.waitGui().until(d -> "form:first".equals(PrimeSelenium.executeScript(FOCUSED_ELEMENT)));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("Dialog Framework: #10394 p:focus of the dialog page keeps the focus")
    void pFocusKeepsFocus(Page page) {
        page.openFocus.click();

        PrimeSelenium.waitGui().until(d -> "form:second".equals(PrimeSelenium.executeScript(FOCUSED_ELEMENT)));
        // the focus must not move to the first input afterwards
        PrimeSelenium.wait(500);
        assertEquals("form:second", PrimeSelenium.executeScript(FOCUSED_ELEMENT));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("Dialog Framework: #10394 dialog page without input keeps the focus inside the dialog")
    void noInputFocusInsideDialog(Page page) {
        page.openNoInput.click();

        PrimeSelenium.waitGui().until(d -> Boolean.TRUE.equals(PrimeSelenium.executeScript(FOCUS_INSIDE_DIALOG)));
        PrimeSelenium.wait(500);
        assertEquals(Boolean.TRUE, PrimeSelenium.executeScript(FOCUS_INSIDE_DIALOG));
        assertNotEquals("form:openNoInput", PrimeSelenium.executeScript(FOCUSED_ELEMENT));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(4)
    @DisplayName("Dialog Framework: iframeClass and its old name iframeStyleClass")
    void iframeClass(Page page) {
        page.open.click();
        PrimeSelenium.waitGui().until(d -> !d.findElements(By.cssSelector("iframe.my-iframe")).isEmpty());

        PrimeSelenium.goTo(page);
        page.openOldKey.click();
        PrimeSelenium.waitGui().until(d -> !d.findElements(By.cssSelector("iframe.my-iframe")).isEmpty());
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:open")
        CommandButton open;

        @FindBy(id = "form:openFocus")
        CommandButton openFocus;

        @FindBy(id = "form:openNoInput")
        CommandButton openNoInput;

        @FindBy(id = "form:openOldKey")
        CommandButton openOldKey;

        @Override
        public String getLocation() {
            return "dialog/dialog010.xhtml";
        }
    }
}
