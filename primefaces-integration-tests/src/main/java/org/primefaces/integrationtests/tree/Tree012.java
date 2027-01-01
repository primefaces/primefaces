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

import org.primefaces.model.DefaultTreeNode;
import org.primefaces.model.TreeNode;

import java.io.Serializable;
import java.util.List;
import java.util.stream.Collectors;

import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

import lombok.Data;

/**
 * Node keys: {@code dynamicRoot} loads its children lazily, {@code root} is replaced by {@link #reload()}.
 */
@Named
@ViewScoped
@Data
public class Tree012 implements Serializable {

    private static final long serialVersionUID = 1L;

    private TreeNode<String> root;
    private List<TreeNode<String>> selection;

    private TreeNode<String> dynamicRoot;
    private List<TreeNode<String>> dynamicSelection;

    @PostConstruct
    public void init() {
        root = create("Work", "Home.txt");
        dynamicRoot = createLazy(false);
    }

    private static TreeNode<String> create(String... documents) {
        return DefaultTreeNode.<String>builder()
                .child("Documents", node -> {
                    node.nodeKey("documents").expanded(true);
                    for (String document : documents) {
                        node.child(document, child -> child.nodeKey(document));
                    }
                })
                .child("Events", node -> node.nodeKey("events"))
                .build();
    }

    private static TreeNode<String> createLazy(boolean expanded) {
        return DefaultTreeNode.<String>builder()
                .data("")
                .lazy(Tree012::load, data -> data.length() >= 2, (data, node) -> node.nodeKey("key" + data).expanded(expanded && "a".equals(data)))
                .build();
    }

    private static List<String> load(String parent) {
        return List.of(parent + "a", parent + "b");
    }

    public void reload() {
        root = create("New", "Home.txt", "Work");
        dynamicRoot = createLazy(true);
    }

    public static String toString(List<TreeNode<String>> nodes) {
        return nodes == null ? "" : nodes.stream().map(TreeNode::getData).sorted().collect(Collectors.joining(","));
    }

    public String getSelectionText() {
        return toString(selection);
    }

    public String getDynamicSelectionText() {
        return toString(dynamicSelection);
    }
}
