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
    void encodeMarkupWithColumnGroupKeepsHiddenColumnCol() throws Exception {
        CollectingResponseWriter writer = new CollectingResponseWriter();
        FacesContext context = new FacesContextMock(writer);

        TreeTable treeTable = groupedTreeTable();
        ((Column) treeTable.getChildren().get(2)).setVisible(false);
        ((Column) treeTable.getChildren().get(3)).setWidth("90");

        new TreeTableRenderer().encodeMarkup(context, treeTable);

        // the invisible Size column keeps a p-hidden col with its width for the ColumnToggler, while the
        // first-row Type column gets an empty col so its th keeps deciding (no body width fallback either)
        String markup = writer.toString();
        assertTrue(markup.contains("<colgroup<col</col><col class=\"p-hidden\" style=\"width:120px\"</col><col</col></colgroup>"), markup);
    }

    @Test
    void encodeMarkupWithColumnGroupFirstRowWidthStaysOnHeaderCell() throws Exception {
        CollectingResponseWriter writer = new CollectingResponseWriter();
        FacesContext context = new FacesContextMock(writer);

        TreeTable treeTable = groupedTreeTable();
        ColumnGroup group = (ColumnGroup) treeTable.getChildren().get(0);
        Row firstRow = (Row) group.getChildren().get(0);
        ((Column) firstRow.getChildren().get(1)).setWidth("100");
        ((Column) treeTable.getChildren().get(3)).setWidth("100");

        new TreeTableRenderer().encodeMarkup(context, treeTable);

        String markup = writer.toString();
        assertTrue(markup.contains("<colgroup<col</col><col style=\"width:120px\"</col><col</col></colgroup>"), markup);
        assertFalse(markup.contains("<col style=\"width:100px\""), markup);
    }

    @Test
    void encodeMarkupWithColumnGroupNonRenderedColumnDoesNotShiftWidths() throws Exception {
        CollectingResponseWriter writer = new CollectingResponseWriter();
        FacesContext context = new FacesContextMock(writer);

        TreeTable treeTable = treeTable();
        ColumnGroup group = new ColumnGroup();
        group.setType("header");
        Row firstRow = new Row();
        Column grouped = column("Group");
        grouped.setColspan(2);
        firstRow.getChildren().add(grouped);
        Row secondRow = new Row();
        Column name = column("Name");
        name.setWidth("100");
        secondRow.getChildren().add(name);
        Column hidden = column("Hidden");
        hidden.setWidth("999");
        hidden.setRendered(false);
        secondRow.getChildren().add(hidden);
        Column size = column("Size");
        size.setWidth("200");
        secondRow.getChildren().add(size);
        group.getChildren().add(firstRow);
        group.getChildren().add(secondRow);
        treeTable.getChildren().add(group);
        treeTable.getChildren().add(column("Name"));
        Column bodyHidden = column("Hidden");
        bodyHidden.setRendered(false);
        treeTable.getChildren().add(bodyHidden);
        treeTable.getChildren().add(column("Size"));

        new TreeTableRenderer().encodeMarkup(context, treeTable);

        String markup = writer.toString();
        assertTrue(markup.contains("<colgroup<col style=\"width:100px\"</col><col style=\"width:200px\"</col></colgroup>"), markup);
    }

    @Test
    void encodeMarkupWithColumnGroupBodyColspanGetsColPerSlot() throws Exception {
        CollectingResponseWriter writer = new CollectingResponseWriter();
        FacesContext context = new FacesContextMock(writer);

        TreeTable treeTable = treeTable();
        ColumnGroup group = new ColumnGroup();
        group.setType("header");
        Row firstRow = new Row();
        for (int i = 0; i < 2; i++) {
            Column grouped = column("Group" + i);
            grouped.setColspan(2);
            firstRow.getChildren().add(grouped);
        }
        Row secondRow = new Row();
        for (String width : new String[] {"100", "200", "150", "80"}) {
            Column leaf = column("Leaf" + width);
            leaf.setWidth(width);
            secondRow.getChildren().add(leaf);
        }
        group.getChildren().add(firstRow);
        group.getChildren().add(secondRow);
        treeTable.getChildren().add(group);
        Column merged = column("Merged");
        merged.setColspan(2);
        treeTable.getChildren().add(merged);
        treeTable.getChildren().add(column("Third"));
        treeTable.getChildren().add(column("Fourth"));

        new TreeTableRenderer().encodeMarkup(context, treeTable);

        String markup = writer.toString();
        assertTrue(markup.contains("<colgroup<col style=\"width:100px\"</col><col style=\"width:200px\"</col>"
                + "<col style=\"width:150px\"</col><col style=\"width:80px\"</col></colgroup>"), markup);
    }

    @Test
    void encodeMarkupWithColumnGroupResponsivePriorityClassOnCol() throws Exception {
        CollectingResponseWriter writer = new CollectingResponseWriter();
        FacesContext context = new FacesContextMock(writer);

        TreeTable treeTable = groupedTreeTable();
        ((Column) treeTable.getChildren().get(2)).setResponsivePriority(3);

        new TreeTableRenderer().encodeMarkup(context, treeTable);

        String markup = writer.toString();
        assertTrue(markup.contains("<col class=\"p-column-p-3\" style=\"width:120px\""), markup);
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
