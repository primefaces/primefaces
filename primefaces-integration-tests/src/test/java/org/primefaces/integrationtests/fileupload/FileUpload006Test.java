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
import org.primefaces.selenium.component.DataTable;
import org.primefaces.selenium.component.FileUpload;

import java.io.File;
import java.util.List;

import org.json.JSONObject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests advanced multiple file upload.
 * p:fileUpload mode=advanced auto=false multiple=true dragDrop=false (sequential=false)
 */
// Selenium SafariDriver does not support file uploads
@Tag("SafariExclude")
class FileUpload006Test extends AbstractFileUploadTest {

    @Test
    @Order(1)
    void advancedMultipleUploadSingleFile(Page page) throws Exception {
        // Arrange
        FileUpload fileUpload = page.fileupload;
        assertEquals("", fileUpload.getValue());

        // Act
        File file = locateClientSideFile("file1.csv");
        fileUpload.setValue(file);
        assertTrue(fileUpload.getFilenames().contains(file.getName()), fileUpload.getFilenames().toString());
        fileUpload.getAdvancedUploadButton().click();
        wait4File(page.uploadedFiles, 1, file.getName());

        // Assert
        assertNoJavascriptErrors();
        assertUploadedFiles(page.uploadedFiles, file);
        assertConfiguration(fileUpload);
    }

    @Test
    @Order(2)
    void advancedMultipleUploadMultipleFiles(Page page) throws Exception {
        // Arrange
        FileUpload fileUpload = page.fileupload;
        assertEquals("", fileUpload.getValue());

        // Act
        File file1 = locateClientSideFile("file1.csv");
        File file2 = locateClientSideFile("file2.csv");
        fileUpload.setValue(file1, file2);

        assertTrue(fileUpload.getFilenames().contains(file1.getName()), fileUpload.getFilenames().toString());
        assertTrue(fileUpload.getFilenames().contains(file2.getName()), fileUpload.getFilenames().toString());
        fileUpload.getAdvancedUploadButton().click();
        wait4File(page.uploadedFiles, file1.getName());

        // Assert
        assertNoJavascriptErrors();
        assertUploadedFiles(page.uploadedFiles, file1, file2);
        assertConfiguration(fileUpload);
    }

    @Test
    @Order(3)
    void advancedMultipleUploadMultipleFilesTwice(Page page) throws Exception {
        // Arrange
        FileUpload fileUpload = page.fileupload;
        assertEquals("", fileUpload.getValue());

        // Act
        File file1 = locateClientSideFile("file1.csv");
        File file2 = locateClientSideFile("file2.csv");
        fileUpload.setValue(file1, file2);

        assertTrue(fileUpload.getFilenames().contains(file1.getName()), fileUpload.getFilenames().toString());
        assertTrue(fileUpload.getFilenames().contains(file2.getName()), fileUpload.getFilenames().toString());
        fileUpload.getAdvancedUploadButton().click();
        wait4File(page.uploadedFiles, file1.getName());

        // Assert
        assertNoJavascriptErrors();
        assertUploadedFiles(page.uploadedFiles, file1, file2);

        // Act
        File file3 = locateClientSideFile("file2.csv");
        File file4 = locateClientSideFile("file1.csv");
        fileUpload.setValue(file3, file4);

        assertTrue(fileUpload.getFilenames().contains(file3.getName()), fileUpload.getFilenames().toString());
        assertTrue(fileUpload.getFilenames().contains(file3.getName()), fileUpload.getFilenames().toString());
        fileUpload.getAdvancedUploadButton().click();
        wait4File(page.uploadedFiles, 3, ".csv"); // order is not stable

        // Assert
        assertNoJavascriptErrors();
        assertUploadedFiles(page.uploadedFiles, file1, file2, file3, file4);
        assertConfiguration(fileUpload);
    }

    @Test
    @Order(4)
    void advancedMultipleUploadCancel(Page page) {
        // Arrange
        FileUpload fileUpload = page.fileupload;
        assertEquals("", fileUpload.getValue());

        // Act
        File file1 = locateClientSideFile("file1.csv");
        File file2 = locateClientSideFile("file2.csv");
        fileUpload.setValue(file1, file2);

        assertTrue(fileUpload.getFilenames().contains(file1.getName()), fileUpload.getFilenames().toString());
        assertTrue(fileUpload.getFilenames().contains(file2.getName()), fileUpload.getFilenames().toString());
        fileUpload.getAdvancedCancelButton().click();
        assertTrue(fileUpload.getFilenames().isEmpty(), fileUpload.getFilenames().toString());

        // Assert
        assertNoJavascriptErrors();
        assertUploadedFiles(page.uploadedFiles);
        assertConfiguration(fileUpload);
    }

    @Test
    @Order(5)
    void advancedMultipleUploadFileLimit(Page page) {
        // Arrange
        FileUpload fileUpload = page.fileupload;
        assertEquals("", fileUpload.getValue());

        // Act
        File file1 = locateClientSideFile("file1.csv");
        File file2 = locateClientSideFile("file2.csv");
        File file3 = locateClientSideFile("file2.csv");
        File file4 = locateClientSideFile("file1.csv");
        fileUpload.setValue(file1, file2, file3, file4);

        assertTrue(fileUpload.getFilenames().contains(file1.getName()), fileUpload.getFilenames().toString());
        assertTrue(fileUpload.getFilenames().contains(file2.getName()), fileUpload.getFilenames().toString());
        assertTrue(fileUpload.getFilenames().contains(file3.getName()), fileUpload.getFilenames().toString());
        assertTrue(fileUpload.getFilenames().contains(file4.getName()), fileUpload.getFilenames().toString());
        fileUpload.getAdvancedUploadButton().click();
        wait4File(page.uploadedFiles, file1.getName());

        // Assert
        assertNoJavascriptErrors();
        assertUploadedFiles(page.uploadedFiles, file1, file2, file3, file4);

        // Act
        File file5 = locateClientSideFile("file1.csv");
        fileUpload.setValue(file5);
        assertTrue(fileUpload.getFilenames().isEmpty(), fileUpload.getFilenames().toString());
        // upload button is not visible
        assertTrue(fileUpload.getErrorMessages().toString().contains("Maximum number of files exceeded"),
                fileUpload.getErrorMessages().toString());

        // Assert
        assertNoJavascriptErrors();
        assertUploadedFiles(page.uploadedFiles, file1, file2, file3, file4);
        assertConfiguration(fileUpload);
    }

    @Test
    @Order(6)
    void advancedMultipleUploadSizeLimit(Page page) {
        // Arrange
        FileUpload fileUpload = page.fileupload;
        assertEquals("", fileUpload.getValue());

        // Act
        File file = locateClientSideFile("file3.csv");
        fileUpload.setValue(file);
        assertTrue(fileUpload.getFilenames().isEmpty(), fileUpload.getFilenames().toString());
        // upload button is not visible
        assertTrue(fileUpload.getErrorMessages().toString().contains("Invalid file size"), fileUpload.getErrorMessages().toString());

        // Assert
        assertNoJavascriptErrors();
        assertUploadedFiles(page.uploadedFiles);
        assertConfiguration(fileUpload);
    }

    @Test
    @Order(7)
    void advancedMultipleUploadAllowTypes(Page page) {
        // Arrange
        FileUpload fileUpload = page.fileupload;
        assertEquals("", fileUpload.getValue());

        // Act
        File file = locateClientSideFile("file1.png");
        fileUpload.setValue(file);
        assertTrue(fileUpload.getFilenames().isEmpty(), fileUpload.getFilenames().toString());
        // upload button is not visible
        assertTrue(fileUpload.getErrorMessages().toString().contains("Invalid file type"), fileUpload.getErrorMessages().toString());

        // Assert
        assertNoJavascriptErrors();
        assertUploadedFiles(page.uploadedFiles);
        assertConfiguration(fileUpload);
    }

    @Test
    @Order(8)
    @DisplayName("FileUpload: keep the validation messages of all invalid files of one selection")
    void advancedMultipleUploadKeepsAllMessages(Page page) {
        // Arrange
        FileUpload fileUpload = page.fileupload;
        assertEquals("", fileUpload.getValue());

        // Act
        File tooLarge = locateClientSideFile("file3.csv");
        File wrongType = locateClientSideFile("file1.png");
        File valid = locateClientSideFile("file1.csv");
        fileUpload.setValue(tooLarge, wrongType, valid);

        // Assert
        assertEquals(List.of(valid.getName()), fileUpload.getFilenames());
        List<String> errors = fileUpload.getErrorMessages();
        assertEquals(2, errors.size(), errors.toString());
        assertTrue(errors.toString().contains("Invalid file size"), errors.toString());
        assertTrue(errors.toString().contains("Invalid file type"), errors.toString());
        assertNoJavascriptErrors();
        assertConfiguration(fileUpload);
    }

    private void assertConfiguration(FileUpload fileUpload) {
        JSONObject cfg = fileUpload.getClientConfiguration();
        System.out.println("FileInput Config = " + cfg);
        assertFalse(cfg.has("skinSimple"));
        assertFalse(cfg.has("auto"));
        assertFalse(cfg.getBoolean("dnd"));
        assertEquals(4, Integer.parseInt(fileUpload.getInput().getAttribute("data-p-filelimit")));
        assertEquals(100, Long.parseLong(fileUpload.getInput().getAttribute("data-p-sizelimit")));
        assertEquals("/(\\.|\\/)(csv)$/", fileUpload.getInput().getAttribute("data-p-allowtypes"));
        assertNotNull(fileUpload.getInput().getAttribute("multiple"));
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:fileupload")
        FileUpload fileupload;

        @FindBy(id = "form:uploadedfiles")
        DataTable uploadedFiles;

        @Override
        public String getLocation() {
            return "fileupload/fileUpload006.xhtml";
        }
    }
}
