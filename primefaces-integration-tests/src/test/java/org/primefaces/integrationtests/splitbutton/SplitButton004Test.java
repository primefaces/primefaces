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

import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.SplitButton;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openqa.selenium.By;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * GitHub #11307: a SplitButton with own value, icon or command does not use the first menu item as default command.
 */
class SplitButton004Test extends AbstractPrimePageTest {

    @ParameterizedTest
    @Order(1)
    @ValueSource(strings = {"value", "valueNull", "icon", "action", "actionListener", "actionListenerTag", "onclick", "behavior"})
    @DisplayName("SplitButton: #11307 all items are part of the menu")
    void ownCommand(String id) {
        // Arrange
        goTo("splitbutton/splitbutton004.xhtml");
        SplitButton button = PrimeSelenium.createFragment(SplitButton.class, By.id("form:" + id));

        // Act
        button.show();

        // Assert
        assertNotNull(button.getButton());
        assertEquals(2, button.getMenu().findElements(By.className("p-menuitem")).size());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("SplitButton: #11307 custom overlay without own command")
    void overlay() {
        // Arrange
        goTo("splitbutton/splitbutton004.xhtml");
        SplitButton button = PrimeSelenium.createFragment(SplitButton.class, By.id("form:overlay"));

        // Assert
        assertNotNull(button.getButton());
        assertNotNull(button.getMenuButton());
        assertNoJavascriptErrors();
    }
}
