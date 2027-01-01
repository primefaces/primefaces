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

public interface TreeNode<T> {

    String getType();

    void setType(String type);

    T getData();

    TreeNodeChildren<T> getChildren();

    TreeNode<T> getParent();

    void setParent(TreeNode<T> treeNode);

    boolean isExpanded();

    void setExpanded(boolean expanded);

    int getChildCount();

    boolean isLeaf();

    boolean isSelected();

    void setSelected(boolean value);

    boolean isSelectable();

    void setSelectable(boolean selectable);

    boolean isPartialSelected();

    void setPartialSelected(boolean value);

    /**
     * The own key of this node, which is unique among its siblings and doesn't change when the model is loaded again.
     * The component builds the node path, which the browser sends, from the keys of a node and its parents. If the first
     * node of a tree has a key, all nodes need one, except the root.
     *
     * @return the key exactly as it was set, or {@code null} if this node has none
     */
    default String getNodeKey() {
        return null;
    }

    /**
     * Sets the own key of this node, see {@link #getNodeKey()}.
     *
     * @param nodeKey the key, or {@code null} to remove it
     * @throws IllegalArgumentException if the key is blank
     */
    default void setNodeKey(String nodeKey) {
        throw new UnsupportedOperationException(getClass().getName() + " does not support node keys.");
    }

    /**
     * The indexes of this node and its parents, e.g. {@code 0_3}. Maintained by the model and the component.
     *
     * @return the position, {@code root} for an initialized root, or {@code null} if it isn't known yet
     */
    String getPosition();

    /**
     * Only called by the model and the component, applications must not set it.
     *
     * @param position the position
     */
    void setPosition(String position);

    /**
     * @return the position of this node, which is not the node path sent by the browser if the tree has node keys
     * @deprecated use {@link #getPosition()}, {@link #getNodeKey()} or {@code UITree#getNodePath(TreeNode)}
     */
    @Deprecated(since = "17.0.0")
    default String getRowKey() {
        return getPosition();
    }

    /**
     * @return {@code false} if the children of this node were not loaded yet, i.e. reading them would load them
     */
    default boolean isLoaded() {
        return true;
    }

    void clearParent();
}
