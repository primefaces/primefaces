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
package org.primefaces.component.fileupload;

import javax.faces.FacesException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FileUploadChunkDecoderTest {

    private final NativeFileUploadDecoder decoder = new NativeFileUploadDecoder();

    @Test
    void fileInfoKeyIsStableWithinSession() {
        String key = decoder.generateFileInfoKey(request("session1", "test.txt,1,text/plain,11"));

        assertEquals(key, decoder.generateFileInfoKey(request("session1", "test.txt,1,text/plain,11")));
        assertTrue(key.matches("[0-9a-f]{32}"), key);
    }

    @Test
    void fileInfoKeyIsBoundToSession() {
        assertNotEquals(decoder.generateFileInfoKey(request("session1", "test.txt,1,text/plain,11")),
                decoder.generateFileInfoKey(request("session2", "test.txt,1,text/plain,11")));
    }

    @Test
    void fileInfoKeyDiffersForSameHashCode() {
        assertEquals("FB".hashCode(), "Ea".hashCode());
        assertNotEquals(decoder.generateFileInfoKey(request("session1", "FB")),
                decoder.generateFileInfoKey(request("session1", "Ea")));
    }

    @Test
    void fileInfoKeyRequiresFileId() {
        HttpServletRequest request = request("session1", null);
        assertThrows(FacesException.class, () -> decoder.generateFileInfoKey(request));
    }

    private static HttpServletRequest request(String sessionId, String fileId) {
        HttpSession session = mock(HttpSession.class);
        when(session.getId()).thenReturn(sessionId);
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getSession()).thenReturn(session);
        when(request.getParameter("X-File-Id")).thenReturn(fileId);
        return request;
    }
}
