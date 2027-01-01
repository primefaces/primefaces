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

import java.io.Serial;

public class CheckboxTreeNodeChildren<T> extends DefaultTreeNodeChildren<T> {

    @Serial private static final long serialVersionUID = 1L;

    public CheckboxTreeNodeChildren(TreeNode<T> parent) {
        super(parent);
    }

    @Override
    protected void updateNodePositions(TreeNode<?> node) {
        super.updateNodePositions(node);

        updateSelectionState(parent);
    }

    @Override
    protected void updateNodePositions(int index, TreeNode<?> node) {
        super.updateNodePositions(index, node);

        updateSelectionState(parent);
    }

    private void updateSelectionState(TreeNode<?> node) {
        boolean allChildrenSelected = true;
        boolean partialSelected = false;
        boolean hasSelectableChild = false;

        for (int i = 0; i < node.getChildCount(); i++) {
            TreeNode childNode = node.getChildren().get(i);

            // like CheckboxTreeNode#propagateSelectionUp, a non-selectable child doesn't count, see #14798
            if (!childNode.isSelectable()) {
                continue;
            }

            boolean childSelected = childNode.isSelected();
            boolean childPartialSelected = childNode.isPartialSelected();
            hasSelectableChild = true;
            allChildrenSelected = allChildrenSelected && childSelected;
            partialSelected = partialSelected || childSelected || childPartialSelected;
        }

        // a non-selectable node, or one whose children are all non-selectable, keeps its state
        boolean derive = node.isSelectable() && (hasSelectableChild || node.getChildCount() == 0);
        if (derive) {
            ((CheckboxTreeNode) node).setSelected(allChildrenSelected, false);

            if (allChildrenSelected) {
                node.setPartialSelected(false);
            }
            else {
                node.setPartialSelected(partialSelected);
            }
        }

        TreeNode parentNode = node.getParent();
        if (parentNode != null) {
            updateSelectionState(parentNode);
        }
    }
}
