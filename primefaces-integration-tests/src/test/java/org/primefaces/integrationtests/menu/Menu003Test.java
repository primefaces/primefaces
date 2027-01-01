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
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.Menu;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Menu003Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("Menu: rendered items invoke their action")
    void renderedItems(Page page) {
        // Act + Assert
        page.menu.selectMenuitemByValue("visible");
        assertEquals("visible", page.invoked.getText());

        page.menu.selectMenuitemByValue("inVisibleSubmenu");
        assertEquals("inVisibleSubmenu", page.invoked.getText());

        page.model.selectMenuitemByValue("modelVisible");
        assertEquals("modelVisible", page.invoked.getText());

        page.model.selectMenuitemByValue("modelInVisibleSubmenu");
        assertEquals("modelInVisibleSubmenu", page.invoked.getText());

        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("Menu: items which are not rendered cannot be invoked by a request")
    void notRenderedItems(Page page) {
        // Arrange - the request itself works for a rendered item
        requestMenuitem("form:menu", "visible");
        assertEquals("visible", page.invoked.getText());

        // Act + Assert - by id and by coordinates
        String[] menuids = {"hidden", "inHiddenSubmenu", "hiddenInVisibleSubmenu", "x|1", "x|2_0", "x|3_1"};
        for (String menuid : menuids) {
            requestMenuitem("form:menu", menuid);
            assertEquals("visible", page.invoked.getText(), menuid);
        }

        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("Menu: items of a MenuModel which are not rendered cannot be invoked by a request")
    void notRenderedModelItems(Page page) {
        // Arrange - the request itself works for a rendered item
        requestMenuitem("form:model", "modelVisible");
        assertEquals("modelVisible", page.invoked.getText());

        // Act + Assert - by id and by coordinates
        String[] menuids = {"modelHidden", "modelInHiddenSubmenu", "modelHiddenInVisibleSubmenu", "x|1", "x|2_0", "x|3_1"};
        for (String menuid : menuids) {
            requestMenuitem("form:model", menuid);
            assertEquals("modelVisible", page.invoked.getText(), menuid);
        }

        assertNoJavascriptErrors();
    }

    /**
     * Sends the request of a menu item without the item being on the page.
     */
    private void requestMenuitem(String menuClientId, String menuid) {
        PrimeSelenium.sendAjaxRequest(menuClientId, null, "form:invoked", Map.of(menuClientId + "_menuid", menuid));
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:invoked")
        WebElement invoked;

        @FindBy(id = "form:menu")
        Menu menu;

        @FindBy(id = "form:model")
        Menu model;

        @Override
        public String getLocation() {
            return "menu/menu003.xhtml";
        }
    }
}
