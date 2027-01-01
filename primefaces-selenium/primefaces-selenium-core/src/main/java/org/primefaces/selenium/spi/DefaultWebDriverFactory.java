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
package org.primefaces.selenium.spi;

import org.primefaces.selenium.internal.ConfigProvider;
import org.primefaces.selenium.listener.OnloadScriptsEventListener;
import org.primefaces.selenium.listener.ScrollElementIntoViewClickListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.openqa.selenium.Dimension;
import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxDriverLogLevel;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.logging.LogType;
import org.openqa.selenium.logging.LoggingPreferences;
import org.openqa.selenium.safari.SafariDriver;
import org.openqa.selenium.safari.SafariOptions;
import org.openqa.selenium.support.events.EventFiringDecorator;
import org.openqa.selenium.support.events.WebDriverListener;

/**
 * Starts Chrome, Firefox or Safari as configured, sets the size of the window and attaches the listeners of PrimeFaces Selenium.
 * Override {@link #createWebDriver()} to only replace the driver, e.g. for a Selenium Grid.
 */
public class DefaultWebDriverFactory implements WebDriverFactory {

    private static final int CREATE_WEBDRIVER_RETRIES = 3;

    @Override
    public WebDriver create() {
        WebDriver driver = null;
        int fails = 0;

        do {
            /*
             * Avoid issues like 2021-01-18T20:31:34.5805460Z org.openqa.selenium.WebDriverException: 2021-01-18T20:31:34.5810490Z
             * java.net.ConnectException: Failed to connect to localhost/0:0:0:0:0:0:0:1:27231 which sometimes occur during Github Action jobs.
             */
            try {
                driver = createWebDriver();
            }
            catch (WebDriverException ex) {
                fails++;
                if (fails >= CREATE_WEBDRIVER_RETRIES) {
                    throw ex;
                }
            }
        } while (driver == null);

        /*
         * Define window-size for headless-mode. Selenium WebDriver-default seems to be 800x600. This causes issues with modern themes (eg Saga) which use
         * more space for some components. (eg DatePicker-popup)
         */
        if (ConfigProvider.getInstance().isWebdriverHeadless()) {
            driver.manage().window().setSize(new Dimension(1920, 1080));
        }
        else {
            driver.manage().window().setSize(new Dimension(1280, 1000));
        }

        List<WebDriverListener> listeners = new ArrayList<>();
        listeners.add(new OnloadScriptsEventListener());

        if (ConfigProvider.getInstance().getScrollElementIntoView() != null) {
            listeners.add(
                    new ScrollElementIntoViewClickListener(ConfigProvider.getInstance().getScrollElementIntoView()));
        }

        return new EventFiringDecorator<>(listeners.toArray(new WebDriverListener[0])).decorate(driver);
    }

    /**
     * Creates the plain driver, without listeners.
     *
     * @return the new driver
     */
    protected WebDriver createWebDriver() {
        ConfigProvider config = ConfigProvider.getInstance();
        if (config.getWebdriverBrowser() == null) {
            throw new RuntimeException("No webdriver.browser configured; Please either configure it or register your own WebDriverFactory!");
        }

        // the driver is resolved by Selenium Manager, it also reads system properties with the prefix SE_
        if (config.getWebdriverVersion() != null) {
            System.setProperty("SE_DRIVER_VERSION", config.getWebdriverVersion());
        }

        LoggingPreferences logPrefs = new LoggingPreferences();
        logPrefs.enable(LogType.BROWSER, config.getWebdriverLogLevel());

        switch (config.getWebdriverBrowser()) {
            case "firefox":
                FirefoxOptions firefoxOptions = new FirefoxOptions().configureFromEnv();
                firefoxOptions.setPageLoadStrategy(PageLoadStrategy.NORMAL);
                if (config.isWebdriverHeadless()) {
                    firefoxOptions.addArguments("-headless");
                }
                firefoxOptions.setLogLevel(FirefoxDriverLogLevel.fromLevel(config.getWebdriverLogLevel()));
                firefoxOptions.addPreference("browser.helperApps.neverAsk.openFile", "application/octet-stream");
                return new FirefoxDriver(firefoxOptions);
            case "chrome":
                ChromeOptions chromeOptions = new ChromeOptions();
                chromeOptions.setPageLoadStrategy(PageLoadStrategy.NORMAL);
                if (config.isWebdriverHeadless()) {
                    chromeOptions.addArguments("--headless=new");
                    // Chrome 128 /129 - see https://stackoverflow.com/questions/78996364/chrome-129-headless-shows-blank-window,
                    // https://issues.chromium.org/issues/359921643
                    // Should be fixed for Chrome 130
                }
                chromeOptions.setCapability(ChromeOptions.LOGGING_PREFS, logPrefs);

                // Chrome 111 workaround: https://github.com/SeleniumHQ/selenium/issues/11750
                chromeOptions.addArguments("--remote-allow-origins=*");

                Map<String, Object> chromePrefs = new HashMap<>();
                chromePrefs.put("download.prompt_for_download", false);
                chromePrefs.put("download.directory_upgrade", true);
                chromePrefs.put("safebrowsing.enabled", true);
                chromePrefs.put("profile.default_content_settings.popups", 0);
                chromePrefs.put("download.default_directory", System.getProperty("java.io.tmpdir"));
                chromeOptions.setExperimentalOption("prefs", chromePrefs);
                return new ChromeDriver(chromeOptions);
            case "safari":
                SafariOptions safariOptions = new SafariOptions();
                /*
                 * Safari does not support headless as of september 2020
                 * https://github.com/SeleniumHQ/selenium/issues/5985
                 * https://discussions.apple.com/thread/251837694
                 */
                //safariOptions.setHeadless(config.isDriverHeadless());
                safariOptions.setCapability("safari:diagnose", "true");
                return new SafariDriver(safariOptions);
        }

        throw new RuntimeException("Current supported browsers are: safari, firefox, chrome");
    }
}
