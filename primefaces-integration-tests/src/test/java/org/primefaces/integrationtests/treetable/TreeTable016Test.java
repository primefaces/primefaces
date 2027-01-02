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
package org.primefaces.integrationtests.treetable;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TreeTable016Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("TreeTable: GitHub #14132 column width is honored with a header columnGroup")
    void columnWidthWithColumnGroup(Page page) {
        // the hidden column keeps a p-hidden col, so the widths stay on their own columns when it is shown
        List<WebElement> cols = page.treeTable.findElements(By.cssSelector("table > colgroup > col"));
        assertEquals(4, cols.size());
        assertTrue(cols.get(3).getAttribute("class").contains("p-hidden"));

        // the sticky header table gets a copy of the colgroup, so it lines up with the body
        List<WebElement> stickyCols = page.treeTable.findElements(By.cssSelector(".p-treetable-sticky table > colgroup > col"));
        assertEquals(4, stickyCols.size());

        List<WebElement> leafHeaders = page.treeTable.findElements(By.cssSelector("thead > tr:nth-child(2) > th"));
        int sizeWidth = leafHeaders.get(1).getSize().getWidth();
        assertTrue(sizeWidth >= 110 && sizeWidth <= 130, "Size column must be about 120px wide, but is " + sizeWidth);

        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:treeTable")
        WebElement treeTable;

        @Override
        public String getLocation() {
            return "treetable/treeTable016.xhtml";
        }
    }
}
