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

import java.io.Serial;
import java.util.List;

/**
 * Lazy version of the {@link DefaultTreeNode}.
 *
 * @param <T> T the data type
 * @deprecated use {@link DefaultTreeNode#builder()} with
 * {@link DefaultTreeNode.Builder#lazy(Callbacks.SerializableFunction, Callbacks.SerializableFunction)}
 */
@Deprecated(since = "17.0.0")
public class LazyDefaultTreeNode<T> extends DefaultTreeNode<T> implements LazyTreeNode {

    @Serial private static final long serialVersionUID = 2L;

    // serialization
    public LazyDefaultTreeNode() {
    }

    public LazyDefaultTreeNode(T data,
            Callbacks.SerializableFunction<T, List<T>> loadFunction,
            Callbacks.SerializableFunction<T, Boolean> isLeafFunction) {
        super(data);
        setLazyFunctions(loadFunction, isLeafFunction, null);
    }

    @Override
    protected DefaultTreeNode<T> createLazyNode(T data) {
        // the functions are set by the caller
        LazyDefaultTreeNode<T> node = new LazyDefaultTreeNode<>();
        node.setData(data);
        return node;
    }
}
