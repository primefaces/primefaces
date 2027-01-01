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
package org.primefaces.integrationtests.commandlink;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandLink;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CommandLink006Test extends AbstractPrimePageTest {

    private static final String LOADING = "p-state-loading";
    private static final String SPINNER = "p-commandlink-loading-icon";

    // state of a link: loading class, link / icon visible, the spinner element in place of the icon, a ::after spinner
    private static final String STATE = "var l = document.getElementById(arguments[0]);"
                + " var icon = l.querySelector('.pi-search, .fa-search, .bi-search');"
                + " var load = l.querySelector('.' + arguments[2]);"
                + " var after = getComputedStyle(l, '::after').content;"
                + " return { loading: l.classList.contains(arguments[1]),"
                + " linkVisible: l.getBoundingClientRect().width > 0,"
                + " iconVisible: !!icon && getComputedStyle(icon).display !== 'none',"
                + " otherIconHidden: Array.from(l.querySelectorAll('.pi-star')).some(i => getComputedStyle(i).display === 'none'),"
                + " spinner: !!load && getComputedStyle(load).display !== 'none' && load.getBoundingClientRect().width > 0"
                + " && load.nextElementSibling === icon,"
                + " afterSpinner: after !== 'none' && after !== 'normal',"
                + " textSpinner: (!!load && getComputedStyle(load).display !== 'none' && load.getBoundingClientRect().width > 0"
                + " && !load.nextElementSibling) || (after !== 'none' && after !== 'normal') };";

    @Test
    @Order(1)
    @DisplayName("CommandLink: GitHub #15641 icon only link shows the spinner in place of the icon during AJAX")
    void iconOnly(Page page) {
        assertIconReplaced(page, page.linkIcon);
    }

    @Test
    @Order(2)
    @DisplayName("CommandLink: GitHub #15641 icon and text link shows the spinner in place of the icon during AJAX")
    void iconAndText(Page page) {
        assertIconReplaced(page, page.linkIconText);
    }

    @Test
    @Order(3)
    @DisplayName("CommandLink: GitHub #15641 text only link shows an additional spinner after the text during AJAX")
    void textOnly(Page page) {
        // Act
        page.linkText.clickUnguarded();
        Map<String, Object> during = state(page.linkText);

        // Assert
        assertEquals(Boolean.TRUE, during.get("loading"), "loading " + during);
        assertEquals(Boolean.TRUE, during.get("textSpinner"), "spinner after the text " + during);
        assertEquals("Search", page.linkText.getText().trim());

        PrimeSelenium.waitAjax().until(d -> "1".equals(clicks()) && Boolean.FALSE.equals(state(page.linkText).get("loading")));
        Map<String, Object> after = state(page.linkText);
        assertEquals(Boolean.FALSE, after.get("textSpinner"), "spinner removed " + after);
        assertNoJavascriptErrors();
    }

    @Test
    @Order(4)
    @DisplayName("CommandLink: p-custom-icon marks the icon of any icon font, the spinner takes its place during AJAX")
    void iconOfOtherIconFont(Page page) {
        assertIconReplaced(page, page.linkIconFont);
    }

    @Test
    @Order(5)
    @DisplayName("CommandLink: a Font Awesome icon is replaced by the spinner during AJAX")
    void fontAwesome(Page page) {
        assertIconReplaced(page, page.linkFontAwesome);
    }

    @Test
    @Order(6)
    @DisplayName("CommandLink: only the first of several icons is replaced by the spinner during AJAX")
    void severalIcons(Page page) {
        assertIconReplaced(page, page.linkIcons);
    }

    private void assertIconReplaced(Page page, CommandLink link) {
        // Act
        link.clickUnguarded();
        Map<String, Object> during = state(link);

        // Assert
        assertEquals(Boolean.TRUE, during.get("loading"), "loading " + during);
        assertEquals(Boolean.TRUE, during.get("linkVisible"), "link visible " + during);
        assertEquals(Boolean.FALSE, during.get("iconVisible"), "icon hidden " + during);
        assertEquals(Boolean.FALSE, during.get("otherIconHidden"), "other icons stay visible " + during);
        assertEquals(Boolean.TRUE, during.get("spinner"), "spinner in place of the icon " + during);
        assertEquals(Boolean.FALSE, during.get("afterSpinner"), "no second spinner " + during);

        PrimeSelenium.waitAjax().until(d -> "1".equals(clicks()) && Boolean.FALSE.equals(state(link).get("loading")));
        Map<String, Object> after = state(link);
        assertEquals(Boolean.FALSE, after.get("spinner"), "spinner removed " + after);
        assertEquals(Boolean.TRUE, after.get("iconVisible"), "icon restored " + after);
        assertNoJavascriptErrors();
    }

    // read in one script: the ajax update replaces the element, a WebElement could become stale between find and read
    private static String clicks() {
        return PrimeSelenium.executeScript("return document.getElementById('form:clicks').textContent;");
    }

    private static Map<String, Object> state(CommandLink link) {
        return PrimeSelenium.executeScript(STATE, link.getId(), LOADING, SPINNER);
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:linkIcon")
        CommandLink linkIcon;

        @FindBy(id = "form:linkIconText")
        CommandLink linkIconText;

        @FindBy(id = "form:linkIconFont")
        CommandLink linkIconFont;

        @FindBy(id = "form:linkFontAwesome")
        CommandLink linkFontAwesome;

        @FindBy(id = "form:linkIcons")
        CommandLink linkIcons;

        @FindBy(id = "form:linkText")
        CommandLink linkText;

        @Override
        public String getLocation() {
            return "commandlink/commandLink006.xhtml";
        }
    }
}
