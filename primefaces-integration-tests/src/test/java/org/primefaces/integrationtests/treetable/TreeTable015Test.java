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
package org.primefaces.integrationtests.treetable;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.TreeTable;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TreeTable015Test extends AbstractTreeTableTest {

    private static void toggleCheckbox(Page page, String nodePath) {
        WebElement row = page.treeTable.findElement(By.id("form:treeTable_node_" + nodePath));
        PrimeSelenium.guardAjax(row.findElement(By.cssSelector(".p-checkbox-box"))).click();
    }

    @Test
    @Order(1)
    @DisplayName("TreeTable: nodeKey: the selection is kept after the model was loaded again")
    void keepSelection(Page page) {
        // Arrange
        toggleCheckbox(page, "20_21");
        page.submit.click();
        assertEquals("B1", page.selection.getText());

        // Act
        page.insert.click();

        // Assert
        assertEquals("B1", page.selection.getText());
        assertTrue(page.treeTable.hasRow("30"));
        assertTrue(page.treeTable.hasRow("20_23"));

        // Act
        page.treeTable.sort("Name");

        // Assert
        page.submit.click();
        assertEquals("B1", page.selection.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("TreeTable: nodeKey: inputs are written to the right nodes after the model was changed in the meantime")
    void editAfterChange(Page page) {
        // Arrange
        page.insertOnly.click();
        WebElement input = page.treeTable.findElement(By.id("form:treeTable:20_21:name"));
        input.clear();
        input.sendKeys("changed");

        // Act
        page.submit.click();

        // Assert
        assertEquals("A,B,B2,B3,C,changed", page.names.getText());
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:treeTable")
        TreeTable treeTable;

        @FindBy(id = "form:selection")
        WebElement selection;

        @FindBy(id = "form:names")
        WebElement names;

        @FindBy(id = "form:submit")
        CommandButton submit;

        @FindBy(id = "form:insert")
        CommandButton insert;

        @FindBy(id = "form:insertOnly")
        CommandButton insertOnly;

        @Override
        public String getLocation() {
            return "treetable/treeTable015.xhtml";
        }
    }
}
