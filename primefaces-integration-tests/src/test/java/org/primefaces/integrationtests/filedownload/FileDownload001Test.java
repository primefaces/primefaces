/*
 * The MIT License
 *
 * Copyright (c) 2009-2025 PrimeTek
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
package org.primefaces.integrationtests.filedownload;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.AbstractPrimePageTest;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.support.FindBy;

public class FileDownload001Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("FileDownload: AJAX download passes content type and name to the client")
    public void ajax(Page page) {
        // Act
        List<String> args = download(page.button);

        // Assert
        Assertions.assertEquals("text/plain; charset=UTF-8", args.get(1));
        Assertions.assertEquals("my file \u00fc.txt", args.get(2));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("FileDownload: AJAX download escapes content type, name and monitor key")
    public void ajaxSpecialChars(Page page) {
        // Act
        List<String> args = download(page.buttonSpecialChars);

        // Assert
        Assertions.assertNull(PrimeSelenium.executeScript("return window.injected;"));
        Assertions.assertEquals("text/plain');window.injected=true;('", args.get(1));
        Assertions.assertEquals("a');window.injected=true;('\\.txt", args.get(2));
        Assertions.assertTrue(args.get(3).endsWith("_k');window.injected=true;('"));
        assertNoJavascriptErrors();
    }

    /** Records the arguments of the client-side download function instead of starting a real download. */
    private List<String> download(CommandButton button) {
        PrimeSelenium.executeScript("PrimeFaces.download = function() { window.downloadArgs = Array.from(arguments); };");
        button.click();
        return PrimeSelenium.executeScript("return window.downloadArgs;");
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:button")
        CommandButton button;

        @FindBy(id = "form:buttonSpecialChars")
        CommandButton buttonSpecialChars;

        @Override
        public String getLocation() {
            return "filedownload/fileDownload001.xhtml";
        }
    }
}
