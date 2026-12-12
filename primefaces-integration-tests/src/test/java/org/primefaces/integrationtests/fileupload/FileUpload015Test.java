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
package org.primefaces.integrationtests.fileupload;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.component.FileUpload;
import org.primefaces.selenium.component.Messages;

import java.io.File;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the client side validation messages of several files rendered in a p:messages.
 * p:fileUpload mode=advanced multiple=true update=msgs
 */
// Selenium SafariDriver does not support file uploads
@Tag("SafariExclude")
class FileUpload015Test extends AbstractFileUploadTest {

    @Test
    @Order(1)
    @DisplayName("FileUpload: p:messages keeps the messages of all invalid files of one selection")
    void messagesOfAllInvalidFiles(Page page) {
        // Act
        File tooLarge = locateClientSideFile("file3.csv");
        File wrongType = locateClientSideFile("file1.png");
        File valid = locateClientSideFile("file1.csv");
        page.fileupload.setValue(tooLarge, wrongType, valid);

        // Assert
        assertEquals(List.of(valid.getName()), page.fileupload.getWidgetValues());
        List<String> summaries = page.msgs.getAllSummaries();
        assertEquals(2, summaries.size(), summaries.toString());
        assertTrue(summaries.toString().contains("Invalid file size"), summaries.toString());
        assertTrue(summaries.toString().contains("Invalid file type"), summaries.toString());
        assertTrue(page.fileupload.getWidgetErrorMessages().isEmpty(), page.fileupload.getWidgetErrorMessages().toString());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("FileUpload: p:messages shows the file limit message once")
    void fileLimitMessageOnce(Page page) {
        // Act
        page.fileupload.setValue(
                locateClientSideFile("file1.csv"),
                locateClientSideFile("file2.csv"),
                locateClientSideFile("file1.pdf"),
                locateClientSideFile("file2.pdf"));

        // Assert
        assertTrue(page.fileupload.getWidgetValues().isEmpty(), page.fileupload.getWidgetValues().toString());
        List<String> summaries = page.msgs.getAllSummaries();
        assertEquals(1, summaries.size(), summaries.toString());
        assertTrue(summaries.get(0).contains("Maximum number of files exceeded"), summaries.toString());
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:msgs")
        Messages msgs;

        @FindBy(id = "form:fileupload")
        FileUpload fileupload;

        @Override
        public String getLocation() {
            return "fileupload/fileUpload015.xhtml";
        }
    }
}
