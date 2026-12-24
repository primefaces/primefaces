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
package org.primefaces.integrationtests.datatable;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.AbstractPrimePageTest;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.CommandButton;
import org.primefaces.selenium.component.DataTable;
import org.primefaces.selenium.component.model.datatable.HeaderCell;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("DataTable-filter")
class DataTable061Test extends AbstractPrimePageTest {

    private static final List<String> TEXT = List.of("startsWith", "notStartsWith", "endsWith", "notEndsWith",
            "contains", "notContains", "exact", "notExact", "empty", "notEmpty");
    private static final List<String> NUMERIC = List.of("equals", "notEquals", "lt", "lte", "gt", "gte", "between", "notBetween",
            "empty", "notEmpty");

    @Test
    @Order(1)
    @DisplayName("DataTable: GitHub #7427 no match mode picker without filterMatchModeOptions, with none, filter facet or filterFunction")
    void noPicker(Page page) {
        // Assert
        assertNull(cell(page.datatablePlain, "ID").getFilterMatchModeTrigger());
        assertNull(cell(page.datatablePlain, "First name").getFilterMatchModeTrigger());
        // the table default does not apply to them
        assertNull(cell(page.datatable, "Last login").getFilterMatchModeTrigger());
        assertNull(cell(page.datatable, "Facet").getFilterMatchModeTrigger());
        assertNull(cell(page.datatable, "Function").getFilterMatchModeTrigger());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(2)
    @DisplayName("DataTable: GitHub #7427 match mode options of the presets, lists and the table default")
    void options(Page page) {
        // Assert
        DataTable dataTable = page.datatable;
        assertEquals(NUMERIC, cell(dataTable, "ID").getFilterMatchModeOptions());
        assertEquals(TEXT, cell(dataTable, "First name").getFilterMatchModeOptions());
        assertEquals(List.of("contains", "startsWith", "exact"), cell(dataTable, "Last name").getFilterMatchModeOptions());
        assertEquals(NUMERIC, cell(dataTable, "Birth date").getFilterMatchModeOptions());
        assertEquals(List.of("equals", "notEquals"), cell(dataTable, "Role (EL)").getFilterMatchModeOptions());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(3)
    @DisplayName("DataTable: GitHub #7427 initial match mode is filterMatchMode if set, otherwise the first option")
    void initialMatchMode(Page page) {
        // Assert
        DataTable dataTable = page.datatable;
        assertEquals("equals", cell(dataTable, "ID").getFilterMatchMode());
        assertEquals("startsWith", cell(dataTable, "First name").getFilterMatchMode());
        assertEquals("contains", cell(dataTable, "Last name").getFilterMatchMode());
        assertEquals("gte", cell(dataTable, "Salary").getFilterMatchMode());

        WebElement trigger = cell(dataTable, "Salary").getFilterMatchModeTrigger();
        assertTrue(PrimeSelenium.hasCssClass(icon(trigger), "p-icon", "p-filter-matchmode-gte-icon", "p-datatable-filter-matchmode-icon"));
        assertEquals("false", trigger.getDomAttribute("aria-expanded"));
        assertNotNull(trigger.getDomAttribute("id"));
        assertTrue(trigger.getDomAttribute("aria-label").endsWith(": " + trigger.getDomAttribute("title")));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(4)
    @DisplayName("DataTable: GitHub #7427 filter with the picked match mode")
    void filterWithMatchMode(Page page) {
        // Arrange
        DataTable dataTable = page.datatable;

        // Act
        dataTable.filter("Salary", "2600");

        // Assert
        assertEquals(List.of("1", "4", "11", "533"), ids(dataTable));

        // Act
        dataTable.filterMatchMode("Salary", "lt");

        // Assert
        HeaderCell salary = cell(dataTable, "Salary");
        WebElement trigger = salary.getFilterMatchModeTrigger();
        assertEquals(List.of("2", "5", "6"), ids(dataTable));
        assertEquals("lt", salary.getFilterMatchMode());
        assertTrue(PrimeSelenium.hasCssClass(icon(trigger), "p-filter-matchmode-lt-icon"));
        assertFalse(PrimeSelenium.hasCssClass(icon(trigger), "p-filter-matchmode-gte-icon"));
        assertFalse(salary.getFilterMatchModeMenu().isDisplayed());
        assertEquals(trigger, PrimeSelenium.getWebDriver().switchTo().activeElement());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(5)
    @DisplayName("DataTable: GitHub #7427 match mode is kept across an AJAX update of the table")
    void keptAcrossUpdate(Page page) {
        // Arrange
        DataTable dataTable = page.datatable;
        dataTable.filter("Salary", "2600");
        dataTable.filterMatchMode("Salary", "lt");

        // Act
        page.buttonUpdate.click();

        // Assert
        HeaderCell salary = cell(dataTable, "Salary");
        assertEquals("lt", salary.getFilterMatchMode());
        assertTrue(PrimeSelenium.hasCssClass(icon(salary.getFilterMatchModeTrigger()), "p-filter-matchmode-lt-icon"));
        assertEquals("2600", salary.getColumnFilter().getDomProperty("value"));
        assertEquals(List.of("2", "5", "6"), ids(dataTable));
        // the menu of the previous rendering is removed
        String menuId = salary.getFilterMatchModeTrigger().getDomAttribute("aria-controls");
        assertEquals(1, PrimeSelenium.getWebDriver().findElements(By.id(menuId)).size());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(6)
    @DisplayName("DataTable: GitHub #7427 auto derives text/numeric/date from the value type, numeric/date need a converter")
    void auto(Page page) {
        // Assert
        DataTable dataTable = page.datatableAuto;
        assertEquals(NUMERIC, cell(dataTable, "ID").getFilterMatchModeOptions());
        assertEquals(TEXT, cell(dataTable, "First name").getFilterMatchModeOptions());
        assertNull(cell(dataTable, "Salary").getFilterMatchModeTrigger());
        assertNull(cell(dataTable, "Birth date").getFilterMatchModeTrigger());
        // enum: no preset
        assertNull(cell(dataTable, "Role").getFilterMatchModeTrigger());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(7)
    @DisplayName("DataTable: GitHub #7427 keyboard navigation of the match mode menu")
    void keyboard(Page page) {
        // Arrange
        HeaderCell salary = cell(page.datatable, "Salary");
        WebElement trigger = salary.getFilterMatchModeTrigger();
        WebElement menu = salary.getFilterMatchModeMenu();

        // Act - opens the menu on the selected match mode
        trigger.sendKeys(Keys.ARROW_DOWN);

        // Assert
        assertTrue(menu.isDisplayed());
        assertEquals("true", trigger.getDomAttribute("aria-expanded"));
        assertEquals("gte", focusedMatchMode());

        // Act
        activeElement().sendKeys(Keys.ARROW_DOWN);

        // Assert
        assertEquals("between", focusedMatchMode());

        // Act
        activeElement().sendKeys(Keys.ESCAPE);

        // Assert
        assertFalse(menu.isDisplayed());
        assertEquals("false", trigger.getDomAttribute("aria-expanded"));
        assertEquals(trigger, activeElement());
        assertEquals("gte", salary.getFilterMatchMode());

        // Act
        trigger.sendKeys(Keys.ARROW_DOWN);
        activeElement().sendKeys(Keys.ARROW_UP);
        assertEquals("gt", focusedMatchMode());
        PrimeSelenium.guardAjax(activeElement()).sendKeys(Keys.ENTER);

        // Assert
        assertFalse(menu.isDisplayed());
        assertEquals("gt", salary.getFilterMatchMode());
        assertEquals(trigger, activeElement());

        // Act
        trigger.sendKeys(Keys.ARROW_DOWN);
        activeElement().sendKeys(Keys.TAB);

        // Assert
        assertFalse(menu.isDisplayed());
        assertEquals(trigger, activeElement());
        assertEquals("menu", menu.getDomAttribute("role"));
        assertEquals("menuitemradio", menu.findElement(By.cssSelector("[data-match-mode='gt']")).getDomAttribute("role"));
        assertEquals("true", menu.findElement(By.cssSelector("[data-match-mode='gt']")).getDomAttribute("aria-checked"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(8)
    @DisplayName("DataTable: GitHub #7427 opening a menu closes the menu of another column")
    void outsideClick(Page page) {
        // Arrange
        HeaderCell salary = cell(page.datatable, "Salary");
        HeaderCell id = cell(page.datatable, "ID");

        // Act
        salary.getFilterMatchModeTrigger().click();
        id.getFilterMatchModeTrigger().click();

        // Assert
        assertFalse(salary.getFilterMatchModeMenu().isDisplayed());
        assertTrue(id.getFilterMatchModeMenu().isDisplayed());

        // Act - the open menu may cover the table, so press the mouse outside of it by script
        PrimeSelenium.executeScript("document.body.dispatchEvent(new MouseEvent('mousedown', {bubbles: true}));");

        // Assert
        assertFalse(id.getFilterMatchModeMenu().isDisplayed());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(9)
    @DisplayName("DataTable: GitHub #7427 clearFilters() resets the match modes")
    void clearFilters(Page page) {
        // Arrange
        DataTable dataTable = page.datatable;
        dataTable.filter("Salary", "2600");
        dataTable.filterMatchMode("Salary", "lt");

        // Act
        PrimeSelenium.executeScript(true, "PF('wgtTable').clearFilters();");

        // Assert
        HeaderCell salary = cell(dataTable, "Salary");
        assertEquals("gte", salary.getFilterMatchMode());
        assertTrue(PrimeSelenium.hasCssClass(icon(salary.getFilterMatchModeTrigger()), "p-filter-matchmode-gte-icon"));
        assertEquals(8, dataTable.getRows().size());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(10)
    @DisplayName("DataTable: GitHub #7427 a submitted match mode which is not an option is ignored")
    void submittedMatchModeIsValidated(Page page) {
        // Arrange
        DataTable dataTable = page.datatable;
        HeaderCell salary = cell(dataTable, "Salary");
        PrimeSelenium.executeScript("arguments[0].value = 'contains';",
                salary.getWebElement().findElement(By.className("p-datatable-filter-matchmode-input")));

        // Act
        dataTable.filter("Salary", "2600");

        // Assert - still filtered with gte
        assertEquals(List.of("1", "4", "11", "533"), ids(dataTable));
        page.buttonUpdate.click();
        assertEquals("gte", cell(dataTable, "Salary").getFilterMatchMode());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(11)
    @Tag("DataTable-mvs")
    @DisplayName("DataTable: GitHub #7427 multiViewState restores the match mode")
    void multiViewState(MultiViewStatePage page, OtherPage otherPage) {
        // Arrange
        PrimeSelenium.goTo(page);
        DataTable dataTable = page.datatable;
        dataTable.filter("Salary", "2600");
        dataTable.filterMatchMode("Salary", "gt");
        assertEquals(List.of("1", "4", "533"), ids(dataTable));

        // Act
        PrimeSelenium.goTo(otherPage);
        PrimeSelenium.goTo(page);

        // Assert
        assertEquals("gt", cell(dataTable, "Salary").getFilterMatchMode());
        assertEquals(List.of("1", "4", "533"), ids(dataTable));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(12)
    @DisplayName("DataTable: GitHub #7427 match mode picker of p:columns")
    void dynamicColumns(Page page) {
        DataTable dataTable = page.datatableSticky;
        HeaderCell lastName = cell(dataTable, "Last name");
        assertEquals(TEXT, lastName.getFilterMatchModeOptions());
        assertEquals("startsWith", lastName.getFilterMatchMode());

        dataTable.filter("Last name", "Ma");

        assertEquals(List.of("1", "6", "533"), ids(dataTable));

        dataTable.filterMatchMode("Last name", "notStartsWith");

        assertEquals("notStartsWith", cell(dataTable, "Last name").getFilterMatchMode());
        assertEquals(List.of("2", "3", "4", "5", "11"), ids(dataTable));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(13)
    @Tag("DataTable-scrolling")
    @DisplayName("DataTable: GitHub #7427 match mode picker with stickyHeader, the cloned header is not submitted")
    void stickyHeader(Page page) {
        DataTable dataTable = page.datatableSticky;
        dataTable.filter("ID", "5");
        assertEquals(List.of("5"), ids(dataTable));

        dataTable.filterMatchMode("ID", "gt");

        assertEquals(List.of("6", "11", "533"), ids(dataTable));

        dataTable.filterMatchMode("ID", "lt");

        assertEquals("lt", cell(dataTable, "ID").getFilterMatchMode());
        assertEquals(List.of("1", "2", "3", "4"), ids(dataTable));
        List<WebElement> clonedInputs = dataTable.findElements(
                By.cssSelector(".p-datatable-tablewrapper > table > thead .p-datatable-filter-matchmode-input"));
        assertEquals(3, clonedInputs.size());
        clonedInputs.forEach(input -> assertFalse(input.isEnabled()));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(14)
    @DisplayName("DataTable: GitHub #7427 between with a second input for the end of the range")
    void between(Page page) {
        // Arrange
        DataTable dataTable = page.datatable;
        HeaderCell id = cell(dataTable, "ID");
        WebElement filterTo = filterTo(id);
        assertFalse(filterTo.isDisplayed());

        // Act - without the end of the range the filter is inactive
        dataTable.filter("ID", "3");
        dataTable.filterMatchMode("ID", "between");

        // Assert
        assertTrue(filterTo.isDisplayed());
        assertEquals("Filter ID To", filterTo.getDomAttribute("aria-label"));
        assertEquals("To", filterTo.getDomAttribute("placeholder"));
        assertEquals("ID", id.getColumnFilter().getDomAttribute("placeholder"));
        // the ID column is too narrow for two values side by side: under the first input, as wide as it
        WebElement filter = id.getColumnFilter();
        assertTrue(filterTo.getLocation().getY() >= filter.getLocation().getY() + filter.getSize().getHeight());
        assertEquals(filter.getLocation().getX(), filterTo.getLocation().getX());
        assertEquals(filter.getSize().getWidth(), filterTo.getSize().getWidth());
        assertEquals(8, dataTable.getRows().size());

        // Act
        setValueAndFilter(dataTable, filterTo, "6");

        // Assert
        assertEquals(List.of("3", "4", "5", "6"), ids(dataTable));

        // Act
        dataTable.filterMatchMode("ID", "notBetween");

        // Assert
        assertEquals(List.of("1", "2", "11", "533"), ids(dataTable));

        // Act - kept across an AJAX update
        page.buttonUpdate.click();

        // Assert
        id = cell(dataTable, "ID");
        assertEquals("3", id.getColumnFilter().getDomProperty("value"));
        assertEquals("6", filterTo(id).getDomProperty("value"));
        assertEquals(List.of("1", "2", "11", "533"), ids(dataTable));

        // Act - a value which does not convert makes the filter inactive
        setValueAndFilter(dataTable, filterTo(id), "x");

        // Assert
        assertEquals(8, dataTable.getRows().size());

        // Act - another match mode hides and clears the second input
        dataTable.filterMatchMode("ID", "gt");

        // Assert
        assertFalse(filterTo(id).isDisplayed());
        assertEquals("", filterTo(id).getDomProperty("value"));
        assertEquals(List.of("4", "5", "6", "11", "533"), ids(dataTable));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(15)
    @DisplayName("DataTable: GitHub #7427 clearFilters() hides and clears the second input")
    void betweenClearFilters(Page page) {
        // Arrange
        DataTable dataTable = page.datatable;
        dataTable.filter("ID", "3");
        dataTable.filterMatchMode("ID", "between");
        setValueAndFilter(dataTable, filterTo(cell(dataTable, "ID")), "6");
        assertEquals(4, dataTable.getRows().size());

        // Act
        dataTable.clearFilters();

        // Assert
        HeaderCell id = cell(dataTable, "ID");
        assertEquals("equals", id.getFilterMatchMode());
        assertFalse(filterTo(id).isDisplayed());
        assertEquals("", filterTo(id).getDomProperty("value"));
        assertEquals(8, dataTable.getRows().size());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(16)
    @DisplayName("DataTable: GitHub #7427 toggleFilter() shows the second input only for between")
    void betweenToggleFilter(Page page) {
        // Arrange
        DataTable dataTable = page.datatable;
        HeaderCell id = cell(dataTable, "ID");

        // Act
        dataTable.filterMatchMode("ID", "between");
        PrimeSelenium.executeScript("PF('wgtTable').toggleFilter();");

        // Assert
        assertFalse(id.getColumnFilter().isDisplayed());
        assertFalse(filterTo(id).isDisplayed());

        // Act
        PrimeSelenium.executeScript("PF('wgtTable').toggleFilter();");

        // Assert
        assertTrue(id.getColumnFilter().isDisplayed());
        assertTrue(filterTo(id).isDisplayed());

        // Act - visible filters, another match mode
        dataTable.filterMatchMode("ID", "gt");
        PrimeSelenium.executeScript("PF('wgtTable').toggleFilter();");
        PrimeSelenium.executeScript("PF('wgtTable').toggleFilter();");

        // Assert - the second input is not shown with the others
        assertTrue(id.getColumnFilter().isDisplayed());
        assertFalse(filterTo(id).isDisplayed());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(17)
    @Tag("DataTable-scrolling")
    @DisplayName("DataTable: GitHub #7427 between with stickyHeader, the copy of the header follows the second input")
    void betweenStickyHeader(Page page) {
        // Arrange
        DataTable dataTable = page.datatableSticky;
        int height = clonedHeader(dataTable).getSize().getHeight();

        // Act
        dataTable.filterMatchMode("ID", "between");

        // Assert - the copy shows the second input as well, the header keeps its height
        WebElement clonedFilterTo = clonedHeader(dataTable).findElement(By.className("p-datatable-filter-to"));
        assertTrue(clonedFilterTo.isDisplayed());
        assertFalse(clonedFilterTo.isEnabled());
        assertEquals(height, clonedHeader(dataTable).getSize().getHeight());

        // Act
        dataTable.filter("ID", "3");
        setValueAndFilter(dataTable, filterTo(cell(dataTable, "ID")), "6");

        // Assert - the disabled copy is not submitted
        assertEquals(List.of("3", "4", "5", "6"), ids(dataTable));

        // Act
        dataTable.clearFilters();

        // Assert
        assertFalse(clonedHeader(dataTable).findElement(By.className("p-datatable-filter-to")).isDisplayed());
        assertEquals(height, clonedHeader(dataTable).getSize().getHeight());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(18)
    @Tag("DataTable-mvs")
    @DisplayName("DataTable: GitHub #7427 multiViewState restores both values of between")
    void betweenMultiViewState(MultiViewStatePage page, OtherPage otherPage) {
        // Arrange
        PrimeSelenium.goTo(page);
        DataTable dataTable = page.datatable;
        dataTable.filter("Salary", "2300");
        dataTable.filterMatchMode("Salary", "between");
        setValueAndFilter(dataTable, filterTo(cell(dataTable, "Salary")), "2800");
        assertEquals(List.of("2", "6", "11", "533"), ids(dataTable));

        // Act
        PrimeSelenium.goTo(otherPage);
        PrimeSelenium.goTo(page);

        // Assert
        HeaderCell salary = cell(dataTable, "Salary");
        assertEquals("between", salary.getFilterMatchMode());
        assertEquals("2300", salary.getColumnFilter().getDomProperty("value"));
        assertTrue(filterTo(salary).isDisplayed());
        assertEquals("2800", filterTo(salary).getDomProperty("value"));
        assertEquals(List.of("2", "6", "11", "533"), ids(dataTable));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(19)
    @DisplayName("DataTable: GitHub #7427 between with a DefaultLazyDataModel")
    void betweenLazyDefault(LazyPage page) {
        // Arrange
        DataTable dataTable = page.datatableDefault;
        dataTable.filter("Salary", "2300");
        dataTable.filterMatchMode("Salary", "between");

        // Act
        setValueAndFilter(dataTable, filterTo(cell(dataTable, "Salary")), "2800");

        // Assert
        assertEquals(List.of("2", "6", "11", "533"), ids(dataTable));

        // Act
        dataTable.filterMatchMode("Salary", "notBetween");

        // Assert - like the in-memory filtering of a non-lazy table, null (3) is not between
        assertEquals(List.of("1", "3", "4", "5"), ids(dataTable));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(20)
    @DisplayName("DataTable: GitHub #7427 between with a JPALazyDataModel, filtered in the database query")
    void betweenLazyJpa(LazyPage page) {
        // Arrange
        DataTable dataTable = page.datatableJpa;
        dataTable.filter("Population (M)", "140");
        dataTable.filterMatchMode("Population (M)", "between");

        // Act
        setValueAndFilter(dataTable, filterTo(cell(dataTable, "Population (M)")), "220");

        // Assert
        assertEquals(List.of("Bangladesh", "Brazil", "Russian Federation"), sorted(ids(dataTable)));

        // Act
        PrimeSelenium.executeScript("arguments[0].value = '1';", cell(dataTable, "Population (M)").getColumnFilter());
        setValueAndFilter(dataTable, filterTo(cell(dataTable, "Population (M)")), "1400");
        dataTable.filterMatchMode("Population (M)", "notBetween");

        // Assert
        assertEquals(List.of("China"), ids(dataTable));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(21)
    @DisplayName("DataTable: GitHub #7427 between with filterPosition=top, the inputs above the column title")
    void betweenFilterPositionTop(LayoutPage page) {
        // Arrange
        DataTable dataTable = page.datatableTop;
        HeaderCell id = cell(dataTable, "ID");
        int titleY = id.getColumnTitle().getLocation().getY();
        int height = dataTable.getHeader().getWebElement().getSize().getHeight();

        // Act
        dataTable.filterMatchMode("ID", "between");

        // Assert - beside each other above the title, the header keeps its height
        id = cell(dataTable, "ID");
        WebElement filter = id.getColumnFilter();
        WebElement filterTo = filterTo(id);
        assertTrue(filterTo.isDisplayed());
        assertEquals(filter.getLocation().getY(), filterTo.getLocation().getY());
        assertTrue(filter.getLocation().getX() < filterTo.getLocation().getX());
        assertTrue(filter.getLocation().getY() + filter.getSize().getHeight() <= id.getColumnTitle().getLocation().getY());
        assertEquals(titleY, id.getColumnTitle().getLocation().getY());
        assertEquals(height, dataTable.getHeader().getWebElement().getSize().getHeight());

        // Act
        dataTable.filter("ID", "3");
        setValueAndFilter(dataTable, filterTo(cell(dataTable, "ID")), "6");

        // Assert
        assertEquals(List.of("3", "4", "5", "6"), ids(dataTable));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(22)
    @DisplayName("DataTable: GitHub #7427 between in a right-to-left page, the second input on the left")
    void betweenRtl(LayoutPage page) {
        // Arrange
        DataTable dataTable = page.datatableRtl;
        int height = dataTable.getHeader().getWebElement().getSize().getHeight();

        // Act
        dataTable.filterMatchMode("ID", "between");

        // Assert
        HeaderCell id = cell(dataTable, "ID");
        WebElement filter = id.getColumnFilter();
        WebElement filterTo = filterTo(id);
        assertTrue(filterTo.isDisplayed());
        assertEquals(filter.getLocation().getY(), filterTo.getLocation().getY());
        assertTrue(filterTo.getLocation().getX() + filterTo.getSize().getWidth() <= filter.getLocation().getX());
        // both inside the cell
        WebElement th = id.getWebElement();
        assertTrue(filterTo.getLocation().getX() >= th.getLocation().getX());
        assertTrue(filter.getLocation().getX() + filter.getSize().getWidth() <= th.getLocation().getX() + th.getSize().getWidth());
        assertEquals(height, dataTable.getHeader().getWebElement().getSize().getHeight());

        // Act
        dataTable.filter("ID", "3");
        setValueAndFilter(dataTable, filterTo(cell(dataTable, "ID")), "6");

        // Assert
        assertEquals(List.of("3", "4", "5", "6"), ids(dataTable));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(23)
    @Tag("DataTable-scrolling")
    @DisplayName("DataTable: GitHub #7427 stickyHeader with resizableColumns, the copy of the header stays disabled after a resize")
    void stickyHeaderResize(LayoutPage page) {
        // Arrange
        DataTable dataTable = page.datatableResizable;
        dataTable.filterMatchMode("ID", "between");
        WebElement th = cell(dataTable, "ID").getWebElement();
        int width = th.getSize().getWidth();

        // Act
        WebElement resizer = th.findElement(By.className("p-column-resizer"));
        new Actions(PrimeSelenium.getWebDriver()).clickAndHold(resizer).moveByOffset(10, 0).moveByOffset(30, 0).release().perform();

        // Assert - resized, and the recloned copy is disabled and shows the second input
        assertTrue(cell(dataTable, "ID").getWebElement().getSize().getWidth() > width);
        List<WebElement> clonedInputs = clonedHeader(dataTable).findElements(
                By.cssSelector(".p-column-filter, .p-datatable-filter-matchmode-input, .p-datatable-filter-matchmode-trigger"));
        assertFalse(clonedInputs.isEmpty());
        clonedInputs.forEach(input -> assertFalse(input.isEnabled()));
        assertTrue(clonedHeader(dataTable).findElement(By.className("p-datatable-filter-to")).isDisplayed());

        // Act
        dataTable.filter("ID", "3");
        setValueAndFilter(dataTable, filterTo(cell(dataTable, "ID")), "6");

        // Assert
        assertEquals(List.of("3", "4", "5", "6"), ids(dataTable));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(24)
    @DisplayName("DataTable: GitHub #7427 between with a filterValue binding to a single value, which isn't synced")
    void betweenFilterValueBinding(Page page) {
        // Arrange
        DataTable dataTable = page.datatableBinding;
        dataTable.filter("Salary", "2300");
        assertEquals("2300", page.salaryFilter.getText());

        // Act
        dataTable.filterMatchMode("Salary", "between");
        setValueAndFilter(dataTable, filterTo(cell(dataTable, "Salary")), "2800");

        // Assert - filtered, the Integer binding can't take the List and isn't synced while between is picked
        assertEquals(List.of("2", "6", "11", "533"), ids(dataTable));
        assertEquals("2300", page.salaryFilter.getText());

        // Act - the binding is not read back into the filter on the next requests (#9990)
        dataTable.sort("ID");
        dataTable.sort("ID");
        page.buttonUpdateBinding.click();

        // Assert - still filtered with between, both inputs show the range
        assertEquals(List.of("533", "11", "6", "2"), ids(dataTable));
        HeaderCell salary = cell(dataTable, "Salary");
        assertEquals("between", salary.getFilterMatchMode());
        assertEquals("2300", salary.getColumnFilter().getDomProperty("value"));
        assertEquals("2800", filterTo(salary).getDomProperty("value"));
        assertEquals("2300", page.salaryFilter.getText());

        // Act
        dataTable.filterMatchMode("Salary", "gte");

        // Assert - sorted by ID descending
        assertEquals(List.of("533", "11", "6", "4", "2", "1"), ids(dataTable));
        assertEquals("2300", page.salaryFilter.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(25)
    @DisplayName("DataTable: GitHub #7427 between with a filterValue binding, an incomplete range is not shown after an update")
    void betweenFilterValueBindingIncomplete(Page page) {
        // Arrange
        DataTable dataTable = page.datatableBinding;
        List<String> all = ids(dataTable);
        dataTable.filterMatchMode("Salary", "between");
        setValueAndFilter(dataTable, filterTo(cell(dataTable, "Salary")), "2800");
        assertEquals(all, ids(dataTable));

        // Act
        page.buttonUpdateBinding.click();

        // Assert - like the first input, the "To" input shows the (empty) binding, not the submitted value
        HeaderCell salary = cell(dataTable, "Salary");
        assertEquals("between", salary.getFilterMatchMode());
        assertEquals("", salary.getColumnFilter().getDomProperty("value"));
        assertEquals("", filterTo(salary).getDomProperty("value"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(26)
    @DisplayName("DataTable: GitHub #7427 between ignores a single value the bean sets on the binding")
    void betweenFilterValueBindingSetByBean(Page page) {
        // Arrange
        DataTable dataTable = page.datatableBinding;
        List<String> all = ids(dataTable);
        dataTable.filterMatchMode("Salary", "between");
        assertEquals("", page.salaryFilter.getText());

        // Act
        page.buttonDefaultSalary.click();

        // Assert - still between, the Integer binding isn't synced while between is picked
        assertEquals("2500", page.salaryFilter.getText());
        assertEquals(all, ids(dataTable));
        HeaderCell salary = cell(dataTable, "Salary");
        assertEquals("between", salary.getFilterMatchMode());
        assertEquals("", salary.getColumnFilter().getDomProperty("value"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(27)
    @DisplayName("DataTable: GitHub #7427 between with a List binding, synced both ways, an empty List clears the filter")
    void betweenListBinding(Page page) {
        // Arrange
        DataTable dataTable = page.datatableRangeBinding;
        List<String> all = ids(dataTable);

        // Act
        setValueAndFilter(dataTable, cell(dataTable, "Salary").getColumnFilter(), "2300");
        setValueAndFilter(dataTable, filterTo(cell(dataTable, "Salary")), "2800");

        // Assert - the List is written to the binding
        assertEquals(List.of("2", "6", "11", "533"), ids(dataTable));
        assertEquals("[2300, 2800]", page.salaryRange.getText());

        // Act - the bean resets the range
        page.buttonResetRange.click();

        // Assert - the empty List is read back and clears the filter
        assertEquals("[]", page.salaryRange.getText());
        assertEquals(all, ids(dataTable));
        HeaderCell salary = cell(dataTable, "Salary");
        assertEquals("between", salary.getFilterMatchMode());
        assertEquals("", salary.getColumnFilter().getDomProperty("value"));
        assertEquals("", filterTo(salary).getDomProperty("value"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(28)
    @DisplayName("DataTable: GitHub #7427 between with a Map binding (p:columns) ignores a single value the bean puts into it")
    void betweenMapBindingSetByBean(Page page) {
        // Arrange
        DataTable dataTable = page.datatableMapBinding;
        dataTable.filterMatchMode("Salary", "between");
        setValueAndFilter(dataTable, cell(dataTable, "Salary").getColumnFilter(), "2300");
        setValueAndFilter(dataTable, filterTo(cell(dataTable, "Salary")), "2800");
        assertEquals(List.of("2", "6", "11", "533"), ids(dataTable));

        // Act - the bean puts a single value while between is picked
        page.buttonDefaultSalaryFilters.click();

        // Assert - it doesn't fit between and is not read into the filter, the range stays applied
        assertEquals(List.of("2", "6", "11", "533"), ids(dataTable));
        HeaderCell salary = cell(dataTable, "Salary");
        assertEquals("between", salary.getFilterMatchMode());
        assertEquals("2300", salary.getColumnFilter().getDomProperty("value"));
        assertEquals("2800", filterTo(salary).getDomProperty("value"));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(29)
    @DisplayName("DataTable: GitHub #7427 empty / notEmpty filter without a value, the input is disabled")
    void empty(Page page) {
        // Arrange
        DataTable dataTable = page.datatable;
        dataTable.filter("Salary", "2600");

        // Act
        dataTable.filterMatchMode("Salary", "empty");

        // Assert - only the employee without a salary, the input is cleared and disabled
        HeaderCell salary = cell(dataTable, "Salary");
        assertEquals(List.of("3"), ids(dataTable));
        assertEquals("", salary.getColumnFilter().getDomProperty("value"));
        assertFalse(salary.getColumnFilter().isEnabled());
        assertTrue(PrimeSelenium.hasCssClass(icon(salary.getFilterMatchModeTrigger()), "p-filter-matchmode-empty-icon"));

        // Act
        dataTable.filterMatchMode("Salary", "notEmpty");

        // Assert
        assertEquals(List.of("1", "2", "4", "5", "6", "11", "533"), ids(dataTable));

        // Act - kept across an update
        page.buttonUpdate.click();

        // Assert
        salary = cell(dataTable, "Salary");
        assertEquals("notEmpty", salary.getFilterMatchMode());
        assertFalse(salary.getColumnFilter().isEnabled());
        assertEquals(List.of("1", "2", "4", "5", "6", "11", "533"), ids(dataTable));

        // Act - a match mode with a value enables the input again
        dataTable.filterMatchMode("Salary", "gte");

        // Assert - no value, no filter
        salary = cell(dataTable, "Salary");
        assertTrue(salary.getColumnFilter().isEnabled());
        assertEquals(8, dataTable.getRows().size());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(30)
    @DisplayName("DataTable: GitHub #7427 clearFilters() enables the input of an empty filter again")
    void emptyClearFilters(Page page) {
        // Arrange
        DataTable dataTable = page.datatable;
        dataTable.filterMatchMode("Salary", "empty");
        assertEquals(List.of("3"), ids(dataTable));

        // Act
        PrimeSelenium.executeScript(true, "PF('wgtTable').clearFilters();");

        // Assert
        HeaderCell salary = cell(dataTable, "Salary");
        assertEquals("gte", salary.getFilterMatchMode());
        assertTrue(salary.getColumnFilter().isEnabled());
        assertEquals(8, dataTable.getRows().size());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(31)
    @DisplayName("DataTable: GitHub #7427 empty / notEmpty with a DefaultLazyDataModel")
    void emptyLazyDefault(LazyPage page) {
        // Arrange
        DataTable dataTable = page.datatableDefault;

        // Act
        dataTable.filterMatchMode("Salary", "empty");

        // Assert
        assertEquals(List.of("3"), ids(dataTable));

        // Act
        dataTable.filterMatchMode("Salary", "notEmpty");

        // Assert
        assertEquals(List.of("1", "2", "4", "5", "6", "11", "533"), ids(dataTable));
        assertNoJavascriptErrors();
    }

    @Test
    @Order(32)
    @DisplayName("DataTable: GitHub #7427 empty / notEmpty with a JPALazyDataModel, filtered in the database query")
    void emptyLazyJpa(LazyPage page) {
        // Arrange
        DataTable dataTable = page.datatableJpa;
        dataTable.filter("Population (M)", "1400");
        dataTable.filterMatchMode("Population (M)", "gte");
        assertEquals(List.of("China"), ids(dataTable));

        // Act - every country has a population
        dataTable.filterMatchMode("Population (M)", "notEmpty");

        // Assert - the value of gte is not used anymore
        assertEquals(10, dataTable.getRows().size());

        // Act
        dataTable.filterMatchMode("Population (M)", "empty");

        // Assert
        assertTrue(dataTable.getRows().stream().allMatch(row -> row.getCells().size() == 1), "only the empty message");
        assertNoJavascriptErrors();
    }

    @Test
    @Order(33)
    @DisplayName("DataTable: GitHub #7427 no empty / notEmpty for a custom LazyDataModel, which doesn't support them")
    void emptyLazyCustom(LazyPage page) {
        // Assert
        assertEquals(TEXT.subList(0, 8), cell(page.datatableCustom, "Name").getFilterMatchModeOptions());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(34)
    @DisplayName("DataTable: GitHub #7427 empty with a filterValue binding, which keeps its value")
    void emptyFilterValueBinding(Page page) {
        // Arrange
        DataTable dataTable = page.datatableBinding;
        dataTable.filter("Salary", "2300");
        assertEquals("2300", page.salaryFilter.getText());

        // Act
        dataTable.filterMatchMode("Salary", "empty");

        // Assert
        assertEquals(List.of("3"), ids(dataTable));
        assertEquals("2300", page.salaryFilter.getText());

        // Act - the binding is not read back into the filter on the next requests (#9990)
        page.buttonUpdateBinding.click();

        // Assert
        HeaderCell salary = cell(dataTable, "Salary");
        assertEquals("empty", salary.getFilterMatchMode());
        assertEquals("", salary.getColumnFilter().getDomProperty("value"));
        assertEquals(List.of("3"), ids(dataTable));
        assertEquals("2300", page.salaryFilter.getText());
        assertNoJavascriptErrors();
    }

    @Test
    @Order(35)
    @DisplayName("DataTable: GitHub #7427 empty / notEmpty with a JPALazyDataModel: blank String, nested field, collection")
    void emptyLazyJpaPredicates(LazyPage page) {
        // Arrange - see DataTable061Lazy#seedCities
        DataTable dataTable = page.datatableJpaCities;
        assertEquals(List.of("1", "2", "3", "4", "5"), sorted(ids(dataTable)));

        // Act - null, a blank and an empty String
        dataTable.filterMatchMode("Name", "empty");

        // Assert
        assertEquals(List.of("3", "4", "5"), sorted(ids(dataTable)));

        // Act
        dataTable.filterMatchMode("Name", "notEmpty");

        // Assert
        assertEquals(List.of("1", "2"), sorted(ids(dataTable)));

        // Act - a nested field: LEFT JOIN, cities without a country are empty
        dataTable.filterMatchMode("Name", "contains");
        dataTable.filterMatchMode("Country", "empty");

        // Assert
        assertEquals(List.of("4", "5"), sorted(ids(dataTable)));

        // Act
        dataTable.filterMatchMode("Country", "notEmpty");

        // Assert
        assertEquals(List.of("1", "2", "3"), sorted(ids(dataTable)));

        // Act - an @ElementCollection
        dataTable.filterMatchMode("Country", "contains");
        dataTable.filterMatchMode("Tags", "empty");

        // Assert
        assertEquals(List.of("2", "3", "5"), sorted(ids(dataTable)));

        // Act
        dataTable.filterMatchMode("Tags", "notEmpty");

        // Assert
        assertEquals(List.of("1", "4"), sorted(ids(dataTable)));
        assertNoJavascriptErrors();
    }

    private static WebElement clonedHeader(DataTable dataTable) {
        return dataTable.findElement(By.cssSelector(".p-datatable-tablewrapper > table > thead"));
    }

    private static WebElement filterTo(HeaderCell cell) {
        return cell.getWebElement().findElement(By.className("p-datatable-filter-to"));
    }

    private static void setValueAndFilter(DataTable dataTable, WebElement input, String value) {
        PrimeSelenium.executeScript("arguments[0].value = arguments[1];", input, value);
        dataTable.applyFilters();
    }

    private static HeaderCell cell(DataTable dataTable, String headerText) {
        return dataTable.getHeader().getCell(headerText).orElseThrow();
    }

    private static WebElement icon(WebElement trigger) {
        return trigger.findElement(By.className("p-icon"));
    }

    private static List<String> ids(DataTable dataTable) {
        return dataTable.getRows().stream().map(row -> row.getCell(0).getText()).collect(Collectors.toList());
    }

    private static List<String> sorted(List<String> values) {
        return values.stream().sorted().collect(Collectors.toList());
    }

    private static WebElement activeElement() {
        return PrimeSelenium.getWebDriver().switchTo().activeElement();
    }

    private static String focusedMatchMode() {
        return activeElement().getDomAttribute("data-match-mode");
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:datatable")
        DataTable datatable;

        @FindBy(id = "form:datatableAuto")
        DataTable datatableAuto;

        @FindBy(id = "form:datatablePlain")
        DataTable datatablePlain;

        @FindBy(id = "form:datatableSticky")
        DataTable datatableSticky;

        @FindBy(id = "form:datatableBinding")
        DataTable datatableBinding;

        @FindBy(id = "form:salaryFilter")
        WebElement salaryFilter;

        @FindBy(id = "form:buttonUpdateBinding")
        CommandButton buttonUpdateBinding;

        @FindBy(id = "form:buttonDefaultSalary")
        CommandButton buttonDefaultSalary;

        @FindBy(id = "form:datatableRangeBinding")
        DataTable datatableRangeBinding;

        @FindBy(id = "form:salaryRange")
        WebElement salaryRange;

        @FindBy(id = "form:buttonResetRange")
        CommandButton buttonResetRange;

        @FindBy(id = "form:datatableMapBinding")
        DataTable datatableMapBinding;

        @FindBy(id = "form:buttonDefaultSalaryFilters")
        CommandButton buttonDefaultSalaryFilters;

        @FindBy(id = "form:buttonUpdate")
        CommandButton buttonUpdate;

        @Override
        public String getLocation() {
            return "datatable/dataTable061.xhtml";
        }
    }

    public static class MultiViewStatePage extends AbstractPrimePage {
        @FindBy(id = "form:datatable")
        DataTable datatable;

        @Override
        public String getLocation() {
            return "datatable/dataTable061MultiViewState.xhtml";
        }
    }

    public static class LazyPage extends AbstractPrimePage {
        @FindBy(id = "form:datatableDefault")
        DataTable datatableDefault;

        @FindBy(id = "form:datatableJpa")
        DataTable datatableJpa;

        @FindBy(id = "form:datatableJpaCities")
        DataTable datatableJpaCities;

        @FindBy(id = "form:datatableCustom")
        DataTable datatableCustom;

        @Override
        public String getLocation() {
            return "datatable/dataTable061Lazy.xhtml";
        }
    }

    public static class LayoutPage extends AbstractPrimePage {
        @FindBy(id = "form:datatableTop")
        DataTable datatableTop;

        @FindBy(id = "form:datatableRtl")
        DataTable datatableRtl;

        @FindBy(id = "form:datatableResizable")
        DataTable datatableResizable;

        @Override
        public String getLocation() {
            return "datatable/dataTable061Layout.xhtml";
        }
    }

    public static class OtherPage extends AbstractPrimePage {
        @Override
        public String getLocation() {
            return "clientwindow/clientWindow001.xhtml";
        }
    }
}
