/*
 * The MIT License
 *
 * Copyright (c) 2009-2025 PrimeTek Informatics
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
import org.primefaces.selenium.AbstractPrimePageTest;
import org.primefaces.selenium.PrimeSelenium;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.support.ui.ExpectedConditions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CoreAjax005Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("Core-AJAX: errors are handled after a file download - https://github.com/primefaces/primefaces/issues/15756")
    void errorAfterBeforeUnloadWithoutNavigation(Page page) {
        // Arrange - the browser announces a navigation but stays on the page
        clearLog();
        PrimeSelenium.executeScript("document.getElementById('form:noContent').click();");
        waitForLog("coreAjax005BeforeUnload");

        // Act
        PrimeSelenium.executeScript("document.getElementById('form:serverError').click();");

        // Assert
        waitForLog("coreAjax005Error");
    }

    @Test
    @Order(2)
    @DisplayName("Core-AJAX: request canceled by a navigation is not an error - https://github.com/primefaces/primefaces/issues/14890")
    void noErrorIfNavigationCancelsRequest(Page page) {
        // Arrange
        clearLog();

        // Act
        PrimeSelenium.executeScript("document.getElementById('form:slow').click();"
                    + "setTimeout(function() { document.getElementById('form:navigate').click(); }, 200);");

        // Assert
        assertNavigatedWithoutError();
    }

    @Test
    @Order(3)
    @DisplayName("Core-AJAX: request sent during a pending navigation and canceled by it is not an error")
    void noErrorIfPendingNavigationCancelsRequest(Page page) {
        // Arrange
        clearLog();

        // Act
        PrimeSelenium.executeScript("window.addEventListener('beforeunload', function() {"
                    + "setTimeout(function() { document.getElementById('form:slow').click(); }, 200);"
                    + "});"
                    + "document.getElementById('form:navigate').click();");

        // Assert
        assertNavigatedWithoutError();
    }

    private void assertNavigatedWithoutError() {
        PrimeSelenium.waitGui().until(ExpectedConditions.urlContains("redirected=true"));
        assertEquals("true", getLog("coreAjax005SlowStart"));
        assertEquals("true", getLog("coreAjax005PageHide"));
        assertNull(getLog("coreAjax005Error"));
    }

    /** Not in a BeforeEach, as the page is opened again for the test method, which would be logged. */
    private void clearLog() {
        PrimeSelenium.executeScript("sessionStorage.clear();");
    }

    private void waitForLog(String name) {
        PrimeSelenium.waitGui().until(d -> "true".equals(getLog(name)));
    }

    private String getLog(String name) {
        return PrimeSelenium.executeScript("return sessionStorage.getItem('" + name + "');");
    }

    public static class Page extends AbstractPrimePage {

        @Override
        public String getLocation() {
            return "core/ajax/coreAjax005.xhtml";
        }
    }
}
