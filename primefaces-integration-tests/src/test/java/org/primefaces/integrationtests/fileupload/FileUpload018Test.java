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
package org.primefaces.integrationtests.fileupload;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.FileUpload;

import java.util.Arrays;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openqa.selenium.By;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Selenium SafariDriver does not support file uploads
@Tag("SafariExclude")
class FileUpload018Test extends AbstractFileUploadTest {

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void failedUploadTriggersGlobalErrorEvent(boolean global, Page page) {
        recordEvents(global, true);

        page.fileupload.setValue(locateClientSideFile("file1.csv"));
        PrimeSelenium.getWebDriver().findElement(By.cssSelector(".p-fileupload-buttonbar button.p-fileupload-upload")).click();
        waitForCompletion();

        assertEquals(global ? Arrays.asList("pfAjaxError:404:true", "pfAjaxComplete") : Arrays.asList(), events());
        assertEquals(1L, PrimeSelenium.<Long>executeScript("return window.uploadErrors;"));
    }

    @Test
    void cancelledUploadDoesNotTriggerGlobalErrorEvent(Page page) {
        recordEvents(true, false);
        PrimeSelenium.executeScript(
                "var widget = PrimeFaces.getComponentById('form:fileupload');"
                + "widget.ucfg.fail.call(widget.jq[0], null, {errorThrown: 'abort', files: []});");

        assertEquals(Arrays.asList(), events());
        assertEquals(1L, PrimeSelenium.<Long>executeScript("return window.uploadCancels;"));
    }

    @Test
    void successfulUploadDoesNotTriggerGlobalErrorEvent(Page page) {
        recordEvents(true, false);

        page.fileupload.setValue(locateClientSideFile("file1.csv"));
        page.fileupload.getAdvancedUploadButton().click();
        waitForCompletion();

        assertEquals(Arrays.asList("pfAjaxSuccess", "pfAjaxComplete"), events());
    }

    @Test
    void failedUploadRedirectsToConfiguredErrorPage(Page page) {
        recordEvents(true, true);
        PrimeSelenium.executeScript("PrimeFaces.settings.errorPages = window.originalErrorPages;");

        page.fileupload.setValue(locateClientSideFile("file1.csv"));
        PrimeSelenium.getWebDriver().findElement(By.cssSelector(".p-fileupload-buttonbar button.p-fileupload-upload")).click();

        PrimeSelenium.waitGui().until(driver -> driver.getCurrentUrl().contains("error.xhtml"));
    }

    private void recordEvents(boolean global, boolean fail) {
        PrimeSelenium.executeScript(
                "var widget = PrimeFaces.getComponentById('form:fileupload');"
                + "widget.cfg.global = arguments[0];"
                + "window.uploadEvents = [];"
                + "window.uploadErrors = 0;"
                + "window.uploadCancels = 0;"
                + "widget.cfg.onerror = function() { window.uploadErrors++; };"
                + "widget.cfg.oncancel = function() { window.uploadCancels++; };"
                + "$(document).on('pfAjaxError.uploadTest', function(e, xhr, settings, error) {"
                + "  window.uploadEvents.push('pfAjaxError:' + xhr.status + ':' + (settings === xhr.pfSettings));"
                + "});"
                + "$(document).on('pfAjaxSuccess.uploadTest pfAjaxComplete.uploadTest', function(e) {"
                + "  window.uploadEvents.push(e.type);"
                + "});"
                + "window.originalErrorPages = PrimeFaces.settings.errorPages;"
                + "PrimeFaces.settings.errorPages = {};"
                + "window.uploadDone = false;"
                + "widget.jq.on('fileuploadalways.uploadTest', function() { window.uploadDone = true; });"
                + "if (arguments[1]) {"
                + "  widget.jq.fileupload('option', 'url', 'missing-fileupload-endpoint');"
                + "}",
                global, fail);
    }

    private void waitForCompletion() {
        PrimeSelenium.waitGui().until(driver -> Boolean.TRUE.equals(PrimeSelenium.executeScript("return window.uploadDone;")));
    }

    private Object events() {
        return PrimeSelenium.executeScript("return window.uploadEvents;");
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:fileupload")
        FileUpload fileupload;

        @Override
        public String getLocation() {
            return "fileupload/fileUpload012.xhtml";
        }
    }
}
