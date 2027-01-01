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
package org.primefaces.model;

import java.util.Collections;
import java.util.List;

/**
 * Changes the selection of a checkbox tree in Java, including the state of the children and parents. The component uses
 * the same rules:
 * <ul>
 * <li>Down: the selectable descendants get the same state, a non-selectable node and its subtree are skipped.</li>
 * <li>Up: a selectable node with at least one selectable child is selected if all of its selectable children are
 * selected, and partially selected if only some are (partially) selected. Other nodes keep their state. A
 * non-selectable parent stops the propagation.</li>
 * <li>Children which are not loaded are neither loaded nor considered.</li>
 * </ul>
 */
public final class TreeSelection {

    private TreeSelection() {
        // hide the constructor
    }

    /**
     * Selects or unselects the given node and its descendants, and updates its parents.
     *
     * @param node the node
     * @param selected whether to select the node
     */
    public static void select(TreeNode<?> node, boolean selected) {
        select(node, selected, true, true);
    }

    /**
     * Selects or unselects the given node.
     *
     * @param node the node
     * @param selected whether to select the node
     * @param propagateDown whether to select or unselect the descendants as well
     * @param propagateUp whether to update the parents
     */
    public static void select(TreeNode<?> node, boolean selected, boolean propagateDown, boolean propagateUp) {
        setState(node, selected, false);

        if (propagateDown) {
            for (TreeNode<?> child : getChildrenIfLoaded(node)) {
                if (child.isSelectable()) {
                    select(child, selected, true, false);
                }
            }
        }

        if (propagateUp && node.getParent() != null) {
            update(node.getParent());
        }
    }

    /**
     * Derives the state of the given node and its parents from their children, e.g. after a child was added or removed.
     *
     * @param node the node
     */
    public static void update(TreeNode<?> node) {
        for (TreeNode<?> current = node; current != null && current.isSelectable(); current = current.getParent()) {
            derive(current);
        }
    }

    /**
     * Derives the state of the given node only from its children.
     *
     * @param node the node
     */
    public static void derive(TreeNode<?> node) {
        if (!node.isSelectable()) {
            return;
        }

        boolean hasSelectableChild = false;
        boolean allSelected = true;
        boolean anySelected = false;
        for (TreeNode<?> child : getChildrenIfLoaded(node)) {
            if (child.isSelectable()) {
                hasSelectableChild = true;
                allSelected = allSelected && child.isSelected();
                anySelected = anySelected || child.isSelected() || child.isPartialSelected();
            }
        }

        if (hasSelectableChild) {
            setState(node, allSelected, !allSelected && anySelected);
        }
    }

    private static List<? extends TreeNode<?>> getChildrenIfLoaded(TreeNode<?> node) {
        List<? extends TreeNode<?>> children = node.isLoaded() ? node.getChildren() : null;
        return children == null ? Collections.emptyList() : children;
    }

    private static void setState(TreeNode<?> node, boolean selected, boolean partialSelected) {
        if (node instanceof CheckboxTreeNode<?> checkboxNode) {
            // setSelected(boolean) propagates itself
            checkboxNode.setSelected(selected, false);
        }
        else {
            node.setSelected(selected);
        }
        node.setPartialSelected(partialSelected);
    }
}
