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
package org.primefaces.integrationtests.megamenu;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MegaMenu005Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("MegaMenu: items which are not rendered cannot be invoked by a request, also if only their group or column is not rendered")
    void notRenderedItems(Page page) {
        // Arrange - the request itself works for a rendered item
        requestMenuitem("visible");
        assertEquals("visible", page.invoked.getText());

        // Act + Assert - by id and by coordinates
        String[] menuids = {"hidden", "inHiddenGroup", "inHiddenColumn", "x|0_0_0_1", "x|0_0_1_0", "x|0_1_0_0"};
        for (String menuid : menuids) {
            requestMenuitem(menuid);
            assertEquals("visible", page.invoked.getText(), menuid);
        }

        assertNoJavascriptErrors();
    }

    /**
     * Sends the request of a menu item without the item being on the page.
     */
    private void requestMenuitem(String menuid) {
        PrimeSelenium.sendAjaxRequest("form:menu", null, "form:invoked", Map.of("form:menu_menuid", menuid));
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:invoked")
        WebElement invoked;

        @Override
        public String getLocation() {
            return "megamenu/megaMenu005.xhtml";
        }
    }
}
