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
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.FileUpload;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the client side validation messages of several files rendered in a p:growl with keepAlive.
 * p:fileUpload mode=advanced multiple=true update=growl
 */
// Selenium SafariDriver does not support file uploads
@Tag("SafariExclude")
class FileUpload017Test extends AbstractFileUploadTest {

    @Test
    @Order(1)
    @DisplayName("FileUpload: p:growl keepAlive keeps the messages of all selections, each once")
    void growlKeepAlive(Page page) {
        // Act
        page.fileupload.setValue(
                locateClientSideFile("file3.csv"),
                locateClientSideFile("file1.png"),
                locateClientSideFile("file1.csv"));

        // Assert
        assertEquals(List.of("file1.csv"), page.fileupload.getWidgetValues());
        List<String> titles = getGrowlTitles();
        assertEquals(2, titles.size(), titles.toString());
        assertTrue(titles.toString().contains("Invalid file size"), titles.toString());
        assertTrue(titles.toString().contains("Invalid file type"), titles.toString());

        // Act
        page.fileupload.setValue(locateClientSideFile("file2.png"));

        // Assert
        titles = getGrowlTitles();
        assertEquals(3, titles.size(), titles.toString());
        assertNoJavascriptErrors();
    }

    private List<String> getGrowlTitles() {
        WebElement container = getWebDriver().findElement(By.id("form:growl_container"));
        PrimeSelenium.wait(500); // messages fade in
        return container.findElements(By.className("ui-growl-title")).stream()
                .map(e -> e.getAttribute("textContent"))
                .collect(Collectors.toList());
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:fileupload")
        FileUpload fileupload;

        @Override
        public String getLocation() {
            return "fileupload/fileUpload017.xhtml";
        }
    }
}
