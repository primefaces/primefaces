/*
 * The MIT License
 *
 * Copyright (c) 2009-2025 PrimeTek Informatics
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
package org.primefaces.renderkit;

import org.primefaces.application.exceptionhandler.PrimeExceptionHandler;

import java.util.HashMap;
import java.util.Map;

import javax.faces.application.Application;
import javax.faces.context.ExceptionHandler;
import javax.faces.context.ExceptionHandlerWrapper;
import javax.faces.context.ExternalContext;
import javax.faces.context.FacesContext;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HeadRendererTest {

    @Test
    void errorPageUrlDoesNotEvaluateContextPath() {
        String url = new HeadRenderer().getErrorPageUrl(mockContext("/${7*7}"), "/error.xhtml");
        assertEquals("/${7*7}/error.xhtml", url);
    }

    @Test
    void errorPageUrlEvaluatesLocation() {
        String url = new HeadRenderer().getErrorPageUrl(mockContext("/app"), "/error.xhtml?n=${7*7}");
        assertEquals("/app/error.xhtml?n=49", url);
    }

    @Test
    void errorPageUrlWithNullLocation() {
        String url = new HeadRenderer().getErrorPageUrl(mockContext("/app"), "#{null}");
        assertEquals("/app", url);
    }

    @Test
    void clientErrorPagesWithPrimeExceptionHandlerOnlyContainDefault() {
        FacesContext context = mockContext(new PrimeExceptionHandler(mock(ExceptionHandler.class)));
        assertEquals(Map.of("", "/error.xhtml"), clientErrorPages(context, true));
    }

    @Test
    void clientErrorPagesWithWrappedPrimeExceptionHandlerOnlyContainDefault() {
        ExceptionHandler wrapper = new ExceptionHandlerWrapper(new PrimeExceptionHandler(mock(ExceptionHandler.class))) { };
        assertEquals(Map.of("", "/error.xhtml"), clientErrorPages(mockContext(wrapper), true));
    }

    @Test
    void clientErrorPagesWithPrimeExceptionHandlerWithoutDefaultAreEmpty() {
        FacesContext context = mockContext(new PrimeExceptionHandler(mock(ExceptionHandler.class)));
        assertEquals(Map.of(), clientErrorPages(context, false));
    }

    @Test
    void clientErrorPagesWithOtherExceptionHandlerAreComplete() {
        FacesContext context = mockContext(mock(ExceptionHandler.class));
        assertEquals(Map.of("", "/error.xhtml", "com.example.CustomException", "/custom.xhtml"), clientErrorPages(context, true));
    }

    /**
     * The default error page has the key null, which is rendered as an empty string.
     */
    private static Map<String, String> clientErrorPages(FacesContext context, boolean withDefault) {
        Map<String, String> errorPages = new HashMap<>();
        errorPages.put("com.example.CustomException", "/custom.xhtml");
        if (withDefault) {
            errorPages.put(null, "/error.xhtml");
        }

        Map<String, String> result = new HashMap<>();
        new HeadRenderer().getClientErrorPages(context, errorPages).forEach((k, v) -> result.put(k == null ? "" : k, v));
        return result;
    }

    private static FacesContext mockContext(ExceptionHandler exceptionHandler) {
        FacesContext context = mock(FacesContext.class);
        when(context.getExceptionHandler()).thenReturn(exceptionHandler);
        return context;
    }

    /**
     * Stub EL: replaces "${7*7}" with "49" wherever it occurs, "#{null}" resolves to null.
     */
    private static FacesContext mockContext(String contextPath) {
        ExternalContext externalContext = mock(ExternalContext.class);
        when(externalContext.getRequestContextPath()).thenReturn(contextPath);

        FacesContext context = mock(FacesContext.class);
        Application application = mock(Application.class);
        when(application.evaluateExpressionGet(eq(context), anyString(), any())).thenAnswer(i -> {
            String expression = i.getArgument(1);
            return "#{null}".equals(expression) ? null : expression.replace("${7*7}", "49");
        });

        when(context.getExternalContext()).thenReturn(externalContext);
        when(context.getApplication()).thenReturn(application);
        return context;
    }
}
