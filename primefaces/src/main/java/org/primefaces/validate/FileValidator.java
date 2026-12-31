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

import org.primefaces.cdk.api.FacesValidatorInfo;
import org.primefaces.component.fileupload.FileUpload;
import org.primefaces.context.PrimeApplicationContext;
import org.primefaces.model.file.NativeUploadedFile;
import org.primefaces.model.file.UploadedFile;
import org.primefaces.model.file.UploadedFiles;
import org.primefaces.util.FileUploadUtils;
import org.primefaces.util.LangUtils;
import org.primefaces.util.LocaleUtils;
import org.primefaces.util.MessageFactory;
import org.primefaces.virusscan.VirusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import jakarta.faces.FacesException;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.component.UIComponent;
import jakarta.faces.component.html.HtmlInputFile;
import jakarta.faces.context.FacesContext;
import jakarta.faces.validator.FacesValidator;
import jakarta.faces.validator.ValidatorException;
import jakarta.servlet.http.Part;

@FacesValidator(value = FileValidator.VALIDATOR_ID)
@FacesValidatorInfo(name = "validateFile",
        description = "`p:validateFile` is a validator which can be used to validate single and multiple files, either of `p:fileUpload` or `h:inputFile`.")
public class FileValidator extends FileValidatorBaseImpl implements ClientValidator {

    public static final String VALIDATOR_ID = "primefaces.File";
    public static final String FILE_LIMIT_MESSAGE_ID = "primefaces.FileValidator.FILE_LIMIT";
    public static final String ALLOW_TYPES_MESSAGE_ID = "primefaces.FileValidator.ALLOW_TYPES";
    public static final String FILE_EMPTY_MESSAGE_ID = "primefaces.FileValidator.FILE_EMPTY";
    public static final String SIZE_LIMIT_MESSAGE_ID = "primefaces.FileValidator.SIZE_LIMIT";

    @Override
    public void validate(FacesContext context, UIComponent component, Object value) throws ValidatorException {
        UploadedFile singleFile = null;
        UploadedFiles multipleFiles = null;
        if (component instanceof FileUpload) {
            if (value instanceof UploadedFile file) {
                singleFile = file;
            }
            else if (value instanceof UploadedFiles files) {
                multipleFiles = files;
            }
        }
        else if (component instanceof HtmlInputFile) {
            if (value instanceof Part part1) {
                singleFile = new NativeUploadedFile(part1, getSizeLimit(), null);
            }
            else if (value instanceof List list) {
                List<UploadedFile> files = (List<UploadedFile>) list.stream()
                        .map(part -> new NativeUploadedFile((Part) part, getSizeLimit(), null))
                        .collect(Collectors.toList());
                multipleFiles = new UploadedFiles(files);
            }
        }
        else {
            throw new IllegalArgumentException("Component of type '" + component.getClass().getName() + "' not supported");
        }
        if (value != null && singleFile == null && multipleFiles == null) {
            throw new IllegalArgumentException("Argument of type '" + value.getClass().getName() + "' not supported");
        }
        checkAllowMediaTypes(component);
        if (singleFile != null) {
            validateUploadedFile(context, singleFile);
        }
        else if (multipleFiles != null) {
            validateUploadedFiles(context, multipleFiles);
        }
    }

    private void checkAllowMediaTypes(UIComponent component) {
        String allowMediaTypes = getAllowMediaTypes();
        if (LangUtils.isBlank(allowMediaTypes)) {
            return;
        }
        for (String mediaType : allowMediaTypes.split(",")) {
            if (LangUtils.isNotBlank(mediaType) && !mediaType.contains("/")) {
                throw new FacesException("'" + mediaType.trim() + "' in allowMediaTypes of p:validateFile is not a media type,"
                        + " use allowExtensions for file extensions. ClientId: " + component.getClientId());
            }
        }
    }

    protected void validateUploadedFiles(FacesContext context, UploadedFiles uploadedFiles) {
        Integer fileLimit = getFileLimit();
        if (fileLimit != null && uploadedFiles.getFiles().size() > fileLimit) {
            throw new ValidatorException(
                    MessageFactory.getFacesMessage(context, FILE_LIMIT_MESSAGE_ID, FacesMessage.SEVERITY_ERROR, fileLimit));
        }

        for (UploadedFile file : uploadedFiles.getFiles()) {
            validateUploadedFile(context, file);
        }
    }

    protected void validateUploadedFile(FacesContext context, UploadedFile uploadedFile) {
        PrimeApplicationContext applicationContext = PrimeApplicationContext.getCurrentInstance(context);

        Long sizeLimit = getSizeLimit();
        if (sizeLimit != null && uploadedFile.getSize() > sizeLimit) {
            throw new ValidatorException(
                    MessageFactory.getFacesMessage(context, SIZE_LIMIT_MESSAGE_ID, FacesMessage.SEVERITY_ERROR,
                            uploadedFile.getFileName(), FileUploadUtils.formatBytes(sizeLimit, LocaleUtils.getCurrentLocale(context))));
        }

        if (Boolean.FALSE.equals(getAllowEmptyFiles()) && uploadedFile.getSize() == 0) {
            throw new ValidatorException(
                    MessageFactory.getFacesMessage(context, FILE_EMPTY_MESSAGE_ID, FacesMessage.SEVERITY_ERROR, uploadedFile.getFileName()));
        }

        String allowExtensions = getAllowExtensions();
        if (LangUtils.isNotBlank(allowExtensions) && !FileUploadUtils.isValidExtension(uploadedFile, allowExtensions)) {
            throw invalidType(context, uploadedFile, FileUploadUtils.formatAllowExtensions(allowExtensions));
        }

        String fileNamePattern = getAllowFileNamePattern();
        if (LangUtils.isNotBlank(fileNamePattern)
                && !FileUploadUtils.isValidType(applicationContext, uploadedFile, fileNamePattern, null)) {
            throw invalidType(context, uploadedFile, fileNamePattern);
        }

        String allowMediaTypes = getAllowMediaTypes();
        if (LangUtils.isNotBlank(allowMediaTypes)
                && !FileUploadUtils.isValidType(applicationContext, uploadedFile, null, allowMediaTypes)) {
            throw invalidType(context, uploadedFile, allowMediaTypes);
        }

        if (Boolean.TRUE.equals(getVirusScan())) {
            try {
                PrimeApplicationContext.getCurrentInstance(context).getVirusScannerService().performVirusScan(uploadedFile);
            }
            catch (VirusException e) {
                throw new ValidatorException(new FacesMessage(FacesMessage.SEVERITY_ERROR, e.getMessage(), ""), e);
            }

        }
    }

    private static ValidatorException invalidType(FacesContext context, UploadedFile uploadedFile, String allowed) {
        return new ValidatorException(
                MessageFactory.getFacesMessage(context, ALLOW_TYPES_MESSAGE_ID, FacesMessage.SEVERITY_ERROR, uploadedFile.getFileName(), allowed));
    }

    @Override
    public Map<String, Object> getMetadata() {
        HashMap<String, Object> metadata = new HashMap<>();

        Integer fileLimit = getFileLimit();
        if (fileLimit != null) {
            metadata.put("data-p-filelimit", fileLimit);

            String fileLimitMode = getFileLimitMode();
            if (LangUtils.isNotBlank(fileLimitMode)) {
                metadata.put("data-p-filelimitmode", fileLimitMode);
            }
        }

        Long sizeLimit = getSizeLimit();
        if (sizeLimit != null) {
            metadata.put("data-p-sizelimit", sizeLimit);
        }

        if (Boolean.FALSE.equals(getAllowEmptyFiles())) {
            metadata.put("data-p-allowemptyfiles", "false");
        }

        String allowExtensions = getAllowExtensions();
        if (LangUtils.isNotBlank(allowExtensions)) {
            metadata.put("data-p-allowextensions", FileUploadUtils.formatAllowExtensions(allowExtensions));
        }

        String fileNamePattern = getAllowFileNamePattern();
        if (LangUtils.isNotBlank(fileNamePattern)) {
            metadata.put("data-p-allowfilenamepattern", fileNamePattern);
        }

        return metadata;
    }

    @Override
    public String getValidatorId() {
        return VALIDATOR_ID;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        FileValidator that = (FileValidator) o;
        return Objects.equals(getStateHelper(), that.getStateHelper());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getStateHelper());
    }

}
