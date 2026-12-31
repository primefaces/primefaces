// TODO: Bad global modifications of object shapes
declare global {
    // This component sets properties on the builtin File object (that it normally
    // does not have). For now, we just tell TypeScript that this is what we are
    // doing. In the future, we could use e.g. a WeakMap to associate additional
    // data with a File object, instead of mutating the shape of a built-in object. 
    interface File {
        ajaxRequest?: JQueryFileUpload.AddCallbackData | null;
        row?: JQuery | null;
    }
    // In a similar manner, this component also sets additional properties on the
    // JQuery XHR settings object. For now, we just tell TypeScript that this
    // is what we are doing. In the future, we need to look for a better way,
    // such as passing the data directly to the methods.
    namespace JQuery {
        interface jqXHR {
            pfArgs?: PrimeFaces.ajax.PrimeFacesArgs;
        }
    }
    // In a similar manner, this component also sets additional properties on the
    // blue imp file upload options. For now, we just tell TypeScript that this
    // is what we are doing. In the future, we need to look for a better way,
    // such as passing the data directly to the methods, or simply reading it
    // form out "this.cfg".  
    namespace JQueryFileUpload {
        interface FileUploadOptions {
            maxRetries?: number;
            portletForms?: string | null;
            retryTimeout?: number;
            source?: string;
        }
    }
}

/**
 * Represents an error produced when a file failed to validate, such as
 * when its size exceeded the configured limit.
 */
export interface FileValidationError {
    /**
     * A summary of the validation failure.
     */
    summary: string;
    /**
     * The name of the file.
     */
    filename: string;
    /**
     * The size of the file in bytes.
     */
    filesize: number;
}

/**
 * The configuration for the {@link FileUpload} component.
 *
 * You can access this configuration via {@link FileUpload.cfg | cfg}. Please note that this
 * configuration is usually meant to be read-only and should not be modified.
 */
export interface FileUploadCfg extends PrimeFaces.component.BaseComponentCfg {
    /**
     * Regular expression for accepted file types.
     */
    allowTypes: RegExp;

    /**
     * When set to true, selecting a file starts the upload process implicitly.
     */
    auto: boolean;

    /**
     * Whether this file upload is disabled.
     */
    disabled: boolean;

    /**
     * Whether drag and drop is enabled.
     */
    dnd: boolean;

    /**
     * Custom drop zone to use for drag and drop.
     */
    dropZone: string;

    /**
     * Client ID of the form to use for the AJAX request. Defaults to the enclosing form.
     */
    formId: string;

    /**
     * Global AJAX requests are listened to by `ajaxStatus`. When `false`, `ajaxStatus` will not
     * get triggered.
     */
    global: boolean;

    /**
     * When set true, components which use `p:autoUpdate` will not be updated for this request.
     */
    ignoreAutoUpdate: boolean;

    /**
     * To upload large files in smaller chunks, set this option to a preferred maximum chunk
     * size. If set to `0`, `null` or `undefined`, or the browser does not support the required Blob API, files will be
     * uploaded as a whole.
     */
    maxChunkSize: number;

    /**
     * Only for chunked file upload: Amount of retries when upload gets interrupted due to
     * e.g. an unstable network connection.
     */
    maxRetries: number;

    /**
     * Message template to use when displaying file validation errors.
     */
    messageTemplate: string;

    /**
     * Callback invoked when an uploaded file is added, i.e. when a file was selected and is added to this
     * component.
     * @param file The file that was selected for the upload.
     * @param callback Callback that needs to be invoked with the file that should be added to the upload
     * queue.
     */
    onAdd: (this: FileUpload, file: File, callback: (processedFile: File) => void) => void;

    /**
     * Callback that is invoked when a file upload was
     * canceled.
     */
    oncancel: (this: FileUpload) => void;

    /**
     * Callback that is invoked when the request of a file completes, irrespective of whether it succeeded or failed.
     * The arguments are the ones of {@link PrimeFaces.ajax.CallbackOncomplete}.
     * @param xhrOrErrorThrown Either the XHR object from the HTTP request (in case of success), or the error that was
     * thrown (in case of an error).
     * @param status The status text of the request.
     * @param pfArgs The additional arguments from the jQuery XHR request, an empty object in case of an error.
     * @param dataOrXhr Either the XML document of the partial response (in case of success), or the XHR object (in
     * case of an error).
     */
    oncomplete: (
        this: FileUpload,
        xhrOrErrorThrown: unknown,
        status: JQuery.Ajax.TextStatus,
        pfArgs: PrimeFaces.ajax.PrimeFacesArgs,
        dataOrXhr: XMLDocument | PrimeFaces.ajax.pfXHR
    ) => void;

    /**
     * Callback that is invoked when a file could not be
     * uploaded to the server.
     * @param xhr The XHR object from the HTTP request.
     * @param status The type of error that occurred.
     * @param errorThrown The error with details on why the request failed.
     */
    onerror: (this: FileUpload, xhr: PrimeFaces.ajax.pfXHR, status: JQuery.Ajax.ErrorTextStatus, errorThrown: string) => void;

    /**
     * Callback that is invoked at the beginning of a file
     * upload, when a file is sent to the server.
     * @param cfg The configuration of the AJAX request.
     */
    onstart: (this: FileUpload, cfg: PrimeFaces.ajax.Configuration) => void;

    /**
     * Callback that is invoked after a file was uploaded to the server successfully, before the response is handled.
     * @param data The XML document of the partial response.
     * @param status The type of success, usually `success`.
     * @param xhr The XHR object from the HTTP request.
     * @return `true` if this handler already handled the response, `false` or `undefined` otherwise.
     */
    onsuccess: (this: FileUpload, data: XMLDocument, status: JQuery.Ajax.SuccessTextStatus, xhr: PrimeFaces.ajax.pfXHR) => boolean | undefined;

    /**
     * Callback to execute before the files are sent.
     * If this callback returns false, the file upload request is not started.
     */
    onupload: (this: FileUpload) => boolean | void;

    /**
     * Callback to execute when the files failed to validate, such as when the
     * file size exceed the configured limit. This callback is called once for
     * each invalid file.
     * @param invalidFile Details regarding the file that failed to validate.
     */
    onvalidationfailure: (invalidFile: FileValidationError) => void;

    /**
     * Width for image previews in pixels.
     */
    previewWidth: number;

    /**
     * Component(s) to process in fileupload request.
     */
    process: string;

    /**
     * When `true`, the local values of the input components to be updated within the AJAX request are reset.
     */
    resetValues: boolean;

    /**
     * Server-side path which provides information to resume chunked file upload.
     */
    resumeContextPath: string;

    /**
     * Only for chunked file upload: (Base) timeout in milliseconds to wait until the next
     * retry. It is multiplied with the retry count. (first retry: `retryTimeout * 1`, second retry: `retryTimeout * 2`,
     * ...)
     */
    retryTimeout: number;

    /**
     * `true` to upload files one after each other, `false` to upload in parallel.
     */
    sequentialUploads: boolean;

    /**
     * Timeout in milliseconds for the AJAX request of a file (or of a chunk), `0` means no timeout.
     */
    timeout: number;

    /**
     * Component(s) to update after fileupload completes.
     */
    update: string;
}

/**
 * __PrimeFaces FileUpload Component__
 *
 * FileUpload goes beyond the browser input `type="file"` functionality and features an HTML5 powered rich solution with
 * graceful degradation for legacy browsers.
 */
export class FileUpload<Cfg extends FileUploadCfg = FileUploadCfg> extends PrimeFaces.component.BaseComponent<Cfg> {
    /**
     * The DOM element for the bar with the buttons of this component.
     */
    buttonBar: JQuery = $();

    /**
     * The DOM element for the button for canceling a file upload.
     */
    cancelButton: JQuery = $();

    /**
     * The DOM element for the button for selecting a file.
     */
    chooseButton: JQuery = $();

    /**
     * The DOM element for the button to clear the file upload messages (which inform the
     * user about whether a file was uploaded).
     */
    clearMessageLink: JQuery = $();

    /**
     * The DOM element for the content of this component.
     */
    content: JQuery = $();

    /**
     * Custom drop zone to use for drag and drop.
     */
    customDropZone: string = "";

    /**
     * Amount of dragover on drop zone and its children.
     */
    dragoverCount: number = 0;

    /**
     * Drop zone to use for drag and drop.
     */
    dropZone: JQuery | null = null;

    /**
     * The DOM element for the `f:facet` when no file is selected.
     */
    emptyFacet: JQuery = $();

    /**
     * Current index where to add files.
     */
    fileAddIndex: number = 0;

    /**
     * Validation messages of the current file selection by client id, until they are rendered.
     */
    private selectionMessages: Record<string, PrimeFaces.FacesMessage[]> | null = null;

    /**
     * ID of the current file.
     */
    fileId: number = 0;

    /**
     * List of currently selected files.
     */
    files: File[] = [];

    /**
     * The DOM element for the `f:facet` when files are selected.
     */
    filesFacet: JQuery = $();

    /**
     * The DOM element for the table tbody with the files.
     */
    filesTbody: JQuery = $();

    /**
     * The DOM element for the form containing this upload component.
     */
    form: JQuery = $();

    /**
     * The DOM element of the container with the file upload messages which inform the user
     * about whether a file was uploaded.
     */
    messageContainer: JQuery = $();

    /**
     * The DOM element of the UL list element with the file upload messages which inform the user
     * about whether a file was uploaded.
     */
    messageList: JQuery = $();

    /**
     * Selector for the button for canceling a file upload.
     */
    rowCancelActionSelector: string = "";

    /**
     * Options for the BlueImp jQuery file upload plugin.
     */
    ucfg: Partial<JQueryFileUpload.FileUploadOptions> = {};

    /**
     * The DOM element for the button for starting the file upload.
     */
    uploadButton: JQuery = $();

    /**
     * Number of currently uploaded files.
     */
    uploadedFileCount: number = 0;

    /**
     * Regular expression that matches image files for which a preview can be shown.
     * @type {RegExp}
     */
    static IMAGE_TYPES: RegExp = /([./])(gif|jpe?g|png)$/i;

    override init(cfg: PrimeFaces.component.PartialComponentCfg<Cfg>): void {
        super.init(cfg);
        
        if (this.cfg.disabled) {
            return;
        }

        this.form = this.cfg.formId
            ? PrimeFaces.expressions.SearchExpressionFacade.resolveComponentsAsSelector(this.jq, this.cfg.formId)
            : this.jq.closest('form');
        this.buttonBar = this.jq.children('.p-fileupload-buttonbar');
        this.dragoverCount = 0;
        this.chooseButton = this.buttonBar.children('.p-fileupload-choose');
        this.uploadButton = this.buttonBar.children('.p-fileupload-upload');
        this.cancelButton = this.buttonBar.children('.p-fileupload-cancel');
        this.content = this.jq.children('.p-fileupload-content');
        this.emptyFacet = this.content.find('> .p-fileupload-empty');
        this.filesFacet = this.content.find('> div.p-fileupload-files > div');
        this.files = [];
        this.fileAddIndex = 0;
        this.cfg.previewWidth = this.cfg.previewWidth || 80;
        this.cfg.maxRetries = this.cfg.maxRetries || 30;
        this.cfg.retryTimeout = this.cfg.retryTimeout || 1000;
        this.cfg.global = this.cfg.global !== false;
        this.uploadedFileCount = 0;
        this.fileId = 0;
        this.dropZone = null;
        if (this.cfg.dnd !== false) {
            this.dropZone = this.cfg.dropZone !== undefined
                ? PrimeFaces.expressions.SearchExpressionFacade.resolveComponentsAsSelector(this.jq, this.cfg.dropZone)
                : this.jq;
        }

        this.renderMessages();

        this.bindEvents();

        const $this = this;

        const parameterPrefix = PrimeFaces.ajax.Request.extractParameterNamespace(this.form);

        this.ucfg = {
            url: PrimeFaces.ajax.Utils.getPostUrl(this.form),
            portletForms: PrimeFaces.ajax.Utils.getPorletForms(this.form, parameterPrefix ?? ""),
            paramName: Array.from({length: 999}, () => this.getId()), // required so drag´n´drop has for each file the id (Github #11879)
            dataType: 'xml',
            dropZone: this.dropZone,
            sequentialUploads: this.cfg.sequentialUploads,
            maxChunkSize: this.cfg.maxChunkSize,
            maxRetries: this.cfg.maxRetries,
            retryTimeout: this.cfg.retryTimeout,
            timeout: this.cfg.timeout || 0,
            source: this.getId(),
            formData: () => this.createPostData(),
            beforeSend: function(xhr: PrimeFaces.ajax.pfXHR, settings) {
                PrimeFaces.ajax.Utils.prepareRequest();

                xhr.setRequestHeader('Faces-Request', 'partial/ajax');
                xhr.pfSettings = settings as PrimeFaces.ajax.PrimeFacesSettings;
                xhr.pfArgs = {}; // default should be an empty object

                const file = settings.files ? settings.files[0] : null;
                if (file && file.webkitRelativePath) {
                    if (settings.data instanceof FormData) {
                        settings.data.append('X-File-Webkit-Relative-Path', file.webkitRelativePath);
                    }
                }

                if($this.cfg.global) {
                    $(document).trigger('pfAjaxSend', [xhr, this]);
                }
            },
            start: function(e) {
                if($this.cfg.onstart) {
                    $this.cfg.onstart.call($this, {
                        source: $this.getId(),
                        formId: $this.cfg.formId,
                        process: $this.cfg.process,
                        update: $this.cfg.update,
                        global: $this.cfg.global,
                        ignoreAutoUpdate: $this.cfg.ignoreAutoUpdate,
                        resetValues: $this.cfg.resetValues,
                        timeout: $this.cfg.timeout,
                    });
                }
            },
            add: (_, data) => {
                this.chooseButton.removeClass('p-state-hover p-state-focus');

                if(this.fileAddIndex === 0) {
                    this.clearMessages();
                }

                const update = PrimeFaces.expressions.SearchExpressionFacade.resolveComponentsAsSelector(this.jq, this.cfg.update);

                // we need to fake the filelimit as the jquery-fileupload input always only contains 1 file
                let dataFileInput = data.fileInput;
                if (dataFileInput == null) { // drag´n´drop - Github #11879
                    dataFileInput = $(PrimeFaces.escapeClientId(data.paramName + '_input'));
                    const dataTransfer = new DataTransfer();
                    data.files.forEach((item) => {
                        dataTransfer.items.add(item);
                    });
                    if (dataFileInput[0] instanceof HTMLInputElement) {
                        dataFileInput[0].files = dataTransfer.files;
                    }
                }
                // CSV metadata
                dataFileInput.data(PrimeFaces.CLIENT_ID_DATA, this.id);

                const fileLimit = dataFileInput?.data('p-filelimit') ?? null;
                // "file": accept files until the limit is reached, otherwise reject the whole selection (#13817)
                const selectedFileCount = dataFileInput?.data('p-filelimitmode') === 'file'
                    ? this.files.length + 1
                    : Math.max(data.originalFiles?.length ?? 0, this.files.length + 1);
                const currentFileCount = this.uploadedFileCount + selectedFileCount;
                if (fileLimit && (currentFileCount > fileLimit)) {
                    const msg = PrimeFaces.validation.Utils.getMessage('primefaces.FileValidator.FILE_LIMIT', [ fileLimit ]);
                    this.addSelectionMessages({ [this.getId()]: [{ ...msg, severity: msg.severity ?? 'error', rendered: false }] }, update);

                    this.postSelectFile(data);

                    return;
                }

                var file = data.files ? data.files[0] : null;
                if (file) {
                    // #13211 Create a new DataTransfer object to hold just the current file
                    const dataTransfer = new DataTransfer();
                    dataTransfer.items.add(file);
                    // Create a temporary file input element
                    const singleFileInput = $<HTMLInputElement>('<input type="file" />');
                    // Set the files on the temporary input
                    (singleFileInput[0] as HTMLInputElement).files = dataTransfer.files;
                    // Copy validation metadata from original input to temporary one
                    singleFileInput.data(dataFileInput.data());
 
                    // pass the single file input being processed
                    // messages are rendered together with those of the other files of this selection
                    const validationResult = PrimeFaces.validation.validate(this.jq, singleFileInput, update, true, true, false, true, false);

                    // clean up the temporary file input
                    singleFileInput.remove();

                    // if the file is invalid, show the message
                    if (!validationResult.valid) {
                        this.addSelectionMessages(validationResult.messages, update);

                        this.postSelectFile(data);

                        if (this.cfg.onvalidationfailure) {
                            for (let clientId in validationResult.messages) {
                                for (let msg of validationResult.messages[clientId] ?? []) {
                                    this.cfg.onvalidationfailure({
                                        summary: msg.summary,
                                        filename: file.name,
                                        filesize: file.size
                                    });
                                }
                            }
                        }
                    }
                    else if (this.cfg.onAdd) {
                        this.cfg.onAdd.call(this, file, (processedFile) => {
                            file = processedFile;
                            data.files[0] = processedFile;
                            this.addFileToRow(file, data);
                        });
                    }
                    else {
                        this.addFileToRow(file, data);
                    }

                    if (this.cfg.resumeContextPath && (this.cfg.maxChunkSize ?? 0) > 0) {
                        $.getJSON(this.cfg.resumeContextPath, {'X-File-Id': this.createXFileId(file)}, function (result) {
                            const uploadedBytes = result.uploadedBytes;
                            data.uploadedBytes = uploadedBytes;
                        });
                    }
                }
            },
            send: function(e, data) {
                if(!window.FormData) {
                    for (const file of data.files) {
                        if(file.row) {
                            file.row.children('.p-fileupload-progress').find('> .p-progressbar > .p-progressbar-value')
                                    .addClass('p-progressbar-value-legacy')
                                    .css({
                                        width: '100%',
                                        display: 'block'
                                    });
                        }
                    }
                }
            },
            fail: function(e, data) {
                if (data.errorThrown === 'abort') {
                    if ($this.cfg.resumeContextPath && ($this.cfg.maxChunkSize ?? 0) > 0) {
                        if (data.files[0]) {
                            $.ajax({
                                url: $this.cfg.resumeContextPath + '?' + $.param({'X-File-Id' : $this.createXFileId(data.files[0])}),
                                dataType: 'json',
                                type: 'DELETE'
                            });
                        }
                    }

                    if ($this.cfg.oncancel) {
                        $this.cfg.oncancel.call($this);
                    }
                    return;
                }
                if ($this.cfg.resumeContextPath && ($this.cfg.maxChunkSize ?? 0) > 0) {
                    if (data.context === undefined) {
                        data.context = $(this);
                    }

                    // jQuery UI Widget Factory uses "namespace-widgetname" since version 1.10.0:
                    const fu = $(this).data('blueimp-fileupload') || $(this).data('fileupload');
                    let retries = data.context.data('retries') || 0;

                    const retry = function () {
                        if (data.files[0]) {
                            $.getJSON($this.cfg.resumeContextPath ?? "", {'X-File-Id': $this.createXFileId(data.files[0])})
                                .done(function (result) {
                                    const uploadedBytes = result.uploadedBytes;
                                    data.uploadedBytes = uploadedBytes;
                                    // clear the previous data:
                                    data.data = undefined;
                                    data.submit();
                                })
                                .fail(function () {
                                    fu._trigger('fail', e, data);
                                });
                        }
                    };

                    if (data.errorThrown !== 'abort' &&
                        data.uploadedBytes < (data.files[0]?.size ?? 0) &&
                        retries < fu.options.maxRetries) {
                        retries += 1;
                        data.context.data('retries', retries);
                        window.setTimeout(retry, retries * fu.options.retryTimeout);
                        return;
                    }
                    data.context.removeData('retries');
                }

                const xhr = data.jqXHR as PrimeFaces.ajax.pfXHR | undefined;
                PrimeFaces.ajax.Utils.handleRequestError(xhr, xhr?.pfSettings, data.textStatus, data.errorThrown, () => {
                    if ($this.cfg.onerror) {
                        $this.cfg.onerror.call($this, data.jqXHR, data.textStatus, String(data.errorThrown));
                    }
                });
            },
            progress: function(e, data) {
                if(window.FormData) {
                    var progress = PrimeFaces.utils.roundTowardsZero(data.loaded / data.total * 100);

                    for (const file of data.files) {
                        if (file.row) {
                            var fileuploadProgress = file.row.children(".p-fileupload-progress").find("> .p-progressbar");
                            fileuploadProgress.attr("aria-valuenow", progress);
                            fileuploadProgress.find("> .p-progressbar-value").css({
                                width: progress + "%",
                                display: "block"
                            });
                        }
                    }
                }
            },
            done: function(_, data) {
                $this.uploadedFileCount += data.files.length;
                $this.removeFiles(data.files);

                // drag´n´drop - Github #11879, #12207
                const dataFileInput = $(PrimeFaces.escapeClientId(data.paramName + '_input'));
                if (dataFileInput.length > 0) {
                    let dataTransferCleaned = new DataTransfer();

                    if (dataFileInput[0] instanceof HTMLInputElement) {
                        for (const file of dataFileInput[0].files ?? []) {
                            if (!data.files.includes(file)) {
                                dataTransferCleaned.items.add(file);
                            }
                        }
    
                        dataFileInput[0].files = dataTransferCleaned.files;
                    }
                }

                // do not execute the default handler when the user callback already parsed the response
                const parsed = $this.cfg.onsuccess
                    ? $this.cfg.onsuccess.call($this, data.result as XMLDocument, data.textStatus, data.jqXHR)
                    : false;
                if (!parsed) {
                    PrimeFaces.ajax.Response.handle(data.result as XMLDocument, data.textStatus, data.jqXHR, null);
                }
                
                if($this.cfg.global) {
                    $(document).trigger('pfAjaxSuccess', [data.jqXHR, this]);
                }
            },
            always: function(e, data) {
                if (data.jqXHR) {
                    if ($this.cfg.global) {
                        $(document).trigger('pfAjaxComplete', [data.jqXHR, this, data.jqXHR.pfArgs]);
                    }
                    if ($this.cfg.oncomplete) {
                        // same arguments as the core: the error and the XHR change places when the request failed
                        if ("result" in data) {
                            $this.cfg.oncomplete.call($this, data.jqXHR, data.textStatus, data.jqXHR.pfArgs ?? {}, data.result as XMLDocument);
                        }
                        else {
                            $this.cfg.oncomplete.call($this, data.errorThrown, data.textStatus, {}, data.jqXHR);
                        }
                    }
                }
            },

            chunkbeforesend: (_, data) => {
                const params = this.createPostData();
                const file = data.files[0];
                if (file) {
                    params.push({name : 'X-File-Id', value: this.createXFileId(file)});
                }
                data.formData = params;
            }
        };

        this.jq.fileupload(this.ucfg);
    }
    
    override destroy(): void {
        try {
            this.jq.fileupload("destroy");
        } catch (err) {
            // this can throw file upload not initialized yet if an upload was never performed.
            PrimeFaces.debug("Could not destroy FileUpload: " + err);
        }
        super.destroy();
    }

    /**
     * Adds a file selected by the user to this upload component.
     * @param file A file to add.
     * @param data The data from the selected file.
     */
    private addFileToRow(file: File, data: JQueryFileUpload.AddCallbackData): void {
        if (this.emptyFacet.length > 0) {
            this.emptyFacet.hide();
            this.filesFacet.parent().show();
        }

        const row = $('<div class="p-fileupload-row"></div>')
                .append('<div class="p-fileupload-preview"></td>')
                .append('<div class="p-fileupload-filename">' + PrimeFaces.escapeHTML(file.name) + '</div>')
                .append('<div>' + PrimeFaces.utils.formatBytes(file.size) + '</div>')
                .append('<div class="p-fileupload-progress"></div>')
                .append('<div><button class="p-fileupload-cancel p-button p-component p-state-default p-button-icon-only"><span class="p-button-icon-left p-icon p-icon-close p-fileupload-cancel-icon"></span><span class="p-button-text">p-button</span></button></div>')
                .appendTo(this.filesFacet);

        if(this.filesFacet.children('.p-fileupload-row').length > 1) {
            $('<div class="p-component-content"></div>').prependTo(row);
        }

        //preview
        if(window.File && window.FileReader && FileUpload.IMAGE_TYPES.test(file.name)) {
            const imageCanvas = $(document.createElement("canvas"))
                                    .appendTo(row.children('div.p-fileupload-preview'));
            const context = imageCanvas.get(0)?.getContext('2d');
            const winURL = window.URL||window.webkitURL;
            const url = winURL.createObjectURL(file);
            const img = new Image();

            img.onload = () => {
                let imgWidth: number;
                let scale = 1;

                if((this.cfg.previewWidth ?? 0) > img.width) {
                    imgWidth = img.width;
                }
                else {
                    imgWidth = this.cfg.previewWidth ?? 0;
                    scale = imgWidth / img.width;
                }

                const imgHeight = PrimeFaces.utils.roundTowardsZero(img.height * scale);

                imageCanvas.attr({width:imgWidth, height: imgHeight});
                context?.drawImage(img, 0, 0, imgWidth, imgHeight);
            };

            img.src = url;
        }

        //progress
        row.children('div.p-fileupload-progress')
                .append('<div class="p-progressbar p-component p-component-content" role="progressbar" aria-valuemin="0" aria-valuemax="100" aria-valuenow="0"><div class="p-progressbar-value p-component-header" style="display: none; width: 0%;"></div></div>');

        file.row = row;
        file.row.data('fileId', this.fileId++);
        file.row.data('filedata', data);

        this.files.push(file);

        if(this.cfg.auto) {
            this.upload();
        }

        this.postSelectFile(data);
    }

    /**
     * Called after a file was added to this upload component. Takes care of the UI buttons.
     * @param data Data of the selected file.
     */
    private postSelectFile(data: JQueryFileUpload.AddCallbackData): void {
        if(this.files.length > 0) {
            this.enableButton(this.uploadButton);
            this.enableButton(this.cancelButton);
        }

        this.fileAddIndex++;
        if(this.fileAddIndex === (data.originalFiles.length)) {
            this.fileAddIndex = 0;
        }
    }

    /**
     * Sets up all events listeners for this file upload component.
     */
    private bindEvents(): void {
        var $this = this;

        PrimeFaces.skinButton(this.buttonBar.children('button'));

        var isChooseButtonClick = false;

        this.chooseButton.off('mouseover.fileupload mouseout.fileupload mouseup.fileupload focus.fileupload blur.fileupload mousedown.fileupload click.fileupload keydown.fileupload');
        this.chooseButton.on('mouseover.fileupload', function(){
            var el = $(this);
            if(!el.prop('disabled')) {
                el.addClass('p-state-hover');
            }
        })
        .on('mouseout.fileupload', function() {
            $(this).removeClass('p-state-active p-state-hover');
        })
        .on('mouseup.fileupload', function() {
            $(this).removeClass('p-state-active').addClass('p-state-hover');
        })
        .on('focus.fileupload', function() {
            $(this).addClass('p-state-focus');
        })
        .on('blur.fileupload', function() {
            $(this).removeClass('p-state-focus');
            isChooseButtonClick = false;
        })
        .on('mousedown.fileupload', function() {
            var el = $(this);
            if(!el.prop('disabled')) {
                el.addClass('p-state-active').removeClass('p-state-hover');
            }
        })
        .on('click.fileupload', (e) => {
            this.show();
        })
        .on('keydown.fileupload', function(e) {
            if (PrimeFaces.utils.isActionKey(e)) {
                $this.show();
                $(this).trigger('blur');
                e.preventDefault();
            }
        });

        this.chooseButton.children('input').off('click.fileupload').on('click.fileupload', function(e){
            if (isChooseButtonClick) {
                isChooseButtonClick = false;
                e.preventDefault();
                e.stopPropagation();
            }
            else {
                isChooseButtonClick = true;
            }
        });

        this.uploadButton.off('click.fileupload').on('click.fileupload', (e) => {
            e.preventDefault();

            // GitHub #6396 allow cancel of upload with callback
            if (this.cfg.onupload) {
                if (this.cfg.onupload.call(this) === false) {
                    return false;
                }
            }

            this.disableButton(this.uploadButton);
            this.disableButton(this.cancelButton);

            this.upload();

            return undefined;
        });

        this.cancelButton.off('click.fileupload').on('click.fileupload', (e) => {
            this.clear();
            this.disableButton(this.uploadButton);
            this.disableButton(this.cancelButton);

            e.preventDefault();
        });

        this.clearMessageLink.off('click.fileupload').on('click.fileupload', (e) => {
            this.messageContainer.fadeOut(() => {
                this.messageList.children().remove();
            });

            e.preventDefault();
        });

        this.rowCancelActionSelector = this.jqId + " .p-fileupload-files .p-fileupload-cancel";

        const namespace = '.fileupload' + this.id;
        $(document).off(namespace, this.rowCancelActionSelector)
                .on('mouseover'+namespace, this.rowCancelActionSelector, null, function(e) {
                    $(this).addClass('p-state-hover');
                })
                .on('mouseout'+namespace, this.rowCancelActionSelector, null, function(e) {
                    $(this).removeClass('p-state-hover p-state-active');
                })
                .on('mousedown'+namespace, this.rowCancelActionSelector, null, function(e) {
                    $(this).addClass('p-state-active').removeClass('p-state-hover');
                })
                .on('mouseup'+namespace, this.rowCancelActionSelector, null, function(e) {
                    $(this).addClass('p-state-hover').removeClass('p-state-active');
                })
                .on('focus'+namespace, this.rowCancelActionSelector, null, function(e) {
                    $(this).addClass('p-state-focus');
                })
                .on('blur'+namespace, this.rowCancelActionSelector, null, function(e) {
                    $(this).removeClass('p-state-focus');
                })
                .on('click'+namespace, this.rowCancelActionSelector, null, function(e) {
                    const row = $(this).closest('.p-fileupload-row');
                    const removedFile = $.grep($this.files, function (value) {
                         return (value.row?.data('fileId') === row.data('fileId'));
                    });

                    if (removedFile[0]) {
                        if (removedFile[0].ajaxRequest) {
                            removedFile[0].ajaxRequest.abort();
                        }

                        $this.removeFile(removedFile[0]);

                        if ($this.files.length === 0) {
                            $this.disableButton($this.uploadButton);
                            $this.disableButton($this.cancelButton);

                            if ($this.emptyFacet.length > 0) {
                                $this.emptyFacet.show();
                                $this.filesFacet.parent().hide();
                            }
                        }
                    }

                    e.preventDefault();
                });
        this.addDestroyListener(function() {
            $(document).off(namespace);
        });

        if (this.dropZone) {
            this.dropZone
                    .off('dragover.fucdropzone dragenter.fucdropzone dragleave.fucdropzone drop.fucdropzone dragdrop.fucdropzone')
                    .on('dragover.fucdropzone', function(e){
                        e.preventDefault();
                    })
                    .on('dragenter.fucdropzone', function(e){
                        e.preventDefault();
                        $this.dragoverCount++;
                        $this.dropZone?.addClass('p-state-drag');
                    })
                    .on('dragleave.fucdropzone', function(e){
                        $this.dragoverCount--;
                        if ($this.dragoverCount === 0) {
                            $this.dropZone?.removeClass('p-state-drag');
                        }
                    })
                    .on('drop.fucdropzone dragdrop.fucdropzone', function(e){
                        $this.dragoverCount = 0;
                        $this.dropZone?.removeClass('p-state-drag');
                    });
        }
    }

    /**
     * Uploads the selected files to the server.
     */
    private upload(): void {
        if(this.cfg.global) {
            $(document).trigger('pfAjaxStart');
        }

        for (const file of this.files) {
            file.ajaxRequest = file.row?.data('filedata');
            file.ajaxRequest?.submit();
        }
    }

    /**
     * Creates the HTML post data for uploading the selected files.
     * @return Parameters to post when upload the files.
     */
    private createPostData(): JQuery.NameValuePair[] {
        const process = this.cfg.process
            ? this.id + ' ' + PrimeFaces.expressions.SearchExpressionFacade.resolveComponents(this.jq, this.cfg.process).join(' ')
            : this.id;
        const params = this.form.serializeArray();

        const parameterPrefix = PrimeFaces.ajax.Request.extractParameterNamespace(this.form);

        PrimeFaces.ajax.Request.addParam(params, PrimeFaces.PARTIAL_REQUEST_PARAM, "true", parameterPrefix);
        PrimeFaces.ajax.Request.addParam(params, PrimeFaces.PARTIAL_PROCESS_PARAM, process, parameterPrefix);
        PrimeFaces.ajax.Request.addParam(params, PrimeFaces.PARTIAL_SOURCE_PARAM, this.id, parameterPrefix);
        PrimeFaces.ajax.Request.addParam(params, this.id + "_totalFilesCount", String(this.files.length), parameterPrefix);

        if (this.cfg.resetValues) {
            PrimeFaces.ajax.Request.addParam(params, PrimeFaces.RESET_VALUES_PARAM, "true", parameterPrefix);
        }

        if (this.cfg.update) {
            var update = PrimeFaces.expressions.SearchExpressionFacade.resolveComponents(this.jq, this.cfg.update).join(' ');
            PrimeFaces.ajax.Request.addParam(params, PrimeFaces.PARTIAL_UPDATE_PARAM, update, parameterPrefix);
        }
        if (this.cfg.ignoreAutoUpdate) {
            PrimeFaces.ajax.Request.addParam(params, PrimeFaces.IGNORE_AUTO_UPDATE_PARAM, "true", parameterPrefix);
        }

        return params;
    }


    /**
     * Creates a unique identifier (file key) for a given file. That identifier consists e.g. of the name of the
     * uploaded file, its last modified-attribute etc. This is used by the server to identify uploaded files.
     * @param file A file for which to create an identifier.
     * @return An identifier for the given file.
     */
    private createXFileId(file: File): string {
        return [file.name, file.lastModified, file.type, file.size].join();
    }

    /**
     * Removes the given uploaded file from this upload component.
     * @param files Files to remove from this component.
     */
    private removeFiles(files: File[]) {
        for (const file of files) {
            this.removeFile(file);
        }
    }

    /**
     * Removes the given uploaded file from this upload component.
     * @param file File to remove from this component.
     */
    private removeFile(file: File): void {
        this.files = $.grep(this.files, (value) => {
            return value.row?.data('fileId') === file.row?.data('fileId');
        }, true);

        if (file.row) {
            this.removeFileRow(file.row);
            file.row = null;
        }
    }

    /**
     * Removes a row with an uploaded file form this upload component.
     * @param row Row of an uploaded file to remove.
     */
    private removeFileRow(row: JQuery): void {
        if(row) {
            this.disableButton(row.find('> div:last-child').children('.p-fileupload-cancel'));

            row.fadeOut(function() {
                $(this).remove();
            });
        }
    }

    /**
     * Clears this file upload field by:
     * 1. Removing all file rows from the UI
     * 2. Clearing validation context
     * 3. Clearing error messages
     * 4. Resetting files array and upload count
     */
    clear(): void {
        // Remove all file rows from UI and clear row references
        for (const file of this.files) {
            if (file.row) {
                this.removeFileRow(file.row);
                file.row = null;
            }
        }

        // Clear validation context and error messages
        PrimeFaces.validation.ValidationContext.clear();
        this.clearMessages();

        // Reset internal state
        this.files = [];
        this.uploadedFileCount = 0;
    }

    /**
     * Displays the current error messages on this component.
     */
    private renderMessages(): void {
        var markup = '<div class="p-messages p-component p-hidden p-fileupload-messages"><div class="p-messages-error">' +
                '<a class="p-messages-close" href="#"><span class="p-icon p-icon-close p-messages-close-icon"></span></a>' +
                '<span class="p-icon p-icon-error p-messages-error-icon"></span>' +
                '<ul></ul>' +
                '</div></div>';

        this.messageContainer = $(markup).prependTo(this.content);
        this.messageList = this.messageContainer.find('> .p-messages-error > ul');
        this.clearMessageLink = this.messageContainer.find('> .p-messages-error > a.p-messages-close');
    }

    /**
     * Removes all error messages that are shown for this component.
     */
    clearMessages(): void {
        this.messageContainer.hide();
        this.messageList.children().remove();
    }

    /**
     * Collects validation messages of the current file selection. jquery-fileupload calls `add` for all files
     * of a selection in one loop, so the messages are rendered once afterwards, as message components clear
     * themselves on each render.
     * @param messages Messages to add, by client id.
     * @param update Components to render the messages in.
     */
    private addSelectionMessages(messages: Record<string, PrimeFaces.FacesMessage[]>, update: JQuery): void {
        if (!this.selectionMessages) {
            this.selectionMessages = {};
            queueMicrotask(() => this.renderSelectionMessages(update));
        }

        for (const clientId in messages) {
            const existing = this.selectionMessages[clientId] ??= [];
            for (const msg of messages[clientId] ?? []) {
                if (!existing.some(m => m.summary === msg.summary && m.detail === msg.detail)) {
                    existing.push(msg);
                }
            }
        }
    }

    /**
     * Renders the collected validation messages of the current file selection.
     * @param update Components to render the messages in.
     */
    private renderSelectionMessages(update: JQuery): void {
        const messages = this.selectionMessages ?? {};
        this.selectionMessages = null;

        PrimeFaces.validation.Utils.renderMessages(messages, update);

        // if the messages haven't been rendered, use our internal messages display
        for (const clientId in messages) {
            for (const msg of messages[clientId] ?? []) {
                if (!msg.rendered) {
                    this.showMessage(msg);
                }
            }
        }
    }

    /**
     * Shows the given error message
     * @param msg Error message to show.
     */
    private showMessage(msg: PrimeFaces.FacesMessage) {
        this.messageList.append('<li><span class="p-messages-error-summary">'
            + PrimeFaces.escapeHTML(msg.summary)
            + '</span><span class="p-messages-error-detail">'
            + PrimeFaces.escapeHTML(msg.detail)
            + '</span></li>');
        this.messageContainer.show();
        msg.rendered = true;
    }

    /**
     * Disabled the given file upload button.
     * @param btn Button to disabled.
     */
    disableButton(btn: JQuery): void {
        btn.prop('disabled', true).attr('aria-disabled', "true").addClass('p-state-disabled').removeClass('p-state-hover p-state-active p-state-focus');
    }

    /**
     * Enables the given file upload button.
     * @param {JQuery} btn Button to enable.
     */
    enableButton(btn: JQuery): void {
        btn.prop('disabled', false).attr('aria-disabled', "false").removeClass('p-state-disabled');
    }

    /**
     * Brings up the native file selection dialog.
     */
    show(): void {
        this.chooseButton.children('input').trigger('click');
    }
}
