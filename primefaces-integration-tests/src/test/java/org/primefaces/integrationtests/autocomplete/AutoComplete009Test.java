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
import org.primefaces.selenium.PrimeExpectedConditions;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.AutoComplete;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.ui.ExpectedConditions;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AutoComplete009Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("AutoComplete: GitHub #15304 forceSelection is not bypassed by typing while a submit is queued")
    void forceSelectionTypingWhileSubmitQueued(Page page) {
        // Arrange - type an invalid value and let the slow search start
        page.autoComplete.getInput().sendKeys("xyz");
        PrimeSelenium.waitGui().until(ExpectedConditions.not(PrimeExpectedConditions.ajaxQueueEmpty()));

        // Act - submit (queued behind the search) and type again before it is sent
        page.button.clickUnguarded();
        // look the input up again, the queued requests may re-render it, even between the lookup and the typing
        PrimeSelenium.waitGui().ignoring(StaleElementReferenceException.class).until(driver -> {
            driver.findElement(By.id("form:autocomplete_input")).sendKeys("x");
            return true;
        });
        waitForQueue(page.autoComplete);

        // Assert - no invalid value reached the model
        assertEquals("[]", page.submittedValues.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("AutoComplete: GitHub #15304 forceSelection still submits a selected item")
    void forceSelectionSubmitsSelectedItem(Page page) {
        // Arrange
        page.autoComplete.setValueWithoutTab("b");
        PrimeSelenium.waitAjax().until(PrimeExpectedConditions.visibleAndAnimationComplete(page.autoComplete.getPanel()));
        page.autoComplete.getItemElements().get(0).click();

        // Act
        page.button.click();
        waitForQueue(page.autoComplete);

        // Assert
        assertEquals("[B]", page.submittedValues.getText());
        assertEquals("B", page.autoComplete.getInput().getAttribute("value"));
        assertNoJavascriptErrors();
    }

    private void waitForQueue(AutoComplete autoComplete) {
        // no search timer pending (it would send another request) and the slow completeMethod finished
        PrimeSelenium.waitAjax().until(ExpectedConditions.and(
                PrimeExpectedConditions.script("return !" + autoComplete.getClientComponentScript() + ".timeout;"),
                PrimeExpectedConditions.ajaxQueueEmpty()));
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:autocomplete")
        AutoComplete autoComplete;

        @FindBy(id = "form:button")
        CommandButton button;

        @FindBy(id = "form:submittedValues")
        WebElement submittedValues;

        @Override
        public String getLocation() {
            return "autocomplete/autoComplete009.xhtml";
        }
    }
}
