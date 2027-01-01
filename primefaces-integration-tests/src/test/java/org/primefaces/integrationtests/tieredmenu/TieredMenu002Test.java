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

class TieredMenu002Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("TieredMenu: hover, select menuitems on all levels")
    void hover(Page page) {
        assertTrue(page.menu.isAutoDisplay());
        assertSelect(page, page.menu);
    }

    @Test
    @Order(2)
    @DisplayName("TieredMenu: hover with autoDisplay=false, the first submenu has to be clicked")
    void hoverWithoutAutoDisplay(Page page) {
        assertFalse(page.menuNoAutoDisplay.isAutoDisplay());
        assertSelect(page, page.menuNoAutoDisplay);
    }

    @Test
    @Order(3)
    @DisplayName("TieredMenu: hover the same submenu again after a page reload")
    void hoverAfterReload(Page page) {
        // Arrange
        page.menu.selectMenuitemByValue("Main A");

        // Act
        page.goTo();
        WebElement mainA = page.menu.selectMenuitemByValue("Main A");

        // Assert
        assertTrue(page.menu.isSubmenuOpen(mainA));
        assertConfiguration(page.menu.getClientConfiguration());
    }

    private void assertSelect(Page page, TieredMenu menu) {
        // Act
        WebElement mainA = menu.selectMenuitemByValue("Main A");
        WebElement mainB = menu.selectMenuitemByValue("Main B");

        // Assert
        assertFalse(menu.isSubmenuOpen(mainA));
        assertTrue(menu.isSubmenuOpen(mainB));

        // Act
        menu.selectMenuitemByValue(mainB, "Sub B-2");

        // Assert
        assertEquals("Sub B-2", page.messages.getMessage(0).getSummary());

        // Act
        mainA = menu.selectMenuitemByValue("Main A");
        WebElement subA1 = menu.selectMenuitemByValue(mainA, "Sub A-1");
        menu.selectMenuitemByValue(subA1, "Detail A-1-II");

        // Assert
        assertEquals("Detail A-1-II", page.messages.getMessage(0).getSummary());

        // Act
        menu.selectMenuitemByValue("Main C");

        // Assert
        assertEquals("Main C", page.messages.getMessage(0).getSummary());
        assertConfiguration(menu.getClientConfiguration());
    }

    private void assertConfiguration(JSONObject cfg) {
        assertNoJavascriptErrors();
        System.out.println("TieredMenu Config = " + cfg);
        assertEquals("hover", cfg.getString("toggleEvent"));
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:msgs")
        Messages messages;

        @FindBy(id = "form:menu")
        TieredMenu menu;

        @FindBy(id = "form:menuNoAutoDisplay")
        TieredMenu menuNoAutoDisplay;

        @Override
        public String getLocation() {
            return "tieredmenu/tieredMenu002.xhtml";
        }
    }
}
