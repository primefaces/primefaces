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
package org.primefaces.application.livereload;

import java.io.IOException;
import java.net.URL;

import jakarta.faces.context.FacesContext;
import jakarta.faces.view.facelets.FaceletCache;

/**
 * Faces asks the cache for each file while it builds a view, also if the file is already compiled. This tells {@link LiveReload}
 * which files belong to a view.
 *
 * @param <V> the type of the cached Facelets
 */
public class LiveReloadFaceletCache<V> extends FaceletCache<V> {

    private final FaceletCache<V> wrapped;
    private final LiveReload liveReload;

    public LiveReloadFaceletCache(FaceletCache<V> wrapped, LiveReload liveReload) {
        this.wrapped = wrapped;
        this.liveReload = liveReload;
    }

    @Override
    public V getFacelet(URL url) throws IOException {
        // before it is compiled, as this fails for an invalid file
        liveReload.track(FacesContext.getCurrentInstance(), url);
        return wrapped.getFacelet(url);
    }

    @Override
    public boolean isFaceletCached(URL url) {
        return wrapped.isFaceletCached(url);
    }

    @Override
    public V getViewMetadataFacelet(URL url) throws IOException {
        return wrapped.getViewMetadataFacelet(url);
    }

    @Override
    public boolean isViewMetadataFaceletCached(URL url) {
        return wrapped.isViewMetadataFaceletCached(url);
    }

    @Override
    public void setCacheFactories(MemberFactory<V> faceletFactory, MemberFactory<V> viewMetadataFaceletFactory) {
        wrapped.setCacheFactories(faceletFactory, viewMetadataFaceletFactory);
    }
}
