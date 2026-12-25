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
package org.primefaces.application.resource;

import org.primefaces.application.livereload.LiveReload;
import org.primefaces.util.Constants;

import java.io.IOException;

import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Answers the polling of <code>livereload.js</code> with the time of the last change of the view, and of the last change that needs a reload.
 */
public class LiveReloadHandler extends BaseDynamicContentHandler {

    @Override
    public void handle(FacesContext context) throws IOException {
        ExternalContext externalContext = context.getExternalContext();
        LiveReload liveReload = LiveReload.getInstance(context);
        String viewId = externalContext.getRequestParameterMap().get(Constants.DYNAMIC_CONTENT_PARAM);

        if (viewId == null) {
            externalContext.setResponseStatus(HttpServletResponse.SC_NOT_FOUND);
        }
        else {
            handleCache(externalContext, false);
            externalContext.setResponseContentType("text/plain");
            // an open page still asks after a restart, but MyFaces creates the cache with the first view: reload the page to do so
            long lastChange = liveReload == null ? System.currentTimeMillis() : liveReload.getLastChange(viewId);
            long lastReload = liveReload == null ? lastChange : liveReload.getLastReload(viewId);
            externalContext.getResponseOutputWriter().write(lastChange + "," + lastReload);
        }
        context.responseComplete();
    }
}
