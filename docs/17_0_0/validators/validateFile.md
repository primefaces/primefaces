# validateFile

`p:validateFile` is a validator which can be used to validate single and multiple files, either of `p:fileUpload` or `h:inputFile`.
By default it will validate on the server side but you can enable [client side validation (CSV)](/core/csv.md) for `p:fileUpload` to avoid roundtrips to the server.

## Info

| Name             | Value                                         |
|------------------|-----------------------------------------------|
| Tag              | validateFile                                  |
| Validator Class  | org.primefaces.validate.FileValidator         |
| Validator Id     | primefaces.File                               |

## Attributes

| Name            | Default | Type    | Description                                                                                                            |
|-----------------|---------|---------|------------------------------------------------------------------------------------------------------------------------|
| allowEmptyFiles | true    | Boolean | Whether empty files (0 bytes) are allowed.                                                                             |
| allowExtensions | null    | String  | Comma-separated list of allowed file extensions, e.g., png,jpg,jpeg. Case-insensitive.                                 |
| allowFileNamePattern | null | String | Regular expression for accepted file names, for everything `allowExtensions` can't express, e.g., ^report_.*\.csv$. The case is ignored. |
| allowMediaTypes | null    | String  | Comma-separated list of allowed media types, e.g., image/*,application/pdf. Compared with the media type the server detects by the content of the file. |
| fileLimit       | null    | Integer | Maximum number of files to be uploaded.                                                                                |
| fileLimitMode   | selection | String | What happens if a selection exceeds the `fileLimit` (advanced mode only): `selection` rejects the whole selection, `file` accepts files until the limit is reached and rejects the rest. |
| sizeLimit       | null    | Long    | Size limit of each single file in bytes. Default is unlimited.                                                         |
| virusScan       | null    | Boolean | Whether virus scan should be performed. Default is false.                                                              |

## Getting Started
Either attach it to `p:fileUpload` or `h:inputFile`. For `p:fileUpload`, even [client side validation (CSV)](/core/csv.md) is supported:

```html
<h:form enctype="multipart/form-data">
    <p:fileUpload value="#{fileUploadView.file}" mode="simple" skinSimple="true">
        <p:validateFile allowExtensions="pdf" />
    </p:fileUpload>

    <p:commandButton value="Submit" action="#{fileUploadView.upload}"
                     validateClient="true" process="@form" update="messages"/>
</h:form>
```

## Overview
Each attribute is one check, which is active as soon as the attribute is set. All configured checks must pass:

| Attribute | Example | Checks | Client | Server |
|-----------|---------|--------|--------|--------|
| `allowExtensions` | `png,jpg,jpeg` | File extension | Yes | Yes |
| `allowMediaTypes` | `image/*,application/pdf` | Media type, detected by the server | No | Yes |
| `allowFileNamePattern` | `^report_\d{4}\.csv$` | File name, with a regular expression | Yes | Yes |
| `sizeLimit` | `1048576` | Size of each single file in bytes | Yes | Yes |
| `allowEmptyFiles` | `false` | Empty files (0 bytes) | Yes | Yes |
| `fileLimit` | `3` | Number of files | Yes | Only `mode="simple"` or `h:inputFile`, with `multiple="true"` |
| `virusScan` | `true` | Viruses, with the configured scanners | No | Yes |

The checks on the client require [client side validation (CSV)](/core/csv.md) and `p:fileUpload`, `h:inputFile` is only validated on the server.

!> `accept` of `p:fileUpload` is **not a validation**. It only filters the files in the file dialog of the browser, which users can bypass,
and is never checked by PrimeFaces, neither on the client nor on the server. Always set `allowExtensions`, too.

A typical upload of images combines several checks:

```html
<p:fileUpload accept=".png,.jpg,.jpeg" listener="#{fileUploadView.handleFileUpload}">
    <p:validateFile allowExtensions="png,jpg,jpeg" allowMediaTypes="image/png,image/jpeg" sizeLimit="1048576" />
</p:fileUpload>
```

## File Extension
`allowExtensions` is a comma-separated list. The case is ignored, and an extension can have several parts:

```html
<p:validateFile allowExtensions="png,jpg,jpeg,tar.gz" />
```

`test.png`, `test.PNG` and `backup.tar.gz` are accepted, `test.gif` and `test.png.exe` are rejected.
Only the name is checked: a text file renamed to `test.png` is accepted, use `allowMediaTypes` to check the content, too.

## Media Type
`allowMediaTypes` is compared with the media type (also known as content type or MIME type) the server detects. The content type
sent by the browser is ignored, as it can't be trusted. Wildcards are supported:

```html
<p:validateFile allowMediaTypes="image/*,application/pdf" />
```

* Add [Apache Tika](https://tika.apache.org/) or [mime-types](https://github.com/overview/mime-types) to the classpath, they detect the type by the content.
  Without them, the JDK usually only looks at the file extension, so a renamed file is not detected.
* If the media type can't be detected, the file is rejected.
* The file name is not checked, so combine it with `allowExtensions`.
* File extensions like `.png` are not supported here and throw an exception.
* `image/*` includes SVG files, which can contain scripts. List the types explicitly, e.g. `image/png,image/jpeg`, if you don't need them.

See also [Security measures of fileUpload](/components/fileupload.md).

## File Name
`allowFileNamePattern` is a regular expression, only required for everything `allowExtensions` can't express:

```html
<p:validateFile allowFileNamePattern="^report_\d{4}\.csv$" />
```

`report_2026.csv` is accepted, `test.csv` is rejected. The pattern is written without slashes and flags, the case is always ignored.
It is used by Java and JavaScript, so only use syntax both support, e.g. no `(?i)` or `\p{L}`.
It matches any part of the file name, so use `^` and `$` for the start and the end. The error message contains the pattern,
set `validatorMessage` of `p:fileUpload` for a more readable one.

## Size Limit
`sizeLimit` is the limit of each single file in bytes, here 1 MB:

```html
<p:validateFile sizeLimit="1048576" />
```

The total size of several files is not checked, use e.g. `max-request-size` of the `multipart-config` in the `web.xml` to limit the size of a request.

## Empty Files
Empty files (0 bytes) are allowed by default. With `allowEmptyFiles="false"`, they are rejected:

```html
<p:validateFile allowEmptyFiles="false" />
```

They are not the same as no file at all, for this use `required="true"` of `p:fileUpload`.

## Virus Scan
`virusScan="true"` passes the file to the configured virus scanners, e.g. ClamAV or VirusTotal, see [Security measures of fileUpload](/components/fileupload.md):

```html
<p:validateFile virusScan="true" />
```

## File Limit
`fileLimit` is the maximum number of files.
In advanced mode, each file is uploaded in its own request, so `fileLimit` is only checked on the client and requires [client side validation (CSV)](/core/csv.md).
If a selection exceeds the limit, the whole selection is rejected by default. With `fileLimitMode="file"`, the files are accepted until the limit is reached and only the remaining files are rejected.

The limit is checked before the other validations of a file, and only accepted files count towards it.
For example, with `fileLimit="2"` and a selection of a too large file followed by three valid files, the first two valid files are accepted, the too large file is rejected because of its size and the last file because of the limit.

```html
<p:fileUpload mode="advanced" multiple="true" listener="#{fileUploadView.handleFileUpload}">
    <p:validateFile fileLimit="6" fileLimitMode="file" />
</p:fileUpload>
```
