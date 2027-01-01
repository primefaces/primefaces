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
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.Tree;
import org.primefaces.selenium.component.model.tree.TreeNode;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Tree012Test extends AbstractTreeTest {

    private static void toggleCheckbox(TreeNode node) {
        node.getWebElement().findElement(By.cssSelector(".p-checkbox-box")).click();
    }

    @Test
    @Order(1)
    @DisplayName("Tree: nodeKey: the selection is kept after the model was loaded again")
    void keepSelection(Page page) {
        // Arrange
        Tree tree = page.tree;
        toggleCheckbox(tree.getNode("documents_Home-x2e-txt"));
        assertTrue(tree.getNode("documents").isPartialSelected());

        // Act
        page.reload.click();

        // Assert
        assertTrue(tree.getNode("documents_Home-x2e-txt").isSelected());
        assertFalse(tree.getNode("documents_Work").isSelected());
        assertFalse(tree.getNode("documents_New").isSelected());
        assertTrue(tree.getNode("documents").isPartialSelected());
        assertEquals("Home.txt", page.selection.getText());

        // Act
        page.submit.click();

        // Assert
        assertEquals("Home.txt", page.selection.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("Tree: nodeKey: a new child of a selected node is not selected")
    void newChild(Page page) {
        // Act
        toggleCheckbox(page.tree.getNode("documents"));
        page.submit.click();
        assertEquals("Documents,Home.txt,Work", page.selection.getText());
        page.reload.click();

        // Assert
        assertEquals("Home.txt,Work", page.selection.getText());
        assertFalse(page.tree.getNode("documents_New").isSelected());
        assertTrue(page.tree.getNode("documents").isPartialSelected());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("Tree: nodeKey: keyboard navigation")
    void keyboard(Page page) {
        // Arrange
        Tree tree = page.tree;
        tree.getNode("documents").getLabel().click();

        // Act: down to the last child, left to its parent, up and down to the next root node
        Actions actions = new Actions(page.getWebDriver());
        actions.sendKeys(Keys.ARROW_DOWN, Keys.ARROW_DOWN, Keys.ARROW_LEFT).perform();

        // Assert
        assertFocused(tree, "documents");

        // Act
        actions = new Actions(page.getWebDriver());
        actions.sendKeys(Keys.ARROW_DOWN, Keys.ARROW_DOWN, Keys.ARROW_DOWN).perform();

        // Assert
        assertFocused(tree, "events");
        assertNoJavascriptErrors();
    }

    private static void assertFocused(Tree tree, String nodePath) {
        assertEquals(nodePath, tree.findElement(By.cssSelector(".p-treenode-outline")).findElement(By.xpath("./..")).getDomAttribute("data-nodepath"));
    }

    @Test
    @Order(4)
    @DisplayName("Tree: nodeKey: lazy children of a selected node are selected and can be unselected")
    void lazySelection(Page page) {
        // Arrange
        Tree tree = page.dynamic;
        tree.getNode("keya").toggleSelection();
        assertTrue(tree.getNode("keya").isSelected());

        // Act
        tree.getNode("keya").toggle();

        // Assert
        assertTrue(tree.getNode("keya_keyaa").isSelected());
        page.submit.click();
        assertEquals("a,aa,ab", page.dynamicSelection.getText());

        // Act
        toggleCheckbox(tree.getNode("keya_keyaa"));
        page.submit.click();

        // Assert
        assertEquals("ab", page.dynamicSelection.getText());
        assertTrue(tree.getNode("keya").isPartialSelected());

        // Act
        page.reload.click();

        // Assert
        assertEquals("ab", page.dynamicSelection.getText());
        assertTrue(tree.getNode("keya").isPartialSelected());
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:tree")
        Tree tree;

        @FindBy(id = "form:dynamic")
        Tree dynamic;

        @FindBy(id = "form:selection")
        WebElement selection;

        @FindBy(id = "form:dynamicSelection")
        WebElement dynamicSelection;

        @FindBy(id = "form:submit")
        CommandButton submit;

        @FindBy(id = "form:reload")
        CommandButton reload;

        @Override
        public String getLocation() {
            return "tree/tree012.xhtml";
        }
    }
}
