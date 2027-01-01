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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultTreeNodeBuilderTest {

    private static final Map<String, List<String>> DATA = Map.of("root", List.of("a", "b"), "a", List.of("a1", "a2"));

    private static List<String> load(String parent) {
        return DATA.getOrDefault(parent, List.of());
    }

    private static boolean isLeaf(String data) {
        return !DATA.containsKey(data);
    }

    private static TreeNode<String> lazyTree() {
        return DefaultTreeNode.<String>builder()
                .data("root")
                .lazy(DefaultTreeNodeBuilderTest::load, DefaultTreeNodeBuilderTest::isLeaf, (data, node) -> node.nodeKey(data))
                .build();
    }

    @Test
    void children() {
        TreeNode<String> root = DefaultTreeNode.<String>builder()
                .child("Documents", documents -> documents
                        .nodeKey("documents")
                        .type("folder")
                        .expanded(true)
                        .child("Work", work -> work.nodeKey("work").selected(true))
                        .child("Home", home -> home.nodeKey("home").selectable(false)))
                .child("Events")
                .build();

        TreeNode<String> documents = root.getChildren().get(0);
        TreeNode<String> home = documents.getChildren().get(1);
        assertEquals("documents", documents.getNodeKey());
        assertEquals("folder", documents.getType());
        assertTrue(documents.isExpanded());
        assertSame(root, documents.getParent());
        assertTrue(documents.getChildren().get(0).isSelected());
        assertFalse(home.isSelectable());
        assertEquals("0_1", home.getPosition());
        assertNull(root.getChildren().get(1).getNodeKey());
        assertNull(root.getPosition());
    }

    @Test
    void recursiveChildren() {
        TreeNode<Object> root = DefaultTreeNode.builder()
                .children(List.of("a", "b"), data -> DATA.get(data), (data, node) -> node.nodeKey("key-" + data))
                .build();

        assertEquals(2, root.getChildCount());
        assertEquals("key-a2", root.getChildren().get(0).getChildren().get(1).getNodeKey());
        assertTrue(root.getChildren().get(1).isLeaf());
    }

    @Test
    void lazy() {
        TreeNode<String> root = lazyTree();
        assertFalse(root.isLoaded());
        assertFalse(root.isLeaf());

        TreeNode<String> a = root.getChildren().get(0);
        assertTrue(root.isLoaded());
        assertEquals("a", a.getNodeKey());
        assertEquals("0", a.getPosition());
        assertFalse(a.isLoaded());
        assertEquals(2, a.getChildCount());
        assertEquals("0_1", a.getChildren().get(1).getPosition());
        assertTrue(root.getChildren().get(1).isLeaf());
        assertEquals(0, root.getChildren().get(1).getChildCount());
    }

    @Test
    void lazyNodesAreSerializable() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        new ObjectOutputStream(out).writeObject(lazyTree());
        @SuppressWarnings("unchecked")
        TreeNode<String> copy = (TreeNode<String>) new ObjectInputStream(new ByteArrayInputStream(out.toByteArray())).readObject();

        assertFalse(copy.isLoaded());
        assertEquals("a", copy.getChildren().get(0).getNodeKey());
    }

    @Test
    void lazyAndNormalNodesCanBeMixed() {
        TreeNode<String> root = lazyTree();
        new DefaultTreeNode<>("normal", root);
        TreeNode<String> normalRoot = new DefaultTreeNode<>("normal", null);
        TreeNode<String> lazy = lazyTree();
        normalRoot.getChildren().add(lazy);

        assertEquals("2", root.getChildren().get(2).getPosition());
        assertEquals("0", lazy.getPosition());
        assertFalse(lazy.isLoaded());
    }

    @Test
    void lazyWithChildrenIsRejected() {
        DefaultTreeNode.Builder<String> builder = DefaultTreeNode.<String>builder()
                .child("a")
                .lazy(DefaultTreeNodeBuilderTest::load, DefaultTreeNodeBuilderTest::isLeaf);
        assertThrows(IllegalStateException.class, builder::build);

        TreeNode<String> root = DefaultTreeNode.<String>builder()
                .data("root")
                .lazy(DefaultTreeNodeBuilderTest::load, DefaultTreeNodeBuilderTest::isLeaf, (data, node) -> node.child("x"))
                .build();
        assertThrows(IllegalStateException.class, root::getChildren);
    }

    @Test
    @SuppressWarnings("deprecation")
    void deprecatedLazyNodeKeepsItsClass() {
        LazyDefaultTreeNode<String> root = new LazyDefaultTreeNode<>("root", DefaultTreeNodeBuilderTest::load,
                DefaultTreeNodeBuilderTest::isLeaf);

        TreeNode<String> a = root.getChildren().get(0);
        assertEquals(LazyDefaultTreeNode.class, a.getClass());
        assertEquals(2, a.getChildCount());
    }

    @Test
    void nodeKey() {
        TreeNode<String> node = new DefaultTreeNode<>("a", null);
        assertThrows(IllegalArgumentException.class, () -> node.setNodeKey(" "));

        TreeNode<String> other = new DefaultTreeNode<>("a", null);
        assertEquals(node, other);
        node.setNodeKey("1");
        assertFalse(node.equals(other));
        node.setNodeKey(null);
        assertEquals(node, other);
    }

    @Test
    void addAllAtIndexUpdatesAllPositions() {
        TreeNode<String> root = new DefaultTreeNode<>("root", null);
        new DefaultTreeNode<>("last", root);
        List<TreeNode<String>> nodes = new ArrayList<>();
        nodes.add(new DefaultTreeNode<>("first"));
        nodes.add(new DefaultTreeNode<>("second"));
        root.getChildren().addAll(0, nodes);

        assertEquals(List.of("0", "1", "2"), root.getChildren().stream().map(TreeNode::getPosition).toList());
    }
}
