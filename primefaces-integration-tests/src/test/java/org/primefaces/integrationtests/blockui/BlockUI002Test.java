/*
 * The MIT License
 *
 * Copyright (c) 2009-2025 PrimeTek Informatics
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
package org.primefaces.integrationtests.blockui;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.AbstractPrimePageTest;
import org.primefaces.selenium.component.BlockUI;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.Panel;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.*;

class BlockUI002Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("BlockUI: trigger still in the DOM after the update releases the block")
    void triggerStillRendered(Page page) {
        // Act
        page.stay.click();

        // Assert
        assertReleased(page);
        assertEquals("false", page.editMode.getText());
    }

    @Test
    @Order(2)
    @DisplayName("BlockUI: #15693 trigger removed from the DOM while other triggers remain releases the block")
    void triggerRemovedOtherTriggersRemain(Page page) {
        // Act
        page.edit.click();

        // Assert
        assertReleased(page);
        assertEquals("true", page.editMode.getText());

        // Act
        page.cancel.click();

        // Assert
        assertReleased(page);
        assertEquals("false", page.editMode.getText());
    }

    private void assertReleased(Page page) {
        assertFalse(page.blockUI.isBlocking());
        assertClickable(page.panel);
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "panel")
        Panel panel;

        @FindBy(id = "blockui")
        BlockUI blockUI;

        @FindBy(id = "form:editMode")
        WebElement editMode;

        @FindBy(id = "form:stay")
        CommandButton stay;

        @FindBy(id = "form:edit")
        CommandButton edit;

        @FindBy(id = "form:cancel")
        CommandButton cancel;

        @Override
        public String getLocation() {
            return "blockui/blockUI002.xhtml";
        }
    }

}
