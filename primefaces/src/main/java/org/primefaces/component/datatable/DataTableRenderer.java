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
package org.primefaces.component.datatable;

import org.primefaces.cdk.api.FacesRendererInfo;
import org.primefaces.component.api.DynamicColumn;
import org.primefaces.component.api.UIColumn;
import org.primefaces.component.celleditor.CellEditor;
import org.primefaces.component.column.Column;
import org.primefaces.component.columngroup.ColumnGroup;
import org.primefaces.component.columns.Columns;
import org.primefaces.component.datatable.feature.DataTableFeature;
import org.primefaces.component.datatable.feature.DataTableFeatures;
import org.primefaces.component.headerrow.HeaderRow;
import org.primefaces.component.row.Row;
import org.primefaces.component.subtable.SubTable;
import org.primefaces.component.summaryrow.SummaryRow;
import org.primefaces.event.data.PostRenderEvent;
import org.primefaces.model.ColumnMeta;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.MatchMode;
import org.primefaces.model.SortMeta;
import org.primefaces.model.SortOrder;
import org.primefaces.renderkit.DataRenderer;
import org.primefaces.util.ComponentScriptBuilder;
import org.primefaces.util.ComponentUtils;
import org.primefaces.util.Constants;
import org.primefaces.util.FacetUtils;
import org.primefaces.util.HTML;
import org.primefaces.util.LangUtils;
import org.primefaces.util.MessageFactory;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.el.ELContext;
import jakarta.el.MethodExpression;
import jakarta.el.ValueExpression;
import jakarta.faces.FacesException;
import jakarta.faces.application.ProjectStage;
import jakarta.faces.component.UIComponent;
import jakarta.faces.component.UINamingContainer;
import jakarta.faces.context.FacesContext;
import jakarta.faces.context.ResponseWriter;
import jakarta.faces.render.FacesRenderer;

@FacesRenderer(rendererType = DataTable.DEFAULT_RENDERER, componentFamily = DataTable.COMPONENT_FAMILY)
@FacesRendererInfo
public class DataTableRenderer extends DataRenderer<DataTable> {

    private static final Logger LOGGER = Logger.getLogger(DataTableRenderer.class.getName());

    @Override
    public void decode(FacesContext context, DataTable component) {
        // #10481 the rendered header row may have changed since the sortBy map was built
        component.updateHeaderRowSortMeta(context);

        for (DataTableFeature feature : DataTableFeatures.all()) {
            if (feature.shouldDecode(context, component)) {
                feature.decode(context, component);
            }
        }

        decodeBehaviors(context, component);
    }

    @Override
    public void encodeEnd(FacesContext context, DataTable component) throws IOException {
        // #10481 the rendered header row may have changed since the decode, e.g. by an action
        component.updateHeaderRowSortMeta(context);

        if (component.shouldEncodeFeature(context)) {
            for (DataTableFeature feature : DataTableFeatures.all()) {
                if (feature.shouldEncode(context, component)) {
                    feature.encode(context, this, component);
                }
            }

            if (component.isFullUpdateRequest(context)) {
                render(context, component);
            }
        }
        else {
            render(context, component);
        }

        context.getApplication().publishEvent(context, PostRenderEvent.class, component);
    }

    protected void render(FacesContext context, DataTable table) throws IOException {
        preRender(context, table);

        encodeMarkup(context, table);
        encodeScript(context, table);

        if (table.isPaginator() && table.getRows() == 0) {
            LOGGER.log(Level.WARNING, "DataTable with paginator=true should also set the rows attribute. ClientId: {0}", table.getClientId());
        }
    }

    protected void preRender(FacesContext context, DataTable component) {
        // trigger init, otherwise column state might be confused when rendering and init at the same time
        component.getSortByAsMap();
        component.getFilterByAsMap();

        if (component.isMultiViewState()) {
            component.restoreMultiViewState();
        }
        if (component.refreshFilterValuesFromBindings(context) && !component.isLazy()) {
            // drop the rows filtered with the previous filter values, see DataTable#processEvent
            component.setValue(null);
        }

        if (component.isLiveScroll()) {
            component.setScrollOffset(0);
        }

        if (!component.loadLazyDataIfEnabled()) {
            if (component.isFilteringCurrentlyActive()) {
                DataTableFeatures.filterFeature().filter(context, component);
            }

            if (component.isSortingCurrentlyActive()) {
                DataTableFeatures.sortFeature().sort(context, component);
                component.setRowIndex(-1); // why?
            }
        }

        if (component.isSelectionEnabled()) {
            DataTableFeatures.selectionFeature().decodeSelectionRowKeys(context, component);
        }

        if (component.isPaginator()) {
            component.calculateRows();
            component.calculateFirst();
        }
    }

    protected void encodeScript(FacesContext context, DataTable component) throws IOException {
        String selectionMode = component.resolveSelectionMode();
        boolean isFrozenTable = (component.getFrozenColumns() > 0);
        String componentClass = isFrozenTable ? "FrozenDataTable" : "DataTable";

        if (isFrozenTable && !component.isScrollable()) {
            throw new FacesException("Frozen columns can only be used with a table set scrollable='true'.");
        }

        ComponentScriptBuilder wb = getComponentScriptBuilder(context);
        wb.init(componentClass, component);

        //Pagination
        if (component.isPaginator()) {
            encodePaginatorConfig(context, component, wb);
        }

        //Selection
        wb.attr("selectionMode", selectionMode, null)
                .attr("selectionPageOnly", component.isSelectionPageOnly(), true)
                .attr("selectionRowMode", component.getSelectionRowMode(), "new")
                .attr("nativeElements", component.isNativeElements(), false)
                .attr("rowSelector", component.getRowSelector(), null)
                .attr("disabledTextSelection", component.isSelectionTextDisabled(), true);

        //Filtering
        if (component.isFilteringEnabled()) {
            wb.attr("filter", true)
                    .attr("filterEvent", component.getFilterEvent(), null)
                    .attr("filterDelay", component.getFilterDelay(), Integer.MAX_VALUE);
        }

        //Row expansion
        if (component.getRowExpansion() != null) {
            wb.attr("expansion", true).attr("rowExpandMode", component.getRowExpandMode());
        }

        //Scrolling
        if (component.isScrollable()) {
            wb.attr("scrollable", true)
                    .attr("liveScroll", component.isLiveScroll())
                    .attr("scrollStep", component.getScrollRows())
                    .attr("scrollLimit", component.getRowCount())
                    .attr("scrollWidth", component.getScrollWidth(), null)
                    .attr("scrollHeight", component.getScrollHeight(), null)
                    .attr("frozenColumns", component.getFrozenColumns(), 0)
                    .attr("frozenColumnsAlignment", component.getFrozenColumnsAlignment(), "left")
                    .attr("liveScrollBuffer", component.getLiveScrollBuffer())
                    .attr("virtualScroll", component.isVirtualScroll())
                    .attr("touchable", false,  true);
        }
        else {
            // only allow swipe if not scrollable
            wb.attr("touchable", ComponentUtils.isTouchable(context, component),  true);
        }

        //Resizable/Draggable Columns
        wb.attr("resizableColumns", component.isResizableColumns(), false)
                .attr("liveResize", component.isLiveResize(), false)
                .attr("draggableColumns", component.isDraggableColumns(), false)
                .attr("resizeMode", component.getResizeMode(), "fit");

        //Draggable Rows
        wb.attr("draggableRows", component.isDraggableRows(), false)
                .attr("rowDragSelector", component.getRowDragSelector(), null);

        //Editing
        if (component.isEditable()) {
            wb.attr("editable", true)
                    .attr("editMode", component.getEditMode())
                    .attr("cellSeparator", component.getCellSeparator(), null)
                    .attr("saveOnCellBlur", component.isSaveOnCellBlur(), true)
                    .attr("cellEditMode", component.getCellEditMode(), "eager")
                    .attr("editInitEvent", component.getEditInitEvent())
                    .attr("rowEditMode", component.getRowEditMode(), "eager");
        }

        //Sorting
        if (component.isSortingEnabled()) {
            wb.attr("sorting", true);

            if (component.isMultiSort()) {
                wb.attr("multiSort", true)
                        .nativeAttr("sortMetaOrder", component.getSortMetaAsString(), null);
            }

            if (component.isAllowUnsorting()) {
                wb.attr("allowUnsorting", true);
            }
        }

        if (component.isStickyHeader()) {
            wb.attr("stickyHeader", true)
                    .attr("stickyTopAt", component.getStickyTopAt(), null);
        }

        wb.attr("tabindex", component.getTabindex(), "0")
                .attr("reflow", component.isReflow(), false)
                .attr("rowHover", component.isRowHover(), false)
                .attr("clientCache", component.isClientCache(), false)
                .attr("multiViewState", component.isMultiViewState(), false)
                .attr("cellNavigation", component.isCellNavigation())
                .attr("partialUpdate", component.isPartialUpdate(), true)
                .nativeAttr("groupColumnIndexes", component.getGroupedColumnIndexes(), null)
                .callback("onRowClick", "function(row)", component.getOnRowClick());

        wb.attr("disableContextMenuIfEmpty", component.isDisableContextMenuIfEmpty());

        //Behaviors
        encodeClientBehaviors(context, component);

        wb.finish();
    }

    protected void encodeMarkup(FacesContext context, DataTable table) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        String clientId = table.getClientId(context);
        boolean scrollable = table.isScrollable();
        boolean hasPaginator = table.isPaginator();
        boolean resizable = table.isResizableColumns();
        String style = Objects.toString(table.getStyle(), Constants.EMPTY_STRING);
        String paginatorPosition = table.getPaginatorPosition();
        int frozenColumns = table.getFrozenColumns();
        boolean hasFrozenColumns = (frozenColumns != 0);
        String summary = table.getSummary();

        if (table.isReflow()) {
            style = style + ";visibility:hidden;";
        }

        //style class
        String containerClass = getStyleClassBuilder(context)
                .add(DataTable.CONTAINER_CLASS)
                .add(scrollable, DataTable.SCROLLABLE_CONTAINER_CLASS)
                .add(table.getStyleClass())
                .add(resizable, DataTable.RESIZABLE_CONTAINER_CLASS)
                .add(table.isStickyHeader(), DataTable.STICKY_HEADER_CLASS)
                .add(ComponentUtils.isRTL(context, table), DataTable.RTL_CLASS)
                .add(table.isReflow(), DataTable.REFLOW_CLASS)
                .add(hasFrozenColumns, "p-datatable-frozencolumn")
                .add(table.isStripedRows(), DataTable.STRIPED_ROWS_CLASS)
                .add(table.isShowGridlines(), DataTable.GRIDLINES_CLASS)
                .add("small".equals(table.getSize()), DataTable.SMALL_SIZE_CLASS)
                .add("large".equals(table.getSize()), DataTable.LARGE_SIZE_CLASS)
                .build();

        //aria
        if (summary != null) {
            writer.startElement("span", null);
            writer.writeAttribute("id", clientId + "_summary", null);
            writer.writeAttribute("class", "p-datatable-summary", null);
            writer.writeText(summary, null);
            writer.endElement("span");
        }

        writer.startElement("div", table);
        writer.writeAttribute("id", clientId, "id");
        writer.writeAttribute("class", containerClass, "styleClass");
        if (LangUtils.isNotBlank(style)) {
            writer.writeAttribute("style", style, "style");
        }

        if (table.isReflow()) {
            encodeSortableHeaderOnReflow(context, table);
        }

        encodeFacet(context, table, table.getHeader(), DataTable.HEADER_CLASS);

        if (hasPaginator && !"bottom".equalsIgnoreCase(paginatorPosition)) {
            encodePaginatorMarkup(context, table, "top");
        }

        if (scrollable) {
            encodeScrollableTable(context, table);
        }
        else {
            encodeRegularTable(context, table);
        }

        if (hasPaginator && !"top".equalsIgnoreCase(paginatorPosition)) {
            encodePaginatorMarkup(context, table, "bottom");
        }

        encodeFacet(context, table, table.getFooter(), DataTable.FOOTER_CLASS);

        if (table.isSelectionEnabled()) {
            encodeStateHolder(context, table, table.getClientId(context) + "_selection", table.getSelectedRowKeysAsString());
        }

        if (table.isDraggableColumns()) {
            encodeStateHolder(context, table, table.getClientId(context) + "_columnOrder", table.getOrderedColumnKeys());
        }

        if (scrollable) {
            encodeStateHolder(context, table, table.getClientId(context) + "_scrollState", table.getScrollState());
        }

        if (resizable) {
            encodeStateHolder(context, table, table.getClientId(context) + "_resizableColumnState", table.getColumnsWidthForClientSide());
        }

        if (table.getRowExpansion() != null) {
            encodeStateHolder(context, table, table.getClientId(context) + "_rowExpansionState", null);
        }

        writer.endElement("div");
    }

    protected void encodeRegularTable(FacesContext context, DataTable table) throws IOException {
        ResponseWriter writer = context.getResponseWriter();

        writer.startElement("div", null);
        writer.writeAttribute("class", DataTable.TABLE_WRAPPER_CLASS, null);

        String tableStyle = table.getTableStyle();

        if (table.isResizableColumns()) {
            String width = table.getWidth();
            if (width != null) {
                if (tableStyle != null) {
                    tableStyle = tableStyle + ";width:" + width + "px";
                }
                else {
                    tableStyle = "width:" + width + "px";
                }
            }
        }

        writer.startElement("table", null);
        writer.writeAttribute("role", "grid", null);
        if (LangUtils.isNotBlank(tableStyle)) {
            writer.writeAttribute("style", tableStyle, null);
        }
        if (LangUtils.isNotBlank(table.getTableStyleClass())) {
            writer.writeAttribute("class", table.getTableStyleClass(), null);
        }

        String summary = table.getSummary();
        String clientId = table.getClientId(context);

        if (summary != null) {
            writer.writeAttribute("summary", summary, null);
            writer.writeAttribute(HTML.ARIA_DESCRIBEDBY, clientId + "_summary", null);
        }

        encodeThead(context, table);
        encodeTbody(context, table, false);
        encodeTFoot(context, table);

        writer.endElement("table");
        writer.endElement("div");
    }

    protected void encodeScrollableTable(FacesContext context, DataTable table) throws IOException {
        String tableStyle = table.getTableStyle();
        String tableStyleClass = table.getTableStyleClass();
        int frozenColumns = table.getFrozenColumns();
        boolean hasFrozenColumns = (frozenColumns != 0);
        ResponseWriter writer = context.getResponseWriter();
        String clientId = table.getClientId(context);
        List<UIColumn> columns = table.getColumns();
        int columnsCount = columns.size();
        boolean isVirtualScroll = table.isVirtualScroll();

        if (hasFrozenColumns) {
            int lastFrozenColumn = 0;

            // #11023 account for non-rendered frozen columns
            for (int i = 0; i < columnsCount; i++) {
                UIColumn column = columns.get(i);
                if (column instanceof DynamicColumn dynamicColumn) {
                    dynamicColumn.applyModel();
                }
                if (column.isRendered()) {
                    lastFrozenColumn++;
                }

                if (lastFrozenColumn == frozenColumns) {
                    lastFrozenColumn = i + 1;
                    break;
                }
            }

            writer.startElement("table", null);
            writer.writeAttribute("class", "p-datatable-fs", null);
            writer.startElement("tbody", null);
            writer.startElement("tr", null);

            //frozen columns
            if ("right".equalsIgnoreCase(table.getFrozenColumnsAlignment())) {
                encodeScrollableArea(context, table, 0, columnsCount - lastFrozenColumn, tableStyle, tableStyleClass, isVirtualScroll, clientId);
                encodeFrozenArea(context, table, columnsCount - lastFrozenColumn, columnsCount, tableStyle, tableStyleClass, isVirtualScroll, clientId);
            }
            else {
                encodeFrozenArea(context, table, 0, lastFrozenColumn, tableStyle, tableStyleClass, isVirtualScroll, clientId);
                encodeScrollableArea(context, table, lastFrozenColumn, columnsCount, tableStyle, tableStyleClass, isVirtualScroll, clientId);
            }

            writer.endElement("tr");
            writer.endElement("tbody");
            writer.endElement("table");
        }
        else {
            encodeScrollAreaStart(context, table, DataTable.SCROLLABLE_HEADER_CLASS, DataTable.SCROLLABLE_HEADER_BOX_CLASS, tableStyle, tableStyleClass);
            encodeThead(context, table);
            encodeFrozenRows(context, table, 0, columnsCount);
            encodeScrollAreaEnd(context);

            if (isVirtualScroll) {
                encodeVirtualScrollBody(context, table, tableStyle, tableStyleClass, 0, columnsCount, null);
            }
            else {
                encodeScrollBody(context, table, tableStyle, tableStyleClass, 0, columnsCount, null);
            }

            encodeScrollAreaStart(context, table, DataTable.SCROLLABLE_FOOTER_CLASS, DataTable.SCROLLABLE_FOOTER_BOX_CLASS, tableStyle, tableStyleClass);
            encodeTFoot(context, table);
            encodeScrollAreaEnd(context);
        }
    }

    protected void encodeFrozenArea(FacesContext context, DataTable component, int columnStart, int columnEnd, String tableStyle, String tableStyleClass,
            boolean isVirtualScroll, String clientId) throws IOException {

        ResponseWriter writer = context.getResponseWriter();

        writer.startElement("td", null);
        writer.writeAttribute("class", "p-datatable-frozenlayout-left", null);
        writer.startElement("div", null);
        writer.writeAttribute("class", "p-datatable-frozen-container", null);
        encodeScrollAreaStart(context, component, DataTable.SCROLLABLE_HEADER_CLASS, DataTable.SCROLLABLE_HEADER_BOX_CLASS, tableStyle, tableStyleClass);
        encodeThead(context, component, columnStart, columnEnd, clientId + "_frozenThead", "frozenHeader");
        encodeFrozenRows(context, component, columnStart, columnEnd);
        encodeScrollAreaEnd(context);

        if (isVirtualScroll) {
            encodeVirtualScrollBody(context, component, tableStyle, tableStyleClass, columnStart, columnEnd, clientId + "_frozenTbody");
        }
        else {
            encodeScrollBody(context, component, tableStyle, tableStyleClass, columnStart, columnEnd, clientId + "_frozenTbody");
        }

        encodeScrollAreaStart(context, component, DataTable.SCROLLABLE_FOOTER_CLASS, DataTable.SCROLLABLE_FOOTER_BOX_CLASS, tableStyle, tableStyleClass);
        encodeTFoot(context, component, columnStart, columnEnd, clientId + "_frozenTfoot", "frozenFooter");
        encodeScrollAreaEnd(context);
        writer.endElement("div");
        writer.endElement("td");
    }

    protected void encodeScrollableArea(FacesContext context, DataTable component, int columnStart, int columnEnd, String tableStyle, String tableStyleClass,
            boolean isVirtualScroll, String clientId) throws IOException {

        ResponseWriter writer = context.getResponseWriter();

        writer.startElement("td", null);
        writer.writeAttribute("class", "p-datatable-frozenlayout-right", null);
        writer.startElement("div", null);
        writer.writeAttribute("class", "p-datatable-scrollable-container", null);

        encodeScrollAreaStart(context, component, DataTable.SCROLLABLE_HEADER_CLASS, DataTable.SCROLLABLE_HEADER_BOX_CLASS, tableStyle, tableStyleClass);
        encodeThead(context, component, columnStart, columnEnd, clientId + "_scrollableThead", "scrollableHeader");
        encodeFrozenRows(context, component, columnStart, columnEnd);
        encodeScrollAreaEnd(context);

        if (isVirtualScroll) {
            encodeVirtualScrollBody(context, component, tableStyle, tableStyleClass, columnStart, columnEnd, clientId + "_scrollableTbody");
        }
        else {
            encodeScrollBody(context, component, tableStyle, tableStyleClass, columnStart, columnEnd, clientId + "_scrollableTbody");
        }

        encodeScrollAreaStart(context, component, DataTable.SCROLLABLE_FOOTER_CLASS, DataTable.SCROLLABLE_FOOTER_BOX_CLASS, tableStyle, tableStyleClass);
        encodeTFoot(context, component, columnStart, columnEnd, clientId + "_scrollableTfoot", "scrollableFooter");
        encodeScrollAreaEnd(context);
        writer.endElement("div");
        writer.endElement("td");
    }

    protected void encodeScrollAreaStart(FacesContext context, DataTable component, String containerClass, String containerBoxClass,
                                         String tableStyle, String tableStyleClass) throws IOException {

        ResponseWriter writer = context.getResponseWriter();

        writer.startElement("div", null);
        writer.writeAttribute("class", containerClass, null);

        writer.startElement("div", null);
        writer.writeAttribute("class", containerBoxClass, null);

        writer.startElement("table", null);
        writer.writeAttribute("role", "grid", null);
        if (LangUtils.isNotBlank(tableStyle)) {
            writer.writeAttribute("style", tableStyle, null);
        }
        if (LangUtils.isNotBlank(tableStyleClass)) {
            writer.writeAttribute("class", tableStyleClass, null);
        }
    }

    protected void encodeScrollAreaEnd(FacesContext context) throws IOException {
        ResponseWriter writer = context.getResponseWriter();

        writer.endElement("table");
        writer.endElement("div");
        writer.endElement("div");
    }

    protected void encodeScrollBody(FacesContext context, DataTable table, String tableStyle, String tableStyleClass, int columnStart,
                                    int columnEnd, String tbodyId) throws IOException {

        ResponseWriter writer = context.getResponseWriter();
        String scrollHeight = table.getScrollHeight();

        writer.startElement("div", null);
        writer.writeAttribute("class", DataTable.SCROLLABLE_BODY_CLASS, null);
        writer.writeAttribute("tabindex", "-1", null);
        if (LangUtils.isNotBlank(scrollHeight)) {
            if (!endsWithLengthUnit(scrollHeight)) {
                scrollHeight = scrollHeight + "px";
            }
            // % handle specially in the JS code
            if (scrollHeight.indexOf('%') == -1) {
                writer.writeAttribute("style", "max-height:" + scrollHeight, null);
            }
        }
        writer.startElement("table", null);
        writer.writeAttribute("role", "grid", null);

        if (LangUtils.isNotBlank(tableStyle)) {
            writer.writeAttribute("style", tableStyle, null);
        }
        if (LangUtils.isNotBlank(tableStyleClass)) {
            writer.writeAttribute("class", tableStyleClass, null);
        }

        encodeTbody(context, table, false, columnStart, columnEnd, tbodyId);

        writer.endElement("table");
        writer.endElement("div");
    }

    protected void encodeVirtualScrollBody(FacesContext context, DataTable table, String tableStyle, String tableStyleClass, int columnStart,
                                           int columnEnd, String tbodyId) throws IOException {

        ResponseWriter writer = context.getResponseWriter();
        String scrollHeight = table.getScrollHeight();
        tableStyleClass = (tableStyleClass == null) ? DataTable.VIRTUALSCROLL_TABLE_CLASS : tableStyleClass + " " + DataTable.VIRTUALSCROLL_TABLE_CLASS;

        writer.startElement("div", null);
        writer.writeAttribute("class", DataTable.SCROLLABLE_BODY_CLASS, null);
        writer.writeAttribute("tabindex", "-1", null);
        if (scrollHeight != null && scrollHeight.indexOf('%') == -1) {
            writer.writeAttribute("style", "max-height:" + scrollHeight + "px", null);
        }

        writer.startElement("div", null);
        writer.writeAttribute("class", DataTable.VIRTUALSCROLL_WRAPPER_CLASS, null);

        writer.startElement("table", null);
        writer.writeAttribute("role", "grid", null);
        if (LangUtils.isNotBlank(tableStyleClass)) {
            writer.writeAttribute("class", tableStyleClass, null);
        }
        if (LangUtils.isNotBlank(tableStyle)) {
            writer.writeAttribute("style", tableStyle, null);
        }

        encodeTbody(context, table, false, columnStart, columnEnd, tbodyId);

        writer.endElement("table");
        writer.endElement("div");

        writer.endElement("div");
    }

    public void encodeColumnHeader(FacesContext context, DataTable table, UIColumn column) throws IOException {
        if (!column.isRendered()) {
            return;
        }

        // empty unless resizable/toggleable/reorderable columns are used; isEmpty() skips the getColumnKey() argument
        Map<String, ColumnMeta> columnMetaMap = table.getColumnMeta();
        ColumnMeta columnMeta = columnMetaMap.isEmpty() ? null : columnMetaMap.get(column.getColumnKey());

        ResponseWriter writer = context.getResponseWriter();
        String clientId = column.getContainerClientId(context);

        boolean sortable = table.isColumnSortable(context, column);
        boolean filterable = table.isColumnFilterable(context, column);
        boolean isGroupedColumn = column.isGroupRow();
        boolean selectionBox = column.isSelectionBox();
        SortMeta sortMeta = null;
        boolean resizable = table.isResizableColumns() && column.isResizable();
        boolean draggable = table.isDraggableColumns() && column.isDraggable();
        int responsivePriority = column.getResponsivePriority();

        boolean columnVisible = column.isVisible();
        if (columnMeta != null && columnMeta.getVisible() != null) {
            columnVisible = columnMeta.getVisible();
        }

        String columnClass = getStyleClassBuilder(context)
                .add(DataTable.COLUMN_HEADER_CLASS)
                .add(sortable, DataTable.SORTABLE_COLUMN_CLASS)
                .add(filterable, DataTable.FILTER_COLUMN_CLASS)
                .add(selectionBox, DataTable.SELECTION_COLUMN_CLASS)
                .add(isGroupedColumn, DataTable.GROUPED_COLUMN_CLASS)
                .add(resizable,  DataTable.RESIZABLE_COLUMN_CLASS)
                .add(draggable, DataTable.DRAGGABLE_COLUMN_CLASS)
                .add(!column.isToggleable(), DataTable.STATIC_COLUMN_CLASS)
                .add(!columnVisible, DataTable.HIDDEN_COLUMN_CLASS)
                .add(column.getStyleClass())
                .add(responsivePriority > 0, "p-column-p-", responsivePriority)
                .build();

        if (sortable) {
            sortMeta = table.getSortByAsMap().get(column.getColumnKey());
            if (sortMeta.isActive()) {
                columnClass += " p-state-active";
            }
        }

        String style = resolveColumnStyle(columnMeta, column);
        String ariaHeaderLabel = resolveColumnAriaHeaderText(context, column);
        UIComponent component = (column instanceof UIComponent uic) ? uic : null;

        writer.startElement("th", component);
        writer.writeAttribute("id", clientId, null);
        writer.writeAttribute("class", columnClass, null);
        writer.writeAttribute("scope", "col", null);
        if (LangUtils.isNotBlank(ariaHeaderLabel)) {
            writer.writeAttribute(HTML.ARIA_LABEL, ariaHeaderLabel, null);
        }
        if (component != null) {
            renderDynamicPassThruAttributes(context, component);
        }
        if (style != null) {
            writer.writeAttribute("style", style, null);
        }
        if (column.getRowspan() != 1) {
            writer.writeAttribute("rowspan", column.getRowspan(), null);
        }
        if (column.getColspan() != 1) {
            writer.writeAttribute("colspan", column.getColspan(), null);
        }

        if (filterable) {
            String filterPosition = column.getFilterPosition();

            if ("bottom".equals(filterPosition)) {
                encodeColumnHeaderContent(context, table, column, sortMeta);
                encodeFilterMatchModePicker(context, table, column);
                encodeFilter(context, table, column);
            }
            else if ("top".equals(filterPosition)) {
                encodeFilter(context, table, column);
                encodeColumnHeaderContent(context, table, column, sortMeta);
                encodeFilterMatchModePicker(context, table, column);
            }
            else {
                throw new FacesException(filterPosition + " is an invalid option for filterPosition, valid values are 'bottom' or 'top'.");
            }
        }
        else {
            encodeColumnHeaderContent(context, table, column, sortMeta);
        }

        if (selectionBox && "multiple".equalsIgnoreCase(table.getSelectionMode()) && table.isShowSelectAll()) {
            encodeCheckbox(context, table, table.isSelectAll(), false, HTML.CHECKBOX_ALL_CLASS, true);
        }

        writer.endElement("th");
    }

    protected String resolveColumnStyle(ColumnMeta columnMeta, UIColumn column) {
        String style = column.getStyle();
        String width = column.getWidth();

        if (columnMeta != null && columnMeta.getWidth() != null) {
            width = columnMeta.getWidth();
        }

        if (width != null) {
            String unit = endsWithLengthUnit(width) ? Constants.EMPTY_STRING : "px";
            if (style != null) {
                style = style + ";width:" + width + unit;
            }
            else {
                style = "width:" + width + unit;
            }
        }

        return style;
    }

    protected String resolveDefaultSortIcon(SortMeta sortMeta) {
        SortOrder sortOrder = sortMeta.getOrder();
        String sortIcon = DataTable.SORTABLE_COLUMN_ICON_CLASS;
        if (sortOrder.isAscending()) {
            sortIcon = DataTable.SORTABLE_COLUMN_ASCENDING_ICON_CLASS;
        }
        else if (sortOrder.isDescending()) {
            sortIcon = DataTable.SORTABLE_COLUMN_DESCENDING_ICON_CLASS;
        }

        return sortIcon;
    }

    protected void encodeColumnHeaderContent(FacesContext context, DataTable component, UIColumn column,
                SortMeta sortMeta) throws IOException {
        ResponseWriter writer = context.getResponseWriter();

        UIComponent headerFacet = column.getHeaderFacet();
        String headerText = resolveColumnHeaderText(context, column);
        String titleStyleClass = getStyleClassBuilder(context)
                .add(DataTable.COLUMN_TITLE_CLASS)
                .add(isColumnAriaHeaderTextDefined(context, column), "p-hidden-accessible")
                .build();

        writer.startElement("span", null);
        writer.writeAttribute("class", titleStyleClass, null);

        if (FacetUtils.shouldRenderFacet(headerFacet, component.isRenderEmptyFacets())) {
            headerFacet.encodeAll(context);
        }
        else if (headerText != null) {
            String title = column.getTitle();
            if (LangUtils.isNotBlank(title)) {
                writer.writeAttribute("title", title, null);
            }
            if (component.isEscapeText()) {
                writer.writeText(headerText, "headerText");
            }
            else {
                writer.write(headerText);
            }
        }

        writer.endElement("span");

        if (sortMeta != null) {
            String sortIcon = resolveDefaultSortIcon(sortMeta);
            if (sortIcon != null) {
                writer.startElement("span", null);
                writer.writeAttribute("class", sortIcon, null);
                writer.endElement("span");

                if (component.isMultiSort()) {
                    writer.startElement("span", null);
                    writer.writeAttribute("class", DataTable.SORTABLE_PRIORITY_CLASS, null);
                    writer.endElement("span");
                }
            }
        }
    }

    protected void encodeFilterMatchModePicker(FacesContext context, DataTable component, UIColumn column) throws IOException {
        FilterMeta filterMeta = component.getFilterByAsMap().get(column.getColumnKey());
        if (component.isGlobalFilterOnly() || filterMeta == null || filterMeta.getMatchModeOptions().isEmpty()) {
            return;
        }
        // the options are resolved once, the filter facet may be rendered by now
        if (FacetUtils.shouldRenderFacet(column.getFilterFacet(), component.isRenderEmptyFacets())) {
            return;
        }

        ResponseWriter writer = context.getResponseWriter();
        String separator = String.valueOf(UINamingContainer.getSeparatorChar(context));
        String inputId = column.getContainerClientId(context) + separator + "filterMatchMode";
        String menuId = inputId + "_menu";
        List<MatchMode> options = filterMeta.getMatchModeOptions();
        MatchMode selected = filterMeta.getMatchMode();
        String label = MessageFactory.getMessage(context, "primefaces.datatable.FILTER_MATCH_MODE");
        String selectedLabel = getMatchModeLabel(context, selected);

        writer.startElement("input", null);
        writer.writeAttribute("type", "hidden", null);
        writer.writeAttribute("id", inputId, null);
        writer.writeAttribute("name", inputId, null);
        writer.writeAttribute("class", DataTable.FILTER_MATCH_MODE_INPUT_CLASS, null);
        writer.writeAttribute("value", selected.operator(), null);
        // the initial match mode, restored by clearFilters()
        writer.writeAttribute("data-default", component.getInitialFilterMatchMode(column).operator(), null);
        writer.endElement("input");

        writer.startElement("button", null);
        writer.writeAttribute("type", "button", null);
        writer.writeAttribute("id", inputId + "_trigger", null);
        writer.writeAttribute("class", DataTable.FILTER_MATCH_MODE_TRIGGER_CLASS, null);
        writer.writeAttribute(HTML.ARIA_LABEL, label + ": " + selectedLabel, null);
        writer.writeAttribute("title", selectedLabel, null);
        writer.writeAttribute(HTML.ARIA_HASPOPUP, "menu", null);
        writer.writeAttribute(HTML.ARIA_EXPANDED, "false", null);
        writer.writeAttribute(HTML.ARIA_CONTROLS, menuId, null);
        if (component.getScrollWidth() != null) {
            writer.writeAttribute("tabindex", "-1", null);
        }
        encodeMatchModeIcon(writer, selected);
        writer.endElement("button");

        writer.startElement("ul", null);
        writer.writeAttribute("id", menuId, null);
        writer.writeAttribute("class", DataTable.FILTER_MATCH_MODE_MENU_CLASS, null);
        writer.writeAttribute("role", "menu", null);
        writer.writeAttribute(HTML.ARIA_LABEL, label, null);
        for (MatchMode option : options) {
            boolean active = option == selected;
            writer.startElement("li", null);
            writer.writeAttribute("class", DataTable.FILTER_MATCH_MODE_OPTION_CLASS + (active ? " p-state-active" : ""), null);
            writer.writeAttribute("role", "menuitemradio", null);
            writer.writeAttribute(HTML.ARIA_CHECKED, String.valueOf(active), null);
            writer.writeAttribute("tabindex", "-1", null);
            writer.writeAttribute("data-match-mode", option.operator(), null);
            encodeMatchModeIcon(writer, option);
            writer.startElement("span", null);
            writer.writeAttribute("class", DataTable.FILTER_MATCH_MODE_LABEL_CLASS, null);
            writer.writeText(getMatchModeLabel(context, option), null);
            writer.endElement("span");
            writer.endElement("li");
        }
        writer.endElement("ul");
    }

    protected void encodeMatchModeIcon(ResponseWriter writer, MatchMode matchMode) throws IOException {
        writer.startElement("span", null);
        writer.writeAttribute("class", "p-icon " + resolveFilterMatchModeIcon(matchMode) + " " + DataTable.FILTER_MATCH_MODE_ICON_CLASS, null);
        writer.writeAttribute(HTML.ARIA_HIDDEN, "true", null);
        writer.endElement("span");
    }

    protected String getMatchModeLabel(FacesContext context, MatchMode matchMode) {
        return MessageFactory.getMessage(context, "primefaces.datatable.filterMatchMode." + matchMode.name());
    }

    protected void encodeFilter(FacesContext context, DataTable component, UIColumn column) throws IOException {
        if (component.isGlobalFilterOnly()) {
            return;
        }

        ResponseWriter writer = context.getResponseWriter();
        UIComponent filterFacet = column.getFilterFacet();

        if (!FacetUtils.shouldRenderFacet(filterFacet, component.isRenderEmptyFacets())) {
            encodeDefaultFilter(context, component, column, writer);
        }
        else {
            Object filterValue = component.getFilterValue(column);
            column.setFilterValueToValueHolder(context, filterValue);

            writer.startElement("div", null);
            writer.writeAttribute("class", DataTable.COLUMN_CUSTOM_FILTER_CLASS, null);
            filterFacet.encodeAll(context);
            writer.endElement("div");
        }
    }

    protected void encodeDefaultFilter(FacesContext context, DataTable component, UIColumn column,
            ResponseWriter writer) throws IOException {
        String separator = String.valueOf(UINamingContainer.getSeparatorChar(context));
        boolean disableTabbing = component.getScrollWidth() != null;
        String filterId = column.getContainerClientId(context) + separator + "filter";
        String filterStyleClass = column.getFilterStyleClass();

        FilterMeta filterMeta = component.getFilterByAsMap().get(column.getColumnKey());
        if (filterMeta != null && filterMeta.getFilterType() != null) {
            // the typed value: FilterMeta converts every value it gets (request, filterValue attribute / binding, filterBy)
            Object typedValue = component.isReset() ? null : filterMeta.getFilterValue();
            encodeTypedFilter(context, column, writer, disableTabbing, filterId, filterStyleClass, filterMeta.getFilterType(), typedValue);
            return;
        }

        Object filterValue = findFilterValueForColumn(context, component, column, filterId);

        // match mode picker with between: the two values of the List in two inputs
        List<MatchMode> options = filterMeta == null ? Collections.emptyList() : filterMeta.getMatchModeOptions();
        boolean range = options.stream().anyMatch(MatchMode::isRange);
        Object filterValueTo = null;
        // empty / notEmpty: the input is empty and disabled (not submitted)
        boolean valueless = !options.isEmpty() && !filterMeta.getMatchMode().requiresValue();
        if (valueless) {
            filterValue = Constants.EMPTY_STRING;
        }
        else if (!options.isEmpty() && filterValue instanceof List<?> values) {
            if (filterMeta.getMatchMode().isRange()) {
                // e.g. an empty List from the filterValue binding: both inputs empty
                boolean complete = values.size() == 2;
                filterValue = complete ? formatFilterValue(context, column, values.get(0)) : Constants.EMPTY_STRING;
                filterValueTo = complete ? formatFilterValue(context, column, values.get(1)) : Constants.EMPTY_STRING;
            }
        }

        // both inputs of a range in a wrapper, which lays them out side by side
        if (range) {
            writer.startElement("div", null);
            writer.writeAttribute("class", DataTable.FILTER_RANGE_CLASS, null);
        }

        if (valueless) {
            encodeFilterInput(column, writer, disableTabbing, filterId, filterStyleClass, filterValue, true);
        }
        else {
            encodeFilterInput(column, writer, disableTabbing, filterId, filterStyleClass, filterValue);
        }

        if (range) {
            boolean hidden = !filterMeta.getMatchMode().isRange();
            // like the first input in findFilterValueForColumn: the submitted value only without a writable binding (#9990)
            if (filterValueTo == null && !component.isReset() && !hidden && !isFilterValueBindingWritable(context, column)) {
                filterValueTo = context.getExternalContext().getRequestParameterMap().get(filterId + "_to");
            }
            encodeFilterValueToInput(context, column, writer, disableTabbing, filterId + "_to", hidden, filterValueTo);
            writer.endElement("div");
        }
    }

    /**
     * Encodes the second input of a {@code between} / {@code notBetween} filter (end of the range), hidden while another match
     * mode is picked.
     */
    protected void encodeFilterValueToInput(FacesContext context, UIColumn column, ResponseWriter writer, boolean disableTabbing,
            String filterId, boolean hidden, Object filterValue) throws IOException {
        String styleClass = DataTable.COLUMN_INPUT_FILTER_CLASS + " " + DataTable.FILTER_VALUE_TO_CLASS + (hidden ? " p-hidden" : "");
        if (column.getFilterStyleClass() != null) {
            styleClass += " " + column.getFilterStyleClass();
        }

        writer.startElement("input", null);
        writer.writeAttribute("id", filterId, null);
        writer.writeAttribute("name", filterId, null);
        writer.writeAttribute("type", "search", null);
        writer.writeAttribute("class", styleClass, null);
        writer.writeAttribute("value", filterValue == null ? Constants.EMPTY_STRING : filterValue, null);
        writer.writeAttribute("autocomplete", "off", null);
        // "To" as title and placeholder, the column's filterPlaceholder stays on the first input
        String to = MessageFactory.getMessage(context, "primefaces.datatable.FILTER_VALUE_TO");
        writer.writeAttribute("title", to, null);
        writer.writeAttribute("placeholder", to, null);
        if (disableTabbing) {
            writer.writeAttribute("tabindex", "-1", null);
        }
        if (column.getFilterStyle() != null) {
            writer.writeAttribute("style", column.getFilterStyle(), null);
        }
        if (column.getFilterMaxLength() != Integer.MAX_VALUE) {
            writer.writeAttribute("maxlength", column.getFilterMaxLength(), null);
        }
        writer.endElement("input");
    }

    /**
     * Encodes the typed default filter of a column (#13119): a select with all / yes / no for {@link Boolean}, with all and
     * the constants for an {@link Enum}, a native date input for {@link LocalDate}. The client binds them like any non-text
     * filter, it filters on change.
     */
    protected void encodeTypedFilter(FacesContext context, UIColumn column, ResponseWriter writer, boolean disableTabbing,
            String filterId, String filterStyleClass, Class<?> filterType, Object filterValue) throws IOException {
        UIComponent columnComponent = column.asUIComponent();
        Object converter = column.getConverter();
        String styleClass = filterStyleClass == null
                ? DataTable.COLUMN_NATIVE_FILTER_CLASS
                : DataTable.COLUMN_NATIVE_FILTER_CLASS + " " + filterStyleClass;

        boolean date = filterType == LocalDate.class;
        writer.startElement(date ? "input" : "select", null);
        writer.writeAttribute("id", filterId, null);
        writer.writeAttribute("name", filterId, null);
        writer.writeAttribute("class", styleClass, null);
        if (disableTabbing) {
            writer.writeAttribute("tabindex", "-1", null);
        }
        if (column.getFilterStyle() != null) {
            writer.writeAttribute("style", column.getFilterStyle(), null);
        }

        if (date) {
            // the browser shows the date in the user's locale and submits yyyy-MM-dd: never the column's converter
            writer.writeAttribute("type", "date", null);
            writer.writeAttribute("value", filterValue == null ? Constants.EMPTY_STRING : filterValue.toString(), null);
            writer.endElement("input");
            return;
        }

        // the value of an option is the value converted by the column's converter, or by the converter of the type
        String selected = ComponentUtils.getConvertedAsString(context, columnComponent, converter, filterValue);
        encodeTypedFilterOption(writer, Constants.EMPTY_STRING,
                MessageFactory.getMessage(context, "primefaces.datatable.FILTER_ALL"), selected);
        Object[] values = filterType == Boolean.class ? new Object[] {Boolean.TRUE, Boolean.FALSE} : filterType.getEnumConstants();
        for (Object value : values) {
            String optionValue = ComponentUtils.getConvertedAsString(context, columnComponent, converter, value);
            encodeTypedFilterOption(writer, optionValue, getFieldValueLabel(context, column, value, optionValue), selected);
        }
        writer.endElement("select");
    }

    private void encodeTypedFilterOption(ResponseWriter writer, String value, String label, String selected) throws IOException {
        writer.startElement("option", null);
        writer.writeAttribute("value", value, null);
        if (Objects.equals(value, selected) || value.isEmpty() && LangUtils.isEmpty(selected)) {
            writer.writeAttribute("selected", "selected", null);
        }
        writer.writeText(label, null);
        writer.endElement("option");
    }

    /**
     * The text of a field value in a cell and in the options of the typed default filter: yes / no for a {@link Boolean}
     * without converter (#13119), otherwise the converted value.
     */
    protected String getFieldValueLabel(FacesContext context, UIColumn column, Object value, String convertedValue) {
        if (value instanceof Boolean bool && column.getConverter() == null) {
            return MessageFactory.getMessage(context, bool ? "primefaces.datatable.BOOLEAN_TRUE" : "primefaces.datatable.BOOLEAN_FALSE");
        }
        return convertedValue;
    }

    protected void encodeFilterInput(UIColumn column, ResponseWriter writer, boolean disableTabbing,
        String filterId, String filterStyleClass, Object filterValue) throws IOException {
        encodeFilterInput(column, writer, disableTabbing, filterId, filterStyleClass, filterValue, false);
    }

    /**
     * Encodes the filter input of a column, disabled while a match mode without a value (e.g. {@code empty}) is picked.
     */
    protected void encodeFilterInput(UIColumn column, ResponseWriter writer, boolean disableTabbing,
        String filterId, String filterStyleClass, Object filterValue, boolean disabled) throws IOException {

        filterStyleClass = filterStyleClass == null
                           ? DataTable.COLUMN_INPUT_FILTER_CLASS
                           : DataTable.COLUMN_INPUT_FILTER_CLASS + " " + filterStyleClass;
        if (disabled) {
            filterStyleClass += " p-state-disabled";
        }

        writer.startElement("input", null);
        writer.writeAttribute("id", filterId, null);
        writer.writeAttribute("name", filterId, null);
        writer.writeAttribute("type", "search", null);
        writer.writeAttribute("class", filterStyleClass, null);
        writer.writeAttribute("value", filterValue, null);
        writer.writeAttribute("autocomplete", "off", null);

        if (disableTabbing) {
            writer.writeAttribute("tabindex", "-1", null);
        }

        if (column.getFilterStyle() != null) {
            writer.writeAttribute("style", column.getFilterStyle(), null);
        }

        if (column.getFilterMaxLength() != Integer.MAX_VALUE) {
            writer.writeAttribute("maxlength", column.getFilterMaxLength(), null);
        }

        if (LangUtils.isNotBlank(column.getFilterPlaceholder())) {
            writer.writeAttribute("placeholder", column.getFilterPlaceholder(), null);
        }

        if (disabled) {
            writer.writeAttribute("disabled", "disabled", null);
        }

        writer.endElement("input");
    }

    private static boolean isFilterValueBindingWritable(FacesContext context, UIColumn column) {
        ValueExpression filterValueVE = column.getValueExpression(Column.PropertyKeys.filterValue.toString());
        return filterValueVE != null && !filterValueVE.isReadOnly(context.getELContext());
    }

    protected Object findFilterValueForColumn(FacesContext context, DataTable component,
        UIColumn column, String filterId) {

        Object filterValue;
        if (component.isReset()) {
            filterValue = Constants.EMPTY_STRING;
        }
        else {
            filterValue = component.getFilterValue(column);
            if (filterValue == null) {
                Map<String, String> params = context.getExternalContext().getRequestParameterMap();
                if (isFilterValueBindingWritable(context, column)) {
                    // #9990 the binding is the source of truth, not a submitted value of a previous filter
                    filterValue = Constants.EMPTY_STRING;
                }
                else if (params.containsKey(filterId)) {
                    filterValue = params.get(filterId);
                }
                else {
                    Object columnFilterValue = column.getFilterValue();
                    filterValue = (columnFilterValue == null) ? Constants.EMPTY_STRING : columnFilterValue.toString();
                }
            }
            else {
                filterValue = formatFilterValue(context, column, filterValue);
            }
        }
        return filterValue;
    }

    public void encodeColumnFooter(FacesContext context, DataTable table, UIColumn column) throws IOException {
        if (!column.isRendered()) {
            return;
        }

        // empty unless resizable/toggleable/reorderable columns are used; isEmpty() skips the getColumnKey() argument
        Map<String, ColumnMeta> columnMetaMap = table.getColumnMeta();
        ColumnMeta columnMeta = columnMetaMap.isEmpty() ? null : columnMetaMap.get(column.getColumnKey());

        ResponseWriter writer = context.getResponseWriter();

        int responsivePriority = column.getResponsivePriority();
        String style = resolveColumnStyle(columnMeta, column);

        boolean columnVisible = column.isVisible();
        if (columnMeta != null && columnMeta.getVisible() != null) {
            columnVisible = columnMeta.getVisible();
        }

        String styleClass = getStyleClassBuilder(context)
                .add(DataTable.COLUMN_FOOTER_CLASS)
                .add(column.getStyleClass())
                .add(!columnVisible, DataTable.HIDDEN_COLUMN_CLASS)
                .add(responsivePriority > 0, "p-column-p-", responsivePriority)
                .build();

        writer.startElement("td", null);
        if (LangUtils.isNotBlank(styleClass)) {
            writer.writeAttribute("class", styleClass, null);
        }
        if (LangUtils.isNotBlank(style)) {
            writer.writeAttribute("style", style, null);
        }
        if (column.getRowspan() != 1) {
            writer.writeAttribute("rowspan", column.getRowspan(), null);
        }
        if (column.getColspan() != 1) {
            writer.writeAttribute("colspan", column.getColspan(), null);
        }

        //Footer content
        UIComponent facet = column.getFooterFacet();
        String text = column.getFooterText();
        if (FacetUtils.shouldRenderFacet(facet, table.isRenderEmptyFacets())) {
            facet.encodeAll(context);
        }
        else if (text != null) {
            if (table.isEscapeText()) {
                writer.writeText(text, "footerText");
            }
            else {
                writer.write(text);
            }
        }

        writer.endElement("td");
    }

    protected void encodeThead(FacesContext context, DataTable table) throws IOException {
        encodeThead(context, table, 0, table.getColumns().size(), null, null);
    }

    protected void encodeThead(FacesContext context, DataTable table, int columnStart, int columnEnd, String theadId,
                               String columnGroupType) throws IOException {

        ResponseWriter writer = context.getResponseWriter();
        List<UIColumn> columns = table.getColumns();
        String theadClientId = (theadId == null) ? table.getClientId(context) + "_head" : theadId;
        String colGroupType = (columnGroupType == null) ? "header" : columnGroupType;
        ColumnGroup group = table.getColumnGroup(colGroupType);
        warnIgnoredColumnGroup(context, table, colGroupType, "frozenHeader", "scrollableHeader", "header");

        writer.startElement("thead", null);
        writer.writeAttribute("id", theadClientId, null);

        if (group != null && group.isRendered()) {
            context.getAttributes().put(Constants.HELPER_RENDERER, "columnGroup");

            for (UIComponent child : group.getChildren()) {
                if (child.isRendered()) {
                    if (child instanceof Row headerRow) {
                        String rowClass = headerRow.getStyleClass();
                        String rowStyle = headerRow.getStyle();

                        writer.startElement("tr", null);
                        if (rowClass != null) {
                            writer.writeAttribute("class", rowClass, null);
                        }
                        if (rowStyle != null) {
                            writer.writeAttribute("style", rowStyle, null);
                        }

                        for (UIComponent headerRowChild : headerRow.getChildren()) {
                            if (headerRowChild instanceof Column column) {
                                if (headerRowChild.isRendered()) {
                                    encodeColumnHeader(context, table, column);
                                }
                            }
                            else if (headerRowChild instanceof Columns columns1) {
                                List<DynamicColumn> dynamicColumns = columns1.getDynamicColumns();
                                for (DynamicColumn dynaColumn : dynamicColumns) {
                                    dynaColumn.applyModel();
                                    if (dynaColumn.isRendered()) {
                                        encodeColumnHeader(context, table, dynaColumn);
                                    }
                                }
                            }
                            else if (headerRowChild.isRendered()) {
                                headerRowChild.encodeAll(context);
                            }
                        }

                        writer.endElement("tr");
                    }
                    else {
                        child.encodeAll(context);
                    }
                }
            }

            context.getAttributes().remove(Constants.HELPER_RENDERER);
        }
        else {
            writer.startElement("tr", null);

            for (int i = columnStart; i < columnEnd; i++) {
                UIColumn column = columns.get(i);
                if (column instanceof DynamicColumn dynamicColumn) {
                    dynamicColumn.applyModel();
                }
                encodeColumnHeader(context, table, column);
            }

            writer.endElement("tr");
        }

        writer.endElement("thead");
    }

    public void encodeTbody(FacesContext context, DataTable table, boolean dataOnly) throws IOException {
        encodeTbody(context, table, dataOnly, 0, table.getColumns().size(), null);
    }

    public void encodeTbody(FacesContext context, DataTable table, boolean dataOnly, int columnStart, int columnEnd, String tbodyId)
            throws IOException {

        ResponseWriter writer = context.getResponseWriter();
        String rowIndexVar = table.getRowIndexVar();
        String clientId = table.getClientId(context);
        Map<String, String> params = context.getExternalContext().getRequestParameterMap();

        int rows = table.getRows();
        int first = table.isClientCacheRequest(context) ? Integer.parseInt(params.get(clientId + "_first")) + rows : table.getFirst();
        int rowCount = table.getRowCount();

        int rowCountToRender;
        if (table.isVirtualScroll()) {
            rowCountToRender = Math.min(table.getScrollRows() * 2, rowCount);
        }
        else if (table.isLiveScroll()) {
            rowCountToRender = rows == 0 ? (table.getScrollRows() + table.getScrollOffset()) : rows;
        }
        else {
            rowCountToRender = rows == 0 ? rowCount : rows;

            // #5649 check for invalid first value
            if (rows > 0 && first % rows != 0) {
                logDevelopmentWarning(context, this, String.format("%s Invalid 'first' value %d is not divisible evenly by 'rows' %d", clientId, first, rows));
            }
        }

        int frozenRows = table.getFrozenRows();
        boolean hasData = rowCount > 0;

        if (first == 0 && frozenRows > 0) {
            first += frozenRows;
        }

        if (!dataOnly) {
            String tbodyClientId = (tbodyId == null) ? clientId + "_data" : tbodyId;
            writer.startElement("tbody", null);
            writer.writeAttribute("id", tbodyClientId, null);
            writer.writeAttribute("class", DataTable.DATA_CLASS, null);

            if (table.isSelectionEnabled()) {
                writer.writeAttribute("tabindex", table.getTabindex(), null);
            }
        }

        if (hasData) {
            SubTable subTable = table.getSubTable();
            if (subTable != null) {
                encodeSubTable(context, table, subTable, first, (first + rowCountToRender));
            }
            else {
                encodeRows(context, table, first, (first + rowCountToRender), columnStart, columnEnd);
            }
        }
        else {
            //Empty message
            writer.startElement("tr", null);
            writer.writeAttribute("class", DataTable.EMPTY_MESSAGE_ROW_CLASS, null);

            writer.startElement("td", null);
            writer.writeAttribute("colspan", table.getColumnsCountWithSpan(), null);

            UIComponent emptyFacet = table.getEmptyMessageFacet();
            if (FacetUtils.shouldRenderFacet(emptyFacet, table.isRenderEmptyFacets())) {
                emptyFacet.encodeAll(context);
            }
            else {
                String emptyMessage = table.getEmptyMessage();
                writer.writeText(emptyMessage, "emptyMessage");
            }

            writer.endElement("td");

            writer.endElement("tr");
        }

        if (!dataOnly) {
            writer.endElement("tbody");
        }

        //Cleanup
        table.setRowIndex(-1);
        if (rowIndexVar != null) {
            context.getExternalContext().getRequestMap().remove(rowIndexVar);
        }
    }

    protected void encodeRows(FacesContext context, DataTable table, int first, int last, int columnStart, int columnEnd) throws IOException {
        List<SummaryRow> summaryRows = table.getSummaryRows();
        HeaderRow headerRow = table.getHeaderRow();

        // resolving the group only makes sense when there is something to group
        SortMeta sort = (headerRow != null || !summaryRows.isEmpty()) ? table.getGroupByMeta() : null;
        ValueExpression groupBy = sort != null ? sort.getSortBy() : null;

        // a summaryRow may define the group itself, which is the only way to group without a headerRow
        ValueExpression summaryGroupBy = resolveSummaryGroupBy(context, table, summaryRows);
        if (summaryGroupBy == null) {
            summaryGroupBy = groupBy;
        }

        boolean encodeHeaderRow = headerRow != null && headerRow.isEnabled() && groupBy != null;
        boolean encodeSummaryRow = (!summaryRows.isEmpty() && summaryGroupBy != null);

        for (int i = first; i < last; i++) {
            table.setRowIndex(i);
            if (!table.isRowAvailable()) {
                break;
            }

            if (encodeHeaderRow && (i == first || !isInSameGroup(context, table, i, -1, groupBy, false))) {
                encodeHeaderRow(context, table, headerRow);
            }

            encodeRow(context, table, i, columnStart, columnEnd);

            if (encodeSummaryRow && !isInSameGroup(context, table, i, 1, summaryGroupBy, i == last - 1)) {
                encodeSummaryRow(context, summaryRows, summaryGroupBy);
            }
        }
    }

    /**
     * Resolves the group defined by the summary rows themselves, the first one declaring a group wins.
     * All summary rows share this one group, distinct groups per summary row are not supported.
     *
     * @return the group by {@link ValueExpression} or <code>null</code> when no summary row defines a group
     */
    protected ValueExpression resolveSummaryGroupBy(FacesContext context, DataTable table, List<SummaryRow> summaryRows) {
        for (int i = 0; i < summaryRows.size(); i++) {
            ValueExpression groupBy = summaryRows.get(i).getGroupByValueExpression(context, table.getVar());
            if (groupBy != null) {
                return groupBy;
            }
        }

        return null;
    }

    protected void encodeFrozenRows(FacesContext context, DataTable table, int columnStart, int columnEnd) throws IOException {
        int frozenRows = table.getFrozenRows();
        if (frozenRows == 0) {
            return;
        }

        ResponseWriter writer = context.getResponseWriter();

        writer.startElement("tbody", null);
        writer.writeAttribute("class", DataTable.DATA_CLASS, null);

        for (int i = 0; i < frozenRows; i++) {
            table.setRowIndex(i);
            encodeRow(context, table, i, columnStart, columnEnd);
        }

        writer.endElement("tbody");
    }

    /**
     * No longer called by this renderer, only kept so subclassed renderers calling or overriding it still compile.
     *
     * @deprecated use {@link #encodeSummaryRow(FacesContext, List, ValueExpression)} instead
     */
    @Deprecated
    protected void encodeSummaryRow(FacesContext context, List<SummaryRow> summaryRows, SortMeta sort) throws IOException {
        encodeSummaryRow(context, summaryRows, sort == null ? null : sort.getSortBy());
    }

    protected void encodeSummaryRow(FacesContext context, List<SummaryRow> summaryRows, ValueExpression groupBy) throws IOException {
        for (int i = 0; i < summaryRows.size(); i++) {
            SummaryRow summaryRow = summaryRows.get(i);
            MethodExpression me = summaryRow.getListener();
            if (me != null) {
                me.invoke(context.getELContext(), new Object[]{groupBy});
            }

            summaryRow.encodeAll(context);
        }
    }

    protected void encodeHeaderRow(FacesContext context, DataTable table, HeaderRow headerRow) throws IOException {
        headerRow.encodeAll(context);
    }

    public boolean encodeRow(FacesContext context, DataTable table, int rowIndex) throws IOException {
        return encodeRow(context, table, rowIndex, 0, table.getColumns().size());
    }

    public boolean encodeRow(FacesContext context, DataTable table, int rowIndex, int columnStart, int columnEnd)
            throws IOException {

        ResponseWriter writer = context.getResponseWriter();
        boolean selectionEnabled = table.isSelectionEnabled();
        boolean rowExpansionAvailable = table.getRowExpansion() != null;
        String rowKey = null;
        List<UIColumn> columns = table.getColumns();
        HeaderRow headerRow = table.getHeaderRow();

        if (selectionEnabled || rowExpansionAvailable) {
            rowKey = table.getRowKey(table.getRowData());
        }

        //Preselection
        boolean selected = selectionEnabled && table.isRowSelected(rowKey);
        boolean disabled = table.isSelectionDisabled();
        boolean allowSelection = selectionEnabled && !disabled;
        boolean expanded = table.isExpandedRow() || (rowExpansionAvailable && table.getExpandedRowKeys().contains(rowKey));

        String rowStyleClass = getStyleClassBuilder(context)
                .add(DataTable.ROW_CLASS)
                .add(rowIndex % 2 == 0, DataTable.EVEN_ROW_CLASS, DataTable.ODD_ROW_CLASS)
                .add(allowSelection, DataTable.SELECTABLE_ROW_CLASS)
                .add(selected, "p-state-highlight")
                .add(table.isEditingRow(),  DataTable.EDITING_ROW_CLASS)
                .add(table.getRowStyleClass())
                .add(expanded, DataTable.EXPANDED_ROW_CLASS)
                .build();

        writer.startElement("tr", null);
        writer.writeAttribute("data-ri", rowIndex, null);
        if (rowKey != null) {
            writer.writeAttribute("data-rk", rowKey, null);
        }
        if (LangUtils.isNotBlank(rowStyleClass)) {
            writer.writeAttribute("class", rowStyleClass, null);
        }
        if (LangUtils.isNotBlank(table.getRowTitle())) {
            writer.writeAttribute("title", table.getRowTitle(), null);
        }
        if (selectionEnabled) {
            writer.writeAttribute(HTML.ARIA_SELECTED, String.valueOf(selected), null);
        }
        if (headerRow != null && !headerRow.isExpanded()) {
            writer.writeAttribute("style", "display: none;", null);
        }

        for (int i = columnStart; i < columnEnd; i++) {
            UIColumn column = columns.get(i);

            if (column instanceof Column) {
                encodeCell(context, table, column, selected, allowSelection, rowIndex);
            }
            else if (column instanceof DynamicColumn dynamicColumn) {
                dynamicColumn.applyModel();

                encodeCell(context, table, dynamicColumn, false, allowSelection, rowIndex);
            }
        }

        writer.endElement("tr");

        if (expanded) {
            DataTableFeatures.rowExpandFeature().encodeExpansion(context, this, table, rowIndex);
        }

        return true;
    }

    protected void encodeCell(FacesContext context, DataTable table, UIColumn column, boolean selected,
            boolean rowSelectionEnabled, int rowIndex) throws IOException {
        if (!column.isRendered()) {
            return;
        }

        // the map is empty unless resizable/toggleable/reorderable columns are used; the isEmpty() check
        // skips the eagerly-evaluated column.getColumnKey(table, rowIndex) argument (context lookup + concat
        // + String.replace) on every cell in the common case
        Map<String, ColumnMeta> columnMetaMap = table.getColumnMeta();
        ColumnMeta columnMeta = columnMetaMap.isEmpty() ? null : columnMetaMap.get(column.getColumnKey(table, rowIndex));

        boolean columnVisible = column.isVisible();
        if (columnMeta != null && columnMeta.getVisible() != null) {
            columnVisible = columnMeta.getVisible();
        }

        ResponseWriter writer = context.getResponseWriter();
        boolean columnSelectionEnabled = column.isSelectionBox();
        boolean isGroupedColumn = column.isGroupRow();
        CellEditor editor = column.getCellEditor();
        boolean editorEnabled = editor != null && editor.isRendered();
        int responsivePriority = column.getResponsivePriority();
        String title = column.getTitle();
        String style = column.getStyle();

        String styleClass = getStyleClassBuilder(context)
                .add(columnSelectionEnabled, DataTable.SELECTION_COLUMN_CLASS)
                .add(isGroupedColumn, DataTable.GROUPED_COLUMN_CLASS)
                .add(editorEnabled && editor.isDisabled(), DataTable.CELL_EDITOR_DISABLED_CLASS)
                .add(editorEnabled && !editor.isDisabled(), DataTable.EDITABLE_COLUMN_CLASS)
                .add(!column.isSelectRow(), DataTable.UNSELECTABLE_COLUMN_CLASS)
                .add(!columnVisible, DataTable.HIDDEN_COLUMN_CLASS)
                .add(column.getStyleClass())
                .add(responsivePriority > 0, "p-column-p-", responsivePriority)
                .build();

        int colspan = column.getColspan();
        int rowspan = column.getRowspan();
        boolean rowHeader = column.isRowHeader();
        String cellTag = rowHeader ? "th" : "td";

        writer.startElement(cellTag, null);
        writer.writeAttribute("role", rowHeader ? "rowheader" : "gridcell", null);
        if (rowHeader) {
            writer.writeAttribute("scope", "row", null);
        }
        if (colspan != 1) {
            writer.writeAttribute("colspan", colspan, null);
        }
        if (rowspan != 1) {
            writer.writeAttribute("rowspan", rowspan, null);
        }
        if (LangUtils.isNotBlank(style)) {
            writer.writeAttribute("style", style, null);
        }
        if (LangUtils.isNotBlank(styleClass)) {
            writer.writeAttribute("class", styleClass, null);
        }
        if (LangUtils.isNotBlank(title)) {
            writer.writeAttribute("title", title, null);
        }
        UIComponent component = (column instanceof UIComponent uic) ? uic : null;
        if (component != null) {
            renderDynamicPassThruAttributes(context, component);
        }

        if (columnSelectionEnabled) {
            encodeColumnSelection(context, table, column, selected, rowSelectionEnabled);
        }

        if (hasColumnDefaultRendering(table, column)) {
            encodeDefaultFieldCell(context, table, column, writer);
        }
        else if (column instanceof DynamicColumn) {
            encodeDynamicCell(context, table, column);
        }
        else {
            column.renderChildren(context);
        }

        writer.endElement(cellTag);
    }

    /**
     * Encodes dynamic column. Allows to override default behavior.
     */
    protected void encodeDynamicCell(FacesContext context, DataTable table, UIColumn column) throws IOException {
        column.encodeAll(context);
    }

    protected void encodeDefaultFieldCell(FacesContext context, DataTable table, UIColumn column, ResponseWriter writer) throws IOException {
        Object value = table.getFieldValue(context, column);
        String text = getFieldValueLabel(context, column, value,
                ComponentUtils.getConvertedAsString(context, column.asUIComponent(), column.getConverter(), value));
        if (text != null) {
            writer.writeText(text, null);
        }
    }

    /**
     * #9854: with frozen columns only the frozen and scrollable column groups are used, a plain header/footer group is
     * ignored. Warns once per render (on the frozen part) in development stage when the table relies on such a group.
     */
    private void warnIgnoredColumnGroup(FacesContext context, DataTable table, String colGroupType, String frozenType,
            String scrollableType, String plainType) {
        if (frozenType.equals(colGroupType)
                && LOGGER.isLoggable(Level.WARNING)
                && context.isProjectStage(ProjectStage.Development)
                && table.getColumnGroup(plainType) != null
                && table.getColumnGroup(frozenType) == null
                && table.getColumnGroup(scrollableType) == null) {
            LOGGER.log(Level.WARNING, "DataTable with frozenColumns ignores the column group of type \"{0}\", "
                    + "use the types \"{1}\" and \"{2}\" instead. ClientId: {3}",
                    new Object[]{plainType, frozenType, scrollableType, table.getClientId(context)});
        }
    }

    protected void encodeTFoot(FacesContext context, DataTable table) throws IOException {
        encodeTFoot(context, table, 0, table.getColumns().size(), null, null);
    }

    protected void encodeTFoot(FacesContext context, DataTable table, int columnStart, int columnEnd, String tfootId, String columnGroupType)
            throws IOException {

        ResponseWriter writer = context.getResponseWriter();
        List<UIColumn> columns = table.getColumns();
        String tfootClientId = (tfootId == null) ? table.getClientId(context) + "_foot" : tfootId;
        String colGroupType = (columnGroupType == null) ? "footer" : columnGroupType;
        ColumnGroup group = table.getColumnGroup(colGroupType);
        warnIgnoredColumnGroup(context, table, colGroupType, "frozenFooter", "scrollableFooter", "footer");
        boolean hasFooterColumn = table.hasFooterColumn();
        boolean shouldRenderFooter = (hasFooterColumn || group != null);

        if (!shouldRenderFooter) {
            return;
        }

        writer.startElement("tfoot", null);
        writer.writeAttribute("id", tfootClientId, null);

        if (group != null && group.isRendered()) {
            context.getAttributes().put(Constants.HELPER_RENDERER, "columnGroup");

            for (UIComponent child : group.getChildren()) {
                if (child.isRendered()) {
                    if (child instanceof Row footerRow) {
                        String rowClass = footerRow.getStyleClass();
                        String rowStyle = footerRow.getStyle();

                        writer.startElement("tr", null);
                        if (rowClass != null) {
                            writer.writeAttribute("class", rowClass, null);
                        }
                        if (rowStyle != null) {
                            writer.writeAttribute("style", rowStyle, null);
                        }

                        for (UIComponent footerRowChild : footerRow.getChildren()) {
                            if (footerRowChild.isRendered()) {
                                if (footerRowChild instanceof Column column) {
                                    encodeColumnFooter(context, table, column);
                                }
                                else if (footerRowChild instanceof Columns columns1) {
                                    List<DynamicColumn> dynamicColumns = columns1.getDynamicColumns();
                                    for (DynamicColumn dynaColumn : dynamicColumns) {
                                        dynaColumn.applyModel();
                                        encodeColumnFooter(context, table, dynaColumn);
                                    }
                                }
                                else {
                                    footerRowChild.encodeAll(context);
                                }
                            }
                        }
                        writer.endElement("tr");
                    }
                    else {
                        child.encodeAll(context);
                    }
                }
            }

            context.getAttributes().remove(Constants.HELPER_RENDERER);
        }
        else if (table.hasFooterColumn()) {
            writer.startElement("tr", null);

            for (int i = columnStart; i < columnEnd; i++) {
                UIColumn column = columns.get(i);

                if (column instanceof Column) {
                    encodeColumnFooter(context, table, column);
                }
                else if (column instanceof DynamicColumn dynamicColumn) {
                    dynamicColumn.applyModel();

                    encodeColumnFooter(context, table, dynamicColumn);
                }
            }

            writer.endElement("tr");
        }

        writer.endElement("tfoot");
    }

    protected void encodeFacet(FacesContext context, DataTable table, UIComponent facet, String styleClass) throws IOException {
        if (!FacetUtils.shouldRenderFacet(facet, table.isRenderEmptyFacets())) {
            return;
        }
        ResponseWriter writer = context.getResponseWriter();

        writer.startElement("div", null);
        if (LangUtils.isNotBlank(styleClass)) {
            writer.writeAttribute("class", styleClass, null);
        }

        facet.encodeAll(context);

        writer.endElement("div");
    }

    protected void encodeStateHolder(FacesContext context, DataTable component, String id, String value) throws IOException {
        renderHiddenInput(context, id, value, false);
    }

    @Override
    public void encodeChildren(FacesContext context, DataTable component) throws IOException {
        //Rendering happens on encodeEnd
    }

    @Override
    public boolean getRendersChildren() {
        return true;
    }

    protected void encodeRadio(FacesContext context, DataTable component, boolean checked, boolean disabled) throws IOException {
        ResponseWriter writer = context.getResponseWriter();

        if (component.isNativeElements()) {
            encodeNativeRadio(context, component, checked, disabled);
        }
        else {
            String boxClass = getStyleClassBuilder(context)
                        .add(HTML.RADIOBUTTON_BOX_CLASS)
                        .add(disabled, "p-state-disabled")
                        .add(checked, "p-state-active")
                        .build();

            writer.startElement("div", null);
            writer.writeAttribute("class", HTML.RADIOBUTTON_CLASS, null);

            writer.startElement("div", null);
            writer.writeAttribute("class", "p-hidden-accessible", null);
            encodeNativeRadio(context, component, checked, disabled);
            writer.endElement("div");

            writer.startElement("div", null);
            writer.writeAttribute("class", boxClass, null);

            writer.startElement("span", null);
            writer.writeAttribute("class", HTML.RADIOBUTTON_ICON_CLASS, null);
            writer.endElement("span");

            writer.endElement("div");
            writer.endElement("div");
        }
    }

    protected void encodeColumnSelection(FacesContext context, DataTable component, UIColumn column, boolean selected, boolean rowSelectionEnabled)
            throws IOException {

        String selectionMode = component.getSelectionMode();

        if ("single".equalsIgnoreCase(selectionMode)) {
            encodeRadio(context, component, selected, !rowSelectionEnabled);
        }
        else if ("multiple".equalsIgnoreCase(selectionMode)) {
            encodeCheckbox(context, component, selected, !rowSelectionEnabled, HTML.CHECKBOX_CLASS, false);
        }
        else {
            throw new FacesException("Invalid column selection mode:" + selectionMode);
        }
    }

    protected void encodeCheckbox(FacesContext context, DataTable component, boolean checked, boolean disabled, String styleClass,
                                  boolean isHeaderCheckbox) throws IOException {

        ResponseWriter writer = context.getResponseWriter();

        if (component.isNativeElements()) {
            encodeNativeCheckbox(context, component, checked, disabled);
        }
        else {
            String ariaRowLabel = component.getAriaRowLabel();
            String boxClass = getStyleClassBuilder(context)
                        .add(HTML.CHECKBOX_BOX_CLASS)
                        .add(disabled, "p-state-disabled")
                        .add(checked, "p-state-active")
                        .build();
            String iconClass = checked ? HTML.CHECKBOX_CHECKED_ICON_CLASS : HTML.CHECKBOX_UNCHECKED_ICON_CLASS;
            String rowKey = isHeaderCheckbox ? "head" : component.getRowKey();

            writer.startElement("div", null);
            writer.writeAttribute("class", styleClass, "styleClass");

            writer.startElement("div", null);

            writer.writeAttribute("id", component.getClientId(context) + "_" + rowKey + "_checkbox", null);
            writer.writeAttribute("role", "checkbox", null);
            writer.writeAttribute("tabindex", disabled ? "-1" : "0", null);
            writer.writeAttribute(HTML.ARIA_LABEL, ariaRowLabel, null);
            writer.writeAttribute(HTML.ARIA_CHECKED, String.valueOf(checked), null);

            if (disabled) {
                writer.writeAttribute("aria-disabled", "true", null);
            }

            writer.writeAttribute("class", boxClass, null);

            writer.startElement("span", null);
            writer.writeAttribute("class", iconClass, null);
            writer.endElement("span");

            writer.endElement("div");
            writer.endElement("div");
        }
    }

    protected void encodeNativeCheckbox(FacesContext context, DataTable component, boolean checked, boolean disabled) throws IOException {
        ResponseWriter writer = context.getResponseWriter();

        String ariaRowLabel = component.getAriaRowLabel();
        writer.startElement("input", null);
        writer.writeAttribute("type", "checkbox", null);
        writer.writeAttribute("name", component.getClientId(context) + "_checkbox", null);
        writer.writeAttribute(HTML.ARIA_LABEL, ariaRowLabel, null);
        writer.writeAttribute(HTML.ARIA_CHECKED, String.valueOf(checked), null);

        if (checked) {
            writer.writeAttribute("checked", "checked", null);
        }

        if (disabled) {
            writer.writeAttribute("disabled", "disabled", null);
        }

        writer.endElement("input");
    }

    protected void encodeNativeRadio(FacesContext context, DataTable component, boolean checked, boolean disabled) throws IOException {
        ResponseWriter writer = context.getResponseWriter();

        String ariaRowLabel = component.getAriaRowLabel();

        writer.startElement("input", null);
        writer.writeAttribute("type", "radio", null);
        writer.writeAttribute("name", component.getClientId(context) + "_radio", null);
        writer.writeAttribute(HTML.ARIA_LABEL, ariaRowLabel, null);

        if (checked) {
            writer.writeAttribute("checked", "checked", null);
        }

        if (disabled) {
            writer.writeAttribute("disabled", "disabled", null);
        }

        writer.endElement("input");
    }

    protected void encodeSubTable(FacesContext context, DataTable component, SubTable subTable, int first, int last) throws IOException {
        for (int i = first; i < last; i++) {
            component.setRowIndex(i);
            if (!component.isRowAvailable()) {
                break;
            }

            subTable.encodeAll(context);
        }
    }

    protected boolean isInSameGroup(FacesContext context, DataTable component, int currentRowIndex, int step, ValueExpression groupByVE,
                                    boolean loadFirstRowOfNextPage) {
        ELContext elContext = context.getELContext();
        Object currentGroupByData = groupByVE.getValue(elContext);
        int nextRowIndex = currentRowIndex + step;
        Object nextGroupByData;

        // An additional check is required to ensure summaryRow will be rendered in case
        // number of rows of the current page is equals to the number of items in the current group (otherwise, it'll never be rendered)
        // see #9077
        if (loadFirstRowOfNextPage && component.isLazy()) {
            Object nextRowData = component.getLazyDataModel().loadOne(nextRowIndex, component.getActiveSortMeta(), component.getActiveFilterMeta());
            if (nextRowData == null) {
                return false;
            }

            nextGroupByData = ComponentUtils.executeInRequestScope(context, component.getVar(), nextRowData, () -> groupByVE.getValue(elContext));
        }
        else {
            component.setRowIndex(nextRowIndex);
            if (!component.isRowAvailable()) {
                component.setRowIndex(currentRowIndex); // restore row index
                return false;
            }

            nextGroupByData = groupByVE.getValue(elContext);
            component.setRowIndex(currentRowIndex); // restore row index
        }

        return Objects.equals(nextGroupByData, currentGroupByData);
    }

    protected void encodeSortableHeaderOnReflow(FacesContext context, DataTable component) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        Map<SortMeta, String> headers = getSortableColumnHeaders(context, component);

        if (!headers.isEmpty()) {
            String reflowId = component.getContainerClientId(context) + "_reflowDD";

            writer.startElement("label", null);
            writer.writeAttribute("id", reflowId + "_label", null);
            writer.writeAttribute("for", reflowId, null);
            writer.writeAttribute("class", "p-reflow-label", null);
            writer.writeText(MessageFactory.getMessage(context, DataTable.SORT_LABEL), null);
            writer.endElement("label");

            writer.startElement("select", null);
            writer.writeAttribute("id", reflowId, null);
            writer.writeAttribute("name", reflowId, null);
            writer.writeAttribute("class", "p-reflow-dropdown p-state-default", null);
            writer.writeAttribute("autocomplete", "off", null);

            for (Map.Entry<SortMeta, String> header : headers.entrySet()) {
                for (int sortOrder = 0; sortOrder < 2; sortOrder++) {
                    String sortOrderLabel = (sortOrder == 0)
                                      ? MessageFactory.getMessage(context, DataTable.SORT_ASC)
                                      : MessageFactory.getMessage(context, DataTable.SORT_DESC);

                    writer.startElement("option", null);
                    writer.writeAttribute("value", header.getKey().getColumnKey() + "_" + sortOrder, null);
                    writer.writeAttribute("data-columnkey", header.getKey().getColumnKey(), null);
                    writer.writeAttribute("data-sortorder", sortOrder, null);
                    writer.writeText(header.getValue() + " " + sortOrderLabel, null);
                    writer.endElement("option");
                }
            }

            writer.endElement("select");
        }
    }

    protected Map<SortMeta, String> getSortableColumnHeaders(FacesContext context, DataTable component) {
        AtomicReference<String> headerLabel = new AtomicReference<>(null);

        Map<String, SortMeta> sortByAsMap = component.getSortByAsMap();
        Map<SortMeta, String> headers = new LinkedHashMap<>(sortByAsMap.size());
        for (SortMeta sortMeta : sortByAsMap.values()) {
            if (sortMeta.isHeaderRow()) {
                continue;
            }

            headerLabel.set(null);
            component.invokeOnColumn(sortMeta.getColumnKey(), (column) -> {
                String label = resolveColumnAriaHeaderText(context, column);
                headerLabel.set(label);
            });
            headers.put(sortMeta, headerLabel.get());
        }

        return headers;
    }

    protected boolean hasColumnDefaultRendering(DataTable table, UIColumn column) {
        return column.getChildren().isEmpty()
                && (table.getSortByAsMap().containsKey(column.getColumnKey())
                || table.getFilterByAsMap().containsKey(column.getColumnKey())
                || LangUtils.isNotBlank(column.getField()));

    }
}
