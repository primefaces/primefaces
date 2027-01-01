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

import org.primefaces.util.Callbacks;
import org.primefaces.util.LangUtils;

import java.io.Serial;
import java.io.Serializable;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Default implementation of a {@link TreeNode}, for all selection modes. It can load its children lazily, see
 * {@link Builder#lazy(Callbacks.SerializableFunction, Callbacks.SerializableFunction)}.
 *
 * @param <T> the data type
 */
public class DefaultTreeNode<T> implements TreeNode<T>, Serializable {

    public static final String DEFAULT_TYPE = "default";

    @Serial private static final long serialVersionUID = 2L;

    private static final TreeNodeChildren<?> EMPTY_CHILDREN = new EmptyTreeNodeChildren<>();

    protected String type;

    protected T data;

    protected TreeNodeChildren<T> children;

    protected TreeNode parent;

    protected boolean expanded;

    protected boolean selected;

    protected boolean selectable = true;

    protected String nodeKey;

    protected String position;

    protected boolean partialSelected;

    private Callbacks.SerializableFunction<? super T, ? extends Collection<? extends T>> loadFunction;

    private Callbacks.SerializableFunction<? super T, Boolean> isLeafFunction;

    private Callbacks.SerializableBiConsumer<? super T, ? super Builder<T>> childConfigurer;

    private boolean loaded;

    public DefaultTreeNode() {
        this(null);
    }

    public DefaultTreeNode(T data) {
        this(data, null);
    }

    public DefaultTreeNode(T data, TreeNode parent) {
        this(DEFAULT_TYPE, data, parent);
    }

    public DefaultTreeNode(String type, T data, TreeNode parent) {
        this.type = type;
        this.data = data;
        this.children = initChildren();
        if (parent != null) {
            parent.getChildren().add(this);
        }
    }

    /**
     * Creates a builder for a tree of {@link DefaultTreeNode}s. Subclasses inherit this method, but it doesn't create
     * nodes of the subclass.
     *
     * @param <T> the data type
     * @return the builder of the root
     */
    public static <T> Builder<T> builder() {
        return new Builder<>();
    }

    /**
     * Makes this node lazy: its children are loaded when they are read for the first time, and get the same functions.
     */
    void setLazyFunctions(Callbacks.SerializableFunction<? super T, ? extends Collection<? extends T>> loadFunction,
            Callbacks.SerializableFunction<? super T, Boolean> isLeafFunction,
            Callbacks.SerializableBiConsumer<? super T, ? super Builder<T>> childConfigurer) {
        this.loadFunction = loadFunction;
        this.isLeafFunction = isLeafFunction;
        this.childConfigurer = childConfigurer;
    }

    /**
     * @return whether this node loads its children with the functions of {@link Builder#lazy}
     */
    public boolean isLazy() {
        return loadFunction != null;
    }

    /**
     * Creates the node for a lazily loaded child. Subclasses override it to create nodes of their own class.
     *
     * @param data the data of the child
     * @return the new node, without a parent
     */
    protected DefaultTreeNode<T> createLazyNode(T data) {
        return new DefaultTreeNode<>(data);
    }

    private DefaultTreeNode<T> newLazyNode(T data) {
        DefaultTreeNode<T> node = createLazyNode(data);
        node.setLazyFunctions(loadFunction, isLeafFunction, childConfigurer);
        return node;
    }

    /**
     * Creates a node with the same data and functions, whose children are not loaded either. Only useful for a lazy node.
     *
     * @return the new node, without a parent
     */
    public DefaultTreeNode<T> copyUnloaded() {
        return newLazyNode(data);
    }

    /**
     * Loads the children if this node is lazy and they were not loaded yet.
     */
    protected void lazyLoad() {
        if (!isLoaded()) {
            loaded = true;

            Collection<? extends T> childData = loadFunction.apply(data);
            if (childData == null) {
                return;
            }

            List<TreeNode<T>> childNodes = new ArrayList<>(childData.size());
            for (T child : childData) {
                DefaultTreeNode<T> childNode = newLazyNode(child);
                if (childConfigurer != null) {
                    Builder<T> childBuilder = DefaultTreeNode.<T>builder().data(child);
                    childConfigurer.accept(child, childBuilder);
                    childBuilder.applyToLazyNode(childNode);
                }
                childNodes.add(childNode);
            }
            children.addAll(childNodes);
        }
    }

    @Override
    public boolean isLoaded() {
        return !isLazy() || loaded;
    }

    protected TreeNodeChildren<T> initChildren() {
        return new DefaultTreeNodeChildren<>(this);
    }

    @Override
    public String getType() {
        return type;
    }

    @Override
    public void setType(String type) {
        this.type = type;
    }

    @Override
    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }

    @Override
    @SuppressWarnings("unchecked")
    public TreeNodeChildren<T> getChildren() {
        if (isLazy()) {
            if (isLeaf()) {
                return (TreeNodeChildren<T>) EMPTY_CHILDREN;
            }
            lazyLoad();
        }
        return children;
    }

    public void setChildren(List<TreeNode<T>> children) {
        this.loaded = true;
        if (children instanceof TreeNodeChildren nodeChildren) {
            this.children = nodeChildren;
        }
        else {
            this.children = initChildren();
            this.children.addAll(children);
        }
    }

    @Override
    public TreeNode getParent() {
        return parent;
    }

    @Override
    public void setParent(TreeNode parent) {
        this.parent = parent;
    }

    @Override
    public void clearParent() {
        this.parent = null;
    }

    @Override
    public boolean isExpanded() {
        return expanded;
    }

    @Override
    public void setExpanded(boolean expanded) {
        this.expanded = expanded;
    }

    @Override
    public boolean isSelected() {
        return this.selected;
    }

    @Override
    public void setSelected(boolean value) {
        this.selected = value;
    }

    @Override
    public boolean isSelectable() {
        return selectable;
    }

    @Override
    public void setSelectable(boolean selectable) {
        this.selectable = selectable;
    }

    @Override
    public int getChildCount() {
        TreeNodeChildren<T> currentChildren = getChildren();
        return currentChildren == null ? 0 : currentChildren.size();
    }

    @Override
    public boolean isLeaf() {
        if (isLazy()) {
            return isLeafFunction.apply(data);
        }
        if (children == null) {
            return true;
        }

        return children.isEmpty();
    }

    @Override
    public String getNodeKey() {
        return nodeKey;
    }

    @Override
    public void setNodeKey(String nodeKey) {
        if (nodeKey != null && LangUtils.isBlank(nodeKey)) {
            throw new IllegalArgumentException("nodeKey must not be blank");
        }
        this.nodeKey = nodeKey;
    }

    @Override
    public String getPosition() {
        return position;
    }

    @Override
    public void setPosition(String position) {
        this.position = position;
    }

    // overridden for EL: the Introspector of Java 17 ignores default methods of interfaces
    @Override
    @Deprecated(since = "17.0.0")
    public String getRowKey() {
        return getPosition();
    }

    @Override
    public int hashCode() {
        return Objects.hash(data, position, nodeKey);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }

        DefaultTreeNode<?> other = (DefaultTreeNode<?>) obj;
        return Objects.equals(data, other.data)
                && Objects.equals(position, other.position)
                && Objects.equals(nodeKey, other.nodeKey);
    }

    @Override
    public String toString() {
        if (data != null) {
            return data.toString();
        }
        else {
            return super.toString();
        }
    }

    @Override
    public boolean isPartialSelected() {
        return partialSelected;
    }

    @Override
    public void setPartialSelected(boolean value) {
        this.partialSelected = value;
    }

    /**
     * Immutable, empty children of a lazy leaf.
     */
    private static final class EmptyTreeNodeChildren<T> extends AbstractList<TreeNode<T>> implements TreeNodeChildren<T> {

        @Override
        public TreeNode<T> get(int index) {
            throw new IndexOutOfBoundsException("Index: " + index + ", Size: 0");
        }

        @Override
        public int size() {
            return 0;
        }
    }

    /**
     * Builder for {@link DefaultTreeNode}s.
     *
     * @param <T> the data type
     */
    public static class Builder<T> {

        private final List<Builder<T>> children = new ArrayList<>();
        private T data;
        private String nodeKey;
        private String type = DEFAULT_TYPE;
        private boolean expanded;
        private boolean selected;
        private boolean selectable = true;
        private Callbacks.SerializableFunction<? super T, ? extends Collection<? extends T>> loadFunction;
        private Callbacks.SerializableFunction<? super T, Boolean> isLeafFunction;
        private Callbacks.SerializableBiConsumer<? super T, ? super Builder<T>> childConfigurer;

        private Builder() {
        }

        public Builder<T> data(T data) {
            this.data = data;
            return this;
        }

        /**
         * @param nodeKey the own key of the node, see {@link TreeNode#getNodeKey()}
         * @return this builder
         */
        public Builder<T> nodeKey(String nodeKey) {
            this.nodeKey = nodeKey;
            return this;
        }

        public Builder<T> type(String type) {
            this.type = type;
            return this;
        }

        public Builder<T> expanded(boolean expanded) {
            this.expanded = expanded;
            return this;
        }

        /**
         * @param selected whether the node is selected. In checkbox mode, the component propagates it to the children
         * and parents. For the children of a lazy node, it is only supported in checkbox mode.
         * @return this builder
         */
        public Builder<T> selected(boolean selected) {
            this.selected = selected;
            return this;
        }

        public Builder<T> selectable(boolean selectable) {
            this.selectable = selectable;
            return this;
        }

        public Builder<T> child(T data) {
            return child(data, null);
        }

        /**
         * Adds a child.
         *
         * @param data the data of the child
         * @param configurer sets the properties and the children of the child, may be {@code null}
         * @return this builder
         */
        public Builder<T> child(T data, Consumer<? super Builder<T>> configurer) {
            Builder<T> child = new Builder<T>().data(data);
            if (configurer != null) {
                configurer.accept(child);
            }
            children.add(child);
            return this;
        }

        public Builder<T> children(Collection<? extends T> elements,
                Function<? super T, ? extends Collection<? extends T>> childrenFunction) {
            return children(elements, childrenFunction, null);
        }

        /**
         * Adds a child for each element, including all of its descendants.
         *
         * @param elements the data of the children, {@code null} for none
         * @param childrenFunction returns the children of an element, {@code null} or empty for a leaf
         * @param configurer sets the properties of each node, may be {@code null}
         * @return this builder
         */
        public Builder<T> children(Collection<? extends T> elements,
                Function<? super T, ? extends Collection<? extends T>> childrenFunction,
                BiConsumer<? super T, ? super Builder<T>> configurer) {
            if (elements != null) {
                for (T element : elements) {
                    child(element, node -> {
                        if (configurer != null) {
                            configurer.accept(element, node);
                        }
                        node.children(childrenFunction.apply(element), childrenFunction, configurer);
                    });
                }
            }
            return this;
        }

        /**
         * Loads the children when they are needed, see
         * {@link #lazy(Callbacks.SerializableFunction, Callbacks.SerializableFunction, Callbacks.SerializableBiConsumer)}.
         *
         * @param loadFunction returns the children of an element
         * @param isLeafFunction whether an element has no children
         * @return this builder
         */
        public Builder<T> lazy(Callbacks.SerializableFunction<? super T, ? extends Collection<? extends T>> loadFunction,
                Callbacks.SerializableFunction<? super T, Boolean> isLeafFunction) {
            return lazy(loadFunction, isLeafFunction, null);
        }

        /**
         * Loads the children when they are needed, also those of the loaded children. The functions are stored in the
         * nodes, so they have to be serializable if the model is.
         *
         * @param loadFunction returns the children of an element
         * @param isLeafFunction whether an element has no children
         * @param configurer sets the properties of each loaded node, e.g. its type or whether it is expanded, but not its
         * children. May be {@code null}.
         * @return this builder
         */
        public Builder<T> lazy(Callbacks.SerializableFunction<? super T, ? extends Collection<? extends T>> loadFunction,
                Callbacks.SerializableFunction<? super T, Boolean> isLeafFunction,
                Callbacks.SerializableBiConsumer<? super T, ? super Builder<T>> configurer) {
            this.loadFunction = Objects.requireNonNull(loadFunction, "loadFunction");
            this.isLeafFunction = Objects.requireNonNull(isLeafFunction, "isLeafFunction");
            this.childConfigurer = configurer;
            return this;
        }

        /**
         * Creates the nodes.
         *
         * @return the root
         * @throws IllegalStateException if a node has children and is lazy as well
         */
        public TreeNode<T> build() {
            return build(null);
        }

        private TreeNode<T> build(TreeNode<T> parent) {
            if (loadFunction != null && !children.isEmpty()) {
                throw new IllegalStateException("A lazy node can't have other children, data: " + data);
            }

            DefaultTreeNode<T> node = new DefaultTreeNode<>(data);
            applyTo(node);
            if (loadFunction != null) {
                node.setLazyFunctions(loadFunction, isLeafFunction, childConfigurer);
            }
            // add the node before its children, so that each position is only calculated once
            if (parent != null) {
                parent.getChildren().add(node);
            }
            for (Builder<T> child : children) {
                child.build(node);
            }
            return node;
        }

        private void applyToLazyNode(DefaultTreeNode<T> node) {
            if (loadFunction != null || !children.isEmpty()) {
                throw new IllegalStateException("The children of a lazily loaded node can't be configured, data: " + data);
            }
            applyTo(node);
        }

        private void applyTo(DefaultTreeNode<T> node) {
            node.setData(data);
            node.setNodeKey(nodeKey);
            node.setType(type);
            node.setExpanded(expanded);
            node.setSelectable(selectable);
            node.setSelected(selected);
        }
    }
}
