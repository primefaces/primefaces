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
package org.primefaces.component.dataview;

import org.primefaces.PrimeFaces;
import org.primefaces.cdk.api.FacesComponentInfo;
import org.primefaces.component.api.IterationStatus;
import org.primefaces.event.data.PageEvent;
import org.primefaces.model.LazyDataModel;
import org.primefaces.util.ComponentUtils;
import org.primefaces.util.Constants;
import org.primefaces.util.LangUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import jakarta.faces.application.ResourceDependency;
import jakarta.faces.component.FacesComponent;
import jakarta.faces.component.UIComponent;
import jakarta.faces.component.visit.VisitCallback;
import jakarta.faces.component.visit.VisitContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.AjaxBehaviorEvent;
import jakarta.faces.event.FacesEvent;
import jakarta.faces.event.PhaseId;
import jakarta.faces.model.DataModel;

@FacesComponent(value = DataView.COMPONENT_TYPE, namespace = DataView.COMPONENT_FAMILY)
@FacesComponentInfo(description = "DataView displays data in grid or list layout.")
@ResourceDependency(library = "primefaces", name = "components.css")
@ResourceDependency(library = "primefaces", name = "jquery/jquery.js")
@ResourceDependency(library = "primefaces", name = "core.js")
@ResourceDependency(library = "primefaces", name = "components.js")
public class DataView extends DataViewBaseImpl {

    public static final String COMPONENT_TYPE = "org.primefaces.component.DataView";

    public static final String DATAVIEW_CLASS = "p-dataview p-component";
    public static final String LIST_LAYOUT_CLASS = "p-dataview-list";
    public static final String GRID_LAYOUT_CLASS = "p-dataview-grid";
    public static final String HEADER_CLASS = "p-dataview-header p-component-header";
    public static final String FOOTER_CLASS = "p-dataview-footer p-component-header";
    public static final String CONTENT_CLASS = "p-dataview-content p-component-content";
    public static final String BUTTON_CONTAINER_CLASS = "p-dataview-layout-options p-selectonebutton p-buttonset";
    public static final String BUTTON_CLASS = "p-button p-button-icon-only p-state-default";
    public static final String LIST_LAYOUT_ICON_CLASS = "p-button-icon-left p-icon p-list-icon p-dataview-list-layout-icon p-c";
    public static final String GRID_LAYOUT_ICON_CLASS = "p-button-icon-left p-icon p-grid-icon p-dataview-grid-layout-icon p-c";
    public static final String LIST_LAYOUT_CONTAINER_CLASS = "p-dataview-list-container";
    public static final String ROW_CLASS = "p-dataview-row";
    public static final String GRID_LAYOUT_ROW_CLASS = "p-dataview-row";
    public static final String GRID_LAYOUT_COLUMN_CLASS = "p-dataview-column";
    public static final String EMPTY_MESSAGE_CLASS = "p-dataview-empty-message";

    private DataViewGridItem gridItem;
    private DataViewListItem listItem;

    public boolean isLayoutRequest(FacesContext context) {
        return context.getExternalContext().getRequestParameterMap().containsKey(getClientId(context) + "_layout");
    }

    @Override
    public boolean isPaginationRequest(FacesContext context) {
        return context.getExternalContext().getRequestParameterMap().containsKey(getClientId(context) + "_pagination");
    }

    @Override
    public void queueEvent(FacesEvent event) {
        FacesContext context = event.getFacesContext();

        if (ComponentUtils.isRequestSource(this, context) && event instanceof AjaxBehaviorEvent behaviorEvent) {
            setRowIndex(-1);
            Map<String, String> params = context.getExternalContext().getRequestParameterMap();
            String eventName = params.get(Constants.RequestParams.PARTIAL_BEHAVIOR_EVENT_PARAM);

            if ("page".equals(eventName)) {
                String clientId = getClientId(context);
                int rows = getRowsToRender();
                int first = Integer.parseInt(params.get(clientId + "_first"));
                int page = rows > 0 ? (int) (first / rows) : 0;
                String rowsPerPageParam = params.get(clientId + "_rows");
                Integer rowsPerPage = LangUtils.isNotBlank(rowsPerPageParam) ? Integer.parseInt(rowsPerPageParam) : null;

                PageEvent pageEvent = new PageEvent(this, behaviorEvent.getBehavior(), page, rowsPerPage);
                pageEvent.setPhaseId(behaviorEvent.getPhaseId());

                super.queueEvent(pageEvent);
            }
        }
        else {
            super.queueEvent(event);
        }
    }

    @Override
    public void setRowIndex(int rowIndex) {
        super.setRowIndex(rowIndex);

        String varStatus = getVarStatus();
        if (varStatus != null) {
            Map<String, Object> requestMap = getFacesContext().getExternalContext().getRequestMap();
            if (rowIndex == -1) {
                requestMap.remove(varStatus);
            }
            else {
                int first = getFirst();
                int rowCount = getRowCount();
                int end = getRows() == 0 ? rowCount - 1 : Math.min(first + getRows(), rowCount) - 1;
                requestMap.put(varStatus, new IterationStatus(rowIndex == 0, rowIndex == rowCount - 1, rowIndex, rowIndex, first, end, 1));
            }
        }
    }

    public DataViewGridItem getGridItem() {
        return gridItem;
    }

    public DataViewListItem getListItem() {
        return listItem;
    }

    public void findViewItems() {
        for (UIComponent kid : getChildren()) {
            if (kid.isRendered()) {
                if (kid instanceof DataViewListItem item1) {
                    listItem = item1;
                }
                else if (kid instanceof DataViewGridItem item) {
                    gridItem = item;
                }
            }
        }
    }

    public void loadLazyDataIfRequired() {
        if (isLazy() && getDataModel().getWrappedData() == null) {
            loadLazyData();
        }
    }

    @Override
    protected void processChildren(FacesContext context, PhaseId phaseId) {
        if (context.isPostback()) {
            loadLazyDataIfRequired();
        }
        super.processChildren(context, phaseId);
    }

    @Override
    protected boolean visitRows(VisitContext context, VisitCallback callback, boolean visitRows) {
        if (context.getFacesContext().isPostback() && !ComponentUtils.isSkipIteration(context, context.getFacesContext())) {
            loadLazyDataIfRequired();
        }
        return super.visitRows(context, callback, visitRows);
    }

    public void loadLazyData() {
        DataModel<?> model = getDataModel();

        if (model instanceof LazyDataModel<?> lazyModel) {

            lazyModel.setRowCount(lazyModel.count(Collections.emptyMap()));
            calculateFirst();

            List<?> data = lazyModel.load(getFirst(), getRows(), Collections.emptyMap(), Collections.emptyMap());

            lazyModel.setPageSize(getRows());
            lazyModel.setWrappedData(data);

            //Update paginator
            if (ComponentUtils.isRequestSource(this, getFacesContext()) && isPaginator()) {
                PrimeFaces.current().ajax().addCallbackParam("totalRecords", lazyModel.getRowCount());
            }
        }
    }

    @Override
    public Object saveState(FacesContext context) {
        // reset component for MyFaces view pooling
        gridItem = null;
        listItem = null;

        return super.saveState(context);
    }

    public void reset() {
        setFirst(0);
        resetRows();
        setLayout(null);
    }

    @Override
    public void resetMultiViewState() {
        reset();
    }

    @Override
    public void restoreMultiViewState() {
        DataViewState viewState = getMultiViewState(false);
        if (viewState != null) {
            if (LangUtils.isNotEmpty(viewState.getLayout())) {
                setLayout(viewState.getLayout());
            }

            if (isPaginator()) {
                setFirst(viewState.getFirst());
                int rows = (viewState.getRows() == 0) ? getRows() : viewState.getRows();
                setRows(rows);
            }
        }
    }

    @Override
    public DataViewState getMultiViewState(boolean create) {
        FacesContext fc = getFacesContext();
        String viewId = fc.getViewRoot().getViewId();

        return PrimeFaces.current().multiViewState()
                .get(viewId, getClientId(fc), create, DataViewState::new);
    }
}