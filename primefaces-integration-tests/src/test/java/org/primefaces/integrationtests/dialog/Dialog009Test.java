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
import org.primefaces.selenium.component.CommandLink;
import org.primefaces.selenium.component.ConfirmDialog;
import org.primefaces.selenium.component.Dialog;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Dialog009Test extends AbstractPrimePageTest {

    private static final String FOCUS_IN_CONFIRM = "return !!document.activeElement"
                + " && !!document.activeElement.closest('[id=\"form:confirmDlg\"]');";

    @Test
    @Order(1)
    @DisplayName("Dialog: GitHub #15635 delayed returnFocus of a closed dialog must not steal focus from a dialog opened meanwhile")
    void focusStaysInNewDialog(Page page) {
        // Act: status dialog shows on ajax start, hides on success, the confirm dialog opens in oncomplete
        page.link.click();
        PrimeSelenium.waitGui().until(d -> page.confirmDialog.isVisible());

        // Assert: focus moved into the confirm dialog and is still there after the 100ms returnFocus delay
        assertTrue((Boolean) PrimeSelenium.executeScript(FOCUS_IN_CONFIRM), "focus in confirm dialog after opening");
        PrimeSelenium.wait(300);
        assertTrue((Boolean) PrimeSelenium.executeScript(FOCUS_IN_CONFIRM),
                    "focus in confirm dialog after returnFocus delay, but was "
                    + PrimeSelenium.executeScript("return document.activeElement.id;"));
        assertTrue(page.confirmDialog.isVisible());
        assertFalse(page.statusDialog.isVisible());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("Dialog: GitHub #15635 focus still returns to the caller when no other dialog opens")
    void focusReturnsToCaller(Page page) {
        // Act
        page.save.click();
        PrimeSelenium.waitGui().until(d -> !page.statusDialog.isVisible());
        PrimeSelenium.wait(300);

        // Assert
        assertEquals("form:save", PrimeSelenium.executeScript("return document.activeElement.id;"));
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:link")
        CommandLink link;

        @FindBy(id = "form:confirmDlg")
        ConfirmDialog confirmDialog;

        @FindBy(id = "form:save")
        CommandLink save;

        @FindBy(id = "statusDlg")
        Dialog statusDialog;

        @Override
        public String getLocation() {
            return "dialog/dialog009.xhtml";
        }
    }
}
