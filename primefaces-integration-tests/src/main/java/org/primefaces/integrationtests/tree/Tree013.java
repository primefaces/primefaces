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

import org.primefaces.event.TreeDragDropEvent;
import org.primefaces.model.DefaultTreeNode;
import org.primefaces.model.TreeNode;

import java.io.Serializable;
import java.util.List;

import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

import lombok.Data;

/**
 * Node keys with drag and drop.
 */
@Named
@ViewScoped
@Data
public class Tree013 implements Serializable {

    private static final long serialVersionUID = 1L;

    private TreeNode<String> root;
    private List<TreeNode<String>> selection;
    private String dropped;

    @PostConstruct
    public void init() {
        root = DefaultTreeNode.<String>builder()
                .child("A", a -> a.nodeKey("a").expanded(true)
                        .child("A1", child -> child.nodeKey("a1"))
                        .child("A2", child -> child.nodeKey("a2")))
                .child("B", node -> node.nodeKey("b").expanded(true)
                        .child("B1", child -> child.nodeKey("b1")))
                .build();
    }

    public void onDrop(TreeDragDropEvent event) {
        dropped = event.getDroppedNode().getData() + " " + event.getDroppedNode().getParent().getData() + " " + event.getDropIndex();
    }

    public String getSelectionText() {
        return Tree012.toString(selection);
    }
}
