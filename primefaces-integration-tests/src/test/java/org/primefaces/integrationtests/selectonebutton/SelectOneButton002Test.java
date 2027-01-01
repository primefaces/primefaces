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
package org.primefaces.integrationtests.selectonebutton;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.SelectOneButton;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SelectOneButton002Test extends AbstractPrimePageTest {

    private static final String SEPARATED_CLASS = "p-selectbutton-separated";

    @Test
    @Order(1)
    @DisplayName("SelectOneButton: layout separated renders individual buttons with a gap, the default layout stays joined")
    void separatedLayout(Page page) {
        // Arrange
        List<WebElement> separated = page.separated.getOptions();
        List<WebElement> grouped = page.grouped.getOptions();

        // Assert
        assertTrue(PrimeSelenium.hasCssClass(page.separated, SEPARATED_CLASS));
        assertTrue(separated.get(1).getRect().getX() > right(separated.get(0)) + 1);
        for (WebElement option : separated) {
            assertEquals("1px", PrimeSelenium.getComputedStyle(option, "border-left-width"));
            assertNotEquals("0px", PrimeSelenium.getComputedStyle(option, "border-top-left-radius"));
            assertNotEquals("0px", PrimeSelenium.getComputedStyle(option, "border-bottom-right-radius"));
        }

        assertFalse(PrimeSelenium.hasCssClass(page.grouped, SEPARATED_CLASS));
        assertTrue(grouped.get(1).getRect().getX() <= right(grouped.get(0)) + 1);
        assertEquals("0px", PrimeSelenium.getComputedStyle(grouped.get(1), "border-left-width"));
        assertEquals("0px", PrimeSelenium.getComputedStyle(grouped.get(1), "border-top-left-radius"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("SelectOneButton: layout separated selects and submits, layout and selection survive the update")
    void select(Page page) {
        // Act
        // the wrapper's select() needs an already selected option
        page.separated.getOptions().get(1).click();
        page.submit.click();

        // Assert
        assertEquals("Option 2", page.separated.getSelectedLabel());
        assertTrue(PrimeSelenium.hasCssClass(page.separated, SEPARATED_CLASS));
        assertFalse(PrimeSelenium.hasCssClass(page.separated, "p-state-error"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("SelectOneButton: layout separated shows the invalid state on every button instead of around the group")
    void invalid(Page page) {
        // Arrange
        String validColor = PrimeSelenium.getComputedStyle(page.separated.getOptions().get(0), "border-top-color");

        // Act
        page.submit.click();

        // Assert
        assertTrue(PrimeSelenium.hasCssClass(page.separated, "p-state-error"));
        assertNotEquals("solid", PrimeSelenium.getComputedStyle(page.separated, "outline-style"));
        for (WebElement option : page.separated.getOptions()) {
            assertNotEquals(validColor, PrimeSelenium.getComputedStyle(option, "border-top-color"));
        }
        assertNoJavascriptErrors();
    }

    @Test
    @Order(4)
    @DisplayName("SelectOneButton: layout separated stacks with a gap in p-fluid on small screens")
    void fluidSmallScreen(Page page) {
        // Arrange
        WebDriver.Window window = PrimeSelenium.getWebDriver().manage().window();
        Dimension size = window.getSize();

        try {
            // Act
            window.setSize(new Dimension(600, 800));

            // Assert
            List<WebElement> options = page.fluid.getOptions();
            WebElement first = options.get(0);
            WebElement second = options.get(1);
            assertEquals(first.getRect().getX(), second.getRect().getX());
            assertTrue(second.getRect().getY() > first.getRect().getY() + first.getRect().getHeight() + 1);
            assertEquals("1px", PrimeSelenium.getComputedStyle(second, "border-top-width"));
            assertNotEquals("0px", PrimeSelenium.getComputedStyle(second, "border-top-left-radius"));
        }
        finally {
            window.setSize(size);
        }
        assertNoJavascriptErrors();
    }

    private int right(WebElement element) {
        return element.getRect().getX() + element.getRect().getWidth();
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:separated")
        SelectOneButton separated;

        @FindBy(id = "form:grouped")
        SelectOneButton grouped;

        @FindBy(id = "form:fluid")
        SelectOneButton fluid;

        @FindBy(id = "form:submit")
        CommandButton submit;

        @Override
        public String getLocation() {
            return "selectonebutton/selectOneButton002.xhtml";
        }
    }
}
