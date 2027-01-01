# Cucumber

With [Cucumber](https://cucumber.io), tests are written as plain text scenarios which can also be read by people who do not write code.
[PrimeSelenium](/testing/primeselenium.md) drives the browser: it knows the PrimeFaces components and waits for AJAX requests.

The JUnit Jupiter extensions of `primefaces-selenium-junit`, which start the browser, do not run in Cucumber. This module is not needed, all it takes
to combine both is one small [class](#browser).

This page tests the [Ajax Validation](https://showcase.primefaces.org/ajax/validation.xhtml) page of the showcase: a form with two required fields
and a Save button.

## Setup

Java 17+ and an installed browser are required.

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.junit</groupId>
            <artifactId>junit-bom</artifactId>
            <version>6.1.3</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
        <dependency>
            <groupId>io.cucumber</groupId>
            <artifactId>cucumber-bom</artifactId>
            <version>8.1.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>

<dependencies>
    <!-- must match the PrimeFaces version of the application under test -->
    <dependency>
        <groupId>org.primefaces</groupId>
        <artifactId>primefaces-selenium-components</artifactId>
        <version>${primefaces.version}</version>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>io.cucumber</groupId>
        <artifactId>cucumber-java</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>io.cucumber</groupId>
        <artifactId>cucumber-junit-platform-engine</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.junit.platform</groupId>
        <artifactId>junit-platform-suite</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.junit.jupiter</groupId>
        <artifactId>junit-jupiter</artifactId>
        <scope>test</scope>
    </dependency>
    <!-- required by Cucumber to write the HTML and JSON reports -->
    <dependency>
        <groupId>tools.jackson.core</groupId>
        <artifactId>jackson-databind</artifactId>
        <version>3.3.1</version>
        <scope>test</scope>
    </dependency>
</dependencies>
```

PrimeSelenium is configured in `src/test/resources/primefaces-selenium/config.properties`, see [all properties](/testing/primeselenium.md?id=configuration):

```properties
deployment.baseUrl = https://showcase.primefaces.org/
webdriver.browser = chrome
webdriver.headless = true

# more time than the defaults, as the application is not running locally
timeout.gui = 10
timeout.ajax = 30
```

> A `DeploymentAdapter` is started by the JUnit Jupiter extensions too, so it is not started in Cucumber. Use `deployment.baseUrl` with a running application.

Cucumber is configured in `src/test/resources/junit-platform.properties`. `cucumber.glue` contains the packages of your steps and hooks:

```properties
cucumber.glue = com.example
cucumber.plugin = pretty, html:target/cucumber-report.html
cucumber.publish.quiet = true
```

A JUnit suite runs all feature files of a package:

```java
package com.example;

import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectPackages;
import org.junit.platform.suite.api.Suite;

@Suite
@IncludeEngines("cucumber")
@SelectPackages("com.example")
public class RunCucumberTest {
}
```

## Browser

These hooks open a new browser for each scenario and close it at the end. If a scenario fails, a screenshot is added to the report.
The class does not depend on a page, so it can be copied as it is:

```java
package com.example;

import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.spi.WebDriverProvider;

import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

public class WebDriverHooks implements WebDriverProvider {

    private static final ThreadLocal<WebDriver> WEB_DRIVER = new ThreadLocal<>();

    @Override
    public WebDriver get() {
        return WEB_DRIVER.get();
    }

    @Before
    public void openBrowser() {
        WEB_DRIVER.set(PrimeSelenium.createWebDriver());
    }

    @After
    public void closeBrowser(Scenario scenario) {
        WebDriver driver = WEB_DRIVER.get();
        if (driver == null) {
            return;
        }
        try {
            if (scenario.isFailed()) {
                scenario.attach(((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES), "image/png", "screenshot");
            }
        }
        finally {
            WEB_DRIVER.remove();
            driver.quit();
        }
    }
}
```

> `@Before` and `@After` must be imported from `io.cucumber.java`, not from JUnit.

PrimeSelenium gets the browser from this class. Register it in the file
`src/test/resources/META-INF/services/org.primefaces.selenium.spi.WebDriverProvider`:

```
com.example.WebDriverHooks
```

### Only for UI Scenarios

If the project also contains scenarios without a UI, e.g. for a REST API, opening a browser for them only costs time.
Restrict both hooks to a tag:

```java
@Before("@UI")
public void openBrowser() {
    // ...
}

@After("@UI")
public void closeBrowser(Scenario scenario) {
    // ...
}
```

Then add the tag to each feature or scenario which needs the browser:

```gherkin
@UI
Feature: Ajax validation
```

## Feature

The scenarios are written in `src/test/resources/com/example/validation.feature`. They describe what the user does and sees,
without any component ids or waiting:

```gherkin
Feature: Ajax validation

  Background:
    Given I am on the ajax validation page

  Scenario: Both names are required
    When I press Save
    Then these errors are shown
      | Firstname: Validation Error: Value is required. |
      | Lastname: Validation Error: Value is required.  |

  Scenario: Saving with both names filled in
    When I type "Ada" as the firstname
    And I type "Lovelace" as the lastname
    And I press Save
    Then the message "Welcome Ada Lovelace" is shown
```

## Steps

The component ids and the waiting belong to a page object. This example uses the `ValidationPage` of the
[PrimeSelenium](/testing/primeselenium.md?id=page-object) page, placed in the package `com.example`.

The steps connect each sentence of the scenarios with the page object:

```java
package com.example;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.model.Msg;
import org.primefaces.selenium.component.model.Severity;

import java.util.List;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

public class ValidationSteps {

    private ValidationPage page;

    @Given("I am on the ajax validation page")
    public void openPage() {
        page = PrimeSelenium.goTo(ValidationPage.class);
        assertTrue(page.isAt());
    }

    @When("I type {string} as the firstname")
    public void typeFirstname(String text) {
        page.typeFirstname(text);
    }

    @When("I type {string} as the lastname")
    public void typeLastname(String text) {
        page.typeLastname(text);
    }

    @When("I press Save")
    public void save() {
        page.save();
    }

    @Then("these errors are shown")
    public void errorsShown(List<String> errors) {
        assertMessages(Severity.ERROR, errors);
    }

    @Then("the message {string} is shown")
    public void messageShown(String message) {
        assertMessages(Severity.INFO, List.of(message));
    }

    private void assertMessages(Severity severity, List<String> summaries) {
        assertEquals(summaries, page.getMessages().getAllSummaries());
        assertEquals(summaries, page.getMessages().getMessagesBySeverity(severity).stream().map(Msg::getSummary).toList());
    }
}
```

Cucumber creates a new instance of the class for each scenario, so the page can be stored in a field.

## Run

Run the scenarios with a recent version of the Maven Surefire Plugin:

```bash
mvn test
mvn test -Dwebdriver.headless=false
mvn test -Dwebdriver.browser=firefox
mvn test -Ddeployment.baseUrl=http://localhost:8080/myapp/
```

The report is written to `target/cucumber-report.html`.

> The expected messages are in English. If your browser prefers another language, the page may answer in that language.
