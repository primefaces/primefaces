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

import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.FileUpload;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openqa.selenium.By;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the handling of failed upload requests, which must be the same as for all other AJAX requests.
 */
// Selenium SafariDriver does not support file uploads
@Tag("SafariExclude")
class FileUpload018Test extends AbstractFileUploadTest {

    private static final List<String> HANDLED = List.of("onerror 500", "exceptionHandler httpError", "ajaxStatus");

    @ParameterizedTest
    @ValueSource(strings = {"advanced", "advancedNonGlobal", "simple"})
    @Order(1)
    @DisplayName("FileUpload: GitHub #15760 failed upload calls onerror, p:ajaxExceptionHandler and p:ajaxStatus, also with global=false")
    void failedUpload(String id) {
        // Arrange
        open(500, "");

        // Act
        upload(id);

        // Assert
        assertEquals(HANDLED, getLog());
    }

    @ParameterizedTest
    @ValueSource(strings = {"advanced", "simple"})
    @Order(2)
    @DisplayName("FileUpload: unauthorized upload is redirected to the Location header")
    void unauthorized(String id) {
        // Arrange
        open(401, "");

        // Act
        upload(id);

        // Assert
        assertEquals(List.of(), getLog());
        assertTrue(getWebDriver().getCurrentUrl().endsWith("#login"), getWebDriver().getCurrentUrl());
    }

    @ParameterizedTest
    @ValueSource(strings = {"advanced", "simple"})
    @Order(3)
    @DisplayName("FileUpload: upload cancelled by leaving the page is not an error")
    void leavingPage(String id) {
        // Arrange
        open(0, "window.dispatchEvent(new Event('beforeunload'));");

        // Act
        upload(id);

        // Assert
        assertEquals(List.of(), getLog());
    }

    @ParameterizedTest
    @ValueSource(strings = {"advanced", "simple"})
    @Order(4)
    @DisplayName("FileUpload: failed upload is an error when the page was not left before, e.g. after a file download")
    void notLeavingPage(String id) {
        // Arrange
        open(500, "");
        PrimeSelenium.executeScript("window.dispatchEvent(new Event('beforeunload'));");

        // Act
        upload(id);

        // Assert
        assertEquals(HANDLED, getLog());
    }

    /**
     * Opens the page and answers all AJAX requests with the given status.
     */
    private void open(int status, String onsend) {
        goTo("fileupload/fileUpload018.xhtml");
        PrimeSelenium.executeScript(
                "window.uploadLog = [];"
                + "window.uploadDone = false;"
                + "$.ajaxTransport('+*', function() {"
                + "  return {"
                + "    send: function(headers, complete) {"
                + "      setTimeout(function() {"
                + onsend
                + "        complete(" + status + ", 'error', {}, 'Location: #login');"
                + "      }, 50);"
                + "    },"
                + "    abort: function() {}"
                + "  };"
                + "});");
    }

    private void upload(String id) {
        FileUpload fileUpload = PrimeSelenium.createFragment(FileUpload.class, By.id("form:" + id));
        // the guard waits until the file is removed, which never happens when the upload failed
        fileUpload.setValue(false, locateClientSideFile("file1.csv"));
        PrimeSelenium.waitGui().until(driver -> PrimeSelenium.<Boolean>executeScript("return window.uploadDone;"));
    }

    private List<String> getLog() {
        return PrimeSelenium.executeScript("return window.uploadLog;");
    }
}
