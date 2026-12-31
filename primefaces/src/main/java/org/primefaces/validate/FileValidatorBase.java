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

import org.primefaces.cdk.api.FacesValidatorBase;
import org.primefaces.cdk.api.Property;
import org.primefaces.cdk.api.validator.PrimeValidator;

@FacesValidatorBase
public abstract class FileValidatorBase extends PrimeValidator {

    @Property(description = "Comma-separated list of allowed file extensions, e.g., png,jpg,jpeg. Case-insensitive.")
    public abstract String getAllowExtensions();

    @Property(description = "Regular expression for accepted file names, for everything allowExtensions can't express,"
            + " e.g., ^report_.*\\\\.csv$. The case is ignored.")
    public abstract String getAllowFileNamePattern();

    @Property(description = "Maximum number of files to be uploaded.")
    public abstract Integer getFileLimit();

    @Property(description = "What happens if a selection exceeds the fileLimit (advanced mode only):"
            + " \"selection\" rejects the whole selection, \"file\" accepts files until the limit is reached and rejects the rest.",
            implicitDefaultValue = "selection",
            allowedValues = {"selection", "file"})
    public abstract String getFileLimitMode();

    @Property(description = "Size limit of each single file in bytes.", implicitDefaultValue = "unlimited")
    public abstract Long getSizeLimit();

    @Property(description = "Whether empty files (0 bytes) are allowed.", implicitDefaultValue = "true")
    public abstract Boolean getAllowEmptyFiles();

    @Property(description = "Whether virus scan should be performed.")
    public abstract Boolean getVirusScan();

    @Property(description = "Comma-separated list of allowed media types, e.g., image/*,application/pdf."
            + " Compared with the media type the server detects by the content of the file. File extensions are not supported, use allowExtensions instead.")
    public abstract String getAllowMediaTypes();
}
