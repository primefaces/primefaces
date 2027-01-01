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
package org.primefaces.integrationtests.core.ajax;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.ui.ExpectedConditions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CoreAjax004Test extends AbstractPrimePageTest {

    @Test
    @DisplayName("Core-AJAX: executeScript runs before the redirect - https://github.com/primefaces/primefaces/issues/13289")
    void executeScriptBeforeRedirect(Page page) {
        PrimeSelenium.executeScript("sessionStorage.removeItem('coreAjax004BeforeUnload'); sessionStorage.removeItem('coreAjax004AfterUnload');");

        page.button.clickUnguarded();
        PrimeSelenium.waitGui().until(ExpectedConditions.urlContains("redirected=true"));

        assertEquals("true", PrimeSelenium.executeScript("return sessionStorage.getItem('coreAjax004BeforeUnload');"));
        // and not a second time after the redirect started
        assertNull(PrimeSelenium.executeScript("return sessionStorage.getItem('coreAjax004AfterUnload');"));
    }

    @Test
    @DisplayName("Core-AJAX: executeScript runs before oncomplete")
    void executeScriptBeforeOncomplete(Page page) {
        page.order.click();

        assertEquals("executeScript, oncomplete", page.orderOutput.getText());
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:button")
        CommandButton button;

        @FindBy(id = "form:order")
        CommandButton order;

        @FindBy(id = "order")
        WebElement orderOutput;

        @Override
        public String getLocation() {
            return "core/ajax/coreAjax004.xhtml";
        }
    }
}
