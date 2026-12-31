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
import org.primefaces.selenium.component.Messages;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests p:validateFile with h:inputFile, single and multiple, GitHub #15762.
 */
// Selenium SafariDriver does not support file uploads
@Tag("SafariExclude")
class FileUpload020Test extends AbstractFileUploadTest {

    @Test
    @Order(1)
    @DisplayName("FileUpload: h:inputFile accepts valid files")
    void validFiles(Page page) {
        // Act
        page.single.sendKeys(path("file1.png"));
        page.multiple.sendKeys(path("file1.csv") + "\n" + path("file2.csv"));
        PrimeSelenium.guardHttp(page.submit).click();

        // Assert
        assertTrue(page.msgs.isEmpty());
        assertEquals("single=file1.png;multiple=file1.csv,file2.csv", page.result.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("FileUpload: h:inputFile without a selected file is valid")
    void noFile(Page page) {
        // Act
        PrimeSelenium.guardHttp(page.submit).click();

        // Assert
        assertTrue(page.msgs.isEmpty());
        assertEquals("single=;multiple=", page.result.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("FileUpload: h:inputFile rejects invalid files on the server")
    void invalidFilesServer(Page page) {
        // Act - allowed extension with wrong content and one of two files too large
        page.single.sendKeys(path("file1.csv"));
        page.multiple.sendKeys(path("file1.csv") + "\n" + path("file3.csv"));
        PrimeSelenium.guardHttp(page.submit).click();

        // Assert
        assertEquals(2, page.msgs.getAllMessages().size());
        assertEquals("Invalid file type: 'file1.csv'. Allowed types: 'image/png'.", page.msgs.getMessage(0).getDetail());
        assertEquals("File 'file3.csv' must not be larger than 50 B.", page.msgs.getMessage(1).getDetail());
        assertEquals("", page.result.getText());
        assertNoJavascriptErrors();
    }

    private String path(String fileName) {
        return locateClientSideFile(fileName).getAbsolutePath();
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:msgs")
        Messages msgs;

        @FindBy(id = "form:single")
        WebElement single;

        @FindBy(id = "form:multiple")
        WebElement multiple;

        @FindBy(id = "form:submit")
        WebElement submit;

        @FindBy(id = "form:result")
        WebElement result;

        @Override
        public String getLocation() {
            return "fileupload/fileUpload020.xhtml";
        }
    }
}
