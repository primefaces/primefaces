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
package org.primefaces.integrationtests.selectonebutton;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.component.SelectOneButton;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SelectOneButton003Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("SelectOneButton: no option is selected initially")
    void noSelection(Page page) {
        // Arrange
        SelectOneButton selectOneButton = page.selectOneButton;

        // Act and Assert
        assertNull(selectOneButton.getActiveOption());
        assertEquals("", selectOneButton.getSelectedLabel());
        assertFalse(selectOneButton.isSelected("Max"));
        assertFalse(selectOneButton.isSelected(0));
        assertFalse(selectOneButton.isSelected(-1));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("SelectOneButton: select by label without previous selection")
    void selectByLabel(Page page) {
        // Arrange
        SelectOneButton selectOneButton = page.selectOneButton;

        // Act
        selectOneButton.select("Max");

        // Assert
        assertEquals("Max", selectOneButton.getSelectedLabel());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("SelectOneButton: select by index without previous selection")
    void selectByIndex(Page page) {
        // Arrange
        SelectOneButton selectOneButton = page.selectOneButton;

        // Act
        selectOneButton.select(1);

        // Assert
        assertTrue(selectOneButton.isSelected(1));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(4)
    @DisplayName("SelectOneButton: select next without previous selection selects the first option")
    void selectNext(Page page) {
        // Arrange
        SelectOneButton selectOneButton = page.selectOneButton;

        // Act
        selectOneButton.selectNext();

        // Assert
        assertTrue(selectOneButton.isSelected(0));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(5)
    @DisplayName("SelectOneButton: selecting an option which does not exist must not change the selection")
    void selectUnknownOption(Page page) {
        // Arrange
        SelectOneButton selectOneButton = page.selectOneButton;
        int size = selectOneButton.getOptions().size();

        // Act and Assert
        selectOneButton.select("Unknown");
        assertNull(selectOneButton.getActiveOption());
        assertThrows(IndexOutOfBoundsException.class, () -> selectOneButton.select(size));
        assertNull(selectOneButton.getActiveOption());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(6)
    @DisplayName("SelectOneButton: deselect clears the selection if unselectable")
    void deselect(Page page) {
        // Arrange
        SelectOneButton selectOneButton = page.selectOneButton;
        assertTrue(selectOneButton.isUnselectable());

        // Act and Assert
        selectOneButton.select("Max");
        selectOneButton.deselect("Max");
        assertNull(selectOneButton.getActiveOption());

        selectOneButton.select(1);
        selectOneButton.deselect(1);
        assertNull(selectOneButton.getActiveOption());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(7)
    @DisplayName("SelectOneButton: deselect keeps the selection if not unselectable")
    void deselectNotUnselectable(Page page) {
        // Arrange
        SelectOneButton selectOneButton = page.notUnselectable;
        assertFalse(selectOneButton.isUnselectable());
        selectOneButton.select("Max");

        // Act
        selectOneButton.deselect("Max");

        // Assert
        assertTrue(selectOneButton.isSelected("Max"));
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:selectonebutton")
        SelectOneButton selectOneButton;

        @FindBy(id = "form:notunselectable")
        SelectOneButton notUnselectable;

        @Override
        public String getLocation() {
            return "selectonebutton/selectOneButton003.xhtml";
        }
    }
}
