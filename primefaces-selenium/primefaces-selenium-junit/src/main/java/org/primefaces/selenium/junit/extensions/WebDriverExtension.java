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
package org.primefaces.selenium.junit.extensions;

import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.spi.WebDriverProvider;

import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.openqa.selenium.WebDriver;

/**
 * Manages one browser per thread, which is shared by all tests of a class.
 */
public class WebDriverExtension implements WebDriverProvider, BeforeAllCallback, AfterAllCallback {

    private static final ThreadLocal<WebDriver> WEB_DRIVER = new ThreadLocal<>();

    @Override
    public WebDriver get() {
        return WEB_DRIVER.get();
    }

    @Override
    public void beforeAll(ExtensionContext context) throws Exception {
        getOrCreate();
    }

    @Override
    public void afterAll(ExtensionContext context) throws Exception {
        WebDriver webDriver = WEB_DRIVER.get();
        WEB_DRIVER.remove();
        if (webDriver != null) {
            webDriver.quit();
        }
    }

    /**
     * The test instance is created before {@link #beforeAll(ExtensionContext)}, so the page injection might need the browser earlier.
     */
    static WebDriver getOrCreate() {
        WebDriver webDriver = WEB_DRIVER.get();
        if (webDriver == null) {
            webDriver = PrimeSelenium.createWebDriver();
            WEB_DRIVER.set(webDriver);
        }
        return webDriver;
    }
}
