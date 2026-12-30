# validateFile

`p:validateFile` is a validator which can be used to validate single and multiple files, either of `p:fileUpload` or `h:inputFile`.
By default it will validate on the server side but you can enable [client side validation (CSV)](/core/csv.md) to avoid roundtrips to the server.

## Info

| Name             | Value                                         |
|------------------|-----------------------------------------------|
| Tag              | validateFile                                  |
| Validator Class  | org.primefaces.validate.FileValidator         |
| Validator Id     | primefaces.File                               |

## Attributes

| Name            | Default | Type    | Description                                                                                                            |
|-----------------|---------|---------|------------------------------------------------------------------------------------------------------------------------|
| allowTypes      | null    | String  | Javascript regular expression for accepted file names, e.g., /(\.|\/)(gif|jpeg|jpg|png)$/                              |
| fileLimit       | null    | Integer | Maximum number of files to be uploaded.                                                                                |
| fileLimitMode   | selection | String | What happens if a selection exceeds the `fileLimit` (advanced mode only): `selection` rejects the whole selection, `file` accepts files until the limit is reached and rejects the rest. |
| sizeLimit       | null    | Long    | Individual file size limit in bytes. Default is unlimited.                                                             |
| contentType     | null    | Boolean | Whether the contentType should be validated based on the accept attribute of the attached component. Default is false. |
| virusScan       | null    | Boolean | Whether virus scan should be performed. Default is false.                                                              |
| allowMediaTypes | null    | String  | Comma-separated list of allowed media types for content type validation (takes precedence over the accept attribute),  |
|                 |         |         | e.g. application/pdf,image/jpeg,image/png                                                                              |

## Getting Started
Either attach it to `p:fileUpload` or `h:inputFile`. Even [client side validation (CSV)](/core/csv.md) is supported:

```html
<h:form enctype="multipart/form-data">
    <p:fileUpload value="#{fileUploadView.file}" mode="simple" skinSimple="true">
        <p:validateFile allowTypes="/(\.|\/)(pdf)$/" />
    </p:fileUpload>

    <p:commandButton value="Submit" action="#{fileUploadView.upload}"
                     validateClient="true" process="@form" update="messages"/>
</h:form>
```

## File Types
The following attributes define which files are accepted:

| Attribute | Description |
|-----------|-------------|
| `accept` of `p:fileUpload` | Filters the files in the native file dialog. The server only checks it with `contentType="true"`. |
| `allowTypes` | Regular expression for the file name, always checked by the server. |
| `contentType` | With `true`, the server detects the media type of the file (e.g. with Apache Tika) and compares it with `allowMediaTypes` or, if not set, with `accept`. By default, the media type is not checked. |
| `allowMediaTypes` | Allowed media types, wildcards like `image/*` are supported. Ignored without `contentType="true"`. |

A file extension in `accept` (e.g. `.png`) is accepted by its file name, without comparing the detected media type.
If `allowTypes` is not set, the file extensions of `accept` are also used for the file name with `contentType="true"`.
Without `allowTypes` and `contentType="true"`, the server accepts all file types.

```html
<p:fileUpload accept=".png,.jpg,.jpeg" listener="#{fileUploadView.handleFileUpload}">
    <p:validateFile allowTypes="/\.(png|jpg|jpeg)$/" contentType="true" allowMediaTypes="image/png,image/jpeg" />
</p:fileUpload>
```

For the detection see [Security measures of fileUpload](/components/fileupload.md).

## File Limit
In advanced mode, each file is uploaded in its own request, so `fileLimit` is only checked on the client and requires [client side validation (CSV)](/core/csv.md).
If a selection exceeds the limit, the whole selection is rejected by default. With `fileLimitMode="file"`, the files are accepted until the limit is reached and only the remaining files are rejected.

The limit is checked before the other validations of a file, and only accepted files count towards it.
For example, with `fileLimit="2"` and a selection of a too large file followed by three valid files, the first two valid files are accepted, the too large file is rejected because of its size and the last file because of the limit.

```html
<p:fileUpload mode="advanced" multiple="true" listener="#{fileUploadView.handleFileUpload}">
    <p:validateFile fileLimit="6" fileLimitMode="file" />
</p:fileUpload>
```
