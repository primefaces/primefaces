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
package org.primefaces.showcase.view.data.tree;

import org.primefaces.event.TreeDragDropEvent;
import org.primefaces.model.DefaultTreeNode;
import org.primefaces.model.TreeNode;

import java.io.Serializable;

import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

@Named("treeDNDView")
@ViewScoped
public class DragDropView implements Serializable {

    private TreeNode<String> root1;

    private TreeNode<String> root2;

    private TreeNode<String> selectedNode1;

    private TreeNode<String> selectedNode2;

    @PostConstruct
    public void init() {
        root1 = new DefaultTreeNode<>("Root", null);
        TreeNode<String> node0 = new DefaultTreeNode<>("Node 0", root1);
        TreeNode<String> node1 = new DefaultTreeNode<>("Node 1", root1);
        TreeNode<String> node2 = new DefaultTreeNode<>("Node 2", root1);

        TreeNode<String> node00 = new DefaultTreeNode<>("Node 0.0", node0);
        TreeNode<String> node01 = new DefaultTreeNode<>("Node 0.1", node0);

        TreeNode<String> node10 = new DefaultTreeNode<>("Node 1.0", node1);
        TreeNode<String> node11 = new DefaultTreeNode<>("Node 1.1", node1);

        TreeNode<String> node000 = new DefaultTreeNode<>("Node 0.0.0", node00);
        TreeNode<String> node001 = new DefaultTreeNode<>("Node 0.0.1", node00);
        TreeNode<String> node010 = new DefaultTreeNode<>("Node 0.1.0", node01);

        TreeNode<String> node100 = new DefaultTreeNode<>("Node 1.0.0", node10);

        root2 = new DefaultTreeNode<>("Root2", null);
        TreeNode<String> item0 = new DefaultTreeNode<>("Item 0", root2);
        TreeNode<String> item1 = new DefaultTreeNode<>("Item 1", root2);
        TreeNode<String> item2 = new DefaultTreeNode<>("Item 2", root2);

        TreeNode<String> item00 = new DefaultTreeNode<>("Item 0.0", item0);
    }

    public TreeNode<String> getRoot1() {
        return root1;
    }

    public TreeNode<String> getRoot2() {
        return root2;
    }

    public TreeNode<String> getSelectedNode1() {
        return selectedNode1;
    }

    public void setSelectedNode1(TreeNode<String> selectedNode1) {
        this.selectedNode1 = selectedNode1;
    }

    public TreeNode<String> getSelectedNode2() {
        return selectedNode2;
    }

    public void setSelectedNode2(TreeNode<String> selectedNode2) {
        this.selectedNode2 = selectedNode2;
    }

    public void onDragDrop(TreeDragDropEvent event) {
        TreeNode<?> dragNode = event.getDragNode();
        TreeNode<?> dropNode = event.getDropNode();
        int dropIndex = event.getDropIndex();

        FacesMessage message = new FacesMessage(FacesMessage.SEVERITY_INFO,
                "Dragged " + dragNode.getData(), "Dropped on " + dropNode.getData() + " at " + dropIndex);
        FacesContext.getCurrentInstance().addMessage(null, message);
    }
}
