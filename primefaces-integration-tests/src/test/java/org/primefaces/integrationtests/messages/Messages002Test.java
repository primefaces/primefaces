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
package org.primefaces.integrationtests.messages;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.Messages;
import org.primefaces.selenium.component.model.Msg;
import org.primefaces.selenium.component.model.Severity;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class Messages002Test extends AbstractPrimePageTest {
    @Test
    @DisplayName("client-side appendMessage: close icon not rendered")
    public void testNotClosable(Page page) {
        PrimeSelenium.executeScript("PF('messages').appendMessage({severity:'info', summary:'Info'});");

        assertThrows(NoSuchElementException.class, () -> page.messages.getCloseButton("info"));
    }

    @Test
    @DisplayName("client-side appendMessage: close icon rendered")
    public void testClosable(Page page) {
        PrimeSelenium.executeScript("PF('messagesClosable').appendMessage({severity:'info', summary:'Info'});");

        assertDisplayed(page.messagesClosable.getCloseButton("info"));
    }

    @Test
    @DisplayName("client-side appendMessage: each message only shows in the box of its own severity; GitHub #15080")
    public void testMultipleSeverities(Page page) {
        PrimeSelenium.executeScript("PF('messages').appendMessage({severity:'error', summary:'Error'});"
                    + "PF('messages').appendMessage({severity:'warn', summary:'Warn 1'});"
                    + "PF('messages').appendMessage({severity:'warn', summary:'Warn 2'});"
                    + "PF('messages').appendMessage({severity:'info', summary:'Info'});");

        assertEquals(Arrays.asList("Error"), summariesOf(page.messages, Severity.ERROR));
        assertEquals(Arrays.asList("Warn 1", "Warn 2"), summariesOf(page.messages, Severity.WARN));
        assertEquals(Arrays.asList("Info"), summariesOf(page.messages, Severity.INFO));
    }

    @Test
    @DisplayName("client-side appendMessage: respects escape")
    public void testEscape(Page page) {
        // entities are part of some locales
        String msg = "{severity:'error', summary:'<b>x</b> &#39;y&#39;', detail:'<b>z</b>'}";
        PrimeSelenium.executeScript("PF('messages').appendMessage(" + msg + "); PF('messagesNoEscape').appendMessage(" + msg + ");");

        assertEquals("<b>x</b> 'y'", page.messages.findElement(By.className("p-messages-error-summary")).getText());
        assertEquals(0, page.messages.findElements(By.tagName("b")).size());
        assertEquals("x 'y'", page.messagesNoEscape.findElement(By.className("p-messages-error-summary")).getText());
        assertEquals(2, page.messagesNoEscape.findElements(By.tagName("b")).size());
    }

    private static List<String> summariesOf(Messages messages, Severity severity) {
        return messages.getMessagesBySeverity(severity).stream()
                    .map(Msg::getSummary)
                    .collect(Collectors.toList());
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:messages")
        Messages messages;

        @FindBy(id = "form:messagesClosable")
        Messages messagesClosable;

        @FindBy(id = "form:messagesNoEscape")
        Messages messagesNoEscape;

        @Override
        public String getLocation() {
            return "messages/messages002.xhtml";
        }
    }
}
