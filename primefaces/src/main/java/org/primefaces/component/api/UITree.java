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

import org.primefaces.PrimeFaces;
import org.primefaces.cdk.api.Property;
import org.primefaces.component.column.Column;
import org.primefaces.component.columngroup.ColumnGroup;
import org.primefaces.component.columns.Columns;
import org.primefaces.component.tree.UITreeNode;
import org.primefaces.model.CheckboxTreeNode;
import org.primefaces.model.TreeNode;
import org.primefaces.model.TreeSelection;
import org.primefaces.util.ComponentUtils;
import org.primefaces.util.LangUtils;
import org.primefaces.util.Lazy;
import org.primefaces.util.MessageFactory;
import org.primefaces.util.SharedStringBuilder;

import java.io.IOException;
import java.io.Serial;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import jakarta.el.ValueExpression;
import jakarta.faces.FacesException;
import jakarta.faces.application.Application;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.component.ContextCallback;
import jakarta.faces.component.EditableValueHolder;
import jakarta.faces.component.NamingContainer;
import jakarta.faces.component.UIColumn;
import jakarta.faces.component.UIComponent;
import jakarta.faces.component.UIComponentBase;
import jakarta.faces.component.UINamingContainer;
import jakarta.faces.component.visit.VisitCallback;
import jakarta.faces.component.visit.VisitContext;
import jakarta.faces.component.visit.VisitResult;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.AbortProcessingException;
import jakarta.faces.event.FacesEvent;
import jakarta.faces.event.FacesListener;
import jakarta.faces.event.PhaseId;
import jakarta.faces.event.PostValidateEvent;
import jakarta.faces.event.PreValidateEvent;

public abstract class UITree extends UIComponentBase implements NamingContainer {

    public static final String SEPARATOR = "_";
    public static final String REQUIRED_MESSAGE_ID = "primefaces.tree.REQUIRED";
    public static final String CHECKBOX_CLASS = "p-selection";
    public static final String ROOT_NODE_PATH = "root";
    // what is not allowed in a part of a node path: '_' and ',' separate them, others are special in ids and CSS selectors. A '-'
    // before an 'x' and the reserved 'root' are escaped as well, so that different keys stay different
    private static final Pattern ESCAPE_NODE_KEY = Pattern.compile("[^a-zA-Z0-9-]|-(?=x)|^r(?=oot\\z)");
    private static final String SB_GET_CONTAINER_CLIENT_ID = UITree.class.getName() + "#getContainerClientId";
    private static final String SB_GET_SELECTED_NODE_PATHS_AS_STRING = UITree.class.getName() + "#getSelectedNodePathsAsString";

    private String nodePath;

    private TreeNode<?> rowNode;

    private boolean rtl;

    private List<TreeNode<?>> preselection;

    /** The new model which the submitted selection was applied to already, so it must not be propagated again. */
    private TreeNode<?> submittedRoot;

    public enum PropertyKeys {
        var,
        selectionMode,
        selection,
        saved,
        value,
        required,
        requiredMessage,
        skipChildren,
        showUnselectableCheckbox,
        nodeVar,
        propagateSelectionDown,
        propagateSelectionUp,
        nodeKey;
    }

    public String getNodePath() {
        return nodePath;
    }

    public void setNodePath(String nodePath) {
        setNodePath(getValue(), nodePath);
    }

    public void setNodePath(TreeNode<?> root, String nodePath) {
        setNodePath(null, root, nodePath);
    }

    public void setNodePath(Lazy<TreeNode<?>> root, String nodePath) {
        setNodePath(root, null, nodePath);
    }

    protected void setNodePath(Lazy<TreeNode<?>> lazyRoot, TreeNode<?> root, String nodePath) {
        setRowNode(nodePath == null ? null : findTreeNode(lazyRoot == null ? root : lazyRoot.get(), nodePath), nodePath);
    }

    /**
     * Same as {@link #setNodePath(TreeNode, String)} for a node which is known already, so it is not searched again.
     *
     * @param node the node with the given node path, or {@code null} if there is none
     * @param nodePath the node path, or {@code null} to reset it
     */
    public void setRowNode(TreeNode<?> node, String nodePath) {
        Map<String, Object> requestMap = getFacesContext().getExternalContext().getRequestMap();
        saveDescendantState();
        String nodeVar = getNodeVar();

        this.nodePath = nodePath;
        this.rowNode = nodePath == null ? null : node;

        if (rowNode == null) {
            requestMap.remove(getVar());
            if (nodeVar != null) {
                requestMap.remove(nodeVar);
            }
        }
        else {
            requestMap.put(getVar(), rowNode.getData());
            if (nodeVar != null) {
                requestMap.put(nodeVar, rowNode);
            }
        }

        restoreDescendantState();
    }

    /**
     * Same as {@link #setNodePath(TreeNode, String)} for an action on exactly this node.
     *
     * @param root the root node
     * @param nodePath the submitted node path
     * @return the node, never {@code null}
     * @throws FacesException if the node doesn't exist (anymore), or its key is not unique
     */
    public TreeNode<?> setRequiredNodePath(TreeNode<?> root, String nodePath) {
        TreeNode<?> node = findTreeNode(root, nodePath);
        if (node == null) {
            throw new FacesException("The node with the node path '" + nodePath + "' does not exist or its nodeKey is not unique."
                    + " ClientId: " + getClientId());
        }
        setRowNode(node, nodePath);
        return node;
    }

    @Override
    public void decode(FacesContext context) {
        try {
            super.decode(context);
        }
        finally {
            resetIterationState();
        }
    }

    @Override
    public void encodeEnd(FacesContext context) throws IOException {
        try {
            super.encodeEnd(context);
        }
        finally {
            resetIterationState();
        }
    }

    /**
     * Resets the node path, so that neither the var nor a row-prefixed client id outlives the phase which set it.
     */
    protected void resetIterationState() {
        if (nodePath != null) {
            setNodePath(null, null, null);
        }
    }

    private void addToPreselection(TreeNode<?> node) {
        if (preselection == null) {
            preselection = new ArrayList<>();
        }

        preselection.add(node);
    }

    public TreeNode<?> getRowNode() {
        return rowNode;
    }

    @Property(description = "Name of the request-scoped variable that'll be used to refer each treenode data during rendering.")
    public java.lang.String getVar() {
        return (String) getStateHelper().eval(PropertyKeys.var, null);
    }

    public void setVar(java.lang.String _var) {
        getStateHelper().put(PropertyKeys.var, _var);
    }

    @Property(description = "Name of the request-scoped variable that'll be used to refer current treenode using EL.")
    public java.lang.String getNodeVar() {
        return (String) getStateHelper().eval(PropertyKeys.nodeVar, null);
    }

    public void setNodeVar(java.lang.String _nodeVar) {
        getStateHelper().put(PropertyKeys.nodeVar, _nodeVar);
    }

    @Property(description = "A TreeNode instance as the backing model.", required = true)
    public TreeNode<?> getValue() {
        return (TreeNode<?>) getStateHelper().eval(PropertyKeys.value, null);
    }

    public void setValue(TreeNode<?> _value) {
        getStateHelper().put(PropertyKeys.value, _value);
    }

    @Property(description = "Defines the selectionMode, valid values are \"single\", \"multiple\" and \"checkbox\".",
            allowedValues = {"single", "multiple", "checkbox"})
    public java.lang.String getSelectionMode() {
        return (String) getStateHelper().eval(PropertyKeys.selectionMode, null);
    }

    public void setSelectionMode(java.lang.String _selectionMode) {
        getStateHelper().put(PropertyKeys.selectionMode, _selectionMode);
    }

    @Property(description = "TreeNode array to reference the selections.")
    public java.lang.Object getSelection() {
        return getStateHelper().eval(PropertyKeys.selection, null);
    }

    public void setSelection(java.lang.Object _selection) {
        getStateHelper().put(PropertyKeys.selection, _selection);
    }

    @Property(description = "Validation constraint for selection.")
    public boolean isRequired() {
        return (Boolean) getStateHelper().eval(PropertyKeys.required, false);
    }

    public void setRequired(boolean _required) {
        getStateHelper().put(PropertyKeys.required, _required);
    }

    public java.lang.String getRequiredMessage() {
        return (java.lang.String) getStateHelper().eval(PropertyKeys.requiredMessage, null);
    }

    public void setRequiredMessage(java.lang.String _requiredMessage) {
        getStateHelper().put(PropertyKeys.requiredMessage, _requiredMessage);
    }

    @Property(defaultValue = "false",
            description = "Ignores processing of children during lifecycle, improves performance if table only has output components.")
    public boolean isSkipChildren() {
        return (Boolean) getStateHelper().eval(PropertyKeys.skipChildren, false);
    }

    public void setSkipChildren(boolean _skipChildren) {
        getStateHelper().put(PropertyKeys.skipChildren, _skipChildren);
    }

    @Property(defaultValue = "false",
            description = "Defines if in checkbox selection mode, a readonly checkbox should be displayed for an unselectable node.")
    public boolean isShowUnselectableCheckbox() {
        return (Boolean) getStateHelper().eval(PropertyKeys.showUnselectableCheckbox, false);
    }

    public void setShowUnselectableCheckbox(boolean _showUnselectableCheckbox) {
        getStateHelper().put(PropertyKeys.showUnselectableCheckbox, _showUnselectableCheckbox);
    }

    @Property(description = "Key of a node, which is unique among its siblings and doesn't change when the model is loaded again."
            + " Evaluated for each node with var and nodeVar. Alternatively, the key can be set in the model with TreeNode#setNodeKey."
            + " Without keys, nodes are identified by their position in the tree.")
    public java.lang.String getNodeKey() {
        return (String) getStateHelper().eval(PropertyKeys.nodeKey, null);
    }

    public void setNodeKey(java.lang.String _nodeKey) {
        getStateHelper().put(PropertyKeys.nodeKey, _nodeKey);
    }

    public Object getLocalSelectedNodes() {
        return getStateHelper().get(PropertyKeys.selection);
    }

    @Property(defaultValue = "true", description = "Defines downwards selection propagation for checkbox mode.")
    public boolean isPropagateSelectionDown() {
        return (Boolean) getStateHelper().eval(PropertyKeys.propagateSelectionDown, true);
    }

    public void setPropagateSelectionDown(boolean _propagateSelectionDown) {
        getStateHelper().put(PropertyKeys.propagateSelectionDown, _propagateSelectionDown);
    }

    @Property(defaultValue = "true", description = "Defines upwards selection propagation for checkbox mode.")
    public boolean isPropagateSelectionUp() {
        return (Boolean) getStateHelper().eval(PropertyKeys.propagateSelectionUp, true);
    }

    public void setPropagateSelectionUp(boolean _propagateSelectionUp) {
        getStateHelper().put(PropertyKeys.propagateSelectionUp, _propagateSelectionUp);
    }

    protected TreeNode<?> findTreeNode(TreeNode<?> searchRoot, String nodePath) {
        return findTreeNode(searchRoot, nodePath, true, new IdentityHashMap<>());
    }

    /**
     * @param load whether to load the children of the parents. They were loaded for the browser if it sent the node path.
     * @param keys the children by their keys of each parent, reused to find multiple nodes
     * @return the node, or {@code null} if it doesn't exist or its key is not unique
     */
    private TreeNode<?> findTreeNode(TreeNode<?> root, String nodePath, boolean load, Map<TreeNode<?>, Map<String, TreeNode<?>>> keys) {
        if (nodePath == null || root == null) {
            return null;
        }
        if (nodePath.equals(ROOT_NODE_PATH)) {
            return root;
        }

        boolean nodeKeys = hasNodeKeys(root);
        TreeNode<?> node = root;
        for (String key : nodePath.split(SEPARATOR, -1)) {
            List<? extends TreeNode<?>> children = load ? getChildren(node) : getLoadedChildren(node);
            if (children.isEmpty()) {
                return null;
            }
            if (nodeKeys) {
                node = keys.computeIfAbsent(node, parent -> mapByKey(children)).get(key);
            }
            else {
                int index = parsePosition(key);
                node = index >= 0 && index < children.size() ? children.get(index) : null;
            }
            if (node == null) {
                return null;
            }
        }
        return node;
    }

    private Map<String, TreeNode<?>> mapByKey(List<? extends TreeNode<?>> nodes) {
        Map<String, TreeNode<?>> result = new HashMap<>();
        for (TreeNode<?> node : nodes) {
            String key = resolveNodeKey(node);
            // never use one of several nodes with the same key
            result.put(key, result.containsKey(key) ? null : node);
        }
        return result;
    }

    private static int parsePosition(String index) {
        try {
            return Integer.parseInt(index);
        }
        catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * @return whether the node paths are built from the keys of the nodes instead of their positions
     */
    public boolean hasNodeKeys() {
        return hasNodeKeys(getValue());
    }

    private boolean hasNodeKeys(TreeNode<?> root) {
        if (isNodeKeyDefined()) {
            return true;
        }
        List<? extends TreeNode<?>> children = root == null ? Collections.emptyList() : getLoadedChildren(root);
        return !children.isEmpty() && children.get(0).getNodeKey() != null;
    }

    private boolean isNodeKeyDefined() {
        return getValueExpression(PropertyKeys.nodeKey.toString()) != null || getStateHelper().get(PropertyKeys.nodeKey) != null;
    }

    /**
     * The node path of the given node, as it is sent by the browser. It is built from the keys of the node and its parents
     * if the tree has node keys, see {@link #hasNodeKeys()}, otherwise it is the position, see {@link TreeNode#getPosition()}.
     *
     * @param node the node
     * @return the node path, or {@code null} if the node doesn't belong to the tree of this component (anymore)
     */
    public String getNodePath(TreeNode<?> node) {
        return getNodePath(getValue(), node, new IdentityHashMap<>());
    }

    private String getNodePath(TreeNode<?> root, TreeNode<?> node, Map<TreeNode<?>, Map<String, TreeNode<?>>> keys) {
        if (node == null || !hasNodeKeys(root)) {
            return node == null ? null : node.getPosition();
        }
        String nodePath = buildNodePath(node);
        return findTreeNode(root, nodePath, false, keys) == node ? nodePath : null;
    }

    /**
     * The node path of a node which might belong to a previous model, built from the keys of the node and its parents.
     *
     * @return the node path, or {@code null} if the node was removed from its model or has no key
     */
    private String buildNodePath(TreeNode<?> node) {
        TreeNode<?> parent = node.getParent();
        if (parent == null) {
            // a removed node still has its position
            return node.getPosition() == null || node.getPosition().equals(ROOT_NODE_PATH) ? ROOT_NODE_PATH : null;
        }
        String parentNodePath = buildNodePath(parent);
        String key = resolveNodeKey(node);
        return parentNodePath == null || key == null ? null : joinNodePath(parentNodePath, key);
    }

    /**
     * The node path of a child, for loops which know the node path of the parent.
     *
     * @param root the root node
     * @param child the child
     * @param childIndex the index of the child
     * @param parentNodePath the node path of the parent, {@code null} for the root
     * @return the node path of the child
     */
    public String childNodePath(TreeNode<?> root, TreeNode<?> child, int childIndex, String parentNodePath) {
        String key = hasNodeKeys(root) ? resolveNodeKey(child) : String.valueOf(childIndex);
        if (key == null) {
            throw new FacesException("All nodes need a nodeKey if the first node has one or the nodeKey attribute is defined."
                    + " ClientId: " + getClientId() + ", node without a key: " + child);
        }
        return joinNodePath(parentNodePath, key);
    }

    private static String joinNodePath(String parentNodePath, String key) {
        return parentNodePath == null || parentNodePath.equals(ROOT_NODE_PATH) ? key : parentNodePath + SEPARATOR + key;
    }

    /**
     * @return the escaped key of the given node, {@code null} if it has none
     */
    private String resolveNodeKey(TreeNode<?> node) {
        String key = node.getNodeKey();
        if (key == null && isNodeKeyDefined()) {
            // doesn't change the current node path, as this is called while iterating
            Map<String, Object> requestMap = getFacesContext().getExternalContext().getRequestMap();
            String nodeVar = getNodeVar();
            Object oldVar = requestMap.put(getVar(), node.getData());
            Object oldNodeVar = nodeVar == null ? null : requestMap.put(nodeVar, node);
            key = getNodeKey();
            requestMap.put(getVar(), oldVar);
            if (nodeVar != null) {
                requestMap.put(nodeVar, oldNodeVar);
            }
        }
        return LangUtils.isBlank(key) ? null : escapeNodeKey(key);
    }

    static String escapeNodeKey(String key) {
        return ESCAPE_NODE_KEY.matcher(key).replaceAll(match -> "-x" + Integer.toHexString(match.group().codePointAt(0)) + "-");
    }

    /**
     * The children of a node without loading them too early: those of a collapsed lazy node are only loaded when it is
     * expanded.
     *
     * @param node the node
     * @return the children, empty if they are not loaded yet
     */
    public static List<? extends TreeNode<?>> getLoadedChildren(TreeNode<?> node) {
        return node.isLoaded() || node.isExpanded() || node.getParent() == null ? getChildren(node) : Collections.emptyList();
    }

    private static List<? extends TreeNode<?>> getChildren(TreeNode<?> node) {
        List<? extends TreeNode<?>> children = node.getChildren();
        return children == null ? Collections.emptyList() : children;
    }

    /**
     * Updates the selection in checkbox mode after a node was expanded: if its children were just loaded, they are selected
     * as it is. The browser adds all selected descendants to its selection, as it might not know them yet.
     *
     * @param node the expanded node
     * @param loaded whether the children were loaded before the node was expanded
     */
    public void updateSelectionAfterExpand(TreeNode<?> node, boolean loaded) {
        if (isCheckboxSelectionMode()) {
            boolean all = !loaded && node.isSelected() && node.isSelectable() && isPropagateSelectionDown();
            addDescendantsToSelection(node, all).forEach(child -> TreeSelection.select(child, true, false, false));
        }
    }

    /**
     * Adds the descendants of a node to the selection, and lets the browser do the same. A non-selectable node and its
     * whole subtree are skipped, just like {@link TreeSelection} does when the selection is propagated down, see #14798.
     *
     * @param node the node, {@code null} if it doesn't exist
     * @param all whether to add all descendants or only those which are selected in the model
     * @return the added descendants
     */
    public List<TreeNode<?>> addDescendantsToSelection(TreeNode<?> node, boolean all) {
        List<TreeNode<?>> descendants = new ArrayList<>();
        List<String> nodePaths = new ArrayList<>();
        String nodePath = getNodePath(node);
        if (nodePath != null) {
            collectDescendants(getValue(), node, nodePath, all, nodePaths, descendants);
        }

        Set<TreeNode<?>> selection = new LinkedHashSet<>(toNodes(getSelection()));
        if (selection.addAll(descendants)) {
            writeSelection(selection);
            PrimeFaces.current().ajax().addCallbackParam("descendantNodePaths", String.join(",", nodePaths));
        }
        return descendants;
    }

    private void collectDescendants(TreeNode<?> root, TreeNode<?> node, String nodePath, boolean all, List<String> nodePaths,
            List<TreeNode<?>> descendants) {
        List<? extends TreeNode<?>> children = getLoadedChildren(node);
        for (int i = 0; i < children.size(); i++) {
            TreeNode<?> child = children.get(i);
            if (child.isSelectable()) {
                String childNodePath = childNodePath(root, child, i, nodePath);
                if (all || child.isSelected()) {
                    nodePaths.add(childNodePath);
                    descendants.add(child);
                }
                collectDescendants(root, child, childNodePath, all, nodePaths, descendants);
            }
        }
    }

    /**
     * Initializes the positions and the selection before the tree is rendered.
     */
    public void prepareModel() {
        TreeNode<?> root = getValue();
        if (root == null) {
            return;
        }

        boolean newModel = root.getPosition() == null;
        if (newModel) {
            root.setPosition(ROOT_NODE_PATH);
            // CheckboxTreeNode propagates itself
            if (isCheckboxSelectionMode() && !(root instanceof CheckboxTreeNode) && root != submittedRoot) {
                if (isPropagateSelectionDown()) {
                    propagatePreselection(root);
                }
                if (isPropagateSelectionUp()) {
                    deriveParents(root, new ArrayList<>());
                }
            }
            updateNodePositions(root);
            updateSelectedNodes(root);
        }

        boolean keepSelection = hasNodeKeys(root) && isSelectionEnabled() && preselection == null && getSelection() != null;
        if (keepSelection) {
            keepSelection(root, newModel);
        }
        else if (newModel) {
            initPreselection();
        }
    }

    private static void propagatePreselection(TreeNode<?> node) {
        for (TreeNode<?> child : getLoadedChildren(node)) {
            if (node.isSelected() && node.isSelectable() && child.isSelectable()) {
                TreeSelection.select(child, true, false, false);
            }
            propagatePreselection(child);
        }
    }

    /**
     * Replaces the nodes of the selection which don't belong to the tree (anymore) by those with the same node path, e.g.
     * after the model was loaded again.
     */
    private void keepSelection(TreeNode<?> root, boolean newModel) {
        List<TreeNode<?>> previousNodes = toNodes(getSelection());
        Map<TreeNode<?>, Map<String, TreeNode<?>>> keys = new IdentityHashMap<>();
        List<TreeNode<?>> nodes = new ArrayList<>();
        boolean changed = false;
        for (TreeNode<?> previousNode : previousNodes) {
            // a node of another tree was moved there, if it isn't the previous model
            TreeNode<?> node = newModel || getTopmostParent(previousNode) == root
                    ? findTreeNode(root, buildNodePath(previousNode), false, keys)
                    : null;
            changed |= node != previousNode;
            // the root of a horizontal tree can be selected, but a node which was never part of a model is not the root
            if (node != null && (node != root || ROOT_NODE_PATH.equals(previousNode.getPosition()))) {
                nodes.add(node);
            }
        }

        if (changed) {
            writeSelection(selectNodes(root, Collections.emptyList(), nodes));
        }
    }

    private static TreeNode<?> getTopmostParent(TreeNode<?> node) {
        TreeNode<?> topmost = node;
        while (topmost.getParent() != null) {
            topmost = topmost.getParent();
        }
        return topmost;
    }

    private static List<TreeNode<?>> toNodes(Object selection) {
        if (selection instanceof TreeNode<?> node) {
            return Collections.singletonList(node);
        }
        if (selection instanceof TreeNode<?>[] nodes) {
            return Arrays.asList(nodes);
        }
        if (selection instanceof Collection<?> nodes) {
            List<TreeNode<?>> result = new ArrayList<>(nodes.size());
            nodes.forEach(node -> result.add((TreeNode<?>) node));
            return result;
        }
        return Collections.emptyList();
    }

    private Object toSelection(Collection<TreeNode<?>> nodes) {
        if (!isMultipleSelectionMode()) {
            return nodes.isEmpty() ? null : nodes.iterator().next();
        }
        Class<?> selectionType = getSelectionType();
        return selectionType != null && selectionType.isArray() ? nodes.toArray(new TreeNode[0]) : new ArrayList<>(nodes);
    }

    /**
     * Updates the selection where it comes from: the submitted one if it was not written to the model, e.g. because the
     * validation failed, or the bean.
     */
    private void writeSelection(Collection<TreeNode<?>> nodes) {
        Object selection = nodes.isEmpty() ? null : toSelection(nodes);
        ValueExpression ve = getValueExpression(PropertyKeys.selection.toString());
        if (ve == null || getLocalSelectedNodes() != null) {
            setSelection(selection);
        }
        else {
            ve.setValue(getFacesContext().getELContext(), selection);
        }
    }

    /**
     * Resolves the submitted node paths of the selection to their nodes. The client can never change the selection of a
     * non-selectable node, see #14798: a submitted non-selectable node is only accepted if it is part of the previous
     * selection already, and in checkbox mode a non-selectable node of the previous selection is kept even when the
     * client didn't submit it, e.g. because it was not rendered when one of its ancestors got unchecked. Such a node is
     * only kept as long as the current tree still contains it at its node path.
     * <p>
     * The previous selection only contains the nodes preselected by the model ({@link TreeNode#isSelected()}) when the
     * {@code selection} attribute is bound to a value expression, as {@link #initPreselection()} writes them into it.
     * Without such a binding, a preselected non-selectable node is dropped from the selection on the first submit.
     *
     * @param root the root node
     * @param nodePaths the submitted node paths
     * @param previousSelection the selection before the request: a {@link TreeNode}, an array or a {@link Collection}
     * of them, or {@code null}
     * @return the selected nodes
     */
    public List<TreeNode<?>> decodeSelectedNodes(TreeNode<?> root, String[] nodePaths, Object previousSelection) {
        boolean nodeKeys = hasNodeKeys(root);
        Map<TreeNode<?>, Map<String, TreeNode<?>>> keys = new IdentityHashMap<>();

        // a node removed from or moved within the tree must not stay selected forever
        Set<TreeNode<?>> unselectableNodes = new LinkedHashSet<>();
        for (TreeNode<?> previousNode : toNodes(previousSelection)) {
            if (!previousNode.isSelectable()) {
                // it might belong to a previous model
                TreeNode<?> node = findTreeNode(root, nodeKeys ? buildNodePath(previousNode) : previousNode.getPosition(), false, keys);
                if (node != null && (nodeKeys || node.equals(previousNode)) && !node.isSelectable()) {
                    unselectableNodes.add(node);
                }
            }
        }

        Set<TreeNode<?>> selectedNodes = new LinkedHashSet<>();
        for (String submittedNodePath : nodePaths) {
            TreeNode<?> node = findTreeNode(root, submittedNodePath, true, keys);
            if (node != null && (node.isSelectable() || unselectableNodes.contains(node))) {
                selectedNodes.add(node);
            }
        }
        if (isCheckboxSelectionMode()) {
            selectedNodes.addAll(unselectableNodes);
        }

        return new ArrayList<>(selectedNodes);
    }

    public void updateNodePositions(TreeNode<?> node) {
        List<? extends TreeNode<?>> children = getLoadedChildren(node);
        for (int i = 0; i < children.size(); i++) {
            TreeNode<?> childNode = children.get(i);
            childNode.setPosition((node.getParent() == null) ? String.valueOf(i) : node.getPosition() + SEPARATOR + i);
            updateNodePositions(childNode);
        }
    }

    public void initPreselection() {
        ValueExpression ve = getValueExpression(UITree.PropertyKeys.selection.toString());
        if (ve != null && (preselection == null || isSelectionEnabled())) {
            ve.setValue(getFacesContext().getELContext(), preselection == null ? null : toSelection(preselection));
            preselection = null;
        }
    }

    private void updateSelectedNodes(TreeNode<?> node) {
        for (TreeNode<?> childNode : getLoadedChildren(node)) {
            if (childNode.isSelected()) {
                addToPreselection(childNode);
            }
            updateSelectedNodes(childNode);
        }
    }

    /**
     * Sets the {@code selection} to the loaded nodes which are marked as selected, see {@link TreeNode#isSelected()}. To be
     * called by applications which changed the selected state of nodes in Java.
     */
    public void refreshSelection() {
        TreeNode<?> root = getValue();
        preselection = null;
        if (root != null) {
            updateSelectedNodes(root);
        }
        initPreselection();
    }

    public String getSelectedNodePathsAsString() {
        Object selection = getSelection();
        if (selection == null) {
            return null;
        }

        if (isMultipleSelectionMode() && !(selection instanceof TreeNode<?>[]) && !(selection instanceof List)) {
            throw new FacesException("Multiple selection reference must be an Array or a List for Tree " + getClientId());
        }

        TreeNode<?> root = getValue();
        Map<TreeNode<?>, Map<String, TreeNode<?>>> keys = new IdentityHashMap<>();
        StringBuilder builder = SharedStringBuilder.get(SB_GET_SELECTED_NODE_PATHS_AS_STRING);
        for (TreeNode<?> node : toNodes(selection)) {
            // nodes which don't belong to the tree are not sent
            String nodePath = getNodePath(root, node, keys);
            if (nodePath != null) {
                if (!builder.isEmpty()) {
                    builder.append(",");
                }
                builder.append(nodePath);
            }
        }
        return builder.toString();
    }

    @Override
    public String getContainerClientId(FacesContext context) {
        String clientId = super.getContainerClientId(context);

        if (nodePath == null) {
            return clientId;
        }
        else {
            StringBuilder builder = SharedStringBuilder.get(context, SB_GET_CONTAINER_CLIENT_ID);

            return builder.append(clientId).append(UINamingContainer.getSeparatorChar(context)).append(nodePath).toString();
        }
    }

    @Override
    public void queueEvent(FacesEvent event) {
        super.queueEvent(new WrapperEvent(this, event, getNodePath()));
    }

    @Override
    public void broadcast(FacesEvent event) throws AbortProcessingException {
        if (!(event instanceof WrapperEvent wrapperEvent)) {
            super.broadcast(event);
            return;
        }

        TreeNode<?> root = getValue();
        FacesContext context = getFacesContext();
        String oldNodePath = getNodePath();
        setNodePath(root, wrapperEvent.getNodePath());
        FacesEvent originalEvent = wrapperEvent.getFacesEvent();
        UIComponent source = (UIComponent) originalEvent.getSource();
        UIComponent compositeParent = null;

        try {
            if (!UIComponent.isCompositeComponent(source)) {
                compositeParent = UIComponent.getCompositeComponentParent(source);
            }
            if (compositeParent != null) {
                compositeParent.pushComponentToEL(context, null);
            }
            source.pushComponentToEL(context, null);
            source.broadcast(originalEvent);
        }
        finally {
            try {
                source.popComponentFromEL(context);
                if (compositeParent != null) {
                    compositeParent.popComponentFromEL(context);
                }
            }
            finally {
                // #15531 always restore the node path, even if the listener threw (e.g. AbortProcessingException)
                setNodePath(root, oldNodePath);
            }
        }
    }

    @Override
    public void processDecodes(FacesContext context) {
        if (!isRendered()) {
            return;
        }

        pushComponentToEL(context, this);

        preDecode(context);
        Map<String, SavedState> saved = (Map<String, SavedState>) getStateHelper().get(PropertyKeys.saved);
        if (saved == null) {
            getStateHelper().remove(PropertyKeys.saved);
        }

        processNodes(context, PhaseId.APPLY_REQUEST_VALUES, getValue());

        try {
            decode(context);
        }
        catch (RuntimeException e) {
            context.renderResponse();
            throw e;
        }

        popComponentFromEL(context);
    }

    @Override
    public void processValidators(FacesContext context) {
        if (!isRendered()) {
            return;
        }

        pushComponentToEL(context, this);
        Application application = context.getApplication();
        application.publishEvent(context, PreValidateEvent.class, this);
        preValidate(context);
        processNodes(context, PhaseId.PROCESS_VALIDATIONS, getValue());
        validateSelection(context);
        application.publishEvent(context, PostValidateEvent.class, this);
        popComponentFromEL(context);
    }

    protected void validateSelection(FacesContext context) {
        if (isSelectionEnabled() && isRequired()) {
            Class<?> selectionType = getSelectionType();
            Object localSelection = getLocalSelectedNodes();
            boolean isValueBlank;
            if (!isMultipleSelectionMode()) {
                isValueBlank = localSelection == null;
            }
            else if (selectionType.isArray()) {
                isValueBlank = ((TreeNode<?>[]) localSelection).length == 0;
            }
            else {
                isValueBlank = ((List<TreeNode<?>>) localSelection).isEmpty();
            }
            if (isValueBlank) {
                updateSelection(context);
            }

            boolean valid = true;
            Object selection = getSelection();
            if (isMultipleSelectionMode()) {
                if (!selectionType.isArray() && !List.class.isAssignableFrom(selection.getClass())) {
                    throw new FacesException("Multiple selection reference must be an Array or a List for Tree " + getClientId());
                }

                List<TreeNode<?>> nodes = selectionType.isArray()
                        ? Arrays.asList((TreeNode<?>[]) selection)
                        : (List<TreeNode<?>>) selection;
                if (nodes.isEmpty()) {
                    valid = false;
                }
            }
            else {
                if (selection == null) {
                    valid = false;
                }
            }

            if (!valid) {
                String requiredMessage = getRequiredMessage();
                FacesMessage msg;

                if (requiredMessage != null) {
                    msg = new FacesMessage(FacesMessage.SEVERITY_ERROR, requiredMessage, requiredMessage);
                }
                else {
                    msg = MessageFactory.getFacesMessage(context, REQUIRED_MESSAGE_ID, FacesMessage.SEVERITY_ERROR, getClientId(context));
                }

                context.addMessage(getClientId(context), msg);
                context.validationFailed();
                context.renderResponse();
            }
        }
    }

    @Override
    public void processUpdates(FacesContext context) {
        if (!isRendered()) {
            return;
        }

        pushComponentToEL(context, this);

        preUpdate(context);

        processNodes(context, PhaseId.UPDATE_MODEL_VALUES, getValue());

        if (isSelectionEnabled()) {
            updateSelection(context);
        }

        popComponentFromEL(context);
    }

    public void updateSelection(FacesContext context) {
        boolean propagateSelectionDown = isPropagateSelectionDown();
        boolean propagateSelectionUp = isPropagateSelectionUp();

        ValueExpression selectionVE = getValueExpression(UITree.PropertyKeys.selection.toString());
        if (selectionVE != null) {
            Object selection = getLocalSelectedNodes();
            Object previousSelection = selectionVE.getValue(context.getELContext());

            if (isCheckboxSelectionMode()) {
                TreeNode<?> root = getValue();
                List<TreeNode<?>> nodes = selectNodes(root, toNodes(previousSelection), toNodes(selection));
                if (!nodes.isEmpty()) {
                    submittedRoot = root;
                }
                selection = selection == null ? null : toSelection(nodes);
            }
            else if (isMultipleSelectionMode()) {
                for (TreeNode<?> node : toNodes(previousSelection)) {
                    updateNodeSelection(node, false, propagateSelectionDown, propagateSelectionUp);
                }
                for (TreeNode<?> node : toNodes(selection)) {
                    updateNodeSelection(node, true, propagateSelectionDown, propagateSelectionUp);
                }
            }
            else {
                if (previousSelection != null) {
                    ((TreeNode<?>) previousSelection).setSelected(false);
                }
                if (selection != null) {
                    ((TreeNode<?>) selection).setSelected(true);
                }
            }

            selectionVE.setValue(context.getELContext(), selection);
            setSelection(null);
        }
    }

    /**
     * Selects exactly the given nodes. With {@code propagateSelectionDown}, a selected node without any selected
     * descendant was not expanded in the browser, so its children are selected as well.
     *
     * @return the selected nodes: the given ones, except parents which got a new, unselected child
     */
    private List<TreeNode<?>> selectNodes(TreeNode<?> root, List<TreeNode<?>> previousNodes, List<TreeNode<?>> nodes) {
        boolean checkbox = isCheckboxSelectionMode();
        boolean propagateDown = checkbox && isPropagateSelectionDown();

        // selected by propagation, e.g. while hidden by a filter, so the browser doesn't submit them
        Set<TreeNode<?>> unknownNodes = Collections.newSetFromMap(new IdentityHashMap<>());
        nodes.forEach(node -> unknownNodes.addAll(getLoadedChildren(node)));
        unknownNodes.removeIf(node -> !node.isSelected());
        previousNodes.forEach(unknownNodes::remove);

        for (TreeNode<?> node : previousNodes) {
            // the selection of a non-selectable node is only kept, see #decodeSelectedNodes, so it must not be
            // propagated: that would e.g. select its children again after the user unchecked them, see #14798
            TreeSelection.select(node, false, propagateDown && node.isSelectable(), false);
        }

        Set<TreeNode<?>> selectedParents = Collections.newSetFromMap(new IdentityHashMap<>());
        for (TreeNode<?> node : nodes) {
            TreeSelection.select(node, true, false, false);
            TreeNode<?> parent = node.getParent();
            while (parent != null && selectedParents.add(parent)) {
                parent = parent.getParent();
            }
        }

        if (propagateDown) {
            for (TreeNode<?> node : nodes) {
                for (TreeNode<?> child : getLoadedChildren(node)) {
                    if (node.isSelectable() && child.isSelectable()
                            && (!selectedParents.contains(node) || unknownNodes.contains(child) || !isNodeVisible(child))) {
                        TreeSelection.select(child, true, true, false);
                    }
                }
            }
        }

        List<TreeNode<?>> selection = new ArrayList<>(nodes);
        if (checkbox && isPropagateSelectionUp()) {
            deriveParents(root, selection);
            selection.removeIf(node -> !node.isSelected());
        }
        return selection;
    }

    /**
     * Derives all parents from their children, from the leaves to the root, and adds those to the selection which are
     * selected by that.
     */
    private void deriveParents(TreeNode<?> node, List<TreeNode<?>> selection) {
        for (TreeNode<?> child : getLoadedChildren(node)) {
            deriveParents(child, selection);
        }

        boolean selected = node.isSelected();
        // without propagating down, a parent can be selected alone
        if (!selected || isPropagateSelectionDown()) {
            TreeSelection.derive(node);
            if (!selected && node.isSelected() && node.getParent() != null) {
                selection.add(node);
            }
        }
    }

    private void updateNodeSelection(TreeNode<?> node, boolean selected, boolean propagateSelectionDown, boolean propagateSelectionUp) {
        if (node instanceof CheckboxTreeNode<?> treeNode) {
            // the selection of a non-selectable node is only kept, see #decodeSelectedNodes, so it must not be
            // propagated: that would e.g. select its children again after the user unchecked them, see #14798
            boolean propagate = treeNode.isSelectable();
            treeNode.setSelected(selected, propagate && propagateSelectionDown, propagate && propagateSelectionUp);
        }
        else {
            node.setSelected(selected);
        }
    }

    protected void processNodes(FacesContext context, PhaseId phaseId, TreeNode<?> root) {
        if (isSkipChildren()) {
            return;
        }

        processFacets(context, phaseId, root);
        processColumnFacets(context, phaseId, root);

        if (root != null) {
            processNode(context, phaseId, root, root, null);
        }

        setNodePath(root, null);
    }

    protected void processNode(FacesContext context, PhaseId phaseId, TreeNode<?> root, TreeNode<?> treeNode, String nodePath) {
        processColumnChildren(context, phaseId, treeNode, nodePath);

        //process child nodes if node is expanded or node itself is the root
        if (treeNode != null && shouldVisitNode(treeNode)) {
            List<? extends TreeNode<?>> children = getLoadedChildren(treeNode);
            for (int i = 0; i < children.size(); i++) {
                TreeNode<?> childNode = children.get(i);
                if (isNodeVisible(childNode)) {
                    processNode(context, phaseId, root, childNode, childNodePath(root, childNode, i, nodePath));
                }
            }
        }
    }

    protected void processFacets(FacesContext context, PhaseId phaseId, TreeNode<?> root) {
        setNodePath(root, null);

        if (getFacetCount() > 0) {
            for (UIComponent facet : getFacets().values()) {
                if (phaseId == PhaseId.APPLY_REQUEST_VALUES) {
                    facet.processDecodes(context);
                }
                else if (phaseId == PhaseId.PROCESS_VALIDATIONS) {
                    facet.processValidators(context);
                }
                else if (phaseId == PhaseId.UPDATE_MODEL_VALUES) {
                    facet.processUpdates(context);
                }
                else {
                    throw new IllegalArgumentException();
                }
            }
        }
    }

    protected void processColumnFacets(FacesContext context, PhaseId phaseId, TreeNode<?> root) {
        setNodePath(root, null);

        for (UIComponent child : getChildren()) {
            if (child instanceof UIColumn column && child.isRendered()) {

                if (column.getFacetCount() > 0) {
                    for (UIComponent columnFacet : column.getFacets().values()) {
                        if (phaseId == PhaseId.APPLY_REQUEST_VALUES) {
                            columnFacet.processDecodes(context);
                        }
                        else if (phaseId == PhaseId.PROCESS_VALIDATIONS) {
                            columnFacet.processValidators(context);
                        }
                        else if (phaseId == PhaseId.UPDATE_MODEL_VALUES) {
                            columnFacet.processUpdates(context);
                        }
                        else {
                            throw new IllegalArgumentException();
                        }
                    }
                }
            }
        }
    }

    protected void processColumnChildren(FacesContext context, PhaseId phaseId, TreeNode<?> node, String nodePath) {
        setRowNode(node, nodePath);

        if (nodePath == null) {
            return;
        }

        for (UIComponent child : getChildren()) {
            if (child.isRendered()) {
                if (child instanceof UIColumn) {
                    for (UIComponent grandkid : child.getChildren()) {
                        if (grandkid.isRendered()) {
                            processComponent(context, grandkid, phaseId);
                        }
                    }
                }
                else {
                    processComponent(context, child, phaseId);
                }
            }

        }
    }

    protected void processComponent(FacesContext context, UIComponent component, PhaseId phaseId) {
        if (phaseId == PhaseId.APPLY_REQUEST_VALUES) {
            component.processDecodes(context);
        }
        else if (phaseId == PhaseId.PROCESS_VALIDATIONS) {
            component.processValidators(context);
        }
        else if (phaseId == PhaseId.UPDATE_MODEL_VALUES) {
            component.processUpdates(context);
        }
        else {
            throw new IllegalArgumentException();
        }
    }

    private void saveDescendantState() {
        FacesContext context = getFacesContext();

        for (UIComponent child : getChildren()) {
            saveDescendantState(child, context);
        }
    }

    private void saveDescendantState(UIComponent component, FacesContext context) {
        Map<String, SavedState> saved = (Map<String, SavedState>) getStateHelper().get(PropertyKeys.saved);

        if (component instanceof EditableValueHolder input) {
            SavedState state = null;
            String clientId = component.getClientId(context);

            if (saved == null) {
                state = new SavedState();
                getStateHelper().put(PropertyKeys.saved, clientId, state);
            }

            if (state == null) {
                state = saved.get(clientId);

                if (state == null) {
                    state = new SavedState();
                    getStateHelper().put(PropertyKeys.saved, clientId, state);
                }
            }

            state.setValue(input.getLocalValue());
            state.setValid(input.isValid());
            state.setSubmittedValue(input.getSubmittedValue());
            state.setLocalValueSet(input.isLocalValueSet());
        }

        for (UIComponent uiComponent : component.getChildren()) {
            saveDescendantState(uiComponent, context);
        }

        if (component.getFacetCount() > 0) {
            for (UIComponent facet : component.getFacets().values()) {
                saveDescendantState(facet, context);
            }
        }
    }

    private void restoreDescendantState() {
        FacesContext context = getFacesContext();

        for (UIComponent child : getChildren()) {
            restoreDescendantState(child, context);
        }
    }

    private void restoreDescendantState(UIComponent component, FacesContext context) {
        //force id reset
        String id = component.getId();
        component.setId(id);

        Map<String, SavedState> saved = (Map<String, SavedState>) getStateHelper().get(PropertyKeys.saved);

        if (component instanceof EditableValueHolder input) {
            String clientId = component.getClientId(context);

            SavedState state = saved == null ? null : saved.get(clientId);
            if (state == null) {
                state = new SavedState();
            }

            input.setValue(state.getValue());
            input.setValid(state.isValid());
            input.setSubmittedValue(state.getSubmittedValue());
            input.setLocalValueSet(state.isLocalValueSet());
        }
        for (UIComponent kid : component.getChildren()) {
            restoreDescendantState(kid, context);
        }

        if (component.getFacetCount() > 0) {
            for (UIComponent facet : component.getFacets().values()) {
                restoreDescendantState(facet, context);
            }
        }
    }

    @Override
    public boolean invokeOnComponent(FacesContext context, String clientId, ContextCallback callback)
            throws FacesException {

        // skip if the component is not a children of the UITree
        if (!clientId.startsWith(getClientId(context))) {
            return false;
        }

        return super.invokeOnComponent(context, clientId, callback);
    }

    @Override
    public boolean visitTree(VisitContext context, VisitCallback callback) {
        if (!isVisitable(context)) {
            return false;
        }

        FacesContext facesContext = context.getFacesContext();
        boolean visitNodes = !ComponentUtils.isSkipIteration(context, facesContext);
        Lazy<TreeNode<?>> root = new Lazy<>(() -> getValue());

        String oldNodePath = getNodePath();
        if (visitNodes) {
            setNodePath(root, null);
        }

        pushComponentToEL(facesContext, null);

        try {
            VisitResult result = context.invokeVisitCallback(this, callback);

            if (result == VisitResult.COMPLETE) {
                return true;
            }

            if ((result == VisitResult.ACCEPT) && doVisitChildren(context)) {
                if (visitFacets(context, root, callback, visitNodes)) {
                    return true;
                }

                if (requiresColumns() && visitColumnsAndColumnFacets(context, callback, visitNodes, root)) {
                    return true;
                }

                if (visitNodes(context, root, callback, visitNodes)) {
                    return true;
                }
            }
        }
        finally {
            popComponentFromEL(facesContext);

            if (visitNodes) {
                setNodePath(root, oldNodePath);
            }
        }

        return false;
    }

    protected boolean doVisitChildren(VisitContext context) {
        Collection<String> idsToVisit = context.getSubtreeIdsToVisit(this);

        return (!idsToVisit.isEmpty());
    }

    protected boolean visitFacets(VisitContext context, Lazy<TreeNode<?>> root, VisitCallback callback, boolean visitNodes) {
        if (visitNodes) {
            setNodePath(root, null);
        }

        if (getFacetCount() > 0) {
            for (UIComponent facet : getFacets().values()) {
                if (facet.visitTree(context, callback)) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean visitColumns(VisitContext context, TreeNode<?> node, VisitCallback callback, String nodePath, boolean visitNodes) {
        String treeNodeType = null;
        if (visitNodes) {
            setRowNode(node, nodePath);

            if (nodePath == null) {
                return false;
            }

            TreeNode rowNode = getRowNode();
            if (rowNode != null) {
                treeNodeType = rowNode.getType();
            }
        }

        if (getChildCount() > 0) {
            for (UIComponent child : getChildren()) {
                if (child instanceof Columns columns) {
                    for (int i = 0; i < columns.getRowCount(); i++) {
                        columns.setRowIndex(i);

                        boolean value = visitColumnContent(context, callback, columns);
                        if (value) {
                            columns.setRowIndex(-1);
                            return true;
                        }
                    }

                    columns.setRowIndex(-1);
                }
                else if (child instanceof UIColumn) {
                    if (child instanceof UITreeNode uiTreeNode) {
                        if (visitNodes && treeNodeType != null && !treeNodeType.equals(uiTreeNode.getType())) {
                            continue;
                        }
                    }
                    if (child.visitTree(context, callback)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    protected boolean visitColumnContent(VisitContext context, VisitCallback callback, UIComponent component) {
        if (component.getChildCount() > 0) {
            for (UIComponent grandkid : component.getChildren()) {
                if (grandkid.visitTree(context, callback)) {
                    return true;
                }
            }
        }

        return false;
    }

    protected boolean visitNodes(VisitContext context, Lazy<TreeNode<?>> root, VisitCallback callback, boolean visitRows) {
        if (visitRows) {
            if (root != null) {
                if (visitNode(context, root, callback, root.get(), null)) {
                    return true;
                }
            }

            setNodePath(root, null);
        }
        else {
            // visit without iterating over the tree model
            if (visitColumns(context, null, callback, null, false)) {
                return true;
            }
        }

        return false;
    }

    protected boolean visitNode(VisitContext context, Lazy<TreeNode<?>> root, VisitCallback callback, TreeNode<?> treeNode, String nodePath) {
        if (visitColumns(context, treeNode, callback, nodePath, true)) {
            return true;
        }

        //visit child nodes if node is expanded or node itself is the root
        if (treeNode != null && shouldVisitNode(treeNode)) {
            List<? extends TreeNode<?>> children = getLoadedChildren(treeNode);
            for (int i = 0; i < children.size(); i++) {
                TreeNode<?> childNode = children.get(i);
                if (isNodeVisible(childNode)
                        && visitNode(context, root, callback, childNode, childNodePath(root.get(), childNode, i, nodePath))) {
                    return true;
                }
            }
        }

        return false;
    }

    protected boolean requiresColumns() {
        return false;
    }

    protected boolean visitColumnsAndColumnFacets(VisitContext context, VisitCallback callback, boolean visitRows, Lazy<TreeNode<?>> root) {
        if (visitRows) {
            setNodePath(root, null);
        }

        if (getChildCount() > 0) {
            for (UIComponent child : getChildren()) {
                VisitResult result = context.invokeVisitCallback(child, callback); // visit the column directly
                if (result == VisitResult.COMPLETE) {
                    return true;
                }

                if (child instanceof org.primefaces.component.api.UIColumn) {
                    if (child.getFacetCount() > 0) {
                        if (child instanceof Columns columns) {
                            for (int i = 0; i < columns.getRowCount(); i++) {
                                columns.setRowIndex(i);
                                boolean value = visitColumnFacets(context, callback, child);
                                if (value) {
                                    return true;
                                }
                            }
                            columns.setRowIndex(-1);
                        }
                        else {
                            boolean value = visitColumnFacets(context, callback, child);
                            if (value) {
                                return true;
                            }
                        }
                    }
                }
                else if (child instanceof ColumnGroup group) {
                    visitColumnGroup(context, callback, group);
                }
            }
        }

        return false;
    }

    protected boolean visitColumnFacets(VisitContext context, VisitCallback callback, UIComponent component) {
        for (UIComponent columnFacet : component.getFacets().values()) {
            if (columnFacet.visitTree(context, callback)) {
                return true;
            }
        }

        return false;
    }

    protected boolean visitColumnGroup(VisitContext context, VisitCallback callback, ColumnGroup group) {
        if (group.getChildCount() > 0) {
            for (UIComponent row : group.getChildren()) {
                if (row.getChildCount() > 0) {
                    for (UIComponent col : row.getChildren()) {
                        if (col instanceof Column && col.getFacetCount() > 0) {
                            boolean value = visitColumnFacets(context, callback, col);
                            if (value) {
                                return true;
                            }
                        }
                    }
                }
            }
        }

        return false;
    }

    public boolean isRTLRendering() {
        return rtl;
    }

    public void setRTLRendering(boolean rtl) {
        this.rtl = rtl;
    }

    protected boolean shouldVisitNode(TreeNode<?> node) {
        return (node.isExpanded() || node.getParent() == null);
    }

    /**
     * Whether the given node is displayed at all, e.g. not hidden by a filter. Hidden nodes and their descendants are
     * neither processed nor visited.
     *
     * @param node the node
     * @return {@code true} if the node is displayed
     */
    protected boolean isNodeVisible(TreeNode<?> node) {
        return true;
    }

    @Override
    public void encodeBegin(FacesContext context) throws IOException {

        preEncode(context);

        super.encodeBegin(context);
    }

    protected void preDecode(FacesContext context) {
    }

    protected void preValidate(FacesContext context) {
    }

    protected void preUpdate(FacesContext context) {
    }

    protected void preEncode(FacesContext context) {
    }

    public boolean isSelectionEnabled() {
        String selectionMode = getSelectionMode();
        return LangUtils.isNotBlank(selectionMode);
    }

    public boolean isMultipleSelectionMode() {
        String selectionMode = getSelectionMode();
        return !"single".equalsIgnoreCase(selectionMode);
    }

    public Class<?> getSelectionType() {
        ValueExpression selectionVE = getValueExpression(UITree.PropertyKeys.selection.toString());
        return selectionVE == null ? null : selectionVE.getType(getFacesContext().getELContext());
    }

    public boolean isCheckboxSelectionMode() {
        String selectionMode = getSelectionMode();
        return "checkbox".equals(selectionMode);
    }

    @Override
    public Object saveState(FacesContext context) {
        // reset component for MyFaces view pooling
        submittedRoot = null;

        return super.saveState(context);
    }
}

/**
 * Remembers the node path of the node on which an event was queued, so that it is broadcast on the same node.
 */
class WrapperEvent extends FacesEvent {

    @Serial private static final long serialVersionUID = 1L;

    private FacesEvent event;
    private String nodePath;

    WrapperEvent(UIComponent component, FacesEvent event, String nodePath) {
        super(component);
        this.event = event;
        this.nodePath = nodePath;
    }

    public FacesEvent getFacesEvent() {
        return event;
    }

    public String getNodePath() {
        return nodePath;
    }

    @Override
    public PhaseId getPhaseId() {
        return event.getPhaseId();
    }

    @Override
    public void setPhaseId(PhaseId phaseId) {
        event.setPhaseId(phaseId);
    }

    @Override
    public boolean isAppropriateListener(FacesListener listener) {
        return false;
    }

    @Override
    public void processListener(FacesListener listener) {
        throw new IllegalStateException();
    }
}
