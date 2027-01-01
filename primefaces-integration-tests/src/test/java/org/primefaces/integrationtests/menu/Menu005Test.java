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
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Menu005Test extends AbstractPrimePageTest {

    @ParameterizedTest
    @Order(1)
    @CsvSource({"menubarEnabled,menubarDisabled", "contextMenuEnabled,contextMenuDisabled", "speedDialEnabled,speedDialDisabled"})
    @DisplayName("Menu: items of a disabled menu or submenu cannot be invoked by a request")
    void disabled(String enabled, String disabled) {
        Page page = goTo(Page.class);

        // the request itself works for an enabled item
        request("form:" + enabled, enabled);
        assertEquals(enabled, page.invoked.getText());

        request("form:" + disabled, disabled);
        assertEquals(enabled, page.invoked.getText());

        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("Menu: items of a disabled submenu of a MenuModel cannot be invoked by a request")
    void disabledModel(Page page) {
        request("form:model_menuid", "modelEnabled");
        assertEquals("modelEnabled", page.invoked.getText());

        // by id and by coordinates
        for (String menuid : new String[] {"modelDisabled", "x|1_0"}) {
            request("form:model_menuid", menuid);
            assertEquals("modelEnabled", page.invoked.getText(), menuid);
        }

        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("Menu: p:menu does not support disabled submenus, the displayed items still work")
    void menuIgnoresDisabledSubmenu(Page page) {
        request("form:menuDisabled", "menuDisabled");
        assertEquals("menuDisabled", page.invoked.getText());

        assertNoJavascriptErrors();
    }

    /**
     * Sends the request of a menu item without the item being on the page.
     */
    private void request(String param, String value) {
        PrimeSelenium.sendAjaxRequest("form:invoked", "@form", "form:invoked", Map.of(param, value));
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:invoked")
        WebElement invoked;

        @Override
        public String getLocation() {
            return "menu/menu005.xhtml";
        }
    }
}
