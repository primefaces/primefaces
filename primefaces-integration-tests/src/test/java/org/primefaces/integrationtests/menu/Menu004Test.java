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
package org.primefaces.integrationtests.menu;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.component.Menu;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class Menu004Test extends AbstractPrimePageTest {

    private static final int VEHICLES = 0;
    private static final int CARS = 2;
    private static final int COUPE = 3;

    @BeforeEach
    void resetState(Page page) {
        clearState(page);
        page.goTo();
    }

    @AfterEach
    void clearState(Page page) {
        page.menu.clearState();
        page.collapsed.clearState();
    }

    @Test
    @Order(1)
    @DisplayName("Menu: GitHub #5623 collapsing a submenu hides all nested submenus")
    void collapseRoot(Page page) {
        // Act
        page.menu.toggleSubmenu(VEHICLES);

        // Assert
        assertVisible(page.menu, "Vehicles", "Root");
        assertEquals("none", page.divider.getCssValue("display"));

        // Act - the nested submenus keep their own state
        page.menu.toggleSubmenu(VEHICLES);

        // Assert
        assertVisible(page.menu, "Vehicles", "Trucks", "Volvo", "Cars", "Coupe", "Mercedes", "Sedan", "Other", "Root");
        assertNotEquals("none", page.divider.getCssValue("display"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("Menu: GitHub #5623 collapsing a nested submenu only hides its own children")
    void collapseNested(Page page) {
        // Act
        page.menu.toggleSubmenu(COUPE);

        // Assert
        assertVisible(page.menu, "Vehicles", "Trucks", "Volvo", "Cars", "Coupe", "Sedan", "Other", "Root");

        // Act
        page.menu.toggleSubmenu(CARS);

        // Assert
        assertVisible(page.menu, "Vehicles", "Trucks", "Volvo", "Cars", "Root");
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("Menu: GitHub #5623 the state of nested submenus is restored")
    void restoreState(Page page) {
        // Act
        page.menu.toggleSubmenu(COUPE);
        page.menu.toggleSubmenu(VEHICLES);
        page.goTo();

        // Assert
        assertVisible(page.menu, "Vehicles", "Root");

        // Act
        page.menu.toggleSubmenu(VEHICLES);

        // Assert
        assertVisible(page.menu, "Vehicles", "Trucks", "Volvo", "Cars", "Coupe", "Sedan", "Other", "Root");
        assertNoJavascriptErrors();
    }

    @Test
    @Order(4)
    @DisplayName("Menu: GitHub #5623 an expanded submenu in a collapsed one is hidden")
    void collapsedOnServer(Page page) {
        // Assert
        assertVisible(page.collapsed, "Outer");

        // Act
        page.collapsed.toggleSubmenu(0);

        // Assert
        assertVisible(page.collapsed, "Outer", "Inner", "Leaf");
        assertNoJavascriptErrors();
    }

    @Test
    @Order(5)
    @DisplayName("Menu: GitHub #5623 nested submenus are indented")
    void indentation(Page page) {
        List<WebElement> headers = page.menu.getSubmenuHeaders();

        assertEquals("0px", getIndent(headers.get(VEHICLES)));
        assertEquals("12px", getIndent(headers.get(CARS)));
        assertEquals("24px", getIndent(headers.get(COUPE)));
        assertEquals("24px", page.menu.findMenuitemByValue("Other").getCssValue("padding-left"));
        assertEquals("36px", page.menu.findMenuitemByValue("Mercedes").getCssValue("padding-left"));
    }

    @Test
    @Order(8)
    @DisplayName("Menu: GitHub #5623 items are indented below their header")
    void indentationSingleLevel(Page page) {
        assertEquals("12px", page.single.findMenuitemByValue("InToggleable").getCssValue("padding-left"));
        assertEquals("12px", page.icon.findMenuitemByValue("InIcon").getCssValue("padding-left"));
        assertEquals("12px", page.plain.findMenuitemByValue("InText").getCssValue("padding-left"));
    }

    @Test
    @Order(6)
    @DisplayName("Menu: GitHub #5623 arrow keys, Home and End skip collapsed items")
    void keyboardSkipsCollapsed(Page page) {
        // Arrange
        page.menu.toggleSubmenu(COUPE);
        page.input.click();

        // Act + Assert - Mercedes and Man are collapsed
        page.input.sendKeys(Keys.TAB);
        assertFocused(page, "form:volvo");
        press(page, Keys.ARROW_DOWN);
        assertFocused(page, "form:other");
        press(page, Keys.ARROW_UP);
        assertFocused(page, "form:volvo");
        press(page, Keys.END);
        assertFocused(page, "form:root");
        press(page, Keys.HOME);
        assertFocused(page, "form:volvo");
        assertNoJavascriptErrors();
    }

    @Test
    @Order(7)
    @DisplayName("Menu: GitHub #5623 the menu stays reachable by keyboard when its first item is collapsed")
    void tabStopIsVisible(Page page) {
        // Act
        page.menu.toggleSubmenu(VEHICLES);
        page.input.click();
        page.input.sendKeys(Keys.TAB);

        // Assert
        assertFocused(page, "form:root");

        // Act - the same with the restored state
        page.goTo();
        page.input.click();
        page.input.sendKeys(Keys.TAB);

        // Assert
        assertFocused(page, "form:root");
        assertNoJavascriptErrors();
    }

    private void press(Page page, Keys key) {
        page.getWebDriver().switchTo().activeElement().sendKeys(key);
    }

    private void assertFocused(Page page, String id) {
        assertEquals(id, page.getWebDriver().switchTo().activeElement().getDomAttribute("id"));
    }

    private String getIndent(WebElement header) {
        return header.findElement(By.tagName("h3")).getCssValue("padding-left");
    }

    private void assertVisible(Menu menu, String... labels) {
        List<String> visible = menu.findElements(By.cssSelector("li:not(.p-divider)")).stream()
                .filter(WebElement::isDisplayed)
                .map(WebElement::getText)
                .toList();
        assertEquals(List.of(labels), visible);
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:input")
        WebElement input;

        @FindBy(id = "form:menu")
        Menu menu;

        @FindBy(id = "form:collapsed")
        Menu collapsed;

        @FindBy(id = "form:single")
        Menu single;

        @FindBy(id = "form:plain")
        Menu plain;

        @FindBy(id = "form:icon")
        Menu icon;

        @FindBy(className = "nested-divider")
        WebElement divider;

        @Override
        public String getLocation() {
            return "menu/menu004.xhtml";
        }
    }
}
