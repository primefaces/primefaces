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
package org.primefaces.validate;

import org.primefaces.component.fileupload.FileUpload;
import org.primefaces.mock.FacesContextMock;
import org.primefaces.model.file.UploadedFile;
import org.primefaces.model.file.UploadedFiles;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import jakarta.faces.FacesException;
import jakarta.faces.component.UIViewRoot;
import jakarta.faces.context.FacesContext;
import jakarta.faces.validator.ValidatorException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FileValidatorTest {

    private static final byte[] GIF = "GIF89a".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] EXE = {0x4D, 0x5A};

    private FacesContext context;
    private FileUpload fileUpload;
    private FileValidator validator;

    @BeforeEach
    void setup() {
        context = new FacesContextMock();
        UIViewRoot viewRoot = new UIViewRoot();
        viewRoot.setLocale(Locale.ENGLISH);
        context.setViewRoot(viewRoot);

        fileUpload = mock(FileUpload.class);
        when(fileUpload.getClientId()).thenReturn("form:upload");
        validator = new FileValidator();
    }

    @AfterEach
    void teardown() {
        context.release();
    }

    @ParameterizedTest
    @CsvSource({
        "test.png, true",
        "test.PNG, true",
        "test.jpg, true",
        "a.b.tar.gz, true",
        "test.gz, false",
        "png, false",
        "testpng, false",
        "test.png.xhtml, false",
        "test.png#.xhtml, false"
    })
    void allowExtensions(String fileName, boolean expected) {
        validator.setAllowExtensions("png, .JPG,tar.gz,");

        assertEquals(expected, isValid(file(fileName, GIF)));
    }

    @Test
    void allowExtensionsMessageAndMetadata() {
        validator.setAllowExtensions("png, .JPG");

        ValidatorException ex = assertThrows(ValidatorException.class, () -> validate(file("test.gif", GIF)));
        assertEquals("Invalid file type: 'test.gif'. Allowed types: '.png, .jpg'.", ex.getFacesMessage().getDetail());
        assertEquals(".png, .jpg", validator.getMetadata().get("data-p-allowextensions"));
    }

    @Test
    void allowExtensionsAndFileNamePatternMustBothMatch() {
        validator.setAllowExtensions("gif,png");
        validator.setAllowFileNamePattern("^report_");

        assertTrue(isValid(file("report_1.gif", GIF)));
        assertFalse(isValid(file("report_1.pdf", GIF)));
        assertFalse(isValid(file("test.gif", GIF)));
    }

    @Test
    void allowMediaTypes() {
        validator.setAllowMediaTypes("image/*,application/pdf");

        assertTrue(isValid(file("test.gif", GIF)));
        ValidatorException ex = assertThrows(ValidatorException.class, () -> validate(file("test.gif", EXE)));
        assertEquals("Invalid file type: 'test.gif'. Allowed types: 'image/*,application/pdf'.", ex.getFacesMessage().getDetail());
    }

    @Test
    void allowedExtensionDoesNotSkipMediaType() {
        validator.setAllowExtensions("gif");
        validator.setAllowMediaTypes("image/gif");

        assertTrue(isValid(file("test.gif", GIF)));
        assertFalse(isValid(file("test.gif", EXE)));
        assertFalse(isValid(file("test.exe", GIF)));
    }

    @ParameterizedTest
    @ValueSource(strings = {".png", "png", "image/png, .jpg"})
    void allowMediaTypesRejectsExtensions(String allowMediaTypes) {
        validator.setAllowMediaTypes(allowMediaTypes);

        FacesException ex = assertThrows(FacesException.class, () -> validate(file("test.png", GIF)));
        assertFalse(ex instanceof ValidatorException);
        assertTrue(ex.getMessage().contains("allowExtensions"), ex.getMessage());
    }

    @Test
    void acceptIsNotValidated() {
        when(fileUpload.getAccept()).thenReturn(".png,image/png");

        assertTrue(isValid(file("test.exe", EXE)));
    }

    @ParameterizedTest
    @CsvSource({
        "report_2026.csv, true",
        "REPORT_2026.CSV, true",
        "report's_2026.csv, true",
        "test.csv, false",
        "report_2026.csv.exe, false"
    })
    void allowFileNamePattern(String fileName, boolean expected) {
        validator.setAllowFileNamePattern("^report('s)?_\\d{4}\\.csv$");

        assertEquals(expected, isValid(file(fileName, GIF)));
    }

    @Test
    void allowFileNamePatternMessageAndMetadata() {
        validator.setAllowFileNamePattern("^report_");

        ValidatorException ex = assertThrows(ValidatorException.class, () -> validate(file("test.gif", GIF)));
        assertEquals("Invalid file type: 'test.gif'. Allowed types: '^report_'.", ex.getFacesMessage().getDetail());
        assertEquals("^report_", validator.getMetadata().get("data-p-allowfilenamepattern"));
    }

    @Test
    void sizeLimitIsPerFile() {
        validator.setSizeLimit(6L);

        assertDoesNotThrow(() -> validate(new UploadedFiles(List.of(file("1.gif", GIF), file("2.gif", GIF)))));

        UploadedFiles tooLarge = new UploadedFiles(List.of(file("1.gif", GIF), file("2.gif", new byte[7])));
        ValidatorException ex = assertThrows(ValidatorException.class, () -> validate(tooLarge));
        assertEquals("File '2.gif' must not be larger than 6 B.", ex.getFacesMessage().getDetail());
    }

    @Test
    void allowEmptyFiles() {
        UploadedFile empty = file("test.gif", new byte[0]);
        assertTrue(isValid(empty));
        assertFalse(validator.getMetadata().containsKey("data-p-allowemptyfiles"));

        validator.setAllowEmptyFiles(false);
        assertTrue(isValid(file("test.gif", GIF)));
        ValidatorException ex = assertThrows(ValidatorException.class, () -> validate(empty));
        assertEquals("File is empty.", ex.getFacesMessage().getSummary());
        assertEquals("File 'test.gif' is empty.", ex.getFacesMessage().getDetail());
        assertEquals("false", validator.getMetadata().get("data-p-allowemptyfiles"));
    }

    private boolean isValid(UploadedFile file) {
        try {
            validate(file);
            return true;
        }
        catch (ValidatorException e) {
            return false;
        }
    }

    private void validate(Object value) {
        validator.validate(context, fileUpload, value);
    }

    private static UploadedFile file(String fileName, byte[] content) {
        UploadedFile file = mock(UploadedFile.class);
        when(file.getFileName()).thenReturn(fileName);
        when(file.getSize()).thenReturn((long) content.length);
        try {
            when(file.getInputStream()).thenAnswer(i -> new ByteArrayInputStream(content));
        }
        catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return file;
    }
}
