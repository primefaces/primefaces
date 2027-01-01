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
package org.primefaces.selenium.component.model.tree;

import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.Tree;
import org.primefaces.selenium.component.base.ComponentUtils;

import java.util.List;
import java.util.stream.Collectors;

import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Action;
import org.openqa.selenium.interactions.Actions;

public class TreeNode {

    private TreeNode parent;
    private Tree tree;
    private String nodePath;

    public TreeNode(Tree tree, String nodePath, TreeNode parent) {
        this.tree = tree;
        this.nodePath = nodePath;
        this.parent = parent;
    }

    public WebElement getWebElement() {
        return tree.findElement(By.cssSelector(".p-treenode[data-nodepath='" + nodePath + "']"));
    }

    public Tree getTree() {
        return tree;
    }

    public TreeNode getParent() {
        return parent;
    }

    public String getNodePath() {
        return nodePath;
    }

    public void toggle() {
        PrimeSelenium.guardAjax(getTreeToggler()).click();
    }

    public void select() {
        // TODO: we are only allowed to guardAjax if select/unselect is ajaxified!
        PrimeSelenium.guardAjax(getLabel()).click();
    }

    /**
     * Adds this node to or removes it from the selection with a Cmd (macOS) / Ctrl click.
     * Guards AJAX only if the select/unselect is AJAXified.
     */
    public void toggleSelection() {
        boolean ajaxified = isSelectionAjaxified(!isSelected());
        Keys metaKey = PrimeSelenium.isMacOs() ? Keys.COMMAND : Keys.CONTROL;
        Action action = new Actions(PrimeSelenium.getWebDriver()).keyDown(metaKey).click(getLabel()).keyUp(metaKey).build();
        if (ajaxified) {
            PrimeSelenium.guardAjax(action).perform();
        }
        else {
            action.perform();
        }
    }

    /**
     * Clicks the checkbox of this node (checkbox selection).
     * Guards AJAX only if the select/unselect is AJAXified.
     */
    public void toggleCheckbox() {
        WebElement checkbox = getWebElement().findElement(By.cssSelector(".p-treenode-content .p-checkbox-box"));
        if (isSelectionAjaxified(!isSelected())) {
            PrimeSelenium.guardAjax(checkbox).click();
        }
        else {
            checkbox.click();
        }
    }

    private boolean isSelectionAjaxified(boolean selecting) {
        if (selecting) {
            return ComponentUtils.hasBehavior(tree, "select")
                    || (tree.getClientConfiguration().optBoolean("dynamic")
                            && "checkbox".equals(tree.getClientConfiguration().optString("selectionMode")));
        }
        return ComponentUtils.hasBehavior(tree, "unselect");
    }

    public WebElement getTreeToggler() {
        return getWebElement().findElement(By.cssSelector(".p-treenode-content .p-tree-toggler"));
    }

    public String getLabelText() {
        return getLabel().getText();
    }

    public WebElement getLabel() {
        return getWebElement().findElement(By.cssSelector(".p-treenode-content .p-treenode-label"));
    }

    public List<TreeNode> getChildren() {
        // we need a xpath selector as selenium doesn't support direct child selector like #findElements(">...")
        return getWebElement()
                .findElements(By.xpath("./ul/li[contains(@class, 'p-treenode')]")).stream()
                .map(e -> new TreeNode(tree, e.getDomAttribute("data-nodepath"), this))
                .collect(Collectors.toList());
    }

    public boolean isExpanded() {
        WebElement children = getWebElement().findElement(By.xpath("./ul"));
        return PrimeSelenium.isElementDisplayed(children);
    }

    public boolean isSelected() {
        return PrimeSelenium.hasCssClass(getWebElement(), Tree.SELECTED_NODE_CLASS);
    }

    public boolean isPartialSelected() {
        return PrimeSelenium.hasCssClass(getWebElement(), Tree.PARTIAL_SELECTED_NODE_CLASS);
    }
}
