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

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SuppressWarnings("deprecation")
class TreeSelectionTest {

    private static String state(TreeNode<?> node) {
        StringBuilder state = new StringBuilder(node.isSelected() ? "S" : node.isPartialSelected() ? "P" : "-").append('(');
        node.getChildren().forEach(child -> state.append(state(child)));
        return state.append(')').toString();
    }

    private static void create(Random random, TreeNode<String> checkbox, TreeNode<String> normal, int depth,
            List<CheckboxTreeNode<String>> checkboxNodes, List<TreeNode<String>> normalNodes) {
        int count = depth == 0 ? 3 : random.nextInt(4);
        for (int i = 0; i < count && depth < 4; i++) {
            CheckboxTreeNode<String> checkboxChild = new CheckboxTreeNode<>("n" + i, checkbox);
            TreeNode<String> normalChild = new DefaultTreeNode<>("n" + i, normal);
            checkboxNodes.add(checkboxChild);
            normalNodes.add(normalChild);
            create(random, checkboxChild, normalChild, depth + 1, checkboxNodes, normalNodes);
        }
    }

    /**
     * The same random actions on both kinds of nodes, including non-selectable nodes.
     */
    @Test
    void sameResultAsCheckboxTreeNode() {
        for (int seed = 0; seed < 300; seed++) {
            Random random = new Random(seed);
            CheckboxTreeNode<String> checkboxRoot = new CheckboxTreeNode<>("root");
            TreeNode<String> normalRoot = new DefaultTreeNode<>("root");
            List<CheckboxTreeNode<String>> checkboxNodes = new ArrayList<>();
            List<TreeNode<String>> normalNodes = new ArrayList<>();
            create(random, checkboxRoot, normalRoot, 0, checkboxNodes, normalNodes);
            // the children of a CheckboxTreeNode select an empty parent, so start from the same state
            checkboxRoot.setSelected(false);
            for (int i = 0; i < checkboxNodes.size(); i++) {
                boolean selectable = random.nextInt(5) > 0;
                checkboxNodes.get(i).setSelectable(selectable);
                normalNodes.get(i).setSelectable(selectable);
            }

            for (int i = 0; i < 10; i++) {
                int index = random.nextInt(checkboxNodes.size());
                boolean selected = random.nextBoolean();
                boolean down = random.nextBoolean();
                boolean up = random.nextBoolean();
                checkboxNodes.get(index).setSelected(selected, down, up);
                TreeSelection.select(normalNodes.get(index), selected, down, up);
                assertEquals(state(checkboxRoot), state(normalRoot), "seed " + seed);
            }
        }
    }

    @Test
    void update() {
        TreeNode<String> root = new DefaultTreeNode<>("root");
        TreeNode<String> parent = new DefaultTreeNode<>("parent", root);
        TreeNode<String> child = new DefaultTreeNode<>("child", parent);
        TreeSelection.select(child, true);
        assertTrue(parent.isSelected());

        TreeNode<String> added = new DefaultTreeNode<>("added", parent);
        TreeSelection.update(parent);
        assertFalse(parent.isSelected());
        assertTrue(parent.isPartialSelected());
        assertTrue(root.isPartialSelected());

        parent.getChildren().remove(added);
        TreeSelection.update(parent);
        assertTrue(root.isSelected());
    }
}
