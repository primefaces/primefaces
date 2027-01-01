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
import org.primefaces.selenium.component.TreeTable;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Tree014Test extends AbstractTreeTest {

    @Test
    @Order(1)
    @DisplayName("Tree, TreeTable: the children of a lazy node are only loaded when it is expanded")
    void loadOnExpand(Page page) {
        // only the children of the roots are loaded
        assertEquals("d,s,t", page.loaded.getText());

        // Act: select, submit, render, filter and sort
        checkbox(page.tree, "form:tree:da").click();
        checkbox(page.staticTree, "form:static:sa").click();
        PrimeSelenium.guardAjax(checkbox(page.treeTable, "form:treeTable_node_ta")).click();
        page.submit.click();
        page.render.click();
        PrimeSelenium.guardAjax(page.getWebDriver().findElement(By.id("form:tree_filter"))).sendKeys("d");
        page.treeTable.sort("Name");
        page.treeTable.filter("Name", "ta");
        page.submit.click();

        // Assert
        assertEquals("d,s,t", page.loaded.getText());
        assertEquals("da;sa;ta", page.selection.getText());
        assertFalse(page.treeTable.hasRow("tb"));

        // Act: expand
        page.tree.getNode("da").toggle();
        page.staticTree.getNode("sa").toggle();
        PrimeSelenium.guardAjax(page.treeTable.findElement(By.cssSelector("[data-nodepath='ta'] .p-treetable-toggler"))).click();

        // Assert: each child is loaded once, and selected as its parent is
        assertTrue(page.tree.getNode("da_daa").isSelected());
        assertTrue(page.staticTree.getNode("sa_sab").isSelected());
        assertTrue(page.treeTable.hasRow("ta_tab"));
        page.submit.click();
        assertEquals("d,s,t,da,sa,ta", page.loaded.getText());
        assertEquals("da,daa,dab;sa,saa,sab;ta,taa,tab", page.selection.getText());

        // Act: unselect a loaded child
        checkbox(page.staticTree, "form:static:sa_saa").click();
        page.render.click();

        // Assert
        assertEquals("d,s,t,da,sa,ta", page.loaded.getText());
        assertEquals("da,daa,dab;sab;ta,taa,tab", page.selection.getText());
        assertTrue(page.staticTree.getNode("sa").isPartialSelected());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("Tree, TreeTable: a new model doesn't load collapsed nodes to keep the selection")
    void reload(Page page) {
        // Arrange
        checkbox(page.tree, "form:tree:db").click();
        page.tree.getNode("da").toggle();
        checkbox(page.tree, "form:tree:da_daa").click();

        // Act
        page.reload.click();

        // Assert
        assertEquals("d,s,t,da,d,s,t", page.loaded.getText());
        assertEquals("db;;", page.selection.getText());
        assertTrue(page.tree.getNode("db").isSelected());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("Tree: expanding a node without children sends no request if it is not lazy")
    void expandEmpty(Page page) {
        // Act
        PrimeSelenium.executeScript("window.requests = 0; $(document).on('pfAjaxSend', () => window.requests++);");
        page.emptyTree.findElement(By.cssSelector(".p-tree-toggler")).click();

        // Assert
        PrimeSelenium.waitGui().until(d -> "true".equals(page.emptyTree.findElement(By.cssSelector("[aria-expanded]")).getDomAttribute("aria-expanded")));
        assertEquals(0L, PrimeSelenium.<Long>executeScript("return window.requests;"));
        assertNoJavascriptErrors();
    }

    private static WebElement checkbox(WebElement component, String nodeId) {
        return component.findElement(By.id(nodeId)).findElement(By.cssSelector(".p-checkbox-box"));
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:tree")
        Tree tree;

        @FindBy(id = "form:static")
        Tree staticTree;

        @FindBy(id = "form:empty")
        Tree emptyTree;

        @FindBy(id = "form:treeTable")
        TreeTable treeTable;

        @FindBy(id = "form:loaded")
        WebElement loaded;

        @FindBy(id = "form:selection")
        WebElement selection;

        @FindBy(id = "form:submit")
        CommandButton submit;

        @FindBy(id = "form:render")
        CommandButton render;

        @FindBy(id = "form:reload")
        CommandButton reload;

        @Override
        public String getLocation() {
            return "tree/tree014.xhtml";
        }
    }
}
