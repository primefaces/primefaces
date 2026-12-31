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
import org.primefaces.selenium.component.DataTable;
import org.primefaces.selenium.component.FileUpload;
import org.primefaces.selenium.component.Messages;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests p:validateFile allowExtensions (client and server) allowMediaTypes (server only) and allowEmptyFiles, GitHub #15762.
 * p:fileUpload mode=advanced multiple=true
 */
// Selenium SafariDriver does not support file uploads
@Tag("SafariExclude")
class FileUpload019Test extends AbstractFileUploadTest {

    @Test
    @Order(1)
    @DisplayName("FileUpload: allowExtensions rejects other file extensions on the client")
    void allowExtensionsClient(Page page) {
        // Act
        File valid = locateClientSideFile("file1.png");
        File invalid = locateClientSideFile("file1.pdf");
        page.fileupload.setValue(valid, invalid);

        // Assert
        assertEquals(List.of(valid.getName()), page.fileupload.getFilenames());
        assertEquals(1, page.msgs.getAllMessages().size());
        assertEquals("Invalid file type: 'file1.pdf'. Allowed types: '.png, .csv'.", page.msgs.getMessage(0).getDetail());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("FileUpload: file with allowed extension and media type is uploaded")
    void validFile(Page page) {
        // Act
        File file = locateClientSideFile("file1.png");
        page.fileupload.setValue(file);
        page.fileupload.getAdvancedUploadButton().click();
        wait4File(page.uploadedFiles, 1, file.getName());

        // Assert
        assertTrue(page.msgs.isEmpty());
        assertUploadedFiles(page.uploadedFiles, file);
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("FileUpload: allowMediaTypes is checked by the server, also if the extension is allowed")
    void allowMediaTypesServer(Page page) {
        // Act
        File file = locateClientSideFile("file1.csv");
        page.fileupload.setValue(file);
        assertTrue(page.msgs.isEmpty());
        page.fileupload.getAdvancedUploadButton().click();
        PrimeSelenium.waitGui().until(driver -> !page.msgs.isEmpty());

        // Assert
        assertEquals("Invalid file type: 'file1.csv'. Allowed types: 'image/png'.", page.msgs.getMessage(0).getDetail());
        wait4EmptyMessage(page.uploadedFiles);
        assertNoJavascriptErrors();
    }

    @Test
    @Order(4)
    @DisplayName("FileUpload: allowEmptyFiles=false rejects empty files on the client")
    void allowEmptyFiles(Page page, @TempDir Path tempDir) throws IOException {
        // Act
        File empty = Files.createFile(tempDir.resolve("empty.png")).toFile();
        page.fileupload.setValue(empty);

        // Assert
        assertTrue(page.fileupload.getFilenames().isEmpty());
        assertEquals("File 'empty.png' is empty.", page.msgs.getMessage(0).getDetail());
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:msgs")
        Messages msgs;

        @FindBy(id = "form:fileupload")
        FileUpload fileupload;

        @FindBy(id = "form:uploadedfiles")
        DataTable uploadedFiles;

        @Override
        public String getLocation() {
            return "fileupload/fileUpload019.xhtml";
        }
    }
}
