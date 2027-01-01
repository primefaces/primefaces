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

import org.primefaces.cdk.api.FacesRendererInfo;
import org.primefaces.component.api.UITree;
import org.primefaces.expression.SearchExpressionUtils;
import org.primefaces.model.CheckboxTreeNode;
import org.primefaces.model.TreeNode;
import org.primefaces.model.TreeSelection;
import org.primefaces.model.filter.FilterConstraint;
import org.primefaces.model.filter.FilterConstraints;
import org.primefaces.model.filter.FunctionFilterConstraint;
import org.primefaces.renderkit.CoreRenderer;
import org.primefaces.renderkit.RendererUtils;
import org.primefaces.util.ComponentScriptBuilder;
import org.primefaces.util.ComponentUtils;
import org.primefaces.util.HTML;
import org.primefaces.util.LangUtils;
import org.primefaces.util.LocaleUtils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import jakarta.el.ValueExpression;
import jakarta.faces.FacesException;
import jakarta.faces.component.UINamingContainer;
import jakarta.faces.context.FacesContext;
import jakarta.faces.context.ResponseWriter;
import jakarta.faces.render.FacesRenderer;

@FacesRenderer(rendererType = Tree.DEFAULT_RENDERER, componentFamily = Tree.COMPONENT_FAMILY)
@FacesRendererInfo
public class TreeRenderer extends CoreRenderer<Tree> {

    protected enum NodeOrder {
        FIRST,
        MIDDLE,
        LAST,
        NONE
    }

    @Override
    public void decode(FacesContext context, Tree component) {
        TreeNode root = component.getValue();

        if (component.isDragDropRequest(context)) {
            decodeDragDrop(context, component, root);
        }

        if (component.isSelectionEnabled()) {
            decodeSelection(context, component, root);
        }

        decodeBehaviors(context, component);
    }

    public void decodeSelection(FacesContext context, Tree component, TreeNode<?> root) {
        boolean multiple = component.isMultipleSelectionMode();
        Class<?> selectionType = component.getSelectionType();
        boolean hasSelectionType = selectionType != null;

        if ((multiple && !hasSelectionType) ||
                (multiple && hasSelectionType && !selectionType.isArray()) && !List.class.isAssignableFrom(selectionType)) {
            throw new FacesException("Multiple selection reference must be an Array or a List for Tree " + component.getClientId());
        }

        Map<String, String> params = context.getExternalContext().getRequestParameterMap();
        String clientId = component.getClientId(context);
        String selection = params.get(clientId + "_selection");

        String[] selectedNodePaths = isValueBlank(selection) ? new String[0] : selection.split(",");
        if (!multiple && selectedNodePaths.length > 1) {
            selectedNodePaths = new String[] {selectedNodePaths[0]};
        }

        List<TreeNode<?>> selectedNodes = component.decodeSelectedNodes(root, selectedNodePaths, component.getSelection());
        if (multiple) {
            component.setSelection(selectionType.isArray()
                    ? selectedNodes.toArray(new TreeNode[selectedNodes.size()])
                    : selectedNodes);
        }
        else {
            component.setSelection(selectedNodes.isEmpty() ? null : selectedNodes.get(0));
        }

        if (component.isCheckboxSelectionMode() && component.isDynamic() && component.isSelectionRequest(context) && component.isPropagateSelectionDown()) {
            String selectedNodePath = params.get(clientId + "_instantSelection");
            component.setNodePath(root, selectedNodePath);
            component.addDescendantsToSelection(component.getRowNode(), true);
        }
    }

    public void decodeDragDrop(FacesContext context, Tree component, TreeNode<?> root) {
        Map<String, String> params = context.getExternalContext().getRequestParameterMap();
        String clientId = component.getClientId(context);
        String dragNodePath = params.get(clientId + "_dragNode");
        String dropNodePath = params.get(clientId + "_dropNode");
        String dragSource = params.get(clientId + "_dragSource");
        int dndIndex = Integer.parseInt(params.get(clientId + "_dndIndex"));
        boolean isDroppedNodeCopy = Boolean.parseBoolean(params.get(clientId + "_isDroppedNodeCopy"));
        String[] dragNodePathArr = dragNodePath.split(",");
        List<TreeNode<?>> dragNodeList = new ArrayList<>();
        TreeNode dropNode;
        Tree sourceTree = component;

        for (String nodePath : dragNodePathArr) {
            if (dragSource.equals(clientId)) {
                dragNodeList.add(component.setRequiredNodePath(root, nodePath));
            }
            else {
                sourceTree = (Tree) SearchExpressionUtils.contextlessResolveComponent(context, context.getViewRoot(), dragSource);
                dragNodeList.add(sourceTree.setRequiredNodePath(sourceTree.getValue(), nodePath));
                sourceTree.setNodePath(sourceTree.getValue(), null);
            }
        }

        if (isValueBlank(dropNodePath)) {
            dropNode = component.getValue();
        }
        else {
            dropNode = component.setRequiredNodePath(root, dropNodePath);
        }

        component.setDropNode(dropNode);

        TreeNode[] dragNodes = new TreeNode[dragNodeList.size()];
        dragNodes = dragNodeList.toArray(dragNodes);
        if (component.isMultipleDrag()) {
            component.setDragNodes(dragNodes);
        }
        else {
            component.setDragNode(dragNodes[0]);
        }

        if (!component.isTreeNodeDropped()) {
            return;
        }

        List<TreeNode> dropNodeChildren = dropNode.getChildren();
        List<TreeNode<?>> dragParents = new ArrayList<>();
        TreeNode[] droppedNodes = new TreeNode[dragNodes.length];

        if (component.isMultipleDrag()) {
            for (TreeNode dragNode : dragNodes) {
                dropNodeChildren.remove(dragNode);
            }
        }

        for (int i = 0; i < dragNodes.length; i++) {
            TreeNode dragNode = dragNodes[i];
            if (isDroppedNodeCopy) {
                dragNode = component.createCopyOfTreeNode(dragNode);
            }
            else if (dragNode.getParent() != null) {
                dragParents.add(dragNode.getParent());
            }
            droppedNodes[i] = dragNode;

            if (dndIndex >= 0 && dndIndex < dropNode.getChildCount()) {
                dropNodeChildren.add(dndIndex, dragNode);
            }
            else {
                dropNodeChildren.add(dragNode);
            }
        }
        component.setDroppedNodes(droppedNodes);

        for (TreeNode<?> dragParent : dragParents) {
            updateParentSelection(sourceTree, dragParent);
        }
        updateParentSelection(component, dropNode);
    }

    private void updateParentSelection(Tree component, TreeNode<?> parent) {
        // CheckboxTreeNode propagates itself
        if (component.isCheckboxSelectionMode() && component.isPropagateSelectionUp() && !(parent instanceof CheckboxTreeNode)) {
            TreeSelection.update(parent);
        }
    }

    @Override
    public void encodeEnd(FacesContext context, Tree component) throws IOException {
        TreeNode<?> root = component.getValue();

        //enable RTL
        if (ComponentUtils.isRTL(context, component)) {
            component.setRTLRendering(true);
        }

        if (component.isNodeExpandRequest(context)) {
            boolean vertical = component.getOrientation().equals("vertical");
            String clientId = component.getClientId(context);
            Map<String, String> params = context.getExternalContext().getRequestParameterMap();
            String nodePath = params.get(clientId + "_expandNode");

            if (!vertical && nodePath.equals(UITree.ROOT_NODE_PATH)) {
                encodeHorizontalTreeNodeChildren(context, component, root, root, component.getClientId(context), null, component.isDynamic(),
                        component.isCheckboxSelectionMode());
            }
            else {
                TreeNode<?> node = component.setRequiredNodePath(root, nodePath);
                boolean loaded = node.isLoaded();
                node.setExpanded(true);
                component.updateSelectionAfterExpand(node, loaded);

                if (vertical) {
                    encodeTreeNodeChildren(context, component, root, node, nodePath, clientId, component.isDynamic(),
                            component.isCheckboxSelectionMode(), component.isDroppable());
                }
                else {
                    encodeHorizontalTreeNodeChildren(context, component, root, node, component.getClientId(context), nodePath, component.isDynamic(),
                            component.isCheckboxSelectionMode());
                }

                component.setNodePath(root, null);
            }
        }
        else if (component.isFilterRequest(context)) {
            String clientId = component.getClientId();
            Map<String, String> params = context.getExternalContext().getRequestParameterMap();
            String filteredValue = params.get(clientId + "_filter");
            Locale filterLocale = LocaleUtils.getCurrentLocale(context);

            component.prepareModel();
            component.getFilteredNodePaths().clear();
            if (LangUtils.isNotBlank(filteredValue)) {
                encodeFilteredNodes(context, component, root, root, null, filteredValue, filterLocale);
                if (component.getFilteredNodePaths().isEmpty()) {
                    // PF #14763 Force filtering so no match shows none not all
                    component.getFilteredNodePaths().add("");
                }
            }

            if (root != null) {
                encodeTreeNodeChildren(context, component, root, root, null, clientId, component.isDynamic(), component.isCheckboxSelectionMode(),
                        component.isDroppable());
            }
        }
        else {
            encodeMarkup(context, component);
            encodeScript(context, component);
        }
    }

    protected void encodeFilteredNodes(FacesContext context, Tree component, TreeNode<?> root, TreeNode<?> node, String nodePath,
            String filteredValue, Locale filterLocale) throws IOException {
        List<? extends TreeNode<?>> children = UITree.getLoadedChildren(node);
        int childCount = children.size();
        if (childCount > 0) {
            String var = component.getVar();
            Map<String, Object> requestMap = context.getExternalContext().getRequestMap();
            ValueExpression filterByVE = component.getValueExpression(Tree.PropertyKeys.filterBy.toString());
            FilterConstraint filterConstraint = getFilterConstraint(component);

            for (int i = 0; i < childCount; i++) {
                TreeNode<?> childNode = children.get(i);
                String childNodePath = component.childNodePath(root, childNode, i, nodePath);
                requestMap.put(var, childNode.getData());

                Object value = component.getFilterFunction() == null
                        ? filterByVE.getValue(context.getELContext())
                        : childNode;
                if (filterConstraint.isMatching(context, value, filteredValue, filterLocale)) {
                    component.getFilteredNodePaths().add(childNodePath);
                }
                encodeFilteredNodes(context, component, root, childNode, childNodePath, filteredValue, filterLocale);
            }

            requestMap.remove(var);
        }
    }

    protected void encodeScript(FacesContext context, Tree component) throws IOException {
        boolean dynamic = component.isDynamic();
        String componentClass = component.getOrientation().equals("vertical") ? "VerticalTree" : "HorizontalTree";

        ComponentScriptBuilder wb = getComponentScriptBuilder(context);
        wb.init(componentClass, component);

        wb.attr("dynamic", dynamic)
                .attr("highlight", component.isHighlight(), true)
                .attr("animate", component.isAnimate(), false)
                .attr("droppable", component.isDroppable(), false)
                .attr("cache", component.isCache() && dynamic)
                .attr("dragdropScope", component.getDragdropScope(), null)
                .attr("disabled", component.isDisabled(), false)
                .callback("onNodeClick", "function(node, event)", component.getOnNodeClick());

        //selection
        String selectionMode = component.getSelectionMode();
        if (selectionMode != null) {
            wb.attr("selectionMode", selectionMode);
            wb.attr("propagateUp", component.isPropagateSelectionUp());
            wb.attr("propagateDown", component.isPropagateSelectionDown());
        }

        if (component.hasNodeKeys()) {
            wb.attr("nodeKeys", true);
        }

        if (component.isDraggable()) {
            wb.attr("draggable", true)
                    .attr("dragMode", component.getDragMode())
                    .attr("dropMode", component.getDropMode())
                    .attr("dropRestrict", component.getDropRestrict())
                    .attr("multipleDrag", component.isMultipleDrag())
                    .attr("dropCopyNode", component.isDropCopyNode());
        }

        if (component.getOnDrop() != null) {
            wb.attr("controlled", true);
        }

        if (component.isFiltering()) {
            wb.attr("filter", true)
                    .attr("filterEvent", component.getFilterEvent(), null)
                    .attr("filterDelay", component.getFilterDelay(), Integer.MAX_VALUE)
                    .attr("filterMode", component.getFilterMode(), "lenient");
        }

        encodeIconStates(context, component, wb);
        encodeClientBehaviors(context, component);

        wb.finish();
    }

    protected void encodeMarkup(FacesContext context, Tree component) throws IOException {
        boolean vertical = component.getOrientation().equals("vertical");
        TreeNode<?> root = component.getValue();

        component.prepareModel();

        if (vertical) {
            encodeVerticalTree(context, component, root);
        }
        else {
            encodeHorizontalTree(context, component, root);
        }
    }

    public void encodeVerticalTree(FacesContext context, Tree component, TreeNode<?> root) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        String clientId = component.getClientId(context);
        boolean dynamic = component.isDynamic();
        boolean selectionEnabled = component.isSelectionEnabled();
        boolean multipleSelectionMode = selectionEnabled && component.isMultipleSelectionMode();
        boolean checkboxSelectionMode = selectionEnabled && component.isCheckboxSelectionMode();
        boolean droppable = component.isDroppable();
        boolean isDisabled = component.isDisabled();

        //container class
        String containerClass = getStyleClassBuilder(context)
                .add(component.isRTLRendering(), Tree.CONTAINER_RTL_CLASS, Tree.CONTAINER_CLASS)
                .add(component.getStyleClass())
                .add(component.isDisabled(), "p-state-disabled")
                .add(component.isShowUnselectableCheckbox(), "p-tree-checkbox-all")
                .build();

        writer.startElement("div", component);
        writer.writeAttribute("id", clientId, null);
        writer.writeAttribute("class", containerClass, null);
        if (component.getStyle() != null) {
            writer.writeAttribute("style", component.getStyle(), null);
        }

        if (component.isFiltering()) {
            encodeFilter(context, component, clientId + "_filter");
        }

        writer.startElement("ul", null);
        writer.writeAttribute("role", "tree", null);
        writer.writeAttribute(HTML.ARIA_MULITSELECTABLE, String.valueOf(multipleSelectionMode), null);
        if (!isDisabled) {
            writer.writeAttribute("tabindex", component.getTabindex(), null);
        }
        writer.writeAttribute("class", Tree.ROOT_NODES_CLASS, null);

        if (root != null) {
            encodeTreeNodeChildren(context, component, root, root, null, clientId, dynamic, checkboxSelectionMode, droppable);
        }

        writer.endElement("ul");

        if (selectionEnabled) {
            encodeStateHolder(context, component, clientId + "_selection", component.getSelectedNodePathsAsString());
        }

        encodeStateHolder(context, component, clientId + "_scrollState", component.getScrollState());

        writer.endElement("div");
    }

    protected void encodeFilter(FacesContext context, Tree component, String name) throws IOException {
        ResponseWriter writer = context.getResponseWriter();

        writer.startElement("div", null);
        writer.writeAttribute("class", Tree.FILTER_CONTAINER, null);

        writer.startElement("input", null);
        writer.writeAttribute("id", name, null);
        writer.writeAttribute("name", name, null);
        writer.writeAttribute("type", "text", null);
        writer.writeAttribute("autocomplete", "off", null);
        writer.writeAttribute("class", Tree.FILTER_CLASS, null);

        if (LangUtils.isNotBlank(component.getFilterPlaceholder())) {
            writer.writeAttribute("placeholder", component.getFilterPlaceholder(), null);
        }
        writer.endElement("input");

        writer.startElement("span", null);
        writer.writeAttribute("class", Tree.FILTER_ICON_CLASS, null);
        writer.endElement("span");

        writer.endElement("div");
    }

    protected void encodeHorizontalTree(FacesContext context, Tree component, TreeNode<?> root) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        String clientId = component.getClientId(context);
        boolean dynamic = component.isDynamic();
        boolean checkboxSelectionMode = component.isCheckboxSelectionMode();

        //container class
        String containerClass = getStyleClassBuilder(context)
                .add(component.isRTLRendering(), Tree.HORIZONTAL_CONTAINER_RTL_CLASS, Tree.HORIZONTAL_CONTAINER_CLASS)
                .add(component.getStyleClass())
                .add(component.isDisabled(), "p-state-disabled")
                .add(component.isShowUnselectableCheckbox(), "p-tree-checkbox-all")
                .build();

        writer.startElement("div", component);
        writer.writeAttribute("id", clientId, null);
        writer.writeAttribute("class", containerClass, null);
        writer.writeAttribute("role", "tree", null);

        if (root != null) {
            encodeHorizontalTreeNode(context, component, root, root, clientId, null, NodeOrder.NONE, dynamic, checkboxSelectionMode);
        }

        if (component.isSelectionEnabled()) {
            encodeStateHolder(context, component, clientId + "_selection", component.getSelectedNodePathsAsString());
        }

        writer.endElement("div");
    }

    protected void encodeHorizontalTreeNode(FacesContext context, Tree component, TreeNode<?> root, TreeNode<?> node, String clientId,
                                            String nodePath, NodeOrder nodeOrder, boolean dynamic, boolean checkbox)
            throws IOException {

        ResponseWriter writer = context.getResponseWriter();
        UITreeNode uiTreeNode = component.getUITreeNodeByType(node.getType());
        boolean expanded = node.isExpanded();
        boolean leaf = node.isLeaf();
        boolean selectable = node.isSelectable();
        boolean partialSelected = node.isPartialSelected();
        boolean selected = node.isSelected();

        writer.startElement("table", component);
        writer.startElement("tbody", null);
        writer.startElement("tr", null);

        //connector
        if (nodeOrder != NodeOrder.NONE) {
            encodeConnector(context, component, nodeOrder);
        }

        //node
        writer.startElement("td", null);
        writer.writeAttribute("data-nodetype", uiTreeNode.getType(), null);

        if (nodePath != null) {
            component.setRowNode(node, nodePath);
            writer.writeAttribute("data-nodepath", nodePath, null);
        }
        else {
            context.getExternalContext().getRequestMap().put(component.getVar(), component.getValue().getData());
            writer.writeAttribute("data-nodepath", UITree.ROOT_NODE_PATH, null);
        }
        if (!node.isLoaded()) {
            writer.writeAttribute("data-unloaded", "true", null);
        }

        String nodeClass = getStyleClassBuilder(context)
                .add(leaf, Tree.LEAF_NODE_CLASS, Tree.PARENT_NODE_CLASS)
                .add(!leaf && expanded, "p-treenode-expanded", "p-treenode-collapsed")
                .add(selected, "p-treenode-selected")
                .add(!selected && partialSelected, "p-treenode-hasselected")
                .add(!selected && !partialSelected, "p-treenode-unselected")
                .add(uiTreeNode.getStyleClass())
                .build();
        writer.writeAttribute("class", nodeClass, null);
        if (!leaf) {
            writer.writeAttribute(HTML.ARIA_EXPANDED, String.valueOf(expanded), null);
        }

        String nodeContentClass = getStyleClassBuilder(context)
                .add(component.isSelectionEnabled() && node.isSelectable(), Tree.SELECTABLE_NODE_CONTENT_CLASS_H, Tree.NODE_CONTENT_CLASS_H)
                .add(selected, "p-state-highlight")
                .build();
        writer.startElement("div", null);
        writer.writeAttribute("class", nodeContentClass, null);

        //toggler
        if (!leaf) {
            writer.startElement("span", null);
            writer.writeAttribute("class", Tree.TOGGLER_CLASS_H, null);
            writer.endElement("span");
        }

        //checkbox
        if (checkbox) {
            RendererUtils.encodeCheckbox(context, selected, partialSelected, !selectable, Tree.CHECKBOX_CLASS);
        }

        //icon
        encodeIcon(context, uiTreeNode, expanded);

        //label
        writer.startElement("span", null);
        writer.writeAttribute("class", Tree.NODE_LABEL_CLASS, null);
        if (!component.isDisabled()) {
            writer.writeAttribute("tabindex", "-1", null);
        }

        writer.writeAttribute("role", "treeitem", null);
        writer.writeAttribute("aria-label", uiTreeNode.getAriaLabel(), null);
        uiTreeNode.encodeAll(context);
        writer.endElement("span");

        writer.endElement("div");
        writer.endElement("td");

        //children
        if (!leaf) {
            writer.startElement("td", null);
            writer.writeAttribute("class", "p-treenode-children-container", null);

            if (!expanded) {
                writer.writeAttribute("style", "display:none", null);
            }

            writer.startElement("div", null);
            writer.writeAttribute("class", Tree.CHILDREN_NODES_CLASS, null);

            if ((dynamic && expanded) || !dynamic) {
                encodeHorizontalTreeNodeChildren(context, component, root, node, clientId, nodePath, dynamic, checkbox);
            }

            writer.endElement("div");
            writer.endElement("td");
        }

        writer.endElement("tr");
        writer.endElement("tbody");
        writer.endElement("table");
    }

    protected void encodeHorizontalTreeNodeChildren(FacesContext context, Tree component, TreeNode<?> root, TreeNode<?> node,
                                                    String clientId, String nodePath, boolean dynamic, boolean checkbox)
            throws IOException {

        List<? extends TreeNode<?>> children = UITree.getLoadedChildren(node);
        for (int childIndex = 0; childIndex < children.size(); childIndex++) {
            TreeNode<?> child = children.get(childIndex);
            String childNodePath = component.childNodePath(root, child, childIndex, nodePath);

            NodeOrder no = null;
            if (children.size() == 1) {
                no = NodeOrder.NONE;
            }
            else if (childIndex == 0) {
                no = NodeOrder.FIRST;
            }
            else if (childIndex == (children.size() - 1)) {
                no = NodeOrder.LAST;
            }
            else {
                no = NodeOrder.MIDDLE;
            }

            encodeHorizontalTreeNode(context, component, root, child, clientId, childNodePath, no, dynamic, checkbox);
        }
    }

    protected void encodeConnector(FacesContext context, Tree tree, NodeOrder nodeOrder) throws IOException {
        ResponseWriter writer = context.getResponseWriter();

        writer.startElement("td", null);
        writer.writeAttribute("class", "p-treenode-connector", null);

        writer.startElement("table", null);
        writer.writeAttribute("class", "p-treenode-connector-table", null);
        writer.startElement("tbody", null);

        writer.startElement("tr", null);
        writer.startElement("td", null);
        if (nodeOrder != NodeOrder.FIRST) {
            writer.writeAttribute("class", "p-treenode-connector-line", null);
        }
        writer.endElement("td");
        writer.endElement("tr");

        writer.startElement("tr", null);
        writer.startElement("td", null);
        if (nodeOrder != NodeOrder.LAST) {
            writer.writeAttribute("class", "p-treenode-connector-line", null);
        }
        writer.endElement("td");
        writer.endElement("tr");

        writer.endElement("tbody");
        writer.endElement("table");

        writer.endElement("td");
    }

    public void encodeTreeNode(FacesContext context, Tree component, TreeNode<?> root, TreeNode<?> node, String nodePath, String clientId,
                               boolean dynamic, boolean checkbox, boolean dragdrop)
            throws IOException {

        if (node.getPosition() == null) {
            component.updateNodePositions(node.getParent());
        }
        boolean selected = node.isSelected();
        boolean partialSelected = node.isPartialSelected();
        boolean isStrictMode = component.getFilterMode().equals("strict");

        UITreeNode uiTreeNode = component.getUITreeNodeByType(node.getType());
        if (!uiTreeNode.isRendered()) {
            return;
        }

        List<String> filteredNodePaths = component.getFilteredNodePaths();
        boolean match = false;
        boolean hidden = false;
        if (component.isFiltering() && !filteredNodePaths.isEmpty()) {
            for (String filteredNodePath : filteredNodePaths) {
                String nodePathExt = nodePath + "_";
                String filteredNodePathExt = filteredNodePath + "_";
                boolean isNodeAncestorOfMatch = filteredNodePath.startsWith(nodePathExt);
                boolean isNodeDescendantOfMatch = nodePath.startsWith(filteredNodePathExt);
                if (isNodeAncestorOfMatch || (!isStrictMode && isNodeDescendantOfMatch)
                        || filteredNodePath.equals(nodePath)) {
                    match = true;
                    if (!node.isLeaf() && isNodeAncestorOfMatch) {
                        node.setExpanded(true);
                    }
                }
                else if (match) {
                    break;
                }
            }

            if (!match) {
                hidden = true;
            }
        }

        ResponseWriter writer = context.getResponseWriter();
        component.setRowNode(node, nodePath);
        boolean isLeaf = node.isLeaf();
        boolean expanded = node.isExpanded();
        boolean selectable = component.isSelectionEnabled() && node.isSelectable();
        String stateIcon = isLeaf ? Tree.LEAF_ICON_CLASS : Tree.TOGGLER_CLASS_V;
        Object datakey = component.getDatakey();
        String nodeId = clientId + UINamingContainer.getSeparatorChar(context) + nodePath;

        //style class of node
        String selectedStateClass;
        if (selected) {
            selectedStateClass = "p-treenode-selected";
        }
        else if (partialSelected) {
            selectedStateClass = "p-treenode-hasselected";
        }
        else {
            selectedStateClass = "p-treenode-unselected";
        }

        String containerClass = getStyleClassBuilder(context)
                .add(uiTreeNode.getStyleClass())
                .add(selectedStateClass)
                .add(isLeaf, Tree.LEAF_NODE_CLASS, Tree.PARENT_NODE_CLASS)
                .add(hidden, "p-treenode-hidden")
                .build();

        writer.startElement("li", null);
        writer.writeAttribute("id", nodeId, null);
        writer.writeAttribute("data-nodepath", nodePath, null);
        if (!node.isLoaded()) {
            writer.writeAttribute("data-unloaded", "true", null);
        }
        writer.writeAttribute("data-nodetype", uiTreeNode.getType(), null);
        writer.writeAttribute("class", containerClass, null);

        writer.writeAttribute("role", "treeitem", null);
        writer.writeAttribute(HTML.ARIA_LABEL, uiTreeNode.getAriaLabel(), null);
        writer.writeAttribute(HTML.ARIA_EXPANDED, String.valueOf(expanded), null);
        writer.writeAttribute(HTML.ARIA_SELECTED, String.valueOf(selected), null);
        if (checkbox) {
            writer.writeAttribute(HTML.ARIA_CHECKED, String.valueOf(selected), null);
        }

        if (datakey != null) {
            writer.writeAttribute("data-datakey", datakey, null);
        }

        //content
        String contentClass = getStyleClassBuilder(context)
                .add(selectable, Tree.SELECTABLE_NODE_CONTENT_CLASS_V, Tree.NODE_CONTENT_CLASS_V)
                .add(dragdrop, "p-treenode-droppable")
                .add(selected, "p-state-highlight")
                .build();

        writer.startElement("div", null);
        writer.writeAttribute("class", contentClass, null);
        if (!component.isDisabled()) {
            writer.writeAttribute("tabindex", "-1", null);
        }

        //state icon
        writer.startElement("span", null);
        writer.writeAttribute("class", stateIcon, null);
        writer.endElement("span");

        //checkbox
        if (checkbox) {
            RendererUtils.encodeCheckbox(context, selected, partialSelected, !selectable, Tree.CHECKBOX_CLASS);
        }

        //node icon
        encodeIcon(context, uiTreeNode, expanded);

        //label
        writer.startElement("span", null);
        writer.writeAttribute("class", Tree.NODE_LABEL_CLASS, null);
        uiTreeNode.encodeAll(context);
        writer.endElement("span");

        writer.endElement("div");

        //children nodes
        writer.startElement("ul", null);
        writer.writeAttribute("class", Tree.CHILDREN_NODES_CLASS, null);
        writer.writeAttribute("role", "group", null);

        if (!expanded) {
            writer.writeAttribute("style", "display:none", null);
        }

        if ((dynamic && expanded) || !dynamic) {
            encodeTreeNodeChildren(context, component, root, node, nodePath, clientId, dynamic, checkbox, dragdrop);
        }

        writer.endElement("ul");

        writer.endElement("li");

        if (dragdrop) {
            encodeDropTarget(context, component);
        }
    }

    public void encodeTreeNodeChildren(FacesContext context, Tree component, TreeNode<?> root, TreeNode<?> node, String nodePath, String clientId,
                                       boolean dynamic, boolean checkbox, boolean droppable)
            throws IOException {

        List<? extends TreeNode<?>> children = UITree.getLoadedChildren(node);
        int childCount = children.size();
        if (childCount > 0) {
            for (int i = 0; i < childCount; i++) {
                if (i == 0 && droppable) {
                    encodeDropTarget(context, component);
                }

                TreeNode<?> child = children.get(i);
                encodeTreeNode(context, component, root, child, component.childNodePath(root, child, i, nodePath), clientId, dynamic,
                        checkbox, droppable);
            }
        }
        else if (droppable && node == root) {
            encodeDropTarget(context, component);
        }
    }

    protected void encodeDropTarget(FacesContext context, Tree component) throws IOException {
        ResponseWriter writer = context.getResponseWriter();

        writer.startElement("li", null);
        writer.writeAttribute("class", "p-tree-droppoint", null);
        writer.endElement("li");
    }

    protected void encodeIconStates(FacesContext context, Tree component, ComponentScriptBuilder wb) throws IOException {
        Map<String, UITreeNode> nodes = component.getTreeNodes();

        wb.append(",iconStates:{");

        boolean firstWritten = false;
        for (UITreeNode node : nodes.values()) {
            String expandedIcon = node.getExpandedIcon();
            String collapsedIcon = node.getCollapsedIcon();

            if (expandedIcon != null && collapsedIcon != null) {
                if (firstWritten) {
                    wb.append(",");
                }

                wb.append("'" + node.getType() + "' : {");
                wb.append("expandedIcon:'" + expandedIcon + "'");
                wb.append(",collapsedIcon:'" + collapsedIcon + "'");
                wb.append("}");

                firstWritten = true;
            }
        }

        wb.append("}");
    }

    protected void encodeIcon(FacesContext context, UITreeNode uiTreeNode, boolean expanded) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        writer.startElement("span", null);
        String icon = uiTreeNode.getIconToRender(expanded);
        if (icon != null) {
            writer.writeAttribute("class", Tree.NODE_ICON_CLASS + " " + icon, null);
        }
        writer.endElement("span");
    }

    protected void encodeStateHolder(FacesContext context, Tree tree, String id, String value) throws IOException {
        renderHiddenInput(context, id, value, false);
    }

    @Override
    public void encodeChildren(FacesContext context, Tree component) throws IOException {
        //Do nothing
    }

    @Override
    public boolean getRendersChildren() {
        return true;
    }

    public FilterConstraint getFilterConstraint(Tree tree) {
        if (tree.getFilterFunction() != null) {
            return new FunctionFilterConstraint(tree.getFilterFunction());
        }

        return FilterConstraints.of(tree.getFilterMatchMode());
    }
}
