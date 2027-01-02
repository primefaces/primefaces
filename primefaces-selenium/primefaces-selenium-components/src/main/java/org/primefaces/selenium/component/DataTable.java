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
package org.primefaces.selenium.component;

import org.primefaces.selenium.PrimeExpectedConditions;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.base.AbstractTable;
import org.primefaces.selenium.component.model.datatable.Cell;
import org.primefaces.selenium.component.model.datatable.Row;

import java.util.List;
import java.util.stream.Collectors;

import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebElement;

/**
 * Component wrapper for the PrimeFaces {@code p:dataTable}.
 */
public abstract class DataTable extends AbstractTable<Row> {

    public List<Row> getRows() {
        return getRowsWebElement().stream()
                .filter(rowElt -> !PrimeSelenium.hasCssClass(rowElt, "p-datatable-empty-message")
                        && !PrimeSelenium.hasCssClass(rowElt, "p-expanded-row-content"))
                .map(this::toRow).collect(Collectors.toList());
    }

    private Row toRow(WebElement rowElt) {
        List<Cell> cells = rowElt.findElements(By.cssSelector("td, th[role='rowheader']")).stream()
                .map(cellElt -> new Cell(cellElt, this)).collect(Collectors.toList());
        return new Row(rowElt, cells, this);
    }

    public WebElement getExpandedRow(int index) {
        return getExpandedRows().get(index);
    }

    public List<WebElement> getExpandedRows() {
        return getRowsWebElement().stream()
                .filter(rowElt -> PrimeSelenium.hasCssClass(rowElt, "p-expanded-row-content"))
                .collect(Collectors.toList());
    }

    @Override
    public Row getRow(int index) {
        return getRows().get(index);
    }

    /**
     * Loads the next rows of a table with {@code liveScroll="true"}, without the need to scroll to its end.
     */
    public void loadLiveRows() {
        PrimeSelenium.executeScript(true, getClientComponentScript() + ".loadLiveRows();");
    }

    /**
     * Scrolls a table with {@code virtualScroll="true"} to the given row and loads it when it is not loaded yet.
     * {@link #getRow(int)} counts from the first loaded row, so use the returned row instead.
     * <p>
     * With rows of different heights this is best effort: the row may not be loaded or may be outside the visible
     * part of the table. {@code frozenColumns} is not supported.
     *
     * @param index the index of the row in all rows of the table
     * @return the row
     */
    public Row scrollToRow(int index) {
        String widget = getClientComponentScript();
        PrimeSelenium.executeScript(widget + ".scrollBody.scrollTop(arguments[0] * " + widget + ".rowHeight);"
                + widget + ".loadVirtualScrollRowsInView();", index);
        PrimeSelenium.waitAjax().until(PrimeExpectedConditions.script("return !" + widget + ".virtualScrollActive;"));
        // a nested table and frozenRows have rows with the same data-ri
        WebElement scrollTbody = PrimeSelenium.executeScript("return " + widget + ".scrollTbody.get(0);");
        return toRow(scrollTbody.findElement(By.xpath("./tr[@data-ri='" + index + "']")));
    }

    /**
     * Is the table empty, i.e. does it show the empty message instead of rows?
     *
     * @return true if the empty message is shown
     */
    public boolean isEmpty() {
        try {
            return getRowsWebElement().stream().anyMatch(rowElt -> PrimeSelenium.hasCssClass(rowElt, "p-datatable-empty-message"));
        }
        catch (StaleElementReferenceException e) {
            return false;
        }
    }
}
