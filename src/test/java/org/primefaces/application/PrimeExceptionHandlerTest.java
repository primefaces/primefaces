/* 
 * The MIT License
 *
 * Copyright (c) 2009-2019 PrimeTek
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
package org.primefaces.application;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.primefaces.application.exceptionhandler.PrimeExceptionHandler;

import javax.el.ELException;
import javax.faces.FacesException;
import javax.faces.application.Application;
import javax.faces.context.ExternalContext;
import javax.faces.context.FacesContext;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class PrimeExceptionHandlerTest extends PrimeExceptionHandler {

    public PrimeExceptionHandlerTest()
    {
        super(null);
    }

    @Test
    public void testEvaluateErrorPageWithExplicitType() {
        Map<String, String> errorPages = getErrorPages();

        String errorPage = evaluateErrorPage(errorPages, new FacesException());
        Assertions.assertEquals(FacesException.class.getName(), errorPage);
    }

    @Test
    public void testEvaluateErrorPageWithHierarchy() {
        Map<String, String> errorPages = getErrorPages();

        String errorPage = evaluateErrorPage(errorPages, new ELException());
        Assertions.assertEquals(RuntimeException.class.getName(), errorPage);
    }

    @Test
    public void testEvaluateErrorPageWithException() {
        Map<String, String> errorPages = getErrorPages();

        String errorPage = evaluateErrorPage(errorPages, new Exception());
        Assertions.assertEquals(Exception.class.getName(), errorPage);
    }

    @Test
    public void testEvaluateErrorPageWithDefaultErrorPage() {
        Map<String, String> errorPages = getErrorPages();

        String errorPage = evaluateErrorPage(errorPages, new Throwable());
        Assertions.assertEquals("", errorPage);
    }

    @Test
    void constructRedirectUrlDoesNotEvaluateContextPath() {
        String url = constructRedirectUrl(mockContext("/${7*7}"), "/error.xhtml");
        assertEquals("/${7*7}/error.xhtml", url);
    }

    @Test
    void constructRedirectUrlEvaluatesLocation() {
        String url = constructRedirectUrl(mockContext("/app"), "/error.xhtml?n=${7*7}");
        assertEquals("/app/error.xhtml?n=49", url);
    }

    /**
     * Stub EL: replaces "${7*7}" with "49" wherever it occurs in the evaluated string.
     */
    private static FacesContext mockContext(String contextPath) {
        ExternalContext externalContext = mock(ExternalContext.class);
        when(externalContext.getRequestContextPath()).thenReturn(contextPath);
        when(externalContext.encodeActionURL(anyString())).thenAnswer(i -> i.getArgument(0));

        FacesContext context = mock(FacesContext.class);
        Application application = mock(Application.class);
        when(application.evaluateExpressionGet(eq(context), anyString(), any()))
                .thenAnswer(i -> i.<String>getArgument(1).replace("${7*7}", "49"));

        when(context.getExternalContext()).thenReturn(externalContext);
        when(context.getApplication()).thenReturn(application);
        return context;
    }

    private Map<String, String> getErrorPages()
    {
        Map<String, String> errorPages = new HashMap<>();
        errorPages.put(FacesException.class.getName(), FacesException.class.getName());
        errorPages.put(IOException.class.getName(), IOException.class.getName());
        errorPages.put(RuntimeException.class.getName(), RuntimeException.class.getName());
        errorPages.put(Exception.class.getName(), Exception.class.getName());
        errorPages.put(null, "");
        return errorPages;
    }
}
