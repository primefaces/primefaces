# Dependencies

PrimeFaces only requires a Java 17+ runtime and a Jakarta Faces 4.0 or 4.1 implementation as mandatory
dependencies. There’re some optional libraries for certain features. Licenses of all dependencies and
any 3rd part work incorporated are compatible with the PrimeFaces Licenses.

| Dependency | GroupId | ArtifactId | Version | Type | Description |
| --- | --- | --- | --- | --- | --- |
| Jakarta Faces | | | 4.0, 4.1 | Required | Apache MyFaces, Eclipse Mojarra, ... |
| Jakarta Servlet | | | 6.0+ | Required | Apache Tomcat, Eclipse Jetty, ... |
| Jakarta Expression Language | | | 5.0+ | Required | Apache Tomcat, Eclipse Jetty, ... |
| Jakarta Validation | | | 3.0+ | Optional | Hibernate Validator, Apache BVal, ... |
| Jakarta XML Binding API | jakarta.xml.bind | jakarta.xml.bind-api | 4.0.2 | Optional | PhotoCam, VirusTotal virus scanner (if not provided by the application server) |
| Libre OpenPDF | com.github.librepdf | openpdf | 2.0.6 | Optional | DataExporter (PDF) |
| Apache POI | org.apache.poi | poi | 6.0.0 | Optional | DataExporter (Excel XLS or XML) |
| Apache POI | org.apache.poi | poi-ooxml | 6.0.0 | Optional | DataExporter (Excel XLSX) |
| RSS Reader | com.apptasticsoftware | rssreader | 3.12.0 | Optional | FeedReader |
| Okapi | uk.org.okapibarcode | okapibarcode | 0.5.7 | Optional | Barcode |
| owasp-java-html-sanitizer | com.googlecode.owasp-java-html-sanitizer | owasp-java-html-sanitizer | 20261110.1 | Optional | TextEditor |
| libphonenumber | com.googlecode.libphonenumber | libphonenumber | 9.0.43 | Optional | InputPhone (server side validation per country) |
| mime-types | org.overviewproject | mime-types | 2.0.0 | Optional | FileUpload (content type validation), alternatively Apache Tika |
| Ehcache 2 | net.sf.ehcache | ehcache | 2.10.9.2 | Optional | Cache (`EHCacheProvider`) |
| Ehcache 3 | org.ehcache | ehcache | 3.9.9 | Optional | Cache (`EHCache3Provider`) |
| XDEV Chart.js Java Model | software.xdev | chartjs-java-model | 3.1.0 | Optional | Charts |

*Listed versions are tested and known to be working with PrimeFaces, other versions of these
dependencies may also work but not tested.

## Jakarta Faces Runtime ##
PrimeFaces supports Jakarta Faces 4.0 and 4.1 runtimes and both implementations (Eclipse Mojarra and
Apache MyFaces), as it has no compile time dependency to a specific implementation.

Standard Faces features like passthrough attributes can be used together with the PrimeFaces components.
In following page, the passthrough attribute **placeholder** is rendered on the input element.

```xml
<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml"
        xmlns:h="jakarta.faces.html"
        xmlns:p="primefaces"
        xmlns:pt="jakarta.faces.passthrough">
    <h:head>
    </h:head>
    <h:body>
        <p:inputText value="#{bean.value}" pt:placeholder="Watermark here"/>
    </h:body>
</html>
```
