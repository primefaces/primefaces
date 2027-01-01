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
package org.primefaces.integrationtests.tree;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.Tree;
import org.primefaces.selenium.component.model.tree.TreeNode;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Tree013Test extends AbstractTreeTest {

    private static void toggleCheckbox(TreeNode node) {
        node.getWebElement().findElement(By.cssSelector(".p-checkbox-box")).click();
    }

    @Test
    @Order(1)
    @DisplayName("Tree: nodeKey: a dropped node keeps its key and its selection")
    void dragDrop(Page page) {
        // Arrange
        Tree tree = page.tree;
        toggleCheckbox(tree.getNode("a_a2"));

        // Act
        WebElement source = tree.getNode("a_a2").getLabel();
        WebElement target = tree.getNode("b").getLabel();
        PrimeSelenium.guardAjax(new Actions(page.getWebDriver())
                .moveToElement(source).clickAndHold().moveByOffset(5, 5)
                .moveToElement(target).moveByOffset(1, 1).release().build()).perform();

        // Assert
        assertTrue(page.dropped.getText().startsWith("A2 B "), page.dropped.getText());
        assertTrue(tree.hasNode("b_a2"));
        assertFalse(tree.hasNode("a_a2"));
        assertTrue(tree.getNode("b_a2").isSelected());
        assertTrue(tree.getNode("b").isPartialSelected());
        assertFalse(tree.getNode("a").isPartialSelected());

        // Act
        page.submit.click();
        assertEquals("A2", page.selection.getText());
        page.render.click();

        // Assert
        assertEquals("A2", page.selection.getText());
        assertTrue(tree.getNode("b_a2").isSelected());
        assertFalse(tree.getNode("b_b1").isSelected());
        assertTrue(tree.getNode("b").isPartialSelected());
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:tree")
        Tree tree;

        @FindBy(id = "form:dropped")
        WebElement dropped;

        @FindBy(id = "form:selection")
        WebElement selection;

        @FindBy(id = "form:submit")
        CommandButton submit;

        @FindBy(id = "form:render")
        CommandButton render;

        @Override
        public String getLocation() {
            return "tree/tree013.xhtml";
        }
    }
}
