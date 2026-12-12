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
package org.primefaces.component.datatable.feature;

import org.primefaces.component.datatable.DataTable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import jakarta.el.ELContext;
import jakarta.el.ValueExpression;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SelectionOrderTest {

    private FacesContext context;
    private DataTable table;
    private ValueExpression selectionVE;

    @BeforeEach
    void setUp() {
        context = mock(FacesContext.class);
        ExternalContext externalContext = mock(ExternalContext.class);
        when(context.getExternalContext()).thenReturn(externalContext);
        when(externalContext.getRequestMap()).thenReturn(new HashMap<>());
        when(context.getELContext()).thenReturn(mock(ELContext.class));

        selectionVE = mock(ValueExpression.class);
        when(selectionVE.getType(any())).thenAnswer(i -> List.class);
        when(selectionVE.getValue(any())).thenReturn(new ArrayList<>());

        table = mock(DataTable.class);
        when(table.isSingleSelectionMode()).thenReturn(false);
        when(table.isSelectionEnabled()).thenReturn(true);
        when(table.getVar()).thenReturn("row");
        when(table.getValueExpression(DataTable.PropertyKeys.selection.toString())).thenReturn(selectionVE);
        when(table.getValueExpression(DataTable.PropertyKeys.selection.name())).thenReturn(selectionVE);
        when(table.getRowKey(any())).thenAnswer(i -> i.getArgument(0));
        when(table.getRowData(any(String.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void multipleSelectionKeepsTheOrderOfTheSubmittedRowKeys() {
        Set<String> rowKeys = new LinkedHashSet<>();
        for (long id = 48211907L; id <= 48211912L; id++) {
            rowKeys.add(Long.toString(id));
        }

        new SelectionFeature().decodeSelection(context, table, rowKeys);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(selectionVE).setValue(any(), captor.capture());
        assertEquals(List.of("48211907", "48211908", "48211909", "48211910", "48211911", "48211912"), captor.getValue());
    }
}
