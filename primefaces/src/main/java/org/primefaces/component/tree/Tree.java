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
package org.primefaces.component.tree;

import org.primefaces.PrimeFaces;
import org.primefaces.cdk.api.FacesComponentHandler;
import org.primefaces.cdk.api.FacesComponentInfo;
import org.primefaces.event.NodeCollapseEvent;
import org.primefaces.event.NodeExpandEvent;
import org.primefaces.event.NodeSelectEvent;
import org.primefaces.event.NodeUnselectEvent;
import org.primefaces.event.TreeDragDropEvent;
import org.primefaces.model.CheckboxTreeNode;
import org.primefaces.model.DefaultTreeNode;
import org.primefaces.model.TreeNode;
import org.primefaces.util.Constants;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.el.MethodExpression;
import jakarta.faces.FacesException;
import jakarta.faces.application.ResourceDependency;
import jakarta.faces.component.FacesComponent;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.AjaxBehaviorEvent;
import jakarta.faces.event.FacesEvent;
import jakarta.faces.event.PhaseId;

@FacesComponent(value = Tree.COMPONENT_TYPE, namespace = Tree.COMPONENT_FAMILY)
@FacesComponentInfo(description = "Tree is is used for displaying hierarchical data and creating site navigations.")
@FacesComponentHandler(TreeHandler.class)
@ResourceDependency(library = "primefaces", name = "components.css")
@ResourceDependency(library = "primefaces", name = "jquery/jquery.js")
@ResourceDependency(library = "primefaces", name = "core.js")
@ResourceDependency(library = "primefaces", name = "components.js")
public class Tree extends TreeBaseImpl {

    public static final String COMPONENT_TYPE = "org.primefaces.component.Tree";

    public static final String FILTER_CLASS = "p-tree-filter p-inputfield p-inputtext p-component p-state-default";
    public static final String FILTER_CONTAINER = "p-tree-filter-container";
    public static final String CONTAINER_CLASS = "p-tree p-component p-component-content";
    public static final String CONTAINER_RTL_CLASS = "p-tree p-tree-rtl p-component p-component-content";
    public static final String HORIZONTAL_CONTAINER_CLASS = "p-tree p-tree-horizontal p-component p-component-content";
    public static final String HORIZONTAL_CONTAINER_RTL_CLASS = "p-tree p-tree-horizontal p-tree-rtl p-component p-component-content";
    public static final String ROOT_NODES_CLASS = "p-tree-container";
    public static final String PARENT_NODE_CLASS = "p-treenode p-treenode-parent";
    public static final String LEAF_NODE_CLASS = "p-treenode p-treenode-leaf";
    public static final String CHILDREN_NODES_CLASS = "p-treenode-children";
    public static final String NODE_CONTENT_CLASS_V = "p-treenode-content";
    public static final String SELECTABLE_NODE_CONTENT_CLASS_V = "p-treenode-content p-tree-selectable";
    public static final String NODE_CONTENT_CLASS_H = "p-treenode-content p-state-default";
    public static final String SELECTABLE_NODE_CONTENT_CLASS_H = "p-treenode-content p-tree-selectable p-state-default";
    public static final String TOGGLER_CLASS_V = "p-tree-toggler p-icon p-tree-toggle-icon";
    public static final String TOGGLER_CLASS_H = "p-tree-toggler p-icon p-tree-horizontal-toggle-icon";
    public static final String FILTER_ICON_CLASS = "p-icon p-icon-search p-tree-filter-icon";
    public static final String LEAF_ICON_CLASS = "p-treenode-leaf-icon";
    public static final String NODE_ICON_CLASS = "p-custom-icon p-treenode-icon";
    public static final String NODE_LABEL_CLASS = "p-treenode-label";

    private Map<String, UITreeNode> nodes;
    private TreeNode<?> dragNode;
    private TreeNode<?>[] dragNodes;
    private TreeNode<?>[] droppedNodes;
    private TreeNode<?> dropNode;
    private boolean retValOnDrop = true;
    private List<String> filteredNodePaths = new ArrayList<>();

    public UITreeNode getUITreeNodeByType(String type) {
        UITreeNode node = getTreeNodes().get(type);

        if (node == null) {
            throw new jakarta.faces.FacesException("Unsupported tree node type:" + type);
        }
        else {
            return node;
        }
    }

    public boolean isFiltering() {
        return getValueExpression("filterBy") != null || getFilterFunction() != null;
    }

    public boolean isNodeExpandRequest(FacesContext context) {
        return context.getExternalContext().getRequestParameterMap().containsKey(getClientId(context) + "_expandNode");
    }

    public boolean isSelectionRequest(FacesContext context) {
        return context.getExternalContext().getRequestParameterMap().containsKey(getClientId(context) + "_instantSelection");
    }

    public boolean isFilterRequest(FacesContext context) {
        return context.getExternalContext().getRequestParameterMap().containsKey(getClientId(context) + "_filtering");
    }

    public Map<String, UITreeNode> getTreeNodes() {
        if (nodes == null) {
            nodes = new HashMap<>();
            for (UIComponent child : getChildren()) {
                if (child instanceof UITreeNode node) {
                    nodes.put(node.getType(), node);
                }
            }
        }

        return nodes;
    }

    @Override
    public void queueEvent(FacesEvent event) {
        FacesContext context = getFacesContext();

        if (isAjaxBehaviorEventSource(event)) {
            Map<String, String> params = context.getExternalContext().getRequestParameterMap();
            String eventName = params.get(Constants.RequestParams.PARTIAL_BEHAVIOR_EVENT_PARAM);
            String clientId = getClientId(context);
            FacesEvent wrapperEvent = null;
            AjaxBehaviorEvent behaviorEvent = (AjaxBehaviorEvent) event;
            TreeNode<?> root = getValue();

            if (isAjaxBehaviorEvent(event, ClientBehaviorEventKeys.expand)) {
                TreeNode<?> expandedNode = setRequiredNodePath(root, params.get(clientId + "_expandNode"));
                expandedNode.setExpanded(true);

                wrapperEvent = new NodeExpandEvent(this, behaviorEvent.getBehavior(), expandedNode);
            }
            else if (isAjaxBehaviorEvent(event, ClientBehaviorEventKeys.collapse)) {
                TreeNode<?> collapsedNode = setRequiredNodePath(root, params.get(clientId + "_collapseNode"));
                collapsedNode.setExpanded(false);

                wrapperEvent = new NodeCollapseEvent(this, behaviorEvent.getBehavior(), collapsedNode);
            }
            else if (isAjaxBehaviorEvent(event, ClientBehaviorEventKeys.select)) {
                TreeNode<?> selectedNode = setRequiredNodePath(root, params.get(clientId + "_instantSelection"));

                wrapperEvent = new NodeSelectEvent(this, behaviorEvent.getBehavior(), selectedNode);
            }
            else if (isAjaxBehaviorEvent(event, ClientBehaviorEventKeys.unselect)) {
                TreeNode<?> unselectedNode = setRequiredNodePath(root, params.get(clientId + "_instantUnselection"));

                wrapperEvent = new NodeUnselectEvent(this, behaviorEvent.getBehavior(), unselectedNode);
            }
            else if (isAjaxBehaviorEvent(event, ClientBehaviorEventKeys.dragdrop)) {
                if (!retValOnDrop) {
                    return;
                }

                int dndIndex = Integer.parseInt(params.get(clientId + "_dndIndex"));
                boolean isDroppedNodeCopy = Boolean.parseBoolean(params.get(clientId + "_isDroppedNodeCopy"));

                if (isMultipleDrag()) {
                    wrapperEvent = new TreeDragDropEvent(this, behaviorEvent.getBehavior(), dragNodes, droppedNodes, dropNode, dndIndex,
                            isDroppedNodeCopy);
                }
                else {
                    wrapperEvent = new TreeDragDropEvent(this, behaviorEvent.getBehavior(), dragNode, droppedNodes[0], dropNode, dndIndex,
                            isDroppedNodeCopy);
                }
            }
            else if (isAjaxBehaviorEvent(event, ClientBehaviorEventKeys.contextMenu)) {
                TreeNode<?> node = setRequiredNodePath(root, params.get(clientId + "_contextMenuNode"));

                wrapperEvent = new NodeSelectEvent(this, behaviorEvent.getBehavior(), node, true);
            }
            else if (isAjaxBehaviorEvent(event, ClientBehaviorEventKeys.filter)) {
                wrapperEvent = behaviorEvent;
            }

            if (wrapperEvent == null) {
                throw new FacesException("Component " + this.getClass().getName() + " does not support event " + eventName + "!");
            }

            wrapperEvent.setPhaseId(behaviorEvent.getPhaseId());

            super.queueEvent(wrapperEvent);

            setNodePath(root, null);
        }
        else {
            super.queueEvent(event);
        }
    }

    private boolean isToggleRequest(FacesContext context) {
        Map<String, String> params = context.getExternalContext().getRequestParameterMap();
        String clientId = getClientId(context);

        return params.get(clientId + "_expandNode") != null || params.get(clientId + "_collapseNode") != null;
    }

    public boolean isDragDropRequest(FacesContext context) {
        Map<String, String> params = context.getExternalContext().getRequestParameterMap();
        String clientId = getClientId(context);
        String source = context.getExternalContext().getRequestParameterMap().get(Constants.RequestParams.PARTIAL_SOURCE_PARAM);

        return clientId.equals(source) && params.get(clientId + "_dragdrop") != null;
    }

    private boolean shouldSkipNodes(FacesContext context) {
        return isToggleRequest(context) || isDragDropRequest(context);
    }

    @Override
    public void processDecodes(FacesContext context) {
        if (!isRendered() || isDisabled()) {
            return;
        }
        if (shouldSkipNodes(context)) {
            decode(context);
        }
        else {
            super.processDecodes(context);
        }
    }

    @Override
    public void processValidators(FacesContext context) {
        if (!shouldSkipNodes(context)) {
            super.processValidators(context);
        }
    }

    @Override
    public void processUpdates(FacesContext context) {
        if (shouldSkipNodes(context)) {
            if (isSelectionEnabled()) {
                updateSelection(context);
            }
        }
        else {
            super.processUpdates(context);
        }
    }

    TreeNode<?> getDragNode() {
        return dragNode;
    }

    void setDragNode(TreeNode<?> dragNode) {
        this.dragNode = dragNode;
    }

    TreeNode<?>[] getDragNodes() {
        return dragNodes;
    }

    void setDragNodes(TreeNode<?>[] dragNodes) {
        this.dragNodes = dragNodes;
    }

    void setDroppedNodes(TreeNode<?>[] droppedNodes) {
        this.droppedNodes = droppedNodes;
    }

    TreeNode<?> getDropNode() {
        return dropNode;
    }

    void setDropNode(TreeNode<?> dropNode) {
        this.dropNode = dropNode;
    }

    @Override
    protected boolean shouldVisitNode(TreeNode<?> node) {
        return !isDynamic() || (node.isExpanded() || node.getParent() == null);
    }

    @Override
    protected void processColumnChildren(FacesContext context, PhaseId phaseId, TreeNode<?> node, String nodePath) {
        setRowNode(node, nodePath);
        TreeNode<?> treeNode = getRowNode();

        if (treeNode == null) {
            return;
        }

        String treeNodeType = treeNode.getType();

        for (UIComponent child : getChildren()) {
            if (child instanceof UITreeNode uiTreeNode && child.isRendered()) {

                if (!treeNodeType.equals(uiTreeNode.getType())) {
                    continue;
                }

                for (UIComponent grandkid : child.getChildren()) {
                    if (!grandkid.isRendered()) {
                        continue;
                    }

                    if (phaseId == PhaseId.APPLY_REQUEST_VALUES) {
                        grandkid.processDecodes(context);
                    }
                    else if (phaseId == PhaseId.PROCESS_VALIDATIONS) {
                        grandkid.processValidators(context);
                    }
                    else if (phaseId == PhaseId.UPDATE_MODEL_VALUES) {
                        grandkid.processUpdates(context);
                    }
                    else {
                        throw new IllegalArgumentException();
                    }
                }
            }
        }
    }

    public TreeNode<?> createCopyOfTreeNode(TreeNode<?> node) {
        TreeNode newNode;
        boolean unloaded = !node.isLoaded() && node instanceof DefaultTreeNode<?> defaultNode && defaultNode.isLazy();
        if (unloaded) {
            // the copy loads its children itself
            newNode = ((DefaultTreeNode<?>) node).copyUnloaded();
        }
        else if (node instanceof CheckboxTreeNode) {
            newNode = new CheckboxTreeNode<>(node.getData());
        }
        else {
            newNode = new DefaultTreeNode<>(node.getData());
        }

        newNode.setNodeKey(node.getNodeKey());
        newNode.setType(node.getType());
        newNode.setSelectable(node.isSelectable());
        newNode.setExpanded(node.isExpanded());

        if (!unloaded && node.getChildCount() > 0) {
            for (TreeNode childNode : node.getChildren()) {
                newNode.getChildren().add(createCopyOfTreeNode(childNode));
            }
        }

        return newNode;
    }

    public boolean isTreeNodeDropped() {
        MethodExpression me = getOnDrop();
        if (me != null) {
            FacesContext context = getFacesContext();
            Map<String, String> params = context.getExternalContext().getRequestParameterMap();
            String clientId = getClientId(context);
            int dndIndex = Integer.parseInt(params.get(clientId + "_dndIndex"));
            boolean isDroppedNodeCopy = Boolean.parseBoolean(params.get(clientId + "_isDroppedNodeCopy"));
            TreeDragDropInfo info;

            if (isMultipleDrag()) {
                info = new TreeDragDropInfo(this, getDragNodes(), getDropNode(), dndIndex, isDroppedNodeCopy);
            }
            else {
                info = new TreeDragDropInfo(this, getDragNode(), getDropNode(), dndIndex, isDroppedNodeCopy);
            }

            retValOnDrop = (Boolean) me.invoke(context.getELContext(), new Object[]{info});
            PrimeFaces.current().ajax().addCallbackParam("access", retValOnDrop);
        }

        return retValOnDrop;
    }

    public String getScrollState() {
        Map<String, String> params = getFacesContext().getExternalContext().getRequestParameterMap();
        String name = getClientId() + "_scrollState";
        String value = params.get(name);

        return value == null ? "0,0" : value;
    }

    public List<String> getFilteredNodePaths() {
        return filteredNodePaths;
    }

    public void setFilteredNodePaths(List<String> filteredNodePaths) {
        this.filteredNodePaths = filteredNodePaths;
    }

    @Override
    public Object saveState(FacesContext context) {
        // reset component for MyFaces view pooling
        nodes = null;
        dragNode = null;
        dragNodes = null;
        droppedNodes = null;
        dropNode = null;
        retValOnDrop = true;
        filteredNodePaths = new ArrayList<>();

        return super.saveState(context);
    }

}
