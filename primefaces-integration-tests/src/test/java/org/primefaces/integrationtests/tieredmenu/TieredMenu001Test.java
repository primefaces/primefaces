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
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TieredMenu001Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("TieredMenu: click, select menuitems on all levels")
    void select(Page page) {
        // Arrange
        TieredMenu menu = page.menu;

        // Act
        menu.selectMenuitemByValue("Main C");

        // Assert
        assertEquals("Main C", page.messages.getMessage(0).getSummary());

        // Act
        WebElement mainA = menu.selectMenuitemByValue("Main A");
        menu.selectMenuitemByValue(mainA, "Sub A-3");

        // Assert
        assertEquals("Sub A-3", page.messages.getMessage(0).getSummary());

        // Act
        mainA = menu.selectMenuitemByValue("Main A");
        WebElement subA1 = menu.selectMenuitemByValue(mainA, "Sub A-1");
        menu.selectMenuitemByValue(subA1, "Detail A-1-II");

        // Assert
        assertEquals("Detail A-1-II", page.messages.getMessage(0).getSummary());
        assertConfiguration(menu.getClientConfiguration());
    }

    @Test
    @Order(2)
    @DisplayName("TieredMenu: click, opening a submenu closes its sibling")
    void submenus(Page page) {
        // Arrange
        TieredMenu menu = page.menu;
        WebElement mainA = menu.findMenuitemByValue("Main A");
        WebElement mainB = menu.findMenuitemByValue("Main B");

        // Assert
        assertFalse(menu.isSubmenuOpen(mainA));
        assertThrows(NoSuchElementException.class, () -> menu.findMenuitemByValue("Sub A-2"));

        // Act - selecting an open submenu again keeps it open
        menu.selectMenuitemByValue("Main A");
        menu.selectMenuitemByValue("Main A");

        // Assert
        assertTrue(menu.isSubmenuOpen(mainA));
        assertFalse(menu.isSubmenuOpen(mainB));

        // Act
        menu.selectMenuitemByValue("Main B");

        // Assert
        assertFalse(menu.isSubmenuOpen(mainA));
        assertTrue(menu.isSubmenuOpen(mainB));
        assertConfiguration(menu.getClientConfiguration());
    }

    private void assertConfiguration(JSONObject cfg) {
        assertNoJavascriptErrors();
        System.out.println("TieredMenu Config = " + cfg);
        assertEquals("click", cfg.getString("toggleEvent"));
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:msgs")
        Messages messages;

        @FindBy(id = "form:menu")
        TieredMenu menu;

        @Override
        public String getLocation() {
            return "tieredmenu/tieredMenu001.xhtml";
        }
    }
}
