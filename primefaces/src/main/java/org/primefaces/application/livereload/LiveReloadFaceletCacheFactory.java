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

import org.primefaces.util.Constants;

import jakarta.faces.application.ProjectStage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.facelets.FaceletCache;
import jakarta.faces.view.facelets.FaceletCacheFactory;

/**
 * Reloads the page in the browser when one of its XHTML, CSS or JavaScript files was changed. Only active in
 * {@link ProjectStage#Development}, can be disabled with the context param {@link Constants.ContextParams#LIVE_RELOAD}.
 */
public class LiveReloadFaceletCacheFactory extends FaceletCacheFactory {

    public LiveReloadFaceletCacheFactory(FaceletCacheFactory wrapped) {
        super(wrapped);
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public FaceletCache getFaceletCache() {
        FaceletCache cache = getWrapped().getFaceletCache();
        FacesContext context = FacesContext.getCurrentInstance();
        return isEnabled(context)
                ? new LiveReloadFaceletCache<>(cache, LiveReload.getOrCreateInstance(context))
                : cache;
    }

    private static boolean isEnabled(FacesContext context) {
        // PrimeConfiguration is not available yet, as Mojarra creates the cache at startup
        return context.isProjectStage(ProjectStage.Development)
                && !"false".equalsIgnoreCase(context.getExternalContext().getInitParameter(Constants.ContextParams.LIVE_RELOAD));
    }
}
