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
package org.primefaces.component.barcode;

import org.primefaces.util.Constants;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import javax.faces.context.ExternalContext;
import javax.faces.context.FacesContext;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import uk.org.okapibarcode.backend.Code2Of5;
import uk.org.okapibarcode.backend.HumanReadableLocation;
import uk.org.okapibarcode.backend.Symbol;
import uk.org.okapibarcode.graphics.Color;
import uk.org.okapibarcode.output.SvgRenderer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BarcodeHandlerTest {

    @ParameterizedTest
    @ValueSource(strings = {"1234", "12345"})
    void int2of5IsInterleaved2Of5(String value) throws IOException {
        String svg = handle("int2of5", value);

        // up to PrimeFaces 14 (Barcode4J) "int2of5" was Interleaved 2 of 5 without check digit
        assertEquals(render(new Code2Of5(Code2Of5.ToFMode.INTERLEAVED), value), svg);
        // Okapi's default constructor is Matrix 2 of 5, a different symbology
        assertNotEquals(render(new Code2Of5(), value), svg);
    }

    private static String handle(String type, String value) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put(Constants.DYNAMIC_CONTENT_PARAM, "barcode");
        params.put(Constants.DYNAMIC_CONTENT_CACHE_PARAM, "false");
        params.put("gen", type);
        params.put("fmt", "svg");
        params.put("hrp", "none");
        params.put("ori", "0");
        params.put("mag", "1");
        params.put("mh", "0");
        params.put("mv", "0");

        Map<String, Object> session = new HashMap<>();
        session.put(Constants.BARCODE_MAPPING, Map.of("barcode", value));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ExternalContext externalContext = mock(ExternalContext.class);
        when(externalContext.getRequestParameterMap()).thenReturn(params);
        when(externalContext.getSessionMap()).thenReturn(session);
        when(externalContext.getResponseOutputStream()).thenReturn(out);
        FacesContext context = mock(FacesContext.class);
        when(context.getExternalContext()).thenReturn(externalContext);

        new BarcodeHandler().handle(context);

        verify(externalContext).setResponseStatus(200);
        return out.toString(StandardCharsets.UTF_8);
    }

    private static String render(Symbol symbol, String value) throws IOException {
        symbol.setHumanReadableLocation(HumanReadableLocation.NONE);
        symbol.setContent(value);
        symbol.setQuietZoneHorizontal(0);
        symbol.setQuietZoneVertical(0);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        new SvgRenderer(out, 1, Color.WHITE, Color.BLACK, true, 0).render(symbol);
        return out.toString(StandardCharsets.UTF_8);
    }
}
