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
package org.primefaces.integrationtests.dialog;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeExpectedConditions;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;

import static org.junit.jupiter.api.Assertions.*;

/**
 * GitHub #2696: event <code>dialogClose</code> of the component that opened a dialog of the dialog framework.
 */
class Dialog011Test extends AbstractPrimePageTest {

    @ParameterizedTest
    @Order(1)
    @ValueSource(strings = {"button", "link", "item", "splitItem"})
    @DisplayName("Dialog Framework: #2696 dialogClose is fired when the close icon is clicked")
    void closeIcon(String source) {
        // Arrange
        goTo(Page.class);
        WebElement dialog = open(source);

        // Act
        closeIcon(dialog).click();

        // Assert
        assertClosed(source);
        assertLog("[dialogClose:" + source + "]");
    }

    @Test
    @Order(2)
    @DisplayName("Dialog Framework: #2696 dialogClose is fired when the dialog is closed with the escape key")
    void escape(Page page) {
        // Arrange
        WebElement dialog = open("button");

        // Act
        closeIcon(dialog).sendKeys(Keys.ESCAPE);

        // Assert
        assertClosed("button");
        assertLog("[dialogClose:button]");
    }

    @Test
    @Order(3)
    @DisplayName("Dialog Framework: #2696 dialogClose is fired when the mask is clicked")
    void dismissibleMask(Page page) {
        // Arrange
        WebElement dialog = open("button");

        // Act - the dialog element covers the viewport, its box is in the center
        new Actions(getWebDriver())
                .moveToElement(dialog, 5 - dialog.getSize().getWidth() / 2, 5 - dialog.getSize().getHeight() / 2)
                .click()
                .perform();

        // Assert
        assertClosed("button");
        assertLog("[dialogClose:button]");
    }

    @ParameterizedTest
    @Order(4)
    @ValueSource(strings = {"button", "link", "item", "splitItem"})
    @DisplayName("Dialog Framework: #2696 closeDynamic only fires dialogReturn")
    void closeDynamic(String source) {
        // Arrange
        goTo(Page.class);
        WebElement dialog = open(source);

        // Act
        switchToFrame(dialog);
        getWebDriver().findElement(By.id("form:close")).click();
        getWebDriver().switchTo().defaultContent();

        // Assert
        assertClosed(source);
        assertLog("[dialogReturn:" + source + ":value]");
    }

    @Test
    @Order(5)
    @DisplayName("Dialog Framework: #2696 dialogClose of a nested dialog is fired in the dialog that opened it")
    void nested(Page page) {
        // Arrange
        WebElement dialog = open("button");
        switchToFrame(dialog);
        getWebDriver().findElement(By.id("form:nested")).click();
        getWebDriver().switchTo().defaultContent();
        WebElement nestedDialog = waitForDialog("nested");

        // Act - close the nested dialog
        closeIcon(nestedDialog).click();

        // Assert
        assertClosed("nested");
        switchToFrame(dialog);
        assertLog("[dialogClose:nested]");
        getWebDriver().switchTo().defaultContent();
        assertEquals("", getWebDriver().findElement(By.id("form:log")).getText());

        // Act - close the outer dialog
        closeIcon(dialog).click();

        // Assert
        assertClosed("button");
        assertLog("[dialogClose:button]");
    }

    @Test
    @Order(6)
    @DisplayName("Dialog Framework: #2696 closing the dialog of a component without events")
    void withoutEvents(Page page) {
        // Arrange
        WebElement dialog = open("noEvents");

        // Act
        closeIcon(dialog).click();

        // Assert
        assertClosed("noEvents");
        assertLog("");
    }

    private WebElement open(String source) {
        getWebDriver().findElement(By.id("form:" + source)).click();
        return waitForDialog(source);
    }

    private WebElement waitForDialog(String source) {
        return PrimeSelenium.waitGui().until(ExpectedConditions.visibilityOfElementLocated(By.id("form:" + source + "_dlg")));
    }

    private WebElement closeIcon(WebElement dialog) {
        return dialog.findElement(By.className("p-dialog-titlebar-close"));
    }

    private void switchToFrame(WebElement dialog) {
        getWebDriver().switchTo().frame(dialog.findElement(By.tagName("iframe")));
    }

    private void assertClosed(String source) {
        PrimeSelenium.waitGui().until(ExpectedConditions.numberOfElementsToBe(By.id("form:" + source + "_dlg"), 0));
    }

    /**
     * Asserts the received events, after all AJAX requests are done: an additional event would be part of the log.
     */
    private void assertLog(String expected) {
        PrimeSelenium.waitGui().until(PrimeExpectedConditions.ajaxQueueEmpty());
        assertEquals(expected, getWebDriver().findElement(By.id("form:log")).getText());
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {
        @Override
        public String getLocation() {
            return "dialog/dialog011.xhtml";
        }
    }
}
