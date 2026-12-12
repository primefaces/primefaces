# validateFile

`p:validateFile` is a validator which can be used to validate single and mulitple files, either of `p:fileUpload` or `h:inputFile`.

## Info

| Name             | Value                                         |
|------------------|-----------------------------------------------|
| Tag              | validateFile                                  |
| Validator Class  | org.primefaces.validate.FileValidator         |
| Validator Id     | primefaces.File                               |

## Attributes

| Name           | Default | Type    | Description     |
|----------------| ------- |---------| ----------------- |
| allowTypes     | null    | String  | Javascript regular expression for accepted file types, e.g., /(\.|\/)(gif|jpeg|jpg|png)$/
| fileLimit      | null    | Integer | Maximum number of files to be uploaded.
| fileLimitMode  | selection | String | What happens if a selection exceeds the `fileLimit` (advanced mode only): `selection` rejects the whole selection, `file` accepts files until the limit is reached and rejects the rest.
| sizeLimit      | null    | Long    | Individual file size limit in bytes. Default is unlimited.
| contentType    | null    | Boolean | Whether the contentType should be validated based on the accept attribute of the attached component. Default is false.
| virusScan      | null    | Boolean | Whether virus scan should be performed. Default is false.

## Getting Started
Either attach it to `p:fileUpload` or `h:inputFile`. Even CSV is supported:

```html
<h:form enctype="multipart/form-data">
    <p:fileUpload value="#{fileUploadView.file}" mode="simple" skinSimple="true">
        <p:validateFile allowTypes="/(\.|\/)(pdf)$/" />
    </p:fileUpload>

    <p:commandButton value="Submit" action="#{fileUploadView.upload}"
                     validateClient="true" process="@form" update="messages"/>
</h:form>
```

## File Limit
In advanced mode, each file is uploaded in its own request, so `fileLimit` is only checked on the client and requires client side validation (CSV).
If a selection exceeds the limit, the whole selection is rejected by default. With `fileLimitMode="file"`, the files are accepted until the limit is reached and only the remaining files are rejected.

The limit is checked before the other validations of a file, and only accepted files count towards it.
For example, with `fileLimit="2"` and a selection of a too large file followed by three valid files, the first two valid files are accepted, the too large file is rejected because of its size and the last file because of the limit.

```html
<p:fileUpload mode="advanced" multiple="true" listener="#{fileUploadView.handleFileUpload}">
    <p:validateFile fileLimit="6" fileLimitMode="file" />
</p:fileUpload>
```