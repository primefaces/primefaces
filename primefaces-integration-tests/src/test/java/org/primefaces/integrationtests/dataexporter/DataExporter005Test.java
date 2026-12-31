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
package org.primefaces.integrationtests.dataexporter;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.AbstractPrimePageTest;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.support.FindBy;

public class DataExporter005Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("DataExporter: AJAX download passes content, content type and file name to the client")
    public void ajax(Page page) {
        // Act
        List<String> args = export(page.button);

        // Assert
        assertContent(args);
        Assertions.assertEquals("my file \u00fc.csv", args.get(2));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("DataExporter: AJAX download escapes the file name")
    public void ajaxSpecialChars(Page page) {
        // Act
        List<String> args = export(page.buttonSpecialChars);

        // Assert
        Assertions.assertNull(PrimeSelenium.executeScript("return window.injected;"));
        assertContent(args);
        Assertions.assertEquals("a');window.injected=true;('\\.csv", args.get(2));
        assertNoJavascriptErrors();
    }

    private void assertContent(List<String> args) {
        String contentType = args.get(1);
        Assertions.assertTrue(contentType.startsWith("text/csv"), contentType);

        String prefix = "data:" + contentType + ";base64,";
        Assertions.assertTrue(args.get(0).startsWith(prefix), args.get(0));

        String content = new String(Base64.getDecoder().decode(args.get(0).substring(prefix.length())), StandardCharsets.UTF_8);
        Assertions.assertTrue(content.contains("\"Java\""), content);
    }

    /** Records the arguments of the client-side download function instead of starting a real download. */
    private List<String> export(CommandButton button) {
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
            return "dataexporter/dataExporter005.xhtml";
        }
    }
}
