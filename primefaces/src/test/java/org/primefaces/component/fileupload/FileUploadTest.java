/*
 * The MIT License
 *
 * Copyright (c) 2009-2025 PrimeTek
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
package org.primefaces.component.fileupload;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.primefaces.context.PrimeApplicationContext;
import org.primefaces.mock.FacesContextMock;
import org.primefaces.model.file.UploadedFile;
import org.primefaces.model.file.UploadedFiles;

import javax.faces.component.UIViewRoot;
import javax.faces.context.ExternalContext;
import javax.faces.context.FacesContext;
import javax.faces.event.FacesEvent;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FileUploadTest {

    private final Map<String, String> params = new HashMap<>();
    private final List<FacesEvent> events = new ArrayList<>();
    private FacesContext context;
    private FileUpload fileUpload;

    @BeforeEach
    void setup() {
        ExternalContext externalContext = mock(ExternalContext.class);
        when(externalContext.getRequestParameterMap()).thenReturn(params);
        when(externalContext.getApplicationMap()).thenReturn(new HashMap<>());
        when(externalContext.getInitParameterMap()).thenReturn(new HashMap<>());

        context = new FacesContextMock() {
            @Override
            public ExternalContext getExternalContext() {
                return externalContext != null ? externalContext : super.getExternalContext();
            }
        };
        UIViewRoot viewRoot = new UIViewRoot();
        viewRoot.setLocale(Locale.ENGLISH);
        context.setViewRoot(viewRoot);
        PrimeApplicationContext.setCurrentInstance(new PrimeApplicationContext(context), context);

        fileUpload = new FileUpload() {
            @Override
            public void queueEvent(FacesEvent event) {
                events.add(event);
            }
        };
        fileUpload.setId("upload");
        fileUpload.setMode("simple");
        fileUpload.setAllowTypes("/(\\.|\\/)(png)$/");
        fileUpload.setSizeLimit(100L);
    }

    @ParameterizedTest
    @CsvSource({
        // triggered by the component itself
        "upload, test.png, 100, true, 1",
        "upload, test.xhtml, 100, false, 0",
        "upload, test.png, 101, false, 0",
        // triggered by e.g. a button
        "button, test.png, 100, true, 0",
        "button, test.xhtml, 100, false, 0",
        "button, test.png, 101, false, 0",
        // non-ajax
        ", test.png, 100, true, 0",
        ", test.xhtml, 100, false, 0",
        ", test.png, 101, false, 0"
    })
    void validatesIndependentOfRequestSource(String source, String fileName, long size, boolean valid, int eventCount) throws IOException {
        params.put("javax.faces.source", source);
        UploadedFile file = file(fileName, size);

        fileUpload.validateValue(context, file);
        assertEquals(valid, fileUpload.isValid());
        assertEquals(eventCount, events.size());

        fileUpload.setValid(true);
        events.clear();
        fileUpload.validateValue(context, new UploadedFiles(Collections.singletonList(file)));
        assertEquals(valid, fileUpload.isValid());
        assertEquals(eventCount, events.size());
    }

    @ParameterizedTest
    @CsvSource({"upload", "button", "''"})
    void acceptsMissingFile(String source) {
        params.put("javax.faces.source", source);

        fileUpload.validateValue(context, null);

        assertTrue(fileUpload.isValid());
        assertEquals(0, events.size());
    }

    @Test
    void rejectsAllFilesIfOneIsInvalid() throws IOException {
        fileUpload.validateValue(context, new UploadedFiles(Arrays.asList(file("test.png", 10), file("test.xhtml", 10))));

        assertFalse(fileUpload.isValid());
        assertEquals(0, events.size());
    }

    @Test
    void usesDefaultMessages() throws IOException {
        fileUpload.validateValue(context, file("test.xhtml", 10));
        assertEquals("Invalid file type", context.getMessages().next().getSummary());
    }

    @Test
    void usesCustomMessages() throws IOException {
        fileUpload.setInvalidSizeMessage("too big");
        fileUpload.validateValue(context, file("test.png", 101));
        assertEquals("too big", context.getMessages().next().getSummary());
    }

    private static UploadedFile file(String fileName, long size) throws IOException {
        UploadedFile file = mock(UploadedFile.class);
        when(file.getFileName()).thenReturn(fileName);
        when(file.getContentType()).thenReturn("image/png");
        when(file.getSize()).thenReturn(size);
        when(file.getInputStream()).thenAnswer(i -> new ByteArrayInputStream(new byte[0]));
        return file;
    }
}
