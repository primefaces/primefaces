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
import java.util.ArrayList;
import java.util.List;

import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

import lombok.Data;

/**
 * Lazy nodes, {@code loaded} contains the nodes whose children were loaded.
 */
@Named
@ViewScoped
@Data
public class Tree014 implements Serializable {

    private static final long serialVersionUID = 1L;

    private final List<String> loaded = new ArrayList<>();

    private TreeNode<String> root;
    private TreeNode<String> staticRoot;
    private TreeNode<String> emptyRoot;
    private TreeNode<String> tableRoot;
    private List<TreeNode<String>> selection;
    private List<TreeNode<String>> staticSelection;
    private List<TreeNode<String>> tableSelection;

    @PostConstruct
    public void init() {
        reload();
    }

    public void reload() {
        root = create("d");
        staticRoot = create("s");
        emptyRoot = new DefaultTreeNode<>("e");
        new DefaultTreeNode<>("ea", emptyRoot) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isLeaf() {
                return false;
            }
        };
        tableRoot = create("t");
    }

    private TreeNode<String> create(String data) {
        return DefaultTreeNode.<String>builder()
                .data(data)
                .lazy(this::load, child -> child.length() >= 4, (child, node) -> node.nodeKey(child))
                .build();
    }

    private List<String> load(String parent) {
        loaded.add(parent);
        return List.of(parent + "a", parent + "b");
    }

    public String getLoadedText() {
        return String.join(",", loaded);
    }

    public String getSelectionText() {
        return Tree012.toString(selection) + ";" + Tree012.toString(staticSelection) + ";" + Tree012.toString(tableSelection);
    }
}
