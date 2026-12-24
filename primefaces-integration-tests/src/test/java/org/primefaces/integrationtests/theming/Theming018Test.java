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
package org.primefaces.integrationtests.theming;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The PrimeFaces Internal Icons (the icon set of the theme) used by the application: <code>icon="p-icon p-icon-trash"</code>.
 */
class Theming018Test extends AbstractThemingTest {

    private static final String MARKER = "internal-icon-marker";

    /** The names of all icon tokens of the icon set (--p-icon-*), read from the stylesheets. */
    private static final String ICON_NAMES_SCRIPT = ""
            + "var names = new Set();"
            + "(function collect(rules) {"
            + "  Array.from(rules).forEach(function(r) {"
            + "    if (r.style) {"
            + "      Array.from(r.style).forEach(function(p) {"
            + "        if (p.startsWith('--p-icon-') && !p.match(/-(size|animation-duration)$/)) { names.add(p.substring('--p-icon-'.length)); }"
            + "      });"
            + "    }"
            + "    if (r.cssRules) { collect(r.cssRules); }"
            + "  });"
            + "})(Array.from(document.styleSheets).flatMap(function(s) { return Array.from(s.cssRules); }));"
            + "return Array.from(names);";

    /** The icons whose class does not draw their token. */
    private static final String UNMAPPED_SCRIPT = ""
            + "return arguments[0].filter(function(name) {"
            + "  var icon = document.createElement('i');"
            + "  icon.className = 'p-icon p-icon-' + name;"
            + "  document.body.appendChild(icon);"
            + "  var style = getComputedStyle(icon);"
            + "  var token = style.getPropertyValue('--p-icon-' + name).trim();"
            + "  var mapped = token !== '' && style.getPropertyValue('--_icon').trim() === token;"
            + "  icon.remove();"
            + "  return !mapped;"
            + "});";

    @Test
    @Order(1)
    @DisplayName("Theming: every icon of the icon set has a class for applications")
    void iconClasses(Page page) {
        // Act
        List<String> names = PrimeSelenium.executeScript(ICON_NAMES_SCRIPT);
        List<String> unmapped = PrimeSelenium.executeScript(UNMAPPED_SCRIPT, names);

        // Assert
        assertTrue(names.contains("trash"), "icon set not found: " + names);
        assertEquals(List.of(), unmapped, "icons without class in base/icons.css");
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("Theming: an internal icon as icon of a component, the icon token of a component only changes its own icon")
    void iconOfComponent(Page page) {
        // Assert: drawn as icon of the button
        assertEquals("p-custom-icon p-button-icon-left p-c p-icon p-icon-trash", page.buttonIcon.getAttribute("class"));
        assertTrue(pseudoMaskImage(page.buttonIcon, "::before").startsWith("url("), "button icon not drawn");
        assertEquals(pseudoMaskImage(page.icon, "::before"), pseudoMaskImage(page.panelIcon, "::before"));

        // Act
        setApplicationStyle("internal-icon", ":root { --p-panel-close-icon: url(\"data:image/svg+xml,<svg id='" + MARKER + "'/>\"); }");

        // Assert
        assertTrue(pseudoMaskImage(page.panelIcon, "::before").contains(MARKER), "panel close icon not overridden");
        assertFalse(pseudoMaskImage(page.icon, "::before").contains(MARKER), "icon of the application changed by the panel token");
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(css = "#form\\:button .p-custom-icon")
        WebElement buttonIcon;

        @FindBy(id = "icon")
        WebElement icon;

        @FindBy(css = "#form\\:panel .p-panel-close-icon")
        WebElement panelIcon;

        @Override
        public String getLocation() {
            return "theming/theming018.xhtml";
        }
    }
}
