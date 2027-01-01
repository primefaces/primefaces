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
package org.primefaces.integrationtests.autocomplete;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.AutoComplete;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.Messages;
import org.primefaces.selenium.component.base.ComponentUtils;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import org.json.JSONObject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.*;

class AutoComplete012Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("AutoComplete: GitHub #15689 pending debounced search must be cancelled on blur and not wipe auto updated messages")
    void debouncedSearchCancelledOnBlur(Page page) {
        // Arrange
        AutoComplete autoComplete = page.autoComplete;
        Messages messages = page.messages;
        WebElement input = autoComplete.getInput();

        // Act - type and click the button within the queryDelay (1000ms, see xhtml), so that the click
        // blurs the input while the debounced search is still pending. Without the fix the obsolete search
        // fires after the button request was sent - even within the guard of the click - and its response
        // re-renders the auto updated messages without the message of the button request, so one of the
        // two assertions below fails.
        input.clear();
        ComponentUtils.sendKeys(input, "x");
        page.button.click();

        // Assert - part 1: the message of the button action shows up
        assertFalse(messages.isEmpty());
        assertEquals("Submitted", messages.getMessage(0).getSummary());

        // Act - wait until the debounced search would long have fired and its response would have been
        // processed (queryDelay plus ample response time); this wait is unavoidable because the test
        // verifies that a timed event does not happen
        PrimeSelenium.wait(2000);

        // Assert - part 2: the message must not have been wiped by the obsolete search response
        assertFalse(messages.isEmpty());
        assertEquals("Submitted", messages.getMessage(0).getSummary());
        assertConfiguration(autoComplete.getClientConfiguration());
    }

    private void assertConfiguration(JSONObject cfg) {
        assertNoJavascriptErrors();
        System.out.println("AutoComplete Config = " + cfg);
        assertTrue(cfg.has("appendTo"));
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:autocomplete")
        AutoComplete autoComplete;

        @FindBy(id = "form:msgs")
        Messages messages;

        @FindBy(id = "form:button")
        CommandButton button;

        @Override
        public String getLocation() {
            return "autocomplete/autoComplete012.xhtml";
        }
    }
}
