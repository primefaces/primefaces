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
import org.primefaces.selenium.AbstractPrimePageTest;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.SplitButton;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GitHub #11307: attribute <code>firstItemAsDefault</code>.
 */
class SplitButton002Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("SplitButton: #11307 first rendered item is the default command and not part of the menu")
    void ajax(Page page) {
        // Arrange
        SplitButton button = page.ajax;
        assertEquals("First", button.getButton().getText());
        assertEquals("First title", button.getButton().getAttribute("title"));
        assertTrue(PrimeSelenium.hasCssClass(button.getButton().findElement(By.className("p-button-icon-left")), "pi-check"));

        // Act
        clickButton(button);

        // Assert
        assertEquals("first", page.invoked.getText());

        // Act
        button.selectMenuitemByValue("Second");

        // Assert
        assertEquals("second", page.invoked.getText());
        assertEquals(List.of("Second"), getMenuitems(button));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("SplitButton: #11307 loading state is shown for the request of the default item")
    void loadingState(Page page) {
        // Arrange - this listener runs after the one of the component
        PrimeSelenium.executeScript("$(document).on('pfAjaxSend', function() {"
                + "window.loading = $(document.getElementById('form:ajax_button')).hasClass('p-state-loading'); });");

        // Act
        clickButton(page.ajax);

        // Assert
        assertTrue((Boolean) PrimeSelenium.executeScript("return window.loading;"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("SplitButton: #11307 non-AJAX item")
    void nonAjax(Page page) {
        // Act
        PrimeSelenium.guardHttp(page.nonAjax.getButton()).click();

        // Assert
        assertEquals("nonAjax", page.invoked.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(4)
    @DisplayName("SplitButton: #11307 link item")
    void link(Page page) {
        // Act
        PrimeSelenium.guardHttp(page.link.getButton()).click();

        // Assert
        assertTrue(getWebDriver().getCurrentUrl().contains("splitbutton001.xhtml"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(5)
    @DisplayName("SplitButton: #11307 programmatic model")
    void model(Page page) {
        // Arrange
        SplitButton button = page.model;
        assertEquals("modelFirst", button.getButton().getText());

        // Act
        clickButton(button);

        // Assert
        assertEquals("modelFirst", page.invoked.getText());

        // Act
        button.selectMenuitemByValue("modelSecond");

        // Assert
        assertEquals("modelSecond", page.invoked.getText());
        assertEquals(List.of("modelSecond"), getMenuitems(button));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(6)
    @DisplayName("SplitButton: #11307 dynamic menu")
    void dynamic(Page page) {
        // Arrange
        SplitButton button = page.dynamic;

        // Act
        clickButton(button);

        // Assert
        assertEquals("dynamicFirst", page.invoked.getText());

        // Act
        button.selectMenuitemByValue("Second");

        // Assert
        assertEquals("dynamicSecond", page.invoked.getText());
        assertEquals(List.of("Second"), getMenuitems(button));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(7)
    @DisplayName("SplitButton: #11307 disabled first item only disables the default button")
    void disabledItem(Page page) {
        // Arrange
        SplitButton button = page.disabledItem;
        assertEquals("First", button.getButton().getText());
        assertFalse(button.getButton().isEnabled());
        assertTrue(button.getMenuButton().isEnabled());

        // Act
        button.selectMenuitemByValue("Second");

        // Assert - the button must not be enabled when the request is complete
        assertEquals("disabledSecond", page.invoked.getText());
        waitUntilLoaded(button);
        assertFalse(button.getButton().isEnabled());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(8)
    @DisplayName("SplitButton: #11307 no dropdown when there is only one item")
    void single(Page page) {
        // Arrange
        assertNull(page.single.getMenuButton());

        // Act
        clickButton(page.single);

        // Assert
        assertEquals("single", page.invoked.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(9)
    @DisplayName("SplitButton: #11307 first item in a submenu")
    void submenu(Page page) {
        // Arrange
        SplitButton button = page.submenu;
        assertNotNull(button.getMenuButton());

        // Act
        clickButton(button);

        // Assert - the submenu which is empty now is not rendered
        assertEquals("submenuFirst", page.invoked.getText());
        button.show();
        assertEquals(List.of("Second"), getMenuitems(button));
        assertEquals(1, button.getMenu().findElements(By.tagName("h3")).size());
        assertEquals(0, button.getMenu().findElements(By.className("p-divider")).size());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(10)
    @DisplayName("SplitButton: #11307 own command is used when there is no item")
    void empty(Page page) {
        // Arrange
        assertEquals("Own", page.empty.getButton().getText());
        assertNull(page.empty.getMenuButton());

        // Act
        clickButton(page.empty);

        // Assert
        assertEquals("own", page.invoked.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(11)
    @DisplayName("SplitButton: #11307 attributes of the SplitButton which are not related to the command are rendered")
    void passThruAttributes(Page page) {
        // Arrange
        WebElement button = page.ajax.getButton();

        // Assert
        assertEquals("5", button.getAttribute("tabindex"));
        assertEquals("en", button.getAttribute("lang"));
        assertEquals("First title", button.getAttribute("title"));
    }

    @Test
    @Order(12)
    @DisplayName("SplitButton: #11307 own command is not executed when the onclick of the item skips the command")
    void nativeSubmit(Page page) {
        // Act
        PrimeSelenium.guardHttp(page.nativeSubmit.getButton()).click();

        // Assert
        assertEquals("none", page.invoked.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(13)
    @DisplayName("SplitButton: #11307 menu does not start with a separator")
    void separator(Page page) {
        // Act
        page.separator.show();

        // Assert - only the one between the second and the third item is left
        assertEquals(List.of("Second", "Third"), getMenuitems(page.separator));
        assertEquals(1, page.separator.getMenu().findElements(By.className("p-divider")).size());
        assertNoJavascriptErrors();
    }

    private void clickButton(SplitButton button) {
        PrimeSelenium.guardAjax(button.getButton()).click();
        waitUntilLoaded(button);
    }

    /**
     * The loading state, in which the button is disabled, is shown longer than the request takes.
     */
    private void waitUntilLoaded(SplitButton button) {
        PrimeSelenium.waitGui().until(d -> !PrimeSelenium.hasCssClass(button.getButton(), "p-state-loading"));
    }

    private List<String> getMenuitems(SplitButton button) {
        return button.getMenu().findElements(By.className("p-menuitem-text")).stream()
                .map(e -> e.getAttribute("textContent"))
                .collect(Collectors.toList());
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:invoked")
        WebElement invoked;

        @FindBy(id = "form:ajax")
        SplitButton ajax;

        @FindBy(id = "form:nonAjax")
        SplitButton nonAjax;

        @FindBy(id = "form:link")
        SplitButton link;

        @FindBy(id = "form:model")
        SplitButton model;

        @FindBy(id = "form:dynamic")
        SplitButton dynamic;

        @FindBy(id = "form:disabledItem")
        SplitButton disabledItem;

        @FindBy(id = "form:single")
        SplitButton single;

        @FindBy(id = "form:submenu")
        SplitButton submenu;

        @FindBy(id = "form:separator")
        SplitButton separator;

        @FindBy(id = "form:nativeSubmit")
        SplitButton nativeSubmit;

        @FindBy(id = "form:empty")
        SplitButton empty;

        @Override
        public String getLocation() {
            return "splitbutton/splitbutton002.xhtml";
        }
    }
}
