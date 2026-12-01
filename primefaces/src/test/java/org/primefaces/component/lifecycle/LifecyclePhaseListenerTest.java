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
package org.primefaces.component.lifecycle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.PhaseId;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LifecyclePhaseListenerTest {

    private static FacesContext mockFacesContext(Map<String, Object> sessionMap, Supplier<String> viewId) {
        ExternalContext externalContext = mock(ExternalContext.class);
        when(externalContext.getSessionMap()).thenReturn(sessionMap);
        when(externalContext.getRequestMap()).thenReturn(new HashMap<>());
        when(externalContext.getRequestPathInfo()).thenAnswer(invocation -> viewId.get());

        FacesContext facesContext = mock(FacesContext.class);
        when(facesContext.getExternalContext()).thenReturn(externalContext);
        return facesContext;
    }

    @Test
    void getPhaseInfoReturnsSameInstancePerViewAndPhase() {
        FacesContext facesContext = mockFacesContext(new ConcurrentHashMap<>(), () -> "/view.xhtml");

        PhaseInfo phaseInfo = LifecyclePhaseListener.getPhaseInfo(PhaseId.RENDER_RESPONSE, facesContext);

        assertEquals(PhaseId.RENDER_RESPONSE.getOrdinal(), phaseInfo.getPhase());
        assertSame(phaseInfo, LifecyclePhaseListener.getPhaseInfo(PhaseId.RENDER_RESPONSE, facesContext));
    }

    @Test
    void getPhaseInfoIsThreadSafeForConcurrentRequestsOfOneSession() throws Exception {
        // concurrent requests of one session (e.g. several browser tabs) share the store in the session
        Map<String, Object> sessionMap = new ConcurrentHashMap<>();
        int threads = 16;
        int views = 200;

        ExecutorService executor = Executors.newFixedThreadPool(threads);
        try {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<?>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                String[] viewId = new String[1];
                FacesContext facesContext = mockFacesContext(sessionMap, () -> viewId[0]);
                int thread = t;
                futures.add(executor.submit(() -> {
                    start.await();
                    for (int v = 0; v < views; v++) {
                        // a new view per iteration, so the shared store is modified all the time
                        viewId[0] = "/view" + thread + "-" + v + ".xhtml";
                        for (PhaseId phaseId : PhaseId.VALUES) {
                            LifecyclePhaseListener.getPhaseInfo(phaseId, facesContext);
                        }
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get(30, TimeUnit.SECONDS); // rethrows e.g. a ConcurrentModificationException of a worker
            }
        }
        finally {
            executor.shutdownNow();
        }

        Map<String, Map<Integer, PhaseInfo>> storePerView =
                (Map<String, Map<Integer, PhaseInfo>>) sessionMap.get(LifecyclePhaseListener.class.getName());
        assertEquals(threads * views, storePerView.size());
        storePerView.values().forEach(store -> assertEquals(PhaseId.VALUES.size(), store.size()));
    }
}
