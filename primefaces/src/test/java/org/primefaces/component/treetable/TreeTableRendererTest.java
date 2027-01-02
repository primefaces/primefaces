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

import org.primefaces.component.column.Column;
import org.primefaces.component.columngroup.ColumnGroup;
import org.primefaces.component.row.Row;
import org.primefaces.mock.CollectingResponseWriter;
import org.primefaces.mock.FacesContextMock;
import org.primefaces.model.DefaultTreeNode;
import org.primefaces.model.TreeNode;

import java.util.HashMap;

import jakarta.faces.context.FacesContext;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TreeTableRendererTest {

    private static int columnId;

    private static TreeTable treeTable() {
        TreeNode<String> root = new DefaultTreeNode<>();
        new DefaultTreeNode<>("one", root);
        new DefaultTreeNode<>("two", root);

        TreeTable treeTable = new TreeTable();
        treeTable.setId("treetable");
        treeTable.setVar("node");
        treeTable.setValue(root);
        // initFilterBy resolves the global filter through the search expression handler, which the mocks do not have
        treeTable.setFilterByAsMap(new HashMap<>());
        return treeTable;
    }

    /**
     * stripedRows is opt-in, the same way it is on DataTable, so the class only shows up when asked for.
     */
    @Test
    void encodeMarkupWritesStripedRowsClass() throws Exception {
        CollectingResponseWriter writer = new CollectingResponseWriter();
        FacesContext context = new FacesContextMock(writer);

        TreeTable treeTable = treeTable();
        treeTable.setStripedRows(true);

        new TreeTableRenderer().encodeMarkup(context, treeTable);

        assertTrue(writer.toString().contains(TreeTable.STRIPED_ROWS_CLASS), writer.toString());
    }

    @Test
    void encodeMarkupWithoutStripedRows() throws Exception {
        CollectingResponseWriter writer = new CollectingResponseWriter();
        FacesContext context = new FacesContextMock(writer);

        new TreeTableRenderer().encodeMarkup(context, treeTable());

        assertFalse(writer.toString().contains(TreeTable.STRIPED_ROWS_CLASS), writer.toString());
    }

    private static Column column(String headerText) {
        Column column = new Column();
        column.setId("column" + columnId++);
        column.setHeaderText(headerText);
        return column;
    }

    private static TreeTable groupedTreeTable() {
        TreeTable treeTable = treeTable();

        ColumnGroup group = new ColumnGroup();
        group.setType("header");
        Row firstRow = new Row();
        Column grouped = column("Group");
        grouped.setColspan(2);
        firstRow.getChildren().add(grouped);
        Column type = column("Type");
        type.setRowspan(2);
        firstRow.getChildren().add(type);
        Row secondRow = new Row();
        secondRow.getChildren().add(column("Name"));
        Column size = column("Size");
        size.setWidth("120");
        secondRow.getChildren().add(size);
        group.getChildren().add(firstRow);
        group.getChildren().add(secondRow);
        treeTable.getChildren().add(group);

        treeTable.getChildren().add(column("Name"));
        treeTable.getChildren().add(column("Size"));
        treeTable.getChildren().add(column("Type"));
        return treeTable;
    }

    /**
     * With a header columnGroup the first header row decides the column widths under table-layout: fixed,
     * so the leaf column widths have to be repeated in a colgroup, see #14132.
     */
    @Test
    void encodeMarkupWithColumnGroupWritesColgroupWidths() throws Exception {
        CollectingResponseWriter writer = new CollectingResponseWriter();
        FacesContext context = new FacesContextMock(writer);

        new TreeTableRenderer().encodeMarkup(context, groupedTreeTable());

        String markup = writer.toString();
        assertTrue(markup.contains("<colgroup<col</col><col style=\"width:120px\"</col><col</col></colgroup>"), markup);
    }

    @Test
    void encodeMarkupWithColumnGroupSkipsHiddenColumnsInColgroup() throws Exception {
        CollectingResponseWriter writer = new CollectingResponseWriter();
        FacesContext context = new FacesContextMock(writer);

        TreeTable treeTable = groupedTreeTable();
        ((Column) treeTable.getChildren().get(2)).setVisible(false);
        ((Column) treeTable.getChildren().get(3)).setWidth("90");

        new TreeTableRenderer().encodeMarkup(context, treeTable);

        String markup = writer.toString();
        assertTrue(markup.contains("<colgroup<col</col><col style=\"width:90px\"</col></colgroup>"), markup);
    }

    @Test
    void encodeMarkupWithoutColumnGroupWritesNoColgroup() throws Exception {
        CollectingResponseWriter writer = new CollectingResponseWriter();
        FacesContext context = new FacesContextMock(writer);

        TreeTable treeTable = treeTable();
        Column size = column("Size");
        size.setWidth("120");
        treeTable.getChildren().add(size);

        new TreeTableRenderer().encodeMarkup(context, treeTable);

        assertFalse(writer.toString().contains("<colgroup"), writer.toString());
    }
}
