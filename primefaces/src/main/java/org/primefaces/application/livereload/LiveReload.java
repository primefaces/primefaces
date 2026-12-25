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

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.JarURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLConnection;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.faces.component.UIViewRoot;
import jakarta.faces.context.FacesContext;

/**
 * Knows which files (view, templates, includes, composite components, scripts, stylesheets) each view uses and when they were changed,
 * see {@link LiveReloadFaceletCacheFactory}.
 */
public class LiveReload {

    private static final String INSTANCE_KEY = LiveReload.class.getName();

    private final long started = System.currentTimeMillis();
    private final Map<String, Set<String>> filesByView = new ConcurrentHashMap<>();
    private final Map<String, TrackedFile> files = new ConcurrentHashMap<>();

    /**
     * @param context the {@link FacesContext}
     * @return null if live reload is not active
     */
    public static LiveReload getInstance(FacesContext context) {
        return (LiveReload) context.getExternalContext().getApplicationMap().get(INSTANCE_KEY);
    }

    static LiveReload getOrCreateInstance(FacesContext context) {
        return (LiveReload) context.getExternalContext().getApplicationMap().computeIfAbsent(INSTANCE_KEY, k -> new LiveReload());
    }

    /**
     * Registers a file as part of the current view, if there is one.
     *
     * @param context the {@link FacesContext}
     * @param url the file
     */
    public void track(FacesContext context, URL url) {
        UIViewRoot viewRoot = context.getViewRoot();
        if (url != null && viewRoot != null && viewRoot.getViewId() != null) {
            getRenderTime(context, viewRoot.getViewId());
            track(viewRoot.getViewId(), url);
        }
    }

    /**
     * The time up to which changes are part of the page rendered by the current request. It is taken before the first file of the view
     * is used, after all known files were checked: an earlier change is already in the page, only a later one has to reload it.
     *
     * @param context the {@link FacesContext}
     * @param viewId the view
     * @return the time in milliseconds
     */
    public long getRenderTime(FacesContext context, String viewId) {
        return (Long) context.getAttributes().computeIfAbsent(INSTANCE_KEY + viewId, k -> {
            getLastChange(viewId);
            return System.currentTimeMillis();
        });
    }

    /**
     * Registers a file as part of a view. The files of a view are only added and never removed, as conditional includes may not be
     * part of each request.
     *
     * @param viewId the view
     * @param url the file
     */
    public void track(String viewId, URL url) {
        String key = url.toExternalForm();
        files.computeIfAbsent(key, k -> new TrackedFile(url)).check();
        filesByView.computeIfAbsent(viewId, k -> ConcurrentHashMap.newKeySet()).add(key);
    }

    /**
     * The time of the last change that affects the view: the start of the application or a change of one of its files.
     * A page that was rendered before this time is outdated.
     *
     * @param viewId the view
     * @return the time in milliseconds
     */
    public long getLastChange(String viewId) {
        return getLastChange(viewId, true);
    }

    /**
     * Like {@link #getLastChange(String)}, but without stylesheets: they are replaced without reloading the page.
     *
     * @param viewId the view
     * @return the time in milliseconds
     */
    public long getLastReload(String viewId) {
        return getLastChange(viewId, false);
    }

    private long getLastChange(String viewId, boolean stylesheets) {
        long lastChange = started;
        for (String key : filesByView.getOrDefault(viewId, Set.of())) {
            if (stylesheets || !key.endsWith(".css")) {
                lastChange = Math.max(lastChange, files.get(key).check());
            }
        }
        return lastChange;
    }

    /**
     * Uses the time when a change was detected instead of the modification time, which may be in the past (e.g. a copied file).
     */
    private static class TrackedFile {

        private final URL url;
        private long lastModified;
        private long changed;

        TrackedFile(URL url) {
            this.url = url;
            this.lastModified = readLastModified(url);
        }

        synchronized long check() {
            long current = readLastModified(url);
            if (current != lastModified) {
                lastModified = current;
                changed = System.currentTimeMillis();
            }
            return changed;
        }
    }

    private static long readLastModified(URL url) {
        try {
            if ("file".equals(url.getProtocol())) {
                return new File(url.toURI()).lastModified();
            }

            URLConnection connection = url.openConnection();
            if (connection instanceof JarURLConnection jarConnection) {
                return "file".equals(jarConnection.getJarFileURL().getProtocol())
                        ? new File(jarConnection.getJarFileURL().toURI()).lastModified()
                        : 0;
            }

            connection.setUseCaches(false);
            try (InputStream ignored = connection.getInputStream()) {
                return connection.getLastModified();
            }
        }
        catch (IOException | URISyntaxException | IllegalArgumentException e) {
            // e.g. deleted
            return 0;
        }
    }
}
