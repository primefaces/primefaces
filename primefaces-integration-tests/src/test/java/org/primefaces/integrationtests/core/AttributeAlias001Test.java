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
package org.primefaces.integrationtests.core;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.*;

class AttributeAlias001Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("Attribute alias: class and styleClass")
    void styleClass(Page page) {
        assertStyleClass();
    }

    @Test
    @Order(2)
    @DisplayName("Attribute alias: panelClass and its alias panelStyleClass, the property wins")
    void panelStyleClass(Page page) {
        assertClass("form:menu_panel", "my-panel-2");
        assertClass("form:menuProperty_panel", "my-panel");
        assertClass("form:menuBoth_panel", "new-panel");
        assertFalse(getClasses("form:menuBoth_panel").contains("old-panel"));
    }

    @Test
    @Order(3)
    @DisplayName("Attribute alias: component with own handler")
    void ownHandler(Page page) {
        assertClass("form:autoComplete_input", "my-input");
        assertClass("form:autoComplete_panel", "my-panel");
    }

    @Test
    @Order(4)
    @DisplayName("Attribute alias: kept on postback")
    void postback(Page page) {
        page.update.click();

        assertStyleClass();
        assertClass("form:menu_panel", "my-panel-2");
        assertClass("form:autoComplete_input", "my-input");
        assertNoJavascriptErrors();
    }

    private void assertStyleClass() {
        for (String id : List.of("alias", "property", "buttonAlias", "buttonProperty", "tableAlias", "tableProperty")) {
            assertClass("form:" + id, "my-class");
        }
        assertClass("form:aliasEL", "my-class-2");
        assertClass("form:propertyEL", "my-class-2");
    }

    private void assertClass(String id, String expected) {
        List<String> classes = getClasses(id);
        assertTrue(classes.contains(expected), id + ": " + classes);
    }

    private List<String> getClasses(String id) {
        return List.of(getWebDriver().findElement(By.id(id)).getDomAttribute("class").split("\\s+"));
    }

    public static class Page extends AbstractPrimePage {

        @FindBy(id = "form:update")
        CommandButton update;

        @Override
        public String getLocation() {
            return "core/attributeAlias001.xhtml";
        }
    }
}
