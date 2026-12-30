/*
 * The MIT License
 *
 * Copyright (c) 2009-2025 PrimeTek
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
package org.primefaces.integrationtests.mindmap;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.AbstractPrimePageTest;
import org.primefaces.selenium.PrimeSelenium;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

public class Mindmap001Test extends AbstractPrimePageTest {

    private static final String SPECIAL_LABEL = "\"\\</script>";

    @Test
    @Order(1)
    @DisplayName("Mindmap: label and fill are escaped in the widget script")
    public void render(Page page) {
        // Assert
        assertNoJavascriptErrors();
        Assertions.assertEquals(Arrays.asList("Root", "A", SPECIAL_LABEL), getNodeLabels());
    }

    @Test
    @Order(2)
    @DisplayName("Mindmap: label and fill are escaped in the select response")
    public void select(Page page) {
        // Act
        PrimeSelenium.executeScript(true, "PF('mindmap').expandNode(PF('mindmap').nodes[2]);");

        // Assert
        assertNoJavascriptErrors();
        Assertions.assertEquals(SPECIAL_LABEL, getNodeLabels().get(0));
    }

    private List<String> getNodeLabels() {
        return PrimeSelenium.executeScript("return PF('mindmap').nodes.map(function(node) { return node.data('model').label; });");
    }

    public static class Page extends AbstractPrimePage {

        @Override
        public String getLocation() {
            return "mindmap/mindmap001.xhtml";
        }
    }
}
