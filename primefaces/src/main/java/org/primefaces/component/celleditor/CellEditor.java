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
package org.primefaces.component.celleditor;

import org.primefaces.cdk.api.FacesComponentInfo;
import org.primefaces.component.datatable.DataTable;
import org.primefaces.component.treetable.TreeTable;

import jakarta.faces.component.FacesComponent;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;

@FacesComponent(value = CellEditor.COMPONENT_TYPE, namespace = CellEditor.COMPONENT_FAMILY)
@FacesComponentInfo(description = "CellEditor is a helper component of datatable used for incell editing.")
public class CellEditor extends CellEditorBaseImpl {

    public static final String COMPONENT_TYPE = "org.primefaces.component.CellEditor";

    private UIComponent parentTable;

    @Override
    public void processDecodes(FacesContext context) {
        if (!isRendered() || isDisabled() || !isParentTableEditable(context)) {
            return;
        }
        if (isEditRequest(context)) {
            super.processDecodes(context);
        }
    }

    @Override
    public void processValidators(FacesContext context) {
        if (isEditRequest(context)) {
            super.processValidators(context);
        }
    }

    @Override
    public void processUpdates(FacesContext context) {
        if (isEditRequest(context)) {
            super.processUpdates(context);
        }
    }

    public boolean isEditRequest(FacesContext context) {
        return context.getExternalContext().getRequestParameterMap().containsKey(getClientId(context));
    }

    protected boolean isParentTableEditable(FacesContext context) {
        UIComponent table = getParentTable(context);
        if (table instanceof DataTable dataTable) {
            return dataTable.isEditable();
        }
        if (table instanceof TreeTable treeTable) {
            return treeTable.isEditable();
        }
        return true;
    }

    public UIComponent getParentTable(FacesContext context) {
        if (parentTable == null) {
            UIComponent parent = getParent();

            while (parent != null) {
                if (parent instanceof DataTable || parent instanceof TreeTable) {
                    parentTable = parent;
                    break;
                }

                parent = parent.getParent();
            }
        }

        return parentTable;
    }

}