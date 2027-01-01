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
package org.primefaces.integrationtests.splitbutton;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.ConfirmDialog;
import org.primefaces.selenium.component.ConfirmPopup;
import org.primefaces.selenium.component.SplitButton;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GitHub #11307: the first menu item as default command with <code>p:confirm</code>.
 */
class SplitButton003Test extends AbstractPrimePageTest {

    @ParameterizedTest
    @Order(1)
    @ValueSource(strings = {"dialogAjax", "dialogNonAjax"})
    @DisplayName("SplitButton: #11307 default item with confirm dialog")
    void dialog(String id) {
        // Arrange
        Page page = PrimeSelenium.goTo(Page.class);

        // Act - answer with no
        getButton(id).click();
        assertTrue(page.dialog.isVisible());
        page.dialog.cancel();

        // Assert
        assertEquals("none", page.invoked.getText());

        // Act - answer with yes
        getButton(id).click();
        page.dialog.confirm();

        // Assert
        assertEquals(id, page.invoked.getText());
        assertNoJavascriptErrors();
    }

    @ParameterizedTest
    @Order(2)
    @ValueSource(strings = {"popupAjax", "popupNonAjax"})
    @DisplayName("SplitButton: #11307 default item with confirm popup")
    void popup(String id) {
        // Arrange
        Page page = PrimeSelenium.goTo(Page.class);

        // Act - answer with no
        getButton(id).click();
        assertTrue(page.popup.isVisible());
        page.popup.cancel();

        // Assert
        assertEquals("none", page.invoked.getText());

        // Act - answer with yes
        getButton(id).click();
        page.popup.confirm();

        // Assert
        assertEquals(id, page.invoked.getText());
        assertNoJavascriptErrors();
    }

    private WebElement getButton(String id) {
        return PrimeSelenium.createFragment(SplitButton.class, By.id("form:" + id)).getButton();
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:invoked")
        WebElement invoked;

        @FindBy(id = "form:dialog")
        ConfirmDialog dialog;

        @FindBy(id = "form:popup")
        ConfirmPopup popup;

        @Override
        public String getLocation() {
            return "splitbutton/splitbutton003.xhtml";
        }
    }
}
