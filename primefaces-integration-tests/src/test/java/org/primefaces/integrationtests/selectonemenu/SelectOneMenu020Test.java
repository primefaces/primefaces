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
package org.primefaces.integrationtests.selectonemenu;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.OutputLabel;
import org.primefaces.selenium.component.SelectOneMenu;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SelectOneMenu020Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("SelectOneMenu: GitHub #15634 clicking the label focuses the menu without activating the native select")
    void labelClick(Page page) {
        // Arrange
        assertEquals("form:menu_input", page.label.getAttribute("for"));
        PrimeSelenium.executeScript("document.addEventListener('click', function(e) {"
                    + " var label = e.target.closest && e.target.closest('label');"
                    + " if (label && label.id === 'form:label') { window.labelClickPrevented = e.defaultPrevented; } });");

        // Act
        page.label.click();

        // Assert
        assertEquals(Boolean.TRUE, PrimeSelenium.executeScript("return window.labelClickPrevented;"),
                    "label click must not activate the hidden native select");
        assertEquals("form:menu_label", PrimeSelenium.executeScript("return document.activeElement.id;"));
        assertFalse(page.menu.getPanel().isDisplayed());
        assertTrue(page.menu.getSelectedLabel().contains("Please select"));
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:label")
        OutputLabel label;

        @FindBy(id = "form:menu")
        SelectOneMenu menu;

        @Override
        public String getLocation() {
            return "selectonemenu/selectOneMenu020.xhtml";
        }
    }
}
