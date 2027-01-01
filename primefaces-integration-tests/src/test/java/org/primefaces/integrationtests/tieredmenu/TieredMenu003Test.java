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
package org.primefaces.integrationtests.tieredmenu;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeExpectedConditions;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.Messages;
import org.primefaces.selenium.component.TieredMenu;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import org.json.JSONObject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TieredMenu003Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("TieredMenu: overlay, show and hide")
    void showAndHide(Page page) {
        // Arrange
        TieredMenu menu = page.menu;
        assertFalse(menu.isDisplayed());

        // Act
        menu.show();

        // Assert
        assertTrue(menu.isDisplayed());

        // Act
        menu.hide();

        // Assert
        assertFalse(menu.isDisplayed());
        assertConfiguration(menu.getClientConfiguration());
    }

    @Test
    @Order(2)
    @DisplayName("TieredMenu: overlay, open with trigger and close by selecting a menuitem")
    void selectFromTrigger(Page page) {
        // Arrange
        TieredMenu menu = page.menu;

        // Act
        page.trigger.click();
        PrimeSelenium.waitGui().until(PrimeExpectedConditions.visibleAndAnimationComplete(menu));
        WebElement mainA = menu.selectMenuitemByValue("Main A");
        menu.selectMenuitemByValue(mainA, "Sub A-2");

        // Assert
        assertEquals("Sub A-2", page.messages.getMessage(0).getSummary());
        PrimeSelenium.waitGui().until(PrimeExpectedConditions.invisibleAndAnimationComplete(menu));
        assertConfiguration(menu.getClientConfiguration());
    }

    private void assertConfiguration(JSONObject cfg) {
        assertNoJavascriptErrors();
        System.out.println("TieredMenu Config = " + cfg);
        assertTrue(cfg.getBoolean("overlay"));
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:msgs")
        Messages messages;

        @FindBy(id = "form:trigger")
        CommandButton trigger;

        @FindBy(id = "form:menu")
        TieredMenu menu;

        @Override
        public String getLocation() {
            return "tieredmenu/tieredMenu003.xhtml";
        }
    }
}
