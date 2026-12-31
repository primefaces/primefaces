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
package org.primefaces.component.api;

import org.primefaces.cdk.api.Facet;
import org.primefaces.cdk.api.Property;

import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;

public interface Pageable {

    String getClientId(FacesContext context);

    @Property(implicitDefaultValue = "i18n", description = "Text to display when there is no data to display.", skipAccessors = true)
    String getEmptyMessage();

    @Property(defaultValue = "false", description = "Enables pagination.")
    boolean isPaginator();

    @Property(defaultValue = "bottom", description = "Position of the paginator.")
    String getPaginatorPosition();

    @Property(defaultValue = "({currentPage} of {totalPages})", description = "Template of the currentPageReport UI.")
    String getCurrentPageReportTemplate();

    @Property(defaultValue = "0", description = "Number of rows to display per page. 0 means to display all data available.", skipAccessors = true)
    int getRows();

    int getRowCount();

    int getPage();

    @Property(defaultValue = "10", description = "Maximum number of page links to display.")
    int getPageLinks();

    @Property(defaultValue = "true", description = "Defines if paginator should be hidden if total data count is less than number of rows per page.")
    boolean isPaginatorAlwaysVisible();

    Object getFooter();

    Object getHeader();

    @Property(defaultValue = "{FirstPageLink} {PreviousPageLink} {PageLinks} {NextPageLink} {LastPageLink} {RowsPerPageDropdown}",
            description = "Template of the paginator.")
    String getPaginatorTemplate();

    UIComponent getFacet(String element);

    @Facet(description = "Custom content at the top left of the paginator.")
    default UIComponent getPaginatorTopLeftFacet() {
        return getFacet("paginatorTopLeft");
    }

    @Facet(description = "Custom content at the top right of the paginator.")
    default UIComponent getPaginatorTopRightFacet() {
        return getFacet("paginatorTopRight");
    }

    @Facet(description = "Custom content at the bottom left of the paginator.")
    default UIComponent getPaginatorBottomLeftFacet() {
        return getFacet("paginatorBottomLeft");
    }

    @Facet(description = "Custom content at the bottom right of the paginator.")
    default UIComponent getPaginatorBottomRightFacet() {
        return getFacet("paginatorBottomRight");
    }

    int getPageCount();

    @Property(defaultValue = "0", description = "Index of the first data to display.", skipAccessors = true)
    int getFirst();

    int getRowsToRender();

    @Property(description = "Template of the rowsPerPage dropdown.")
    String getRowsPerPageTemplate();

    /**
     * Checks whether the submitted rows per page value is offered by this component, either by its
     * <code>rowsPerPageTemplate</code> or as its current <code>rows</code>.
     *
     * @param rowsPerPage the submitted value, <code>*</code> to show all rows
     * @return <code>true</code> if the value can be applied
     */
    default boolean isRowsPerPageValid(String rowsPerPage) {
        int rows = getRows();
        if (rowsPerPage == null || Integer.toString(rows).equals(rowsPerPage)) {
            return true;
        }

        String rowsPerPageTemplate = getRowsPerPageTemplate();
        if (rowsPerPageTemplate == null) {
            return rows == 0;
        }

        for (String option : rowsPerPageTemplate.split("[,]+")) {
            String opt = option.trim();
            if (opt.equals(rowsPerPage) || (opt.startsWith("{ShowAll|") && "*".equals(rowsPerPage))) {
                return true;
            }
        }

        return false;
    }

}
