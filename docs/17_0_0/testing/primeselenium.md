# PrimeSelenium

PrimeSelenium is the browser testing library of PrimeFaces, based on [Selenium](https://www.selenium.dev).
PrimeFaces uses it for its own integration tests, and it is published to Maven Central so you can test your own application with it.

- **Component wrappers**: work with a `DataTable`, `DatePicker` or `SelectOneMenu` instead of the HTML it renders.
- **Automatic waiting**: the wrappers know when a component sends an AJAX request and wait until it is completed.
- **Page objects**: components are injected into a page class via `@FindBy`.
- **Browser management**: the driver for Chrome, Firefox or Safari is downloaded, started and stopped for you.

To write the tests as plain text scenarios, see [Cucumber](/testing/cucumber.md).

## Setup

Java 17+ and an installed browser are required.

```xml
<dependency>
    <groupId>org.primefaces</groupId>
    <artifactId>primefaces-selenium-components</artifactId>
    <version>${primefaces.version}</version>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.primefaces</groupId>
    <artifactId>primefaces-selenium-junit</artifactId>
    <version>${primefaces.version}</version>
    <scope>test</scope>
</dependency>
```

Selenium and [JUnit](https://junit.org) are included as transitive dependencies.

`primefaces-selenium-junit` contains `AbstractPrimePageTest`, which starts the browser and injects the pages. Leave it out to use the components with
another test framework, see [Cucumber](/testing/cucumber.md) for an example.

> `${primefaces.version}` must be the PrimeFaces version of the application under test. The wrappers rely on the rendered HTML, which changes between
> major versions: e.g. the CSS classes start with `ui-` up to PrimeFaces 16 and with `p-` since 17.

Create the file `src/test/resources/primefaces-selenium/config.properties`:

```properties
deployment.baseUrl = https://showcase.primefaces.org/
webdriver.browser = chrome
webdriver.headless = true
```

The examples on this page test the [Ajax Validation](https://showcase.primefaces.org/ajax/validation.xhtml) page of the showcase.
Set `deployment.baseUrl` to the URL of your own application, including the trailing slash.

## Page Object

A page object describes one page of the application, so that the component ids are only defined in one place.
Extend `AbstractPrimePage`, return the path of the page relative to the base URL and add a field for each component:

```java
import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.InputText;
import org.primefaces.selenium.component.Messages;

import org.openqa.selenium.support.FindBy;

public class ValidationPage extends AbstractPrimePage {

    @FindBy(id = "form:msgs")
    private Messages messages;

    @FindBy(id = "form:firstname")
    private InputText firstname;

    @FindBy(id = "form:lastname")
    private InputText lastname;

    @FindBy(id = "form:btnSave")
    private CommandButton save;

    @Override
    public String getLocation() {
        return "ajax/validation.xhtml";
    }

    public Messages getMessages() {
        return messages;
    }

    public void typeFirstname(String text) {
        firstname.setValue(text);
    }

    public void typeLastname(String text) {
        // validated on every keyup, see "Waiting for AJAX"
        PrimeSelenium.guardAjax(lastname.getInput()).sendKeys(text);
    }

    public void save() {
        save.click();
    }
}
```

The components are looked up again when they are used, so the fields can still be used after an AJAX update.

## Test

Extend `AbstractPrimePageTest` and add the page as a parameter of the test method. PrimeSelenium opens the page before the test runs:

```java
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.primefaces.selenium.junit.AbstractPrimePageTest;
import org.primefaces.selenium.component.model.Severity;

import java.util.List;

import org.junit.jupiter.api.Test;

public class ValidationPageTest extends AbstractPrimePageTest {

    @Test
    public void namesAreRequired(ValidationPage page) {
        page.save();

        assertEquals(List.of("Firstname: Validation Error: Value is required.", "Lastname: Validation Error: Value is required."),
                page.getMessages().getAllSummaries());
    }

    @Test
    public void save(ValidationPage page) {
        page.typeFirstname("Ada");
        page.typeLastname("Lovelace");
        page.save();

        assertEquals("Welcome Ada Lovelace", page.getMessages().getMessage(0).getSummary());
        assertEquals(Severity.INFO, page.getMessages().getMessage(0).getSeverity());
    }
}
```

The browser is shared by all tests of a class. The base class also provides assertions such as `assertDisplayed(element)`, `assertNotPresent(element)`,
`assertCss(element, "my-class")` and `assertNoJavascriptErrors()`.

Run the tests with a recent version of the Maven Surefire Plugin. Any property of the `config.properties` can be overridden on the command line:

```bash
mvn test
mvn test -Dwebdriver.headless=false
mvn test -Dwebdriver.browser=firefox
mvn test -Ddeployment.baseUrl=http://localhost:8080/myapp/
```

> The expected messages are in English. If your browser prefers another language, the page may answer in that language.

## Waiting for AJAX

Do not use `Thread.sleep()`. The wrappers wait on their own where they can detect the request, e.g. `CommandButton#click()` waits for
the AJAX request or the page load it triggers. In all other cases, guard the element which triggers the request:

```java
// AJAX request, e.g. of a p:ajax with event="keyup"
PrimeSelenium.guardAjax(lastname.getInput()).sendKeys("Lovelace");

// full page load
PrimeSelenium.guardHttp(link).click();

// AJAX request sent by a script, e.g. a p:remoteCommand
PrimeSelenium.guardAjax("myRemoteCommand();");

// anything else: every ExpectedCondition of Selenium and PrimeExpectedConditions
PrimeSelenium.waitGui().until(PrimeExpectedConditions.visibleAndAnimationComplete(dialog));
```

A guard fails with a timeout if no request is completed in time, so only guard actions which send one.

## Components Without a Page Object

Create a wrapper anywhere in a test with `createFragment`:

```java
InputText firstname = PrimeSelenium.createFragment(InputText.class, By.id("form:firstname"));
```

The [README](https://github.com/primefaces/primefaces/tree/master/primefaces-selenium#status) lists all available wrappers.

## Starting the Application

Instead of testing a running application, PrimeSelenium can start it once before the first test and stop it at the end.
Implement `DeploymentAdapter`, e.g. with an embedded server:

```java
import org.primefaces.selenium.spi.DeploymentAdapter;

public class MyDeploymentAdapter implements DeploymentAdapter {

    @Override
    public void startup() throws Exception {
        // start the server and deploy the application
    }

    @Override
    public String getBaseUrl() {
        return "http://localhost:8080/myapp/";
    }

    @Override
    public void shutdown() throws Exception {
        // stop the server
    }
}
```

Configure it instead of `deployment.baseUrl`:

```properties
deployment.adapter = com.example.MyDeploymentAdapter
```

PrimeFaces itself uses a
[TomcatDeploymentAdapter](https://github.com/primefaces/primefaces/blob/master/primefaces-integration-tests/src/test/java/org/primefaces/integrationtests/TomcatDeploymentAdapter.java).

## Configuration

All properties of the `config.properties`. Each one can be overridden by a system property or an environment variable with the same name.
Either `deployment.baseUrl` or `deployment.adapter` is required.

| Property | Default | Description |
| --- | --- | --- |
| `deployment.baseUrl` | | Base URL of a running application. |
| `deployment.adapter` | | `DeploymentAdapter` class which starts and stops the application. |
| `webdriver.browser` | | `chrome`, `firefox` or `safari`. Required unless a `webdriver.adapter` is used. |
| `webdriver.headless` | `false` | Runs the browser without a window. Not supported by Safari. |
| `webdriver.version` | matches the browser | Version of the driver to download. |
| `webdriver.logLevel` | `WARNING` | Log level of the browser: `ALL`, `FINEST`, `FINER`, `FINE`, `INFO`, `WARNING`, `SEVERE` or `OFF`. |
| `webdriver.adapter` | | `WebDriverAdapter` class to create the driver yourself, e.g. for a Selenium Grid. |
| `timeout.gui` | `2` | Timeout of `waitGui()` in seconds. |
| `timeout.ajax` | `10` | Timeout of AJAX guards in seconds. |
| `timeout.http` | `10` | Timeout of HTTP guards in seconds. |
| `timeout.documentLoad` | `15` | Timeout for loading a document in seconds. |
| `timeout.fileUpload` | `20` | Timeout for file uploads in seconds. |
| `disableAnimations` | `true` | Disables animations, which makes the tests faster and more stable. |
| `scrollElementIntoView` | | Scrolls an element into view before it is clicked. Boolean or object, passed to `scrollIntoView()` of the browser. |
| `screenshotDirectory` | | Directory for screenshots of failed tests, including the trailing slash. |
| `onloadScripts.adapter` | | `OnloadScriptsAdapter` class to run additional scripts on every page. |

### Driver

The driver which matches the installed browser is found or downloaded by [Selenium Manager](https://www.selenium.dev/documentation/selenium_manager/),
which is part of Selenium. It is configured with environment variables, for example:

| Environment variable | Description |
| --- | --- |
| `SE_PROXY` | Proxy for the downloads. |
| `SE_AVOID_BROWSER_DOWNLOAD` | `true` to not download a browser if it is not installed. |
| `SE_AVOID_STATS` | `true` to not send anonymous usage statistics to the Selenium project. |

To use your own driver, set the system property `webdriver.chrome.driver` or `webdriver.gecko.driver` to its path.
