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

import org.primefaces.util.EscapeUtils;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.Writer;
import java.util.Iterator;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.faces.FacesException;
import jakarta.faces.application.ProjectStage;
import jakarta.faces.context.ExceptionHandler;
import jakarta.faces.context.ExceptionHandlerWrapper;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.ExceptionQueuedEvent;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Responds with the exception instead of an error page, the browser shows it on top of the current page. Used for AJAX requests and when
 * the browser requests a changed page in the background, to check if it can be rendered before it is reloaded.
 */
public class LiveReloadExceptionHandler extends ExceptionHandlerWrapper {

    private static final Logger LOGGER = Logger.getLogger(LiveReloadExceptionHandler.class.getName());

    private static final String REQUEST_HEADER = "X-PrimeFaces-LiveReload";
    private static final String ERROR_MARKER = "PrimeFacesLiveReloadError:";

    public LiveReloadExceptionHandler(ExceptionHandler wrapped) {
        super(wrapped);
    }

    /**
     * Adds the handler in front of all others, also those registered by the application, if live reload is active.
     *
     * @param context the {@link FacesContext}
     */
    public static void init(FacesContext context) {
        if (context.isProjectStage(ProjectStage.Development)
                && (context.getExternalContext().getRequestHeaderMap().containsKey(REQUEST_HEADER)
                        || isAjaxRequest(context) && LiveReload.getInstance(context) != null)) {
            context.setExceptionHandler(new LiveReloadExceptionHandler(context.getExceptionHandler()));
        }
    }

    private static boolean isAjaxRequest(FacesContext context) {
        // the PartialViewContext would read the request parameters before the encoding is set
        return "partial/ajax".equals(context.getExternalContext().getRequestHeaderMap().get("Faces-Request"));
    }

    @Override
    public void handle() throws FacesException {
        FacesContext context = FacesContext.getCurrentInstance();
        Iterator<ExceptionQueuedEvent> events = getUnhandledExceptionQueuedEvents().iterator();
        if (context.getResponseComplete() || !events.hasNext()) {
            return;
        }

        // the first one is the cause of the others
        Throwable throwable = events.next().getContext().getException();
        events.remove();
        while (events.hasNext()) {
            events.next();
            events.remove();
        }

        LOGGER.log(Level.SEVERE, "The request failed", throwable);
        try {
            if (isAjaxRequest(context)) {
                renderAjax(context, throwable);
            }
            else {
                render(context, throwable);
            }
        }
        catch (IOException e) {
            throw new FacesException(e);
        }
    }

    private void render(FacesContext context, Throwable throwable) throws IOException {
        ExternalContext externalContext = context.getExternalContext();
        // otherwise the browser finds the marker after the already sent part of the page
        if (!externalContext.isResponseCommitted()) {
            externalContext.responseReset();
            externalContext.setResponseStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            externalContext.setResponseContentType("text/plain");
            externalContext.setResponseCharacterEncoding("UTF-8");
        }

        PrintWriter writer = new PrintWriter(externalContext.getResponseOutputWriter());
        writer.print(ERROR_MARKER);
        throwable.printStackTrace(writer);
        writer.flush();
        context.responseComplete();
    }

    private void renderAjax(FacesContext context, Throwable throwable) throws IOException {
        ExternalContext externalContext = context.getExternalContext();
        if (!externalContext.isResponseCommitted()) {
            externalContext.responseReset();
            externalContext.setResponseContentType("text/xml");
            externalContext.setResponseCharacterEncoding("UTF-8");
        }

        StringWriter stackTrace = new StringWriter();
        throwable.printStackTrace(new PrintWriter(stackTrace, true));

        // not the PartialResponseWriter: it may still have open elements of the failed response
        Writer writer = externalContext.getResponseOutputWriter();
        writer.write("<?xml version='1.0' encoding='UTF-8'?><partial-response><error><error-name>");
        writer.write(throwable.getClass().getName());
        writer.write("</error-name><error-message><![CDATA[");
        writer.write(EscapeUtils.forCDATA(stackTrace.toString()));
        writer.write("]]></error-message></error></partial-response>");
        writer.flush();
        context.responseComplete();
    }
}
