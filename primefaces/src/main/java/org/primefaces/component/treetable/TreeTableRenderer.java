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
package org.primefaces.component.treetable;

import org.primefaces.cdk.api.FacesRendererInfo;
import org.primefaces.component.api.DynamicColumn;
import org.primefaces.component.api.UIColumn;
import org.primefaces.component.api.UITree;
import org.primefaces.component.column.Column;
import org.primefaces.component.columngroup.ColumnGroup;
import org.primefaces.component.columns.Columns;
import org.primefaces.component.row.Row;
import org.primefaces.component.tree.Tree;
import org.primefaces.component.treetable.feature.TreeTableFeature;
import org.primefaces.component.treetable.feature.TreeTableFeatures;
import org.primefaces.model.ColumnMeta;
import org.primefaces.model.SortMeta;
import org.primefaces.model.SortOrder;
import org.primefaces.model.TreeNode;
import org.primefaces.renderkit.DataRenderer;
import org.primefaces.renderkit.RendererUtils;
import org.primefaces.util.ComponentScriptBuilder;
import org.primefaces.util.Constants;
import org.primefaces.util.FacetUtils;
import org.primefaces.util.HTML;
import org.primefaces.util.LangUtils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import jakarta.faces.FacesException;
import jakarta.faces.component.UIComponent;
import jakarta.faces.component.UINamingContainer;
import jakarta.faces.context.FacesContext;
import jakarta.faces.context.ResponseWriter;
import jakarta.faces.render.FacesRenderer;

@FacesRenderer(rendererType = TreeTable.DEFAULT_RENDERER, componentFamily = TreeTable.COMPONENT_FAMILY)
@FacesRendererInfo
public class TreeTableRenderer extends DataRenderer<TreeTable> {

    @Override
    public void decode(FacesContext context, TreeTable component) {
        for (TreeTableFeature feature : TreeTableFeatures.all()) {
            if (feature.shouldDecode(context, component)) {
                feature.decode(context, component);
            }
        }

        decodeBehaviors(context, component);
    }

    @Override
    public void encodeEnd(FacesContext context, TreeTable component) throws IOException {
        if (component.shouldEncodeFeature(context)) {
            for (TreeTableFeature feature : TreeTableFeatures.all()) {
                if (feature.shouldEncode(context, component)) {
                    feature.encode(context, this, component);
                }
            }
        }
        else {
            render(context, component);
        }
    }

    protected void render(FacesContext context, TreeTable component) throws IOException {
        preRender(context, component);

        encodeMarkup(context, component);
        encodeScript(context, component);
    }

    protected void preRender(FacesContext context, TreeTable component) {
        // trigger init, otherwise column state might be confused when rendering and init at the same time
        component.getSortByAsMap();
        component.getFilterByAsMap();

        if (component.isMultiViewState()) {
            component.restoreMultiViewState();
        }
        component.refreshFilterValuesFromBindings(context);

        // apply the filters again, as the model might have changed since they were applied during this request,
        // and expand the ancestors of the matches when the filters come with the view (filterValue, multiViewState)
        TreeTableFeatures.filterFeature().filter(context, component, component.getValue(), !context.isPostback());
        if (component.isSortingCurrentlyActive()) {
            TreeTableFeatures.sortFeature().sort(context, component);
        }
    }

    protected void encodeScript(FacesContext context, TreeTable component) throws IOException {
        String selectionMode = component.getSelectionMode();
        ComponentScriptBuilder wb = getComponentScriptBuilder(context);
        wb.init("TreeTable", component)
                .attr("selectionMode", selectionMode, null)
                .attr("resizableColumns", component.isResizableColumns(), false)
                .attr("liveResize", component.isLiveResize(), false)
                .attr("resizeMode", component.getResizeMode())
                .attr("scrollable", component.isScrollable(), false)
                .attr("scrollHeight", component.getScrollHeight(), null)
                .attr("scrollWidth", component.getScrollWidth(), null)
                .attr("nativeElements", component.isNativeElements(), false)
                .attr("expandMode", component.getExpandMode(), "children")
                .attr("propagateSelectionUp", component.isPropagateSelectionUp(), true)
                .attr("propagateSelectionDown", component.isPropagateSelectionDown(), true)
                .attr("disabledTextSelection", component.isDisabledTextSelection(), true);

        if (component.isStickyHeader()) {
            wb.attr("stickyHeader", true);
        }

        //Editing
        if (component.isEditable()) {
            wb.attr("editable", true)
                    .attr("editMode", component.getEditMode())
                    .attr("saveOnCellBlur", component.isSaveOnCellBlur(), true)
                    .attr("cellEditMode", component.getCellEditMode(), "eager")
                    .attr("cellSeparator", component.getCellSeparator(), null)
                    .attr("editInitEvent", component.getEditInitEvent());
        }

        //Filtering
        if (component.isFilteringEnabled()) {
            wb.attr("filter", true)
                    .attr("filterEvent", component.getFilterEvent(), null)
                    .attr("filterDelay", component.getFilterDelay(), Integer.MAX_VALUE);
        }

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

        if (component.isPaginator()) {
            encodePaginatorConfig(context, component, wb);
        }

        encodeClientBehaviors(context, component);

        wb.finish();
    }

    protected void encodeMarkup(FacesContext context, TreeTable component) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        String clientId = component.getClientId(context);
        boolean scrollable = component.isScrollable();
        boolean resizable = component.isResizableColumns();
        TreeNode root = component.getValue();
        boolean hasPaginator = component.isPaginator();

        if (root == null) {
            throw new FacesException("treeTable's value must not be null. ClientId: " + clientId);
        }
        if (!(root instanceof TreeNode)) {
            throw new FacesException("treeTable's value must be an instance of " + TreeNode.class.getName() + ". ClientId: " + clientId);
        }

        if (hasPaginator) {
            component.calculateFirst();
        }

        component.prepareModel();

        String containerClass = getStyleClassBuilder(context)
                .add(component.isResizableColumns(), TreeTable.RESIZABLE_CONTAINER_CLASS, TreeTable.CONTAINER_CLASS)
                .add(scrollable, TreeTable.SCROLLABLE_CONTAINER_CLASS)
                .add(component.getStyleClass())
                .add(component.isShowUnselectableCheckbox(), "p-treetable-checkbox-all")
                .add(component.isShowGridlines(), TreeTable.GRIDLINES_CLASS)
                .add(component.isStripedRows(), TreeTable.STRIPED_ROWS_CLASS)
                .add("small".equals(component.getSize()), TreeTable.SMALL_SIZE_CLASS)
                .add("large".equals(component.getSize()), TreeTable.LARGE_SIZE_CLASS)
                .build();

        writer.startElement("div", null);
        writer.writeAttribute("id", clientId, "id");
        writer.writeAttribute("class", containerClass, null);
        if (component.getStyle() != null) {
            writer.writeAttribute("style", component.getStyle(), null);
        }

        if (scrollable) {
            encodeScrollableMarkup(context, component, root);
        }
        else {
            encodeRegularMarkup(context, component, root);
        }

        if (component.getSelectionMode() != null) {
            encodeStateHolder(context, component, clientId + "_selection", component.getSelectedNodePathsAsString());
        }

        if (scrollable) {
            encodeStateHolder(context, component, clientId + "_scrollState", component.getScrollState());
        }

        if (resizable) {
            encodeStateHolder(context, component, component.getClientId(context) + "_resizableColumnState", component.getColumnsWidthForClientSide());
        }

        writer.endElement("div");
    }

    protected void encodeScrollableMarkup(FacesContext context, TreeTable component, TreeNode<?> root) throws IOException {
        String tableStyle = component.getTableStyle();
        String tableStyleClass = component.getTableClass();
        boolean hasPaginator = component.isPaginator();
        String paginatorPosition = component.getPaginatorPosition();

        encodeScrollAreaStart(context, component, TreeTable.SCROLLABLE_HEADER_CLASS, TreeTable.SCROLLABLE_HEADER_BOX_CLASS,
                tableStyle, tableStyleClass, "header", TreeTable.HEADER_CLASS);

        if (hasPaginator && !"bottom".equalsIgnoreCase(paginatorPosition)) {
            encodePaginatorMarkup(context, component, "top");
        }

        encodeThead(context, component);
        encodeScrollAreaEnd(context);

        encodeScrollBody(context, component, root, tableStyle, tableStyleClass);

        encodeScrollAreaStart(context, component, TreeTable.SCROLLABLE_FOOTER_CLASS, TreeTable.SCROLLABLE_FOOTER_BOX_CLASS,
                tableStyle, tableStyleClass, "footer", TreeTable.FOOTER_CLASS);
        encodeTfoot(context, component);

        if (hasPaginator && !"top".equalsIgnoreCase(paginatorPosition)) {
            encodePaginatorMarkup(context, component, "bottom");
        }
        encodeScrollAreaEnd(context);
    }

    protected void encodeScrollBody(FacesContext context, TreeTable component, TreeNode root, String tableStyle, String tableStyleClass) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        String scrollHeight = component.getScrollHeight();

        writer.startElement("div", null);
        writer.writeAttribute("class", TreeTable.SCROLLABLE_BODY_CLASS, null);
        if (scrollHeight != null && scrollHeight.indexOf('%') == -1) {
            writer.writeAttribute("style", "height:" + scrollHeight + "px", null);
        }
        writer.startElement("table", null);
        writer.writeAttribute("role", "grid", null);

        if (tableStyle != null) {
            writer.writeAttribute("style", tableStyle, null);
        }
        if (tableStyleClass != null) {
            writer.writeAttribute("class", tableStyleClass, null);
        }

        encodeTbody(context, component, root, false);

        writer.endElement("table");
        writer.endElement("div");
    }

    protected void encodeScrollAreaStart(FacesContext context, TreeTable component, String containerClass, String containerBoxClass,
                                         String tableStyle, String tableStyleClass, String facet, String facetClass) throws IOException {

        ResponseWriter writer = context.getResponseWriter();

        writer.startElement("div", null);
        writer.writeAttribute("class", containerClass, null);

        encodeFacet(context, component, component.getFacet(facet), facetClass);

        writer.startElement("div", null);
        writer.writeAttribute("class", containerBoxClass, null);

        writer.startElement("table", null);
        writer.writeAttribute("role", "grid", null);
        if (tableStyle != null) {
            writer.writeAttribute("style", tableStyle, null);
        }
        if (tableStyleClass != null) {
            writer.writeAttribute("class", tableStyleClass, null);
        }
    }

    protected void encodeScrollAreaEnd(FacesContext context) throws IOException {
        ResponseWriter writer = context.getResponseWriter();

        writer.endElement("table");
        writer.endElement("div");
        writer.endElement("div");
    }

    protected void encodeRegularMarkup(FacesContext context, TreeTable component, TreeNode root) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        boolean hasPaginator = component.isPaginator();
        String paginatorPosition = component.getPaginatorPosition();

        encodeFacet(context, component, component.getHeaderFacet(), TreeTable.HEADER_CLASS);

        if (component.isPaginator() && !"bottom".equalsIgnoreCase(paginatorPosition)) {
            encodePaginatorMarkup(context, component, "top");
        }

        writer.startElement("table", component);
        writer.writeAttribute("role", "treegrid", null);
        if (component.getTableStyle() != null) {
            writer.writeAttribute("style", component.getTableStyle(), null);
        }
        if (component.getTableClass() != null) {
            writer.writeAttribute("class", component.getTableClass(), null);
        }

        encodeColgroup(context, component);
        encodeThead(context, component);
        encodeTfoot(context, component);
        encodeTbody(context, component, root, false);

        writer.endElement("table");

        if (hasPaginator && !"top".equalsIgnoreCase(paginatorPosition)) {
            encodePaginatorMarkup(context, component, "bottom");
        }

        encodeFacet(context, component, component.getFooterFacet(), TreeTable.FOOTER_CLASS);
    }


    /*
     * With a header columnGroup the first header row decides the column widths under table-layout: fixed,
     * so a width set on a leaf column below it is ignored, see #14132. Repeating those widths in a colgroup
     * makes the browser honor them again. Only the width attribute is honored, the same one encodeColumnHeader
     * uses. A column whose header cell is in the first row gets an empty col, as its th already decides the
     * width (including style, padding and resizableColumns). Non-rendered columns drop out of the grid, while
     * invisible columns keep a p-hidden col so the ColumnToggler can show them with their width.
     * Scrollable tables are not covered, their header and body are separate tables.
     */
    private void encodeColgroup(FacesContext context, TreeTable component) throws IOException {
        ColumnGroup group = component.getColumnGroup("header");
        if (group == null || !group.isRendered()) {
            return;
        }

        List<UIColumn> columns = new ArrayList<>();
        int slotCount = 0;
        for (UIColumn column : component.getColumns()) {
            if (column instanceof DynamicColumn dynamicColumn) {
                dynamicColumn.applyModel();
            }
            if (column.isRendered()) {
                columns.add(column);
                slotCount += Math.max(1, column.getColspan());
            }
        }

        boolean[] firstRowLeaf = new boolean[slotCount];
        List<String> headerWidths = collectColumnGroupWidths(group, slotCount, firstRowLeaf);
        List<String> widths = new ArrayList<>(slotCount);
        List<String> styleClasses = new ArrayList<>(slotCount);
        int slot = 0;
        for (UIColumn column : columns) {
            for (int i = 0; i < Math.max(1, column.getColspan()); i++, slot++) {
                String width = null;
                if (!firstRowLeaf[slot]) {
                    width = headerWidths.get(slot);
                    if (width == null && i == 0) {
                        width = column.getWidth();
                    }
                }
                widths.add(width);
                styleClasses.add(colStyleClass(component, column));
            }
        }

        if (widths.stream().allMatch(width -> width == null)) {
            return;
        }

        ResponseWriter writer = context.getResponseWriter();
        writer.startElement("colgroup", null);
        for (int i = 0; i < widths.size(); i++) {
            writer.startElement("col", null);
            if (styleClasses.get(i) != null) {
                writer.writeAttribute("class", styleClasses.get(i), null);
            }
            String width = widths.get(i);
            if (width != null) {
                String unit = endsWithLengthUnit(width) ? Constants.EMPTY_STRING : "px";
                writer.writeAttribute("style", "width:" + width + unit, null);
            }
            writer.endElement("col");
        }
        writer.endElement("colgroup");
    }

    private String colStyleClass(TreeTable component, UIColumn column) {
        String styleClass = null;
        if (!isColumnVisible(component, column)) {
            styleClass = TreeTable.HIDDEN_COLUMN_CLASS;
        }
        if (column.getResponsivePriority() > 0) {
            String priorityClass = "p-column-p-" + column.getResponsivePriority();
            styleClass = styleClass == null ? priorityClass : styleClass + " " + priorityClass;
        }
        return styleClass;
    }

    private boolean isColumnVisible(TreeTable component, UIColumn column) {
        ColumnMeta columnMeta = component.getColumnMeta().get(column.getColumnKey());
        if (columnMeta != null && columnMeta.getVisible() != null) {
            return columnMeta.getVisible();
        }
        return column.isVisible();
    }

    private List<String> collectColumnGroupWidths(ColumnGroup group, int slotCount, boolean[] firstRowLeaf) {
        List<String> widths = new ArrayList<>(Collections.nCopies(slotCount, null));
        int[] remainingRowspans = new int[slotCount];
        boolean firstRow = true;

        for (UIComponent child : group.getChildren()) {
            if (!child.isRendered() || !(child instanceof Row row)) {
                continue;
            }

            int slot = 0;
            for (UIComponent rowChild : row.getChildren()) {
                if (!rowChild.isRendered()) {
                    continue;
                }
                if (rowChild instanceof Column column) {
                    slot = collectColumnGroupCellWidth(widths, remainingRowspans, firstRowLeaf, slot, column, firstRow);
                }
                else if (rowChild instanceof Columns columns) {
                    for (DynamicColumn dynamicColumn : columns.getDynamicColumns()) {
                        dynamicColumn.applyModel();
                        slot = collectColumnGroupCellWidth(widths, remainingRowspans, firstRowLeaf, slot, dynamicColumn, firstRow);
                    }
                }
            }
            firstRow = false;

            for (int i = 0; i < slotCount; i++) {
                if (remainingRowspans[i] > 0) {
                    remainingRowspans[i]--;
                }
            }
        }

        return widths;
    }

    private int collectColumnGroupCellWidth(List<String> widths, int[] remainingRowspans, boolean[] firstRowLeaf,
                                            int slot, UIColumn column, boolean firstRow) {
        int slotCount = widths.size();
        while (slot < slotCount && remainingRowspans[slot] > 0) {
            slot++;
        }

        int colspan = Math.max(1, column.getColspan());
        if (colspan == 1 && slot < slotCount) {
            if (firstRow) {
                firstRowLeaf[slot] = true;
            }
            else if (column.getWidth() != null) {
                widths.set(slot, column.getWidth());
            }
        }
        for (int i = 0; i < colspan && slot + i < slotCount; i++) {
            remainingRowspans[slot + i] = Math.max(remainingRowspans[slot + i], column.getRowspan());
        }
        return slot + colspan;
    }

    protected void encodeThead(FacesContext context, TreeTable component) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        ColumnGroup group = component.getColumnGroup("header");
        String clientId = component.getClientId(context);

        writer.startElement("thead", null);
        writer.writeAttribute("id", clientId + "_head", null);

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
                            if (headerRowChild.isRendered()) {
                                if (headerRowChild instanceof Column column) {
                                    encodeColumnHeader(context, component, column);
                                }
                                else if (headerRowChild instanceof Columns columns) {
                                    List<DynamicColumn> dynamicColumns = columns.getDynamicColumns();
                                    for (DynamicColumn dynaColumn : dynamicColumns) {
                                        dynaColumn.applyModel();
                                        encodeColumnHeader(context, component, dynaColumn);
                                    }
                                }
                                else {
                                    headerRowChild.encodeAll(context);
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
        else {
            writer.startElement("tr", null);

            List<UIColumn> columns = component.getColumns();
            for (int i = 0; i < columns.size(); i++) {
                UIColumn column = columns.get(i);

                if (column instanceof Column) {
                    encodeColumnHeader(context, component, column);
                }
                else if (column instanceof DynamicColumn dynamicColumn) {
                    dynamicColumn.applyModel();

                    encodeColumnHeader(context, component, dynamicColumn);
                }
            }

            writer.endElement("tr");
        }

        writer.endElement("thead");
    }

    public void encodeTbody(FacesContext context, TreeTable component, TreeNode root, boolean dataOnly) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        String clientId = component.getClientId(context);
        boolean empty = (root == null || component.getVisibleChildren(root).isEmpty());
        UIComponent emptyFacet = component.getEmptyMessageFacet();

        if (!dataOnly) {
            writer.startElement("tbody", null);
            writer.writeAttribute("id", clientId + "_data", null);
            writer.writeAttribute("class", TreeTable.DATA_CLASS, null);
        }

        if (empty) {
            writer.startElement("tr", null);
            writer.writeAttribute("class", TreeTable.EMPTY_MESSAGE_ROW_CLASS, null);

            writer.startElement("td", null);
            writer.writeAttribute("colspan", component.getColumnsCount(), null);

            if (FacetUtils.shouldRenderFacet(emptyFacet)) {
                emptyFacet.encodeAll(context);
            }
            else {
                writer.writeText(component.getEmptyMessage(), "emptyMessage");
            }

            writer.endElement("td");
            writer.endElement("tr");
        }

        if (root != null) {
            if (component.isPaginator()) {
                int first = component.getFirst();
                int rows = component.getRows() == 0 ? component.getRowCount() : component.getRows();
                encodeNodeChildren(context, component, root, root, null, first, rows);
            }
            else {
                encodeNodeChildren(context, component, root, root, null);
            }
        }

        component.setNodePath(root, null);

        if (!dataOnly) {
            writer.endElement("tbody");
        }
    }

    public void encodeNode(FacesContext context, TreeTable component, TreeNode root, TreeNode treeNode, String nodePath) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        int parentEnd = nodePath.lastIndexOf(UITree.SEPARATOR);
        String parentNodePath = parentEnd < 0 ? UITree.ROOT_NODE_PATH : nodePath.substring(0, parentEnd);
        component.setRowNode(treeNode, nodePath);
        int level = nodePath.split(UITree.SEPARATOR).length;
        int depth = level - 1;
        boolean selectionEnabled = component.isSelectionEnabled();
        boolean selectable = treeNode.isSelectable() && selectionEnabled;
        boolean checkboxSelection = selectionEnabled && component.isCheckboxSelectionMode();
        boolean selected = treeNode.isSelected();
        boolean partialSelected = treeNode.isPartialSelected();
        boolean nativeElements = component.isNativeElements();
        List<UIColumn> columns = component.getColumns();

        String rowStyleClass = getStyleClassBuilder(context)
                .add(selected, TreeTable.SELECTED_ROW_CLASS, TreeTable.ROW_CLASS)
                .add(selectable, TreeTable.SELECTABLE_NODE_CLASS)
                .add(treeNode.getType())
                .add(true, "p-node-level-", level)
                .add(partialSelected, TreeTable.PARTIAL_SELECTED_CLASS)
                .add(component.getRowClass())
                .add(component.isEditingRow(), TreeTable.EDITING_ROW_CLASS)
                .build();

        writer.startElement("tr", null);
        writer.writeAttribute("id", component.getClientId(context) + "_node_" + nodePath, null);
        writer.writeAttribute("class", rowStyleClass, null);
        writer.writeAttribute("title", component.getRowTitle(), null);
        writer.writeAttribute(HTML.ARIA_EXPANDED, String.valueOf(treeNode.isExpanded()), null);
        writer.writeAttribute("data-nodepath", nodePath, null);

        writer.writeAttribute("data-parent-nodepath", parentNodePath, null);

        if (selectionEnabled) {
            writer.writeAttribute(HTML.ARIA_SELECTED, String.valueOf(selected), null);
        }

        // empty unless resizable/toggleable/reorderable columns are used; isEmpty() skips the getColumnKey() argument per cell
        Map<String, ColumnMeta> columnMetaMap = component.getColumnMeta();
        for (int i = 0; i < columns.size(); i++) {
            UIColumn column = columns.get(i);
            ColumnMeta columnMeta = columnMetaMap.isEmpty() ? null : columnMetaMap.get(column.getColumnKey(component, nodePath));

            if (column.isDynamic()) {
                ((DynamicColumn) column).applyModel();
            }

            if (column.isRendered()) {
                boolean columnVisible = column.isVisible();
                if (columnMeta != null && columnMeta.getVisible() != null) {
                    columnVisible = columnMeta.getVisible();
                }

                String columnStyleClass = column.getStyleClass();
                String columnStyle = column.getStyle();
                String title = column.getTitle();
                int rowspan = column.getRowspan();
                int colspan = column.getColspan();
                int responsivePriority = column.getResponsivePriority();

                if (responsivePriority > 0) {
                    columnStyleClass = (columnStyleClass == null)
                            ? "p-column-p-" + responsivePriority
                            : columnStyleClass + " p-column-p-" + responsivePriority;
                }

                if (column.getCellEditor() != null) {
                    columnStyleClass = (columnStyleClass == null) ? TreeTable.EDITABLE_COLUMN_CLASS : TreeTable.EDITABLE_COLUMN_CLASS + " " + columnStyleClass;
                }

                if (!columnVisible) {
                    columnStyleClass = (columnStyleClass == null) ? TreeTable.HIDDEN_COLUMN_CLASS : columnStyleClass + " " + TreeTable.HIDDEN_COLUMN_CLASS;
                }

                writer.startElement("td", null);
                writer.writeAttribute("role", "gridcell", null);
                if (columnStyle != null) {
                    writer.writeAttribute("style", columnStyle, null);
                }
                if (columnStyleClass != null) {
                    writer.writeAttribute("class", columnStyleClass, null);
                }
                if (rowspan != 1) {
                    writer.writeAttribute("rowspan", rowspan, null);
                }
                if (colspan != 1) {
                    writer.writeAttribute("colspan", colspan, null);
                }
                if (title != null) {
                    writer.writeAttribute("title", title, null);
                }

                if (i == 0) {
                    for (int j = 0; j < depth; j++) {
                        writer.startElement("span", null);
                        writer.writeAttribute("class", TreeTable.INDENT_CLASS, null);
                        writer.endElement("span");
                    }

                    writer.startElement("span", null);
                    writer.writeAttribute("class", TreeTable.TOGGLER_CLASS, null);
                    // a node whose children are all hidden by the filter can't be expanded either
                    if (treeNode.isLeaf() || (component.getFilteredNodes() != null && !UITree.getLoadedChildren(treeNode).isEmpty()
                            && component.getVisibleChildren(treeNode).isEmpty())) {
                        writer.writeAttribute("style", "visibility:hidden", null);
                    }
                    writer.endElement("span");

                    if (checkboxSelection) {
                        if (!nativeElements) {
                            RendererUtils.encodeCheckbox(context, selected, partialSelected, !selectable, Tree.CHECKBOX_CLASS);
                        }
                        else {
                            renderNativeCheckbox(context, component, selected, partialSelected);
                        }
                    }
                }

                if (hasColumnDefaultRendering(component, column)) {
                    encodeDefaultFieldCell(context, component, column, writer);
                }
                else if (column instanceof DynamicColumn) {
                    encodeDynamicCell(context, component, column);
                }
                else {
                    column.renderChildren(context);
                }

                writer.endElement("td");
            }
        }

        writer.endElement("tr");

        if (treeNode.isExpanded()) {
            encodeNodeChildren(context, component, root, treeNode, nodePath);
        }
    }

    public void encodeColumnHeader(FacesContext context, TreeTable component, UIColumn column) throws IOException {
        if (!column.isRendered()) {
            return;
        }

        ColumnMeta columnMeta = component.getColumnMeta().get(column.getColumnKey());

        ResponseWriter writer = context.getResponseWriter();
        String ariaHeaderText = resolveColumnAriaHeaderText(context, column);

        boolean columnVisible = column.isVisible();
        if (columnMeta != null && columnMeta.getVisible() != null) {
            columnVisible = columnMeta.getVisible();
        }

        int colspan = column.getColspan();
        int rowspan = column.getRowspan();
        boolean sortable = component.isColumnSortable(context, column);
        boolean filterable = component.isColumnFilterable(context, column);
        SortMeta sortMeta = null;
        String style = column.getStyle();
        String width = column.getWidth();
        String columnClass = sortable ? TreeTable.SORTABLE_COLUMN_HEADER_CLASS : TreeTable.COLUMN_HEADER_CLASS;
        columnClass = !columnVisible ? columnClass + " " + TreeTable.HIDDEN_COLUMN_CLASS : columnClass;
        columnClass = !column.isToggleable() ? columnClass + " " + TreeTable.STATIC_COLUMN_CLASS : columnClass;
        String userColumnClass = column.getStyleClass();
        if (column.isResizable()) {
            columnClass = columnClass + " " + TreeTable.RESIZABLE_COLUMN_CLASS;
        }
        if (userColumnClass != null) {
            columnClass = columnClass + " " + userColumnClass;
        }
        columnClass = filterable ? columnClass + " " + TreeTable.FILTER_COLUMN_CLASS : columnClass;

        if (sortable) {
            sortMeta = component.getSortByAsMap().get(column.getColumnKey());
            if (sortMeta.isActive()) {
                columnClass += " p-state-active";
            }
        }

        int responsivePriority = column.getResponsivePriority();
        if (responsivePriority > 0) {
            columnClass = columnClass + " p-column-p-" + responsivePriority;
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

        writer.startElement("th", null);
        writer.writeAttribute("id", column.getContainerClientId(context), null);
        writer.writeAttribute("class", columnClass, null);
        writer.writeAttribute(HTML.ARIA_LABEL, ariaHeaderText, null);
        if (style != null) {
            writer.writeAttribute("style", style, null);
        }
        if (rowspan != 1) {
            writer.writeAttribute("rowspan", rowspan, null);
        }
        if (colspan != 1) {
            writer.writeAttribute("colspan", colspan, null);
        }

        if (filterable) {
            String filterPosition = column.getFilterPosition();

            if ("bottom".equals(filterPosition)) {
                encodeColumnHeaderContent(context, component, column, sortMeta);
                encodeFilter(context, component, column);
            }
            else if ("top".equals(filterPosition)) {
                encodeFilter(context, component, column);
                encodeColumnHeaderContent(context, component, column, sortMeta);
            }
            else {
                throw new FacesException(filterPosition + " is an invalid option for filterPosition, valid values are 'bottom' or 'top'.");
            }
        }
        else {
            encodeColumnHeaderContent(context, component, column, sortMeta);
        }

        writer.endElement("th");
    }

    protected void encodeColumnHeaderContent(FacesContext context, TreeTable component, UIColumn column,
                SortMeta sortMeta) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        UIComponent headerFacet = column.getHeaderFacet();
        String headerText = resolveColumnHeaderText(context, column);
        boolean sortable = component.isColumnSortable(context, column);
        String title = column.getTitle();
        String titlestyleClass = getStyleClassBuilder(context)
                .add("p-column-title")
                .add(isColumnAriaHeaderTextDefined(context, column), "p-hidden-accessible")
                .build();
        writer.startElement("span", null);
        writer.writeAttribute("class", titlestyleClass, null);

        if (FacetUtils.shouldRenderFacet(headerFacet)) {
            headerFacet.encodeAll(context);
        }
        else if (headerText != null) {
            if (LangUtils.isNotBlank(title)) {
                writer.writeAttribute("title", title, null);
            }
            writer.writeText(headerText, "headerText");
        }

        writer.endElement("span");

        if (sortable && sortMeta != null) {
            String sortIcon = resolveDefaultSortIcon(sortMeta);
            if (sortIcon != null) {
                writer.startElement("span", null);
                writer.writeAttribute("class", sortIcon, null);
                writer.endElement("span");

                if (component.isMultiSort()) {
                    writer.startElement("span", null);
                    writer.writeAttribute("class", TreeTable.SORTABLE_PRIORITY_CLASS, null);
                    writer.endElement("span");
                }
            }
        }
    }

    protected String resolveDefaultSortIcon(SortMeta sortMeta) {
        SortOrder sortOrder = sortMeta.getOrder();
        String sortIcon = TreeTable.SORTABLE_COLUMN_ICON_CLASS;
        if (sortOrder.isAscending()) {
            sortIcon = TreeTable.SORTABLE_COLUMN_ASCENDING_ICON_CLASS;
        }
        else if (sortOrder.isDescending()) {
            sortIcon = TreeTable.SORTABLE_COLUMN_DESCENDING_ICON_CLASS;
        }
        return sortIcon;
    }

    protected void encodeFilter(FacesContext context, TreeTable component, UIColumn column) throws IOException {
        if (component.isGlobalFilterOnly()) {
            return;
        }

        ResponseWriter writer = context.getResponseWriter();
        UIComponent filterFacet = column.getFilterFacet();

        if (!FacetUtils.shouldRenderFacet(filterFacet)) {
            String separator = String.valueOf(UINamingContainer.getSeparatorChar(context));
            boolean disableTabbing = component.getScrollWidth() != null;

            String filterId = column.getContainerClientId(context) + separator + "filter";
            Object filterValue = formatFilterValue(context, column, component.getFilterValue(column));
            filterValue = (filterValue == null) ? Constants.EMPTY_STRING : filterValue.toString();

            String filterStyleClass = getStyleClassBuilder(context)
                        .add(TreeTable.COLUMN_INPUT_FILTER_CLASS)
                        .add(column.getFilterClass())
                        .build();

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

            writer.endElement("input");
        }
        else {
            Object filterValue = component.getFilterValue(column);
            column.setFilterValueToValueHolder(context, filterValue);

            writer.startElement("div", null);
            writer.writeAttribute("class", TreeTable.COLUMN_CUSTOM_FILTER_CLASS, null);
            filterFacet.encodeAll(context);
            writer.endElement("div");
        }
    }

    public void encodeNodeChildren(FacesContext context, TreeTable component, TreeNode root, TreeNode treeNode, String nodePath) throws IOException {
        int childCount = UITree.getLoadedChildren(treeNode).size();
        encodeNodeChildren(context, component, root, treeNode, nodePath, 0, childCount);
    }

    public void encodeNodeChildren(FacesContext context, TreeTable component, TreeNode root, TreeNode treeNode, String nodePath, int first, int size)
            throws IOException {

        // the page is a slice of the displayed children, the position is the index of all children
        List<? extends TreeNode<?>> children = UITree.getLoadedChildren(treeNode);
        int last = first + size;
        int visibleIndex = 0;
        for (int i = 0; i < children.size() && visibleIndex < last; i++) {
            TreeNode<?> child = children.get(i);
            if (component.isNodeVisible(child)) {
                if (visibleIndex >= first) {
                    encodeNode(context, component, root, child, component.childNodePath(root, child, i, nodePath));
                }
                visibleIndex++;
            }
        }
    }

    protected void encodeFacet(FacesContext context, TreeTable component, UIComponent facet, String styleClass) throws IOException {
        if (!FacetUtils.shouldRenderFacet(facet)) {
            return;
        }

        ResponseWriter writer = context.getResponseWriter();

        writer.startElement("div", null);
        writer.writeAttribute("class", styleClass, null);

        facet.encodeAll(context);

        writer.endElement("div");
    }

    protected void encodeTfoot(FacesContext context, TreeTable tt) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        ColumnGroup group = tt.getColumnGroup("footer");
        boolean hasFooterColumn = tt.hasFooterColumn();
        boolean shouldRenderFooter = (hasFooterColumn || group != null);

        if (!shouldRenderFooter) {
            return;
        }

        writer.startElement("tfoot", null);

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
                                    encodeColumnFooter(context, tt, column);
                                }
                                else if (footerRowChild instanceof Columns columns) {
                                    List<DynamicColumn> dynamicColumns = columns.getDynamicColumns();
                                    for (DynamicColumn dynaColumn : dynamicColumns) {
                                        dynaColumn.applyModel();
                                        encodeColumnFooter(context, tt, dynaColumn);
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
        else if (hasFooterColumn) {
            writer.startElement("tr", null);

            List<UIColumn> columns = tt.getColumns();
            for (int i = 0; i < columns.size(); i++) {
                UIColumn column = columns.get(i);

                if (column instanceof Column) {
                    encodeColumnFooter(context, tt, column);
                }
                else if (column instanceof DynamicColumn dynamicColumn) {
                    dynamicColumn.applyModel();

                    encodeColumnFooter(context, tt, dynamicColumn);
                }
            }

            writer.endElement("tr");
        }

        writer.endElement("tfoot");
    }

    public void encodeColumnFooter(FacesContext context, TreeTable table, UIColumn column) throws IOException {
        if (!column.isRendered()) {
            return;
        }

        ResponseWriter writer = context.getResponseWriter();
        int colspan = column.getColspan();
        int rowspan = column.getRowspan();
        UIComponent footerFacet = column.getFooterFacet();
        String footerText = column.getFooterText();

        String style = column.getStyle();
        String columnStyleClass = column.getStyleClass();
        columnStyleClass = (columnStyleClass == null) ? TreeTable.COLUMN_HEADER_CLASS : TreeTable.COLUMN_HEADER_CLASS + " " + columnStyleClass;

        int responsivePriority = column.getResponsivePriority();
        if (responsivePriority > 0) {
            columnStyleClass = columnStyleClass + " p-column-p-" + responsivePriority;
        }

        writer.startElement("td", null);
        writer.writeAttribute("class", columnStyleClass, null);
        if (style != null) {
            writer.writeAttribute("style", style, null);
        }
        if (rowspan != 1) {
            writer.writeAttribute("rowspan", rowspan, null);
        }
        if (colspan != 1) {
            writer.writeAttribute("colspan", colspan, null);
        }

        if (FacetUtils.shouldRenderFacet(footerFacet)) {
            footerFacet.encodeAll(context);
        }
        else if (footerText != null) {
            writer.writeText(footerText, null);
        }

        writer.endElement("td");
    }

    protected void encodeDynamicCell(FacesContext context, TreeTable component, UIColumn column) throws IOException {
        column.encodeAll(context);
    }

    protected void encodeDefaultFieldCell(FacesContext context, TreeTable component, UIColumn column, ResponseWriter writer) throws IOException {
        Object value = component.getConvertedFieldValue(context, column);
        if (value != null) {
            writer.writeText(value, null);
        }
    }

    @Override
    public void encodeChildren(FacesContext facesContext, TreeTable component) throws IOException {
        //Do nothing
    }

    @Override
    public boolean getRendersChildren() {
        return true;
    }

    private void encodeStateHolder(FacesContext context, TreeTable component, String name, String value) throws IOException {
        renderHiddenInput(context, name, value, false);
    }

    protected void renderNativeCheckbox(FacesContext context, TreeTable component, boolean checked, boolean partialSelected)
            throws IOException {

        ResponseWriter writer = context.getResponseWriter();

        writer.startElement("input", null);
        writer.writeAttribute("type", "checkbox", null);
        writer.writeAttribute("name", component.getContainerClientId(context) + "_checkbox", null);

        if (checked) {
            writer.writeAttribute("checked", "checked", null);
        }

        if (partialSelected) {
            writer.writeAttribute("class", "p-treetable-indeterminate", null);
        }

        writer.endElement("input");
    }

    protected boolean hasColumnDefaultRendering(TreeTable table, UIColumn column) {
        return column.getChildren().isEmpty()
                && (table.getSortByAsMap().containsKey(column.getColumnKey())
                || table.getFilterByAsMap().containsKey(column.getColumnKey())
                || LangUtils.isNotBlank(column.getField()));

    }
}
