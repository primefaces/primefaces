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
package org.primefaces.integrationtests.confirmdialog;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandLink;
import org.primefaces.selenium.component.ConfirmDialog;
import org.primefaces.selenium.component.Messages;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import org.json.JSONObject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfirmDialog002Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("ConfirmDialog: Link Show the dialog")
    void showDialog(Page page) {
        // Arrange
        ConfirmDialog dialog = page.dialog;
        assertFalse(dialog.isVisible());

        // Act
        page.confirm.click();

        // Assert
        assertDialog(page, true);
        assertEquals("Are you sure you want to proceed?", dialog.getMessage().getText());
        assertEquals("p-custom-icon p-confirm-dialog-severity-icon pi pi-exclamation-triangle", dialog.getIcon().getDomAttribute("class"));
    }

    @Test
    @Order(2)
    @DisplayName("ConfirmDialog: Link Show client API method")
    void showComponent(Page page) {
        // Arrange
        ConfirmDialog dialog = page.dialog;

        // Act
        dialog.show();

        // Assert
        assertDialog(page, true);
    }

    @Test
    @Order(3)
    @DisplayName("ConfirmDialog: Link Hide client API method")
    void hideComponent(Page page) {
        // Arrange
        ConfirmDialog dialog = page.dialog;
        dialog.show();
        assertTrue(dialog.isVisible());

        // Act
        dialog.hide();

        // Assert
        assertDialog(page, false);
    }

    @Test
    @Order(4)
    @DisplayName("ConfirmDialog: Link Confirm button pressing NO")
    void confirmNo(Page page) {
        // Arrange
        ConfirmDialog dialog = page.dialog;
        assertFalse(dialog.isVisible());
        page.confirm.click();
        assertEquals("Are you sure you want to proceed?", dialog.getMessage().getText());
        assertEquals("p-custom-icon p-confirm-dialog-severity-icon pi pi-exclamation-triangle", dialog.getIcon().getDomAttribute("class"));

        // Act
        dialog.cancel();

        // Assert
        assertTrue(page.message.isEmpty());
        assertDialog(page, false);
    }

    @Test
    @Order(5)
    @DisplayName("ConfirmDialog: Link Confirm button pressing YES")
    void confirmYes(Page page) {
        // Arrange
        ConfirmDialog dialog = page.dialog;
        page.confirm.click();
        assertTrue(dialog.isVisible());
        assertEquals("Are you sure you want to proceed?", dialog.getMessage().getText());
        assertEquals("p-custom-icon p-confirm-dialog-severity-icon pi pi-exclamation-triangle", dialog.getIcon().getDomAttribute("class"));

        // Act
        dialog.confirm();

        // Assert
        assertEquals("You have accepted", page.message.getMessage(0).getDetail());
        assertDialog(page, false);
    }

    @Test
    @Order(6)
    @DisplayName("ConfirmDialog: Link Delete button pressing NO")
    void deleteNo(Page page) {
        // Arrange
        ConfirmDialog dialog = page.dialog;
        assertFalse(dialog.isVisible());
        page.delete.click();
        assertEquals("Do you want to delete this record?", dialog.getMessage().getText());
        assertEquals("p-custom-icon p-confirm-dialog-severity-icon pi pi-info-circle", dialog.getIcon().getDomAttribute("class"));

        // Act
        dialog.cancel();

        // Assert
        assertTrue(page.message.isEmpty());
        assertDialog(page, false);
    }

    @Test
    @Order(7)
    @DisplayName("ConfirmDialog: Link Delete button pressing YES")
    void deleteYes(Page page) {
        // Arrange
        ConfirmDialog dialog = page.dialog;
        assertFalse(dialog.isVisible());
        page.delete.click();
        assertEquals("Do you want to delete this record?", dialog.getMessage().getText());
        assertEquals("p-custom-icon p-confirm-dialog-severity-icon pi pi-info-circle", dialog.getIcon().getDomAttribute("class"));

        // Act
        dialog.confirm();

        // Assert
        assertEquals("Record deleted", page.message.getMessage(0).getDetail());
        assertDialog(page, false);
    }

    @Test
    @Order(7)
    @DisplayName("ConfirmDialog: Link Non AJAX button pressing NO")
    void nonAjaxNo(Page page) {
        // Arrange
        ConfirmDialog dialog = page.dialog;
        assertFalse(dialog.isVisible());
        page.nonAjax.click();

        // Act
        dialog.cancel();

        // Assert
        assertTrue(page.message.isEmpty());
        assertDialog(page, false);
    }

    @Test
    @Order(8)
    @DisplayName("ConfirmDialog: Link Non AJAX button pressing YES")
    void nonAjaxYes(Page page) {
        // Arrange
        ConfirmDialog dialog = page.dialog;
        assertFalse(dialog.isVisible());
        page.nonAjax.click();

        // Act
        dialog.confirm();

        // Assert
        assertEquals("Full page submitted", page.message.getMessage(0).getDetail());
        assertDialog(page, false);
    }

    @Test
    @Order(9)
    @DisplayName("ConfirmDialog: Default icon to the one set on the global")
    void defaultIcon(Page page) {
        // Arrange
        ConfirmDialog dialog = page.dialog;
        assertFalse(dialog.isVisible());

        // Act
        page.question.click();

        // Assert
        assertDialog(page, true);
        assertEquals("Do you like cats?", dialog.getMessage().getText());
        assertEquals("p-confirm-dialog-severity-icon p-icon p-icon-warn p-dialog-warn-icon", dialog.getIcon().getDomAttribute("class"));
        assertConfiguration(dialog.getClientConfiguration());
    }

    private void assertDialog(Page page, boolean visible) {
        ConfirmDialog dialog = page.dialog;
        assertEquals(visible, dialog.isVisible());

        if (visible) {
            // modal dialog should block clickability of button
            assertTrue(PrimeSelenium.isElementCovered(page.confirm), "Button should not be clickable because modal mask is covering it!");
        }
        else {
            assertClickableOrLoading(page.confirm);
            assertClickableOrLoading(page.delete);
        }

        assertConfiguration(dialog.getClientConfiguration());
    }

    private void assertConfiguration(JSONObject cfg) {
        assertNoJavascriptErrors();
        System.out.println("ConfirmDialog Config = " + cfg);
        assertTrue(cfg.getBoolean("global"));
        assertTrue(cfg.getBoolean("cache"));
        assertTrue(cfg.getBoolean("responsive"));
        assertTrue(cfg.getBoolean("modal"));
        assertEquals("auto", cfg.getString("height"));
        assertEquals("center", cfg.getString("position"));
        assertEquals("fade", cfg.getString("showEffect"));
        assertEquals("fade", cfg.getString("hideEffect"));
        assertEquals("@(body)", cfg.getString("appendTo"));
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:confirmdialog")
        ConfirmDialog dialog;

        @FindBy(id = "form:message")
        Messages message;

        @FindBy(id = "form:confirm")
        CommandLink confirm;

        @FindBy(id = "form:delete")
        CommandLink delete;

        @FindBy(id = "form:nonAjax")
        CommandLink nonAjax;

        @FindBy(id = "form:question")
        CommandLink question;

        @Override
        public String getLocation() {
            return "confirmdialog/confirmDialog002.xhtml";
        }
    }
}
