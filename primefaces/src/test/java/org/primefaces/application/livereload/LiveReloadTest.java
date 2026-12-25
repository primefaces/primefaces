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
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.HashMap;

import jakarta.faces.component.UIViewRoot;
import jakarta.faces.context.FacesContext;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LiveReloadTest {

    @TempDir
    Path dir;

    private LiveReload liveReload;
    private long started;

    @BeforeEach
    void setup() throws InterruptedException {
        liveReload = new LiveReload();
        started = liveReload.getLastChange("/unknown.xhtml");
        // the clock has to move on, otherwise a change has the same time as the start
        Thread.sleep(50);
    }

    @Test
    void newFileIsNoChange() throws IOException {
        liveReload.track("/view.xhtml", file("view.xhtml"));
        liveReload.track("/view.xhtml", file("include.xhtml"));

        assertEquals(started, liveReload.getLastChange("/view.xhtml"));
    }

    @Test
    void changedIncludeOnlyAffectsViewsUsingIt() throws IOException {
        URL include = file("include.xhtml");
        liveReload.track("/a.xhtml", file("a.xhtml"));
        liveReload.track("/a.xhtml", include);
        liveReload.track("/b.xhtml", file("b.xhtml"));

        touch("include.xhtml", 1000);

        assertTrue(liveReload.getLastChange("/a.xhtml") > started);
        assertEquals(started, liveReload.getLastChange("/b.xhtml"));
    }

    @Test
    void changeIsReportedOnce() throws IOException, InterruptedException {
        liveReload.track("/view.xhtml", file("view.xhtml"));
        touch("view.xhtml", 1000);

        long changed = liveReload.getLastChange("/view.xhtml");
        Thread.sleep(50);

        assertEquals(changed, liveReload.getLastChange("/view.xhtml"));
    }

    @Test
    void changeDetectedByAnotherViewIsReported() throws IOException {
        URL include = file("include.xhtml");
        liveReload.track("/a.xhtml", include);
        liveReload.track("/b.xhtml", include);
        touch("include.xhtml", 1000);

        long changed = liveReload.getLastChange("/a.xhtml");

        assertTrue(changed > started);
        assertEquals(changed, liveReload.getLastChange("/b.xhtml"));
    }

    @Test
    void deletedFileIsChange() throws IOException {
        liveReload.track("/view.xhtml", file("view.xhtml"));
        Files.delete(dir.resolve("view.xhtml"));

        assertTrue(liveReload.getLastChange("/view.xhtml") > started);
    }

    @Test
    void changedStylesheetNeedsNoReload() throws IOException {
        liveReload.track("/view.xhtml", file("view.xhtml"));
        liveReload.track("/view.xhtml", file("style.css"));

        touch("style.css", 1000);
        assertTrue(liveReload.getLastChange("/view.xhtml") > started);
        assertEquals(started, liveReload.getLastReload("/view.xhtml"));

        touch("view.xhtml", 1000);
        assertTrue(liveReload.getLastReload("/view.xhtml") > started);
    }

    @Test
    void changeBeforeRequestIsPartOfPage() throws IOException, InterruptedException {
        URL view = file("view.xhtml");
        URL css = file("style.css");
        liveReload.track("/view.xhtml", view);
        liveReload.track("/view.xhtml", css);
        touch("style.css", 1000);

        FacesContext context = request("/view.xhtml");
        liveReload.track(context, view);
        long rendered = liveReload.getRenderTime(context, "/view.xhtml");
        Thread.sleep(50);
        // the stylesheet is used after the head was rendered
        liveReload.track(context, css);

        long lastChange = liveReload.getLastChange("/view.xhtml");
        assertTrue(lastChange > started);
        assertTrue(lastChange <= rendered);
    }

    @Test
    void changeDuringRequestIsNotPartOfPage() throws IOException, InterruptedException {
        URL view = file("view.xhtml");
        FacesContext context = request("/view.xhtml");
        liveReload.track(context, view);
        Thread.sleep(50);
        touch("view.xhtml", 1000);

        long rendered = liveReload.getRenderTime(context, "/view.xhtml");

        assertTrue(liveReload.getLastChange("/view.xhtml") > rendered);
    }

    private FacesContext request(String viewId) {
        UIViewRoot viewRoot = new UIViewRoot();
        viewRoot.setViewId(viewId);
        FacesContext context = mock(FacesContext.class);
        when(context.getViewRoot()).thenReturn(viewRoot);
        when(context.getAttributes()).thenReturn(new HashMap<>());
        return context;
    }

    private URL file(String name) throws IOException {
        return Files.writeString(dir.resolve(name), "<html/>").toUri().toURL();
    }

    private void touch(String name, long millis) throws IOException {
        // a time in the past, like a copied file
        Files.setLastModifiedTime(dir.resolve(name), FileTime.fromMillis(millis));
    }
}
