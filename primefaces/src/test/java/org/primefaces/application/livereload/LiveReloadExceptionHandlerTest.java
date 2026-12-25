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
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.xml.parsers.DocumentBuilderFactory;

import jakarta.faces.FacesException;
import jakarta.faces.application.ProjectStage;
import jakarta.faces.context.ExceptionHandler;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.ExceptionQueuedEvent;
import jakarta.faces.event.ExceptionQueuedEventContext;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.w3c.dom.Document;
import org.xml.sax.InputSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LiveReloadExceptionHandlerTest {

    private FacesContext context;
    private ExternalContext externalContext;

    @BeforeEach
    void setup() {
        externalContext = mock(ExternalContext.class);
        when(externalContext.getRequestHeaderMap()).thenReturn(Map.of("X-PrimeFaces-LiveReload", "true"));
        context = mock(FacesContext.class);
        when(context.getExternalContext()).thenReturn(externalContext);
        when(context.getExceptionHandler()).thenReturn(mock(ExceptionHandler.class));
        when(context.isProjectStage(ProjectStage.Development)).thenReturn(true);
    }

    @Test
    void addedForCheckRequest() {
        LiveReloadExceptionHandler.init(context);

        verify(context).setExceptionHandler(any(LiveReloadExceptionHandler.class));
    }

    @Test
    void addedForAjaxRequestIfLiveReloadIsActive() {
        when(externalContext.getRequestHeaderMap()).thenReturn(Map.of("Faces-Request", "partial/ajax"));
        when(externalContext.getApplicationMap()).thenReturn(Map.of());

        LiveReloadExceptionHandler.init(context);
        verify(context, never()).setExceptionHandler(any());

        when(externalContext.getApplicationMap()).thenReturn(Map.of(LiveReload.class.getName(), new LiveReload()));

        LiveReloadExceptionHandler.init(context);
        verify(context).setExceptionHandler(any(LiveReloadExceptionHandler.class));
    }

    @Test
    void notAddedForNormalRequest() {
        when(externalContext.getRequestHeaderMap()).thenReturn(Map.of());

        LiveReloadExceptionHandler.init(context);

        verify(context, never()).setExceptionHandler(any());
    }

    @Test
    void notAddedInProduction() {
        when(context.isProjectStage(ProjectStage.Development)).thenReturn(false);

        LiveReloadExceptionHandler.init(context);

        verify(context, never()).setExceptionHandler(any());
    }

    @Test
    void respondsWithFirstExceptionAndItsCauses() throws IOException {
        StringWriter response = new StringWriter();
        when(externalContext.getResponseOutputWriter()).thenReturn(response);
        List<ExceptionQueuedEvent> events = new ArrayList<>(List.of(
                event(new FacesException("/view.xhtml line 5", new IllegalStateException("not closed"))),
                event(new FacesException("second"))));
        ExceptionHandler wrapped = mock(ExceptionHandler.class);
        when(wrapped.getUnhandledExceptionQueuedEvents()).thenReturn(events);

        try (MockedStatic<FacesContext> facesContext = mockStatic(FacesContext.class)) {
            facesContext.when(FacesContext::getCurrentInstance).thenReturn(context);
            new LiveReloadExceptionHandler(wrapped).handle();
        }

        assertTrue(events.isEmpty());
        verify(wrapped, never()).handle();
        verify(externalContext).setResponseStatus(500);
        verify(context).responseComplete();
        String text = response.toString();
        assertTrue(text.startsWith("PrimeFacesLiveReloadError:"));
        assertTrue(text.contains("/view.xhtml line 5"));
        assertTrue(text.contains("not closed"));
    }

    @Test
    void respondsToAjaxRequestWithPartialResponse() throws Exception {
        when(externalContext.getRequestHeaderMap()).thenReturn(Map.of("Faces-Request", "partial/ajax"));
        StringWriter response = new StringWriter();
        when(externalContext.getResponseOutputWriter()).thenReturn(response);
        List<ExceptionQueuedEvent> events = new ArrayList<>(List.of(event(new IllegalStateException("a ]]> b <c>"))));
        ExceptionHandler wrapped = mock(ExceptionHandler.class);
        when(wrapped.getUnhandledExceptionQueuedEvents()).thenReturn(events);

        try (MockedStatic<FacesContext> facesContext = mockStatic(FacesContext.class)) {
            facesContext.when(FacesContext::getCurrentInstance).thenReturn(context);
            new LiveReloadExceptionHandler(wrapped).handle();
        }

        verify(wrapped, never()).handle();
        verify(context).responseComplete();
        Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new InputSource(new StringReader(response.toString())));
        assertEquals("java.lang.IllegalStateException", document.getElementsByTagName("error-name").item(0).getTextContent());
        assertTrue(document.getElementsByTagName("error-message").item(0).getTextContent().startsWith("java.lang.IllegalStateException: a ]]> b <c>"));
    }

    private ExceptionQueuedEvent event(Throwable throwable) {
        ExceptionQueuedEventContext eventContext = mock(ExceptionQueuedEventContext.class);
        when(eventContext.getException()).thenReturn(throwable);
        ExceptionQueuedEvent event = mock(ExceptionQueuedEvent.class);
        when(event.getContext()).thenReturn(eventContext);
        return event;
    }
}
