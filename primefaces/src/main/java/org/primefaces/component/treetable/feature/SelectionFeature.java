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
package org.primefaces.component.treetable.feature;

import org.primefaces.component.treetable.TreeTable;
import org.primefaces.model.TreeNode;
import org.primefaces.util.ComponentUtils;
import org.primefaces.util.LangUtils;

import java.util.List;
import java.util.Map;

import jakarta.faces.FacesException;
import jakarta.faces.context.FacesContext;

public class SelectionFeature implements TreeTableFeature {

    @Override
    public void decode(FacesContext context, TreeTable table) {
        boolean multiple = table.isMultipleSelectionMode();
        Class<?> selectionType = table.getSelectionType();
        boolean isArray = selectionType != null && selectionType.isArray();
        TreeNode root = table.getValue();

        if (multiple && selectionType != null && !isArray && !List.class.isAssignableFrom(selectionType)) {
            throw new FacesException("Multiple selection reference must be an Array or a List for TreeTable " + table.getClientId());
        }

        Map<String, String> params = context.getExternalContext().getRequestParameterMap();
        String clientId = table.getClientId(context);

        //decode selection
        String selectionValue = params.get(table.getClientId(context) + "_selection");
        String[] selectedNodePaths = LangUtils.isBlank(selectionValue) ? new String[0] : selectionValue.split(",");
        if (!multiple && selectedNodePaths.length > 1) {
            selectedNodePaths = new String[] {selectedNodePaths[0]};
        }

        List<TreeNode<?>> selectedNodes = table.decodeSelectedNodes(root, selectedNodePaths, table.getSelection());
        if (multiple) {
            table.setSelection(isArray ? selectedNodes.toArray(new TreeNode[selectedNodes.size()]) : selectedNodes);
        }
        else {
            table.setSelection(selectedNodes.isEmpty() ? null : selectedNodes.get(0));
        }

        // the descendants are sent back to the client to be added to the selection, so they must only be collected
        // when the selection actually propagates down - like TreeRenderer does for the Tree, see #9925
        if (table.isCheckboxSelectionMode() && isSelectionRequest(context, clientId) && table.isPropagateSelectionDown()
                && ComponentUtils.isRequestSource(table, context)) {
            String selectedNodePath = params.get(clientId + "_instantSelection");
            table.setNodePath(root, selectedNodePath);
            table.addDescendantsToSelection(table.getRowNode(), true);
        }
    }

    @Override
    public boolean shouldDecode(FacesContext context, TreeTable table) {
        return table.isSelectionEnabled();
    }

    @Override
    public boolean shouldEncode(FacesContext context, TreeTable table) {
        return false;
    }

    private boolean isSelectionRequest(FacesContext context, String clientId) {
        return context.getExternalContext().getRequestParameterMap().containsKey(clientId + "_instantSelection");
    }
}
