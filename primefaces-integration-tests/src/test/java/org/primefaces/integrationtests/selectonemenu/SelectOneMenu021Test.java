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
package org.primefaces.integrationtests.selectonemenu;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeExpectedConditions;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.SelectOneMenu;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SelectOneMenu021Test extends AbstractPrimePageTest {

    private static final int INTO_ENTER_TRANSITION_MS = 40;
    private static final int AFTER_ALL_TRANSITIONS_MS = 1000;

    @Test
    @Order(1)
    @DisplayName("SelectOneMenu: selecting an item while the panel is still fading in closes the panel")
    void selectItemDuringEnterTransition(Page page) {
        // Arrange
        String menu = page.menu.getClientComponentScript();
        PrimeSelenium.enableTransitions();
        readStylesOnPanelTransitionEvents(menu);

        // Act: the click has to land while the panel fades in
        PrimeSelenium.executeScript(menu + ".panel.one('transitionrun', function() { setTimeout(function() { " + menu + ".items.eq(1).trigger('click'); }, "
                    + INTO_ENTER_TRANSITION_MS + "); }); " + menu + ".show();");
        PrimeSelenium.wait(AFTER_ALL_TRANSITIONS_MS); // a panel left visible by a canceled transition is only told apart once the transitions ran

        // Assert
        assertEquals("Option 1", page.menu.getSelectedLabel());
        assertFalse(page.menu.getPanel().isDisplayed(), "panel stays visible");
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("SelectOneMenu: showing the panel right after hiding it before it faded in keeps it shown")
    void showAfterHideDuringEnterTransition(Page page) {
        // Arrange
        PrimeSelenium.enableTransitions();

        // Act
        String menu = page.menu.getClientComponentScript();
        PrimeSelenium.executeScript(menu + ".show(); " + menu + ".hide(); " + menu + ".show();");
        PrimeSelenium.wait(AFTER_ALL_TRANSITIONS_MS); // a panel hidden by a stale transition disappears only once the transitions ran

        // Assert
        assertTrue(page.menu.getPanel().isDisplayed());
        assertFalse(page.menu.getPanel().getAttribute("class").contains("p-connected-overlay-exit"), "panel keeps exit classes");
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("SelectOneMenu: a second transition handler on the panel completes its own hide while the panel fades out")
    void secondHandlerHideDuringExitTransition(Page page) {
        // Arrange
        PrimeSelenium.enableTransitions();
        String menu = page.menu.getClientComponentScript();
        PrimeSelenium.executeScript("window.secondHandler = PrimeFaces.utils.registerCSSTransition(" + menu + ".panel, 'p-connected-overlay');");

        // Act
        PrimeSelenium.executeScript(menu + ".show(); " + menu + ".hide(); "
                    + "window.secondHandler.hide({ onExited: function() { window.secondHandlerExited = true; } });");
        PrimeSelenium.waitGui().until(PrimeExpectedConditions.animationNotActive());

        // Assert
        assertFalse(page.menu.getPanel().isDisplayed());
        assertEquals(Boolean.TRUE, PrimeSelenium.executeScript("return window.secondHandlerExited === true;"));
        assertNoJavascriptErrors();
    }

    /**
     * A listener which reads styles on the transition events of the panel, as themes and libraries may, makes the browser
     * cancel the remaining transitions of the panel at once.
     */
    private static void readStylesOnPanelTransitionEvents(String menu) {
        PrimeSelenium.executeScript("['transitionrun', 'transitioncancel', 'transitionend'].forEach(function(type) { " + menu
                    + ".panel[0].addEventListener(type, function(e) { getComputedStyle(e.currentTarget).opacity; }); });");
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:menu")
        SelectOneMenu menu;

        @Override
        public String getLocation() {
            return "selectonemenu/selectOneMenu021.xhtml";
        }
    }
}
