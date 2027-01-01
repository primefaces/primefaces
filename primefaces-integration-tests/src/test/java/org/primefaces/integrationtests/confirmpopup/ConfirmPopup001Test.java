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
package org.primefaces.integrationtests.confirmpopup;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeExpectedConditions;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.ConfirmPopup;
import org.primefaces.selenium.component.Messages;
import org.primefaces.selenium.component.model.Msg;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import org.json.JSONObject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfirmPopup001Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("ConfirmPopup: Show the popup")
    void showComponent(Page page) {
        // Arrange
        ConfirmPopup popup = page.popup;
        assertFalse(popup.isVisible());

        // Act
        page.confirm.click();

        // Assert
        assertTrue(popup.isVisible());
        assertEquals("Are you sure you want to proceed?", popup.getMessage().getText());
        assertEquals("p-custom-icon p-confirm-popup-icon pi pi-exclamation-triangle", popup.getIcon().getAttribute("class"));
        assertConfiguration(popup.getClientConfiguration());
    }

    @Test
    @Order(2)
    @DisplayName("ConfirmPopup: Show client API method")
    void hideComponent(Page page) {
        // Arrange
        ConfirmPopup popup = page.popup;
        page.confirm.click();
        assertTrue(popup.isVisible());

        // Act
        popup.hidePopup();

        // Assert
        assertFalse(popup.isVisible());
        assertConfiguration(popup.getClientConfiguration());
    }

    @Test
    @Order(3)
    @DisplayName("ConfirmPopup: Confirm button pressing NO")
    void confirmNo(Page page) {
        // Arrange
        ConfirmPopup popup = page.popup;
        assertFalse(popup.isVisible());
        page.confirm.click();
        CommandButton noButton = popup.getNoButton();
        assertEquals("No", noButton.getText());
        assertCss(noButton,
                "p-button p-component p-state-default p-button-text-icon-left p-confirm-popup-no p-button-flat");
        assertCss(noButton.getIcon(), "p-button-icon-left p-c pi pi-times");

        // Act
        popup.cancel();

        // Assert
        assertFalse(popup.isVisible());
        assertTrue(page.messages.isEmpty());
        assertConfiguration(popup.getClientConfiguration());
    }

    @Test
    @Order(4)
    @DisplayName("ConfirmPopup: Confirm button pressing YES")
    void confirmYes(Page page) {
        // Arrange
        ConfirmPopup popup = page.popup;
        assertFalse(popup.isVisible());
        page.confirm.click();
        CommandButton yesButton = popup.getYesButton();
        assertEquals("Yes", yesButton.getText());
        assertCss(yesButton, "p-button p-component p-state-default p-button-text-icon-left p-confirm-popup-yes p-state-focus");
        assertCss(yesButton.getIcon(), "p-button-icon-left p-c pi pi-check");

        // Act
        popup.confirm();

        // Assert
        assertFalse(popup.isVisible());
        assertMessage(page, "You have accepted");
        assertConfiguration(popup.getClientConfiguration());
    }

    @Test
    @Order(5)
    @DisplayName("ConfirmPopup: Delete button pressing NO")
    void deleteNo(Page page) {
        // Arrange
        ConfirmPopup popup = page.popup;
        assertFalse(popup.isVisible());
        page.delete.click();
        CommandButton noButton = popup.getNoButton();
        assertEquals("Keep this!", noButton.getText());
        assertCss(noButton,
                "p-button p-component p-state-default p-button-text-icon-left p-confirm-popup-no p-button-flat bg-green-600 text-white");
        assertCss(noButton.getIcon(), "p-button-icon-left p-c pi pi-heart");

        // Act
        popup.cancel();

        // Assert
        assertFalse(popup.isVisible());
        assertTrue(page.messages.isEmpty());
        assertConfiguration(popup.getClientConfiguration());

        // assert the buttons are back to normal
        confirmNo(page);
    }

    @Test
    @Order(6)
    @DisplayName("ConfirmPopup: Default icon to the one set on the global")
    void defaultIcon(Page page) {
        // Arrange
        ConfirmPopup popup = page.popup;
        assertFalse(popup.isVisible());


        // Act
        page.question.click();

        // Assert
        assertTrue(popup.isVisible());
        assertTrue(page.messages.isEmpty());
        assertCss(popup.getIcon(), "p-custom-icon p-confirm-popup-icon pi pi-question-circle");
        assertConfiguration(popup.getClientConfiguration());
    }

    @Test
    @Order(6)
    @DisplayName("ConfirmPopup: Delete button pressing YES")
    void deleteYes(Page page) {
        // Arrange
        ConfirmPopup popup = page.popup;
        assertFalse(popup.isVisible());
        page.delete.click();
        CommandButton yesButton = popup.getYesButton();
        assertEquals("Delete Me!", yesButton.getText());
        assertCss(yesButton,
                "p-button p-component p-state-default p-button-text-icon-left p-confirm-popup-yes bg-red-600 text-white p-state-focus");
        assertCss(yesButton.getIcon(), "p-button-icon-left p-c pi pi-trash");

        // Act
        popup.confirm();

        // Assert
        assertFalse(popup.isVisible());
        assertMessage(page, "Record deleted");
        assertConfiguration(popup.getClientConfiguration());
        // assert the buttons are back to normal
        confirmYes(page);
    }

    @Test
    @Order(7)
    @DisplayName("ConfirmPopup: beforeShow returning false prevents the popup from showing")
    void beforeShowCancels(Page page) {
        // Arrange
        ConfirmPopup popup = page.popup;
        assertFalse(popup.isVisible());

        // Act
        page.cancelled.click();

        // Assert
        assertFalse(popup.isVisible());
        assertTrue(page.messages.isEmpty());
        assertTrue((Boolean) PrimeSelenium.executeScript("return PrimeFaces.confirmPopupSource == null;"));
        assertConfiguration(popup.getClientConfiguration());
    }

    @Test
    @Order(8)
    @DisplayName("ConfirmPopup: beforeShow returning false does not retarget an already open popup")
    void beforeShowCancelsKeepsOpenPopup(Page page) {
        // Arrange
        ConfirmPopup popup = page.popup;
        page.confirm.click();
        assertTrue(popup.isVisible());

        // Act
        PrimeSelenium.executeScript("PrimeFaces.confirm({source:'form:cancelled',type:'popup',message:'This should never be shown',beforeShow:'false'});");

        // Assert
        assertTrue(popup.isVisible());
        assertEquals("Are you sure you want to proceed?", popup.getMessage().getText());
        popup.confirm();
        assertFalse(popup.isVisible());
        assertMessage(page, "You have accepted");
        assertConfiguration(popup.getClientConfiguration());
    }

    @Test
    @Order(9)
    @DisplayName("ConfirmPopup: clicking another source while the popup is open shows the popup for that source")
    void otherSourceWhileOpen(Page page) {
        // Arrange
        ConfirmPopup popup = page.popup;
        PrimeSelenium.enableTransitions();
        page.confirm.click();
        PrimeSelenium.waitGui().until(PrimeExpectedConditions.animationNotActive());

        // Act: the mousedown of the click starts the hide, the click itself arrives while the popup still fades out
        page.delete.click();
        PrimeSelenium.waitGui().until(PrimeExpectedConditions.animationNotActive());

        // Assert
        assertTrue(popup.isVisible());
        assertEquals("Do you want to delete this record?", popup.getMessage().getText());
        assertEquals("Delete Me!", popup.getYesButton().getText());
        assertConfiguration(popup.getClientConfiguration());
    }

    private void assertMessage(Page page, String message) {
        Messages messages = page.messages;
        PrimeSelenium.waitGui().until(PrimeExpectedConditions.visibleInViewport(messages));
        Msg msg = messages.getMessage(0);
        assertEquals(message, msg.getDetail());
    }

    private void assertConfiguration(JSONObject cfg) {
        assertNoJavascriptErrors();
        System.out.println("ConfirmPopup Config = " + cfg);
        assertTrue(cfg.getBoolean("global"));
        assertTrue(cfg.getBoolean("dismissable"));
        assertEquals("@(body)", cfg.getString("appendTo"));
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:confirmpopup")
        ConfirmPopup popup;

        @FindBy(id = "form:message")
        Messages messages;

        @FindBy(id = "form:confirm")
        CommandButton confirm;

        @FindBy(id = "form:delete")
        CommandButton delete;

        @FindBy(id = "form:question")
        CommandButton question;

        @FindBy(id = "form:cancelled")
        CommandButton cancelled;

        @Override
        public String getLocation() {
            return "confirmpopup/confirmPopup001.xhtml";
        }
    }
}
