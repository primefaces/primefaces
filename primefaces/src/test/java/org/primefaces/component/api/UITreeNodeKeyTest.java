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
package org.primefaces.component.api;

import org.primefaces.component.tree.Tree;
import org.primefaces.component.tree.UITreeNode;
import org.primefaces.mock.CollectingResponseWriter;
import org.primefaces.mock.FacesContextMock;
import org.primefaces.model.DefaultTreeNode;
import org.primefaces.model.LazyTreeNode;
import org.primefaces.model.TreeNode;
import org.primefaces.model.TreeNodeChildren;
import org.primefaces.model.TreeSelection;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.el.ValueExpression;
import jakarta.faces.FacesException;
import jakarta.faces.event.PhaseId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UITreeNodeKeyTest {

    private static final Map<String, List<String>> LAZY = Map.of("root", List.of("p", "q"), "p", List.of("c1", "c2"));

    private FacesContextMock context;
    private Tree tree;
    private final AtomicReference<Object> selection = new AtomicReference<>();
    private PhaseId phaseId = PhaseId.RENDER_RESPONSE;

    @BeforeEach
    void setup() {
        context = new FacesContextMock(new CollectingResponseWriter()) {
            @Override
            public PhaseId getCurrentPhaseId() {
                return phaseId;
            }
        };

        ValueExpression selectionVE = mock(ValueExpression.class);
        when(selectionVE.getType(any())).thenReturn((Class) List.class);
        when(selectionVE.getValue(any())).thenAnswer(invocation -> selection.get());
        doAnswer(invocation -> {
            selection.set(invocation.getArgument(1));
            return null;
        }).when(selectionVE).setValue(any(), any());

        tree = new Tree();
        tree.setId("tree");
        tree.setVar("data");
        tree.setNodeVar("node");
        tree.setSelectionMode("checkbox");
        tree.setValueExpression("selection", selectionVE);

        UITreeNode uiTreeNode = new UITreeNode();
        uiTreeNode.setType(DefaultTreeNode.DEFAULT_TYPE);
        tree.getChildren().add(uiTreeNode);
    }

    /** p (c1, c2), q */
    private static TreeNode<String> model(String... children) {
        return DefaultTreeNode.<String>builder()
                .child("p", p -> {
                    p.nodeKey("p");
                    for (String child : children) {
                        p.child(child, c -> c.nodeKey(child));
                    }
                })
                .child("q", q -> q.nodeKey("q"))
                .build();
    }

    private TreeNode<?> node(String nodePath) {
        return tree.setRequiredNodePath(tree.getValue(), nodePath);
    }

    private void render(TreeNode<?> root) {
        tree.setValue(root);
        phaseId = PhaseId.RENDER_RESPONSE;
        tree.prepareModel();
    }

    private void submit(String... nodePaths) {
        phaseId = PhaseId.APPLY_REQUEST_VALUES;
        List<TreeNode<?>> nodes = tree.decodeSelectedNodes(tree.getValue(), nodePaths, tree.getSelection());
        boolean single = "single".equals(tree.getSelectionMode());
        tree.setSelection(single ? (nodes.isEmpty() ? null : nodes.get(0)) : nodes);
        phaseId = PhaseId.UPDATE_MODEL_VALUES;
        tree.updateSelection(context);
    }

    @Test
    void escapingIsInjective() {
        assertEquals("file-x2e-txt", UITree.escapeNodeKey("file.txt"));
        assertEquals("a-b-1", UITree.escapeNodeKey("a-b-1"));
        assertEquals("-x72-oot", UITree.escapeNodeKey("root"));
        assertEquals("-x1f600-", UITree.escapeNodeKey("\uD83D\uDE00"));

        Map<String, String> keys = new HashMap<>();
        List<String> current = List.of("");
        for (int length = 0; length < 6; length++) {
            current = current.stream().flatMap(prefix -> "-x2e._".chars().mapToObj(c -> prefix + (char) c)).toList();
            for (String key : current) {
                String escaped = UITree.escapeNodeKey(key);
                assertTrue(escaped.matches("[a-z0-9-]+"), escaped);
                assertNull(keys.put(escaped, key), escaped);
            }
        }
    }

    @Test
    void nodePathsAreBuiltFromTheModel() {
        TreeNode<String> root = model("c1", "c2");
        tree.setValue(root);

        TreeNode<?> c2 = root.getChildren().get(0).getChildren().get(1);
        assertEquals("p_c2", tree.getNodePath(c2));
        assertSame(c2, node("p_c2"));
        assertEquals("root", tree.getNodePath(root));
        assertEquals("0_1", c2.getPosition());

        root.getChildren().get(0).getChildren().remove(c2);
        assertNull(tree.getNodePath(c2));
        assertThrows(FacesException.class, () -> node("p_c2"));
    }

    @Test
    void nodePathsAreBuiltFromTheTag() {
        ValueExpression nodeKeyVE = mock(ValueExpression.class);
        when(nodeKeyVE.getValue(any())).thenAnswer(invocation -> "id." + context.getExternalContext().getRequestMap().get("data"));
        tree.setValueExpression("nodeKey", nodeKeyVE);

        TreeNode<String> root = new DefaultTreeNode<>("root");
        TreeNode<String> a = new DefaultTreeNode<>("a", root);
        TreeNode<String> b = new DefaultTreeNode<>("b", a);
        tree.setValue(root);
        context.getExternalContext().getRequestMap().put("data", "outer");

        assertEquals("id-x2e-a_id-x2e-b", tree.getNodePath(b));
        assertEquals("outer", context.getExternalContext().getRequestMap().get("data"));
        assertSame(b, node("id-x2e-a_id-x2e-b"));
    }

    @Test
    void mixedTreesAreRejected() {
        TreeNode<String> root = model("c1");
        new DefaultTreeNode<>("x", root);
        tree.setValue(root);
        assertThrows(FacesException.class, () -> tree.childNodePath(root, root.getChildren().get(2), 2, null));

        TreeNode<String> withoutKeys = new DefaultTreeNode<>("root");
        new DefaultTreeNode<>("x", withoutKeys);
        new DefaultTreeNode<>("y", withoutKeys).setNodeKey("y");
        tree.setValue(withoutKeys);
        assertEquals("1", tree.childNodePath(withoutKeys, withoutKeys.getChildren().get(1), 1, null));
    }

    @Test
    void emptyTreeGetsKeysWithItsFirstNode() {
        TreeNode<String> root = new DefaultTreeNode<>("root");
        render(root);
        assertFalse(tree.hasNodeKeys());

        new DefaultTreeNode<>("a", root).setNodeKey("a");
        render(root);
        assertEquals("a", tree.childNodePath(root, root.getChildren().get(0), 0, null));
    }

    @Test
    void invalidAndAmbiguousNodePaths() {
        tree.setValue(model("c", "c"));
        FacesException e = assertThrows(FacesException.class, () -> node("p_c"));
        assertTrue(e.getMessage().contains("not unique"), e.getMessage());

        TreeNode<String> withoutKeys = new DefaultTreeNode<>("root");
        new DefaultTreeNode<>("x", withoutKeys);
        tree.setValue(withoutKeys);
        for (String nodePath : new String[] {"1", "-1", "p_c", "", "0_0", "_"}) {
            assertThrows(FacesException.class, () -> node(nodePath), nodePath);
        }
    }

    @Test
    void changesDuringTheRequestAreFound() {
        TreeNode<String> root = model("c1");
        tree.setValue(root);
        node("p_c1");

        TreeNode<String> p = root.getChildren().get(0);
        TreeNode<String> c2 = new DefaultTreeNode<>("c2", p);
        c2.setNodeKey("c2");
        assertSame(c2, node("p_c2"));
        c2.setNodeKey("c3");
        assertSame(c2, node("p_c3"));
        assertThrows(FacesException.class, () -> node("p_c2"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"single", "multiple", "checkbox"})
    void selectionIsKeptInNewModel(String selectionMode) {
        tree.setSelectionMode(selectionMode);
        render(model("c1", "c2"));
        submit("p_c2");

        render(model("new", "c2", "c1"));

        TreeNode<?> c2 = node("p_c2");
        assertTrue(c2.isSelected());
        assertFalse(node("p_c1").isSelected());
        assertSame(c2, "single".equals(selectionMode) ? selection.get() : ((List<?>) selection.get()).get(0));
        assertEquals("p_c2", tree.getSelectedNodePathsAsString());
    }

    @Test
    void selectionIsKeptIfTheSameRootIsFilledAgain() {
        TreeNode<String> root = model("c1", "c2");
        render(root);
        submit("p_c2");

        TreeNode<String> reloaded = model("c1", "c2");
        root.getChildren().clear();
        root.getChildren().addAll(reloaded.getChildren());
        render(root);

        assertTrue(node("p_c2").isSelected());
        assertTrue(node("p").isPartialSelected());
        assertSame(node("p_c2"), ((List<?>) selection.get()).get(0));
    }

    @Test
    void preselectionOfNewModelWins() {
        render(model("c1", "c2"));
        submit("p_c2");

        TreeNode<String> root = model("c1", "c2");
        root.getChildren().get(1).setSelected(true);
        render(root);

        assertEquals("q", tree.getSelectedNodePathsAsString());
    }

    @Test
    void removedNodesAreNotKept() {
        render(model("c1", "c2"));
        submit("p_c2");
        render(model("c1"));
        assertNull(selection.get());
    }

    @Test
    void newChildIsNotSelectedByKeptParent() {
        render(model("c1"));
        submit("p", "p_c1");

        render(model("c1", "c2"));

        assertFalse(node("p_c2").isSelected());
        assertFalse(node("p").isSelected());
        assertTrue(node("p").isPartialSelected());
        assertEquals("p_c1", tree.getSelectedNodePathsAsString());
    }

    @Test
    void parentIsSelectedIfItsUnselectedChildIsGone() {
        render(model("c1", "c2"));
        submit("p_c1");

        render(model("c1"));

        assertTrue(node("p").isSelected());
        assertEquals("p_c1,p", tree.getSelectedNodePathsAsString());
    }

    @Test
    void newChildIsNotSelectedBySubmittedParent() {
        render(model("c1"));
        // the model is loaded again in the next request
        tree.setValue(model("c1", "c2"));
        submit("p", "p_c1");
        assertFalse(node("p_c2").isSelected());
        assertTrue(node("p").isPartialSelected());
        render(tree.getValue());
        assertEquals("p_c1", tree.getSelectedNodePathsAsString());
    }

    @Test
    void withoutKeysTheSelectionIsNotKept() {
        TreeNode<String> root = new DefaultTreeNode<>("root");
        new DefaultTreeNode<>("a", root);
        render(root);
        submit("0");
        assertEquals(1, ((List<?>) selection.get()).size());

        TreeNode<String> newRoot = new DefaultTreeNode<>("root");
        new DefaultTreeNode<>("a", newRoot);
        render(newRoot);
        assertNull(selection.get());
    }

    @Test
    void preselectionIsPropagated() {
        TreeNode<String> root = model("c1", "c2");
        root.getChildren().get(0).setSelected(true);
        render(root);
        assertEquals("p,p_c1,p_c2", tree.getSelectedNodePathsAsString());

        root = model("c1", "c2");
        root.getChildren().get(0).getChildren().get(0).setSelected(true);
        render(root);
        assertTrue(node("p").isPartialSelected());
        assertEquals("p_c1", tree.getSelectedNodePathsAsString());
    }

    @Test
    void preselectionIsNotPropagatedIfDisabled() {
        tree.setPropagateSelectionDown(false);
        TreeNode<String> root = model("c1", "c2");
        root.getChildren().get(0).setSelected(true);
        render(root);
        assertEquals("p", tree.getSelectedNodePathsAsString());

        tree.setPropagateSelectionUp(false);
        root = model("c1");
        root.getChildren().get(0).getChildren().get(0).setSelected(true);
        render(root);
        assertFalse(node("p").isSelected());
    }

    @Test
    void unselectedChildStaysUnselectedWithoutPropagationUp() {
        tree.setPropagateSelectionUp(false);
        render(model("c1", "c2"));
        submit("p", "p_c1", "p_c2");
        submit("p", "p_c2");
        assertTrue(node("p").isSelected());
        assertFalse(node("p_c1").isSelected());

        // also if the model is loaded in every request
        tree.setValue(model("c1", "c2"));
        submit("p", "p_c2");
        render(tree.getValue());
        assertFalse(node("p_c1").isSelected());
        assertEquals("p,p_c2", tree.getSelectedNodePathsAsString());
    }

    @Test
    void parentSelectedAloneStaysSelectedInNewModel() {
        tree.setPropagateSelectionDown(false);
        for (int i = 0; i < 3; i++) {
            tree.setValue(model("c1", "c2"));
            submit("p");
            render(tree.getValue());
            assertEquals("p", tree.getSelectedNodePathsAsString());
            assertFalse(node("p_c1").isSelected());
        }
    }

    private static TreeNode<String> lazyModel(AtomicInteger loads) {
        return DefaultTreeNode.<String>builder()
                .data("root")
                .lazy(data -> {
                    loads.incrementAndGet();
                    return LAZY.get(data);
                }, data -> !LAZY.containsKey(data), (data, node) -> node.nodeKey(data))
                .build();
    }

    @Test
    void lazyChildrenOfSelectedNode() {
        tree.setDynamic(true);
        AtomicInteger loads = new AtomicInteger();
        render(lazyModel(loads));
        submit("p");
        assertEquals(1, loads.get());

        // expand
        phaseId = PhaseId.RENDER_RESPONSE;
        TreeNode<?> p = node("p");
        expand(p);
        assertEquals(2, loads.get());
        assertEquals("p,p_c1,p_c2", tree.getSelectedNodePathsAsString());

        // unselect c1
        submit("p_c2");
        assertFalse(node("p_c1").isSelected());
        assertTrue(p.isPartialSelected());
        assertEquals("p_c2", tree.getSelectedNodePathsAsString());

        // only expanded nodes are loaded to keep the selection
        loads.set(0);
        TreeNode<String> expanded = lazyModel(loads);
        expanded.getChildren().get(0).setExpanded(true);
        render(expanded);
        assertEquals(2, loads.get());
        assertEquals("p_c2", tree.getSelectedNodePathsAsString());
        assertFalse(node("p_c1").isSelected());

        loads.set(0);
        render(lazyModel(loads));
        assertEquals(1, loads.get());
        assertNull(tree.getSelectedNodePathsAsString());
    }

    @Test
    void copyOfUnloadedNodeIsNotLoaded() {
        AtomicInteger loads = new AtomicInteger();
        tree.setValue(lazyModel(loads));
        TreeNode<?> copy = tree.createCopyOfTreeNode(node("p"));
        assertEquals(1, loads.get());
        assertEquals("p", copy.getNodeKey());
        assertFalse(copy.isLoaded());
        assertEquals(2, copy.getChildCount());
    }

    /** Returns {@code null} instead of an empty list. */
    private static class NullChildrenNode extends DefaultTreeNode<String> {
        private static final long serialVersionUID = 1L;

        NullChildrenNode(String data, TreeNode<String> parent) {
            super(data, parent);
        }

        @Override
        public TreeNodeChildren<String> getChildren() {
            TreeNodeChildren<String> children = super.getChildren();
            return children.isEmpty() ? null : children;
        }
    }

    @Test
    void childrenCanBeNull() {
        TreeNode<String> root = new DefaultTreeNode<>("root");
        new NullChildrenNode("a", root).setSelected(true);
        new NullChildrenNode("b", root);
        render(root);
        assertEquals("0", tree.getSelectedNodePathsAsString());
        submit("0", "1");
        assertEquals(2, ((List<?>) selection.get()).size());
    }

    /** Loads its children itself. */
    @SuppressWarnings("deprecation")
    private static class CustomLazyNode extends DefaultTreeNode<String> implements LazyTreeNode {
        private static final long serialVersionUID = 1L;
        private boolean loaded;

        CustomLazyNode(TreeNode<String> parent) {
            super("lazy", parent);
        }

        @Override
        public boolean isLoaded() {
            return loaded;
        }

        @Override
        public int getChildCount() {
            return getChildren().size();
        }

        @Override
        public TreeNodeChildren<String> getChildren() {
            TreeNodeChildren<String> children = super.getChildren();
            if (!loaded && children.isEmpty()) {
                children.add(new DefaultTreeNode<>("x"));
                children.add(new DefaultTreeNode<>("y"));
                loaded = true;
            }
            return children;
        }
    }

    @Test
    void customLazyNode() {
        TreeNode<String> root = new DefaultTreeNode<>("root");
        TreeNode<String> lazy = new CustomLazyNode(root);
        tree.setValue(root);
        assertEquals(2, tree.createCopyOfTreeNode(lazy).getChildCount());
        assertEquals("0_1", lazy.getChildren().get(1).getPosition());
    }

    @Test
    void nodeMovedToAnotherTreeDoesNotSelectAnotherNode() {
        tree.setSelectionMode("multiple");
        TreeNode<String> root = model("readme");
        TreeNode<String> other = new DefaultTreeNode<>("readme", root);
        other.setNodeKey("readme");
        render(root);
        submit("p_readme");

        TreeNode<String> target = new DefaultTreeNode<>("target");
        target.setPosition(UITree.ROOT_NODE_PATH);
        TreeNode<String> moved = root.getChildren().get(0).getChildren().get(0);
        target.getChildren().add(moved);
        root.getChildren().get(0).getChildren().remove(moved);
        render(root);
        assertFalse(other.isSelected());
        assertNull(selection.get());
    }

    @Test
    void preselectedLazyRootChildrenWithTagKey() {
        tree.setSelectionMode("multiple");
        ValueExpression nodeKeyVE = mock(ValueExpression.class);
        when(nodeKeyVE.getValue(any())).thenAnswer(invocation -> context.getExternalContext().getRequestMap().get("data"));
        tree.setValueExpression("nodeKey", nodeKeyVE);
        render(DefaultTreeNode.<String>builder()
                .data("root")
                .lazy(LAZY::get, data -> !LAZY.containsKey(data), (data, node) -> node.selected("q".equals(data)))
                .build());
        assertEquals("q", tree.getSelectedNodePathsAsString());
    }

    @Test
    void hiddenChildSelectedByItsParentStaysSelected() {
        boolean[] filtered = {true};
        Tree filteredTree = new Tree() {
            @Override
            public boolean isNodeVisible(TreeNode<?> node) {
                return !filtered[0] || !"c2".equals(node.getData());
            }
        };
        filteredTree.setId("filtered");
        filteredTree.setVar("data");
        filteredTree.setSelectionMode("checkbox");
        filteredTree.setValueExpression("selection", tree.getValueExpression("selection"));
        tree = filteredTree;
        render(model("c1", "c2"));
        submit("p", "p_c1");
        assertTrue(node("p_c2").isSelected());

        // the filter is cleared, but the browser still doesn't know that c2 is selected
        filtered[0] = false;
        submit("p", "p_c1");
        assertTrue(node("p_c2").isSelected());
        assertTrue(node("p").isSelected());

        // unselected by the user
        submit("p_c1");
        assertFalse(node("p_c2").isSelected());
        assertTrue(node("p").isPartialSelected());
    }

    @Test
    void expandingAddsChildrenOfSelectedNodeToTheSelection() {
        tree.setDynamic(true);
        render(model("c1", "c2"));
        submit("p");
        phaseId = PhaseId.RENDER_RESPONSE;
        expand(node("p"));
        assertEquals("p,p_c1,p_c2", tree.getSelectedNodePathsAsString());
    }

    private void expand(TreeNode<?> node) {
        boolean loaded = node.isLoaded();
        node.setExpanded(true);
        tree.updateSelectionAfterExpand(node, loaded);
    }

    @Test
    void childUnselectedAfterSelectRequestStaysUnselected() {
        tree.setPropagateSelectionUp(false);
        render(model("c1", "c2"));

        // like the renderer does when the user selects p
        phaseId = PhaseId.APPLY_REQUEST_VALUES;
        tree.setSelection(tree.decodeSelectedNodes(tree.getValue(), new String[] {"p"}, null));
        tree.addDescendantsToSelection(node("p"), true);
        tree.updateSelection(context);
        assertEquals("p,p_c1,p_c2", tree.getSelectedNodePathsAsString());

        submit("p", "p_c2");
        assertFalse(node("p_c1").isSelected());
        assertEquals("p,p_c2", tree.getSelectedNodePathsAsString());
    }

    @Test
    void selectedNodeWithSelectedNodeBelowUnselectableChild() {
        TreeNode<String> root = model("c1", "c2");
        TreeNode<String> c1 = root.getChildren().get(0).getChildren().get(0);
        c1.setSelectable(false);
        new DefaultTreeNode<>("g", c1).setNodeKey("g");
        render(root);
        submit("p_c1_g");

        phaseId = PhaseId.APPLY_REQUEST_VALUES;
        tree.setSelection(tree.decodeSelectedNodes(root, new String[] {"p_c1_g", "p"}, tree.getSelection()));
        tree.addDescendantsToSelection(node("p"), true);
        tree.updateSelection(context);
        assertTrue(node("p").isSelected());
        assertTrue(node("p_c2").isSelected());
        assertFalse(c1.isSelected());
    }

    @Test
    void lazyChildSelectedByConfigurer() {
        render(DefaultTreeNode.<String>builder()
                .lazy(data -> data == null ? List.of("p") : List.of("c1", "c2"), data -> data != null && data.startsWith("c"),
                        (data, child) -> child.nodeKey(data).selected("c1".equals(data)))
                .build());
        phaseId = PhaseId.RENDER_RESPONSE;
        expand(node("p"));
        assertEquals("p_c1", tree.getSelectedNodePathsAsString());
        assertFalse(node("p_c2").isSelected());
    }

    @Test
    void submittedNodeBelowUnloadedParentOfUnselectableNode() {
        AtomicInteger loads = new AtomicInteger();
        render(lazyModel(loads));
        TreeNode<?> c1 = node("p_c1");
        c1.setSelectable(false);
        List<TreeNode<?>> previousSelection = List.of(c1);

        tree.setValue(lazyModel(loads));
        List<TreeNode<?>> nodes = tree.decodeSelectedNodes(tree.getValue(), new String[] {"p_c2"}, previousSelection);
        assertEquals(List.of(node("p_c2")), nodes);
    }

    @Test
    void selectedRootIsKept() {
        tree.setSelectionMode("single");
        render(model("c1"));
        selection.set(tree.getValue());

        TreeNode<String> reloaded = model("c1");
        render(reloaded);
        assertSame(reloaded, selection.get());

        // not part of any model
        selection.set(new DefaultTreeNode<>("x"));
        render(model("c1"));
        assertNull(selection.get());
    }

    @Test
    void stateSetInJavaIsKept() {
        TreeNode<String> root = model("c1", "c2");
        render(root);
        TreeSelection.select(root.getChildren().get(0), true);
        tree.refreshSelection();
        assertEquals("p,p_c1,p_c2", tree.getSelectedNodePathsAsString());
    }
}
