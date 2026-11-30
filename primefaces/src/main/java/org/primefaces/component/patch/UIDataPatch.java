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
package org.primefaces.component.patch;

import org.primefaces.util.ComponentTraversalUtils;
import org.primefaces.util.ComponentUtils;
import org.primefaces.util.SharedStringBuilder;

import java.io.IOException;
import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import jakarta.faces.FacesException;
import jakarta.faces.application.Application;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.application.StateManager;
import jakarta.faces.component.EditableValueHolder;
import jakarta.faces.component.UIComponent;
import jakarta.faces.component.UIComponentBase;
import jakarta.faces.component.UIData;
import jakarta.faces.component.UIForm;
import jakarta.faces.component.UINamingContainer;
import jakarta.faces.component.UIViewRoot;
import jakarta.faces.component.UniqueIdVendor;
import jakarta.faces.component.visit.VisitCallback;
import jakarta.faces.component.visit.VisitContext;
import jakarta.faces.component.visit.VisitHint;
import jakarta.faces.component.visit.VisitResult;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.AbortProcessingException;
import jakarta.faces.event.FacesEvent;
import jakarta.faces.event.FacesListener;
import jakarta.faces.event.PhaseId;
import jakarta.faces.event.PostValidateEvent;
import jakarta.faces.event.PreValidateEvent;
import jakarta.faces.render.Renderer;

/**
 * Implementation independent replacement of the Faces {@link UIData} internals (row index, per-row state, events, visiting).
 * <p>
 * Why we don't just extend the {@link UIData} of the Faces implementation:
 * <ul>
 *   <li>Mojarra and MyFaces implement the internals differently (client id with row index, per-row state, nested iterator
 *       detection, event handling), so the same component would behave differently depending on the implementation.
 *       Owning the code gives PrimeFaces one behavior and one place to fix bugs, independent of the implementation version.</li>
 *   <li>The spec {@link UIData} only processes, visits and saves the state of {@code UIColumn} children. PrimeFaces components
 *       iterate arbitrary children and facets (DataView, DataScroller, Chronoline, ...), column groups and dynamic columns.</li>
 *   <li>The implementations keep most of these internals private, while PrimeFaces needs hooks for e.g. {@code rowIndexVar},
 *       lazy loading or skipping children ({@link #setRowModel(int)}, {@link #iterate(FacesContext, PhaseId)}, ...).</li>
 *   <li>Mojarra didn't detect PrimeFaces iterating components (e.g. a repeating TabView) as parent iterator,
 *       which broke the per-row state of nested tables ({@link #isNestedWithinIterator()}).</li>
 * </ul>
 * Originally based on Mojarra's {@code UIData}, with some bits of MyFaces:
 * <ul>
 *   <li>{@link #getClientId(FacesContext)} and {@link #getContainerClientId(FacesContext)} from MyFaces (MYFACES-2744)</li>
 *   <li>per-row state saving for {@code rowStatePreserved} from MyFaces</li>
 *   <li>MyFaces view pooling support in {@link #saveState(FacesContext)}</li>
 * </ul>
 * PrimeFaces fixes on top: {@link #visitTree(VisitContext, VisitCallback)} restores the row var as well as the row index (#13967),
 * {@link #broadcast(FacesEvent)} always restores the row index (#15531).
 * <p>
 * Iterating and visiting the children is left to the subclass.
 */
public abstract class UIDataPatch extends UIData {

    protected static final String SB_ID = UIDataPatch.class.getName() + "#id";

    protected enum PropertyKeys {
        rowIndex,
        /** {@link SavedState} per descendant client id, used if {@code rowStatePreserved} is disabled */
        saved
    }

    /** previous value of the var, restored when the iteration is done */
    protected Object oldVar;

    /** cached client id without row index, not part of the state */
    protected String baseClientId;

    /** cached result of {@link #isNestedWithinIterator()}, not part of the state */
    protected Boolean isNested;

    protected Map<String, Object> _rowDeltaStates = new HashMap<>();
    protected Map<String, Object> _rowTransientStates = new HashMap<>();
    protected Object _initialDescendantFullComponentState;

    /**
     * Updates the row index on the data model and exposes the row data as var.
     *
     * @param rowIndex the row index or -1
     */
    public abstract void setRowModel(int rowIndex);

    /**
     * Processes the facets and the rows of the children for the given phase.
     *
     * @param context the {@link FacesContext}
     * @param phaseId the current phase
     */
    protected abstract void iterate(FacesContext context, PhaseId phaseId);

    protected abstract boolean visitColumnsAndColumnFacets(VisitContext context, VisitCallback callback, boolean visitRows);

    protected abstract boolean visitRows(VisitContext context, VisitCallback callback, boolean visitRows);

    @Override
    public int getRowIndex() {
        return (Integer) getStateHelper().eval(PropertyKeys.rowIndex, -1);
    }

    @Override
    public void setRowIndex(int rowIndex) {
        if (isRowStatePreserved()) {
            setRowIndexRowStatePreserved(rowIndex);
        }
        else {
            setRowIndexWithoutRowStatePreserved(rowIndex);
        }
    }

    protected void setRowIndexWithoutRowStatePreserved(int rowIndex) {
        saveDescendantState();
        setRowModel(rowIndex);
        restoreDescendantState();
    }

    protected void setRowIndexRowStatePreserved(int rowIndex) {
        if (rowIndex < -1) {
            throw new IllegalArgumentException("rowIndex is less than -1");
        }

        if (getRowIndex() == rowIndex) {
            return;
        }

        FacesContext context = getFacesContext();

        if (_initialDescendantFullComponentState != null) {
            Map<String, Object> sm = saveFullDescendantComponentStates(context, null, getChildren().iterator(), false);
            if (sm != null && !sm.isEmpty()) {
                _rowDeltaStates.put(getContainerClientId(context), sm);
            }
            if (getRowIndex() != -1) {
                _rowTransientStates.put(getContainerClientId(context),
                        saveTransientDescendantComponentStates(context, null, getChildren().iterator(), false));
            }
        }

        setRowModel(rowIndex);

        if (_initialDescendantFullComponentState != null) {
            Object rowState = _rowDeltaStates.get(getContainerClientId(context));
            if (rowState == null) {
                restoreFullDescendantComponentStates(context, getChildren().iterator(), _initialDescendantFullComponentState, false);
            }
            else {
                restoreFullDescendantComponentDeltaStates(context, getChildren().iterator(), rowState, _initialDescendantFullComponentState, false);
            }

            Map<String, Object> transientState = getRowIndex() == -1
                    ? null
                    : (Map<String, Object>) _rowTransientStates.get(getContainerClientId(context));
            restoreTransientDescendantComponentStates(context, getChildren().iterator(), transientState, false);
        }
    }

    /**
     * Same as {@link UIComponentBase#getClientId(FacesContext)}, the row index is appended by
     * {@link #getContainerClientId(FacesContext)} (MYFACES-2744).
     */
    @Override
    public String getClientId(FacesContext context) {
        if (baseClientId != null) {
            return baseClientId;
        }

        String id = getId();
        if (id == null) {
            UniqueIdVendor parentUniqueIdVendor = ComponentTraversalUtils.closestUniqueIdVendor(this);

            if (parentUniqueIdVendor == null) {
                UIViewRoot viewRoot = context.getViewRoot();
                if (viewRoot == null) {
                    throw new FacesException("Cannot create clientId for " + getClass().getCanonicalName());
                }
                id = viewRoot.createUniqueId();
            }
            else {
                id = parentUniqueIdVendor.createUniqueId(context, null);
            }

            setId(id);
        }

        UIComponent namingContainer = ComponentTraversalUtils.closestNamingContainer(this);
        String containerClientId = namingContainer == null ? null : namingContainer.getContainerClientId(context);
        if (containerClientId != null) {
            StringBuilder sb = SharedStringBuilder.get(context, SB_ID, containerClientId.length() + 10);
            baseClientId = sb.append(containerClientId).append(UINamingContainer.getSeparatorChar(context)).append(id).toString();
        }
        else {
            baseClientId = id;
        }

        Renderer renderer = getRenderer(context);
        if (renderer != null) {
            baseClientId = renderer.convertClientId(context, baseClientId);
        }

        return baseClientId;
    }

    @Override
    public String getContainerClientId(FacesContext context) {
        String clientId = getClientId(context);

        int rowIndex = getRowIndex();
        if (rowIndex == -1) {
            return clientId;
        }

        StringBuilder sb = SharedStringBuilder.get(context, SB_ID, clientId.length() + 4);
        return sb.append(clientId).append(context.getNamingContainerSeparatorChar()).append(rowIndex).toString();
    }

    @Override
    public void setId(String id) {
        super.setId(id);
        baseClientId = null;
    }

    /**
     * Wraps the event, so that {@link #broadcast(FacesEvent)} can restore the row of the event source.
     */
    @Override
    public void queueEvent(FacesEvent event) {
        super.queueEvent(new WrapperEvent(this, event, getRowIndex()));
    }

    @Override
    public void broadcast(FacesEvent event) throws AbortProcessingException {
        if (!(event instanceof WrapperEvent wrapperEvent)) {
            super.broadcast(event);
            return;
        }

        FacesContext context = event.getFacesContext();
        if (isNestedWithinIterator()) {
            setDataModel(null);
        }

        int oldRowIndex = getRowIndex();
        setRowIndex(wrapperEvent.getRowIndex());

        FacesEvent rowEvent = wrapperEvent.getFacesEvent();
        UIComponent source = rowEvent.getComponent();
        UIComponent compositeParent = null;
        try {
            if (!UIComponent.isCompositeComponent(source)) {
                compositeParent = UIComponent.getCompositeComponentParent(source);
            }
            if (compositeParent != null) {
                compositeParent.pushComponentToEL(context, null);
            }
            source.pushComponentToEL(context, null);
            source.broadcast(rowEvent);
        }
        finally {
            try {
                source.popComponentFromEL(context);
                if (compositeParent != null) {
                    compositeParent.popComponentFromEL(context);
                }
            }
            finally {
                // #15531 always restore the row index, even if the listener threw (e.g. AbortProcessingException)
                setRowIndex(oldRowIndex);
            }
        }
    }

    @Override
    public void encodeBegin(FacesContext context) throws IOException {
        preEncode(context);
        super.encodeBegin(context);
    }

    @Override
    public void processDecodes(FacesContext context) {
        if (!isRendered()) {
            return;
        }

        pushComponentToEL(context, this);
        preDecode(context);
        iterate(context, PhaseId.APPLY_REQUEST_VALUES);
        decode(context);
        popComponentFromEL(context);
    }

    @Override
    public void processValidators(FacesContext context) {
        if (!isRendered()) {
            return;
        }

        pushComponentToEL(context, this);
        Application app = context.getApplication();
        app.publishEvent(context, PreValidateEvent.class, this);
        preValidate(context);
        iterate(context, PhaseId.PROCESS_VALIDATIONS);
        app.publishEvent(context, PostValidateEvent.class, this);
        popComponentFromEL(context);
    }

    @Override
    public void processUpdates(FacesContext context) {
        if (!isRendered()) {
            return;
        }

        pushComponentToEL(context, this);
        preUpdate(context);
        iterate(context, PhaseId.UPDATE_MODEL_VALUES);
        popComponentFromEL(context);
    }

    @Override
    public boolean visitTree(VisitContext context, VisitCallback callback) {
        if (!isVisitable(context)) {
            return false;
        }

        FacesContext facesContext = context.getFacesContext();
        boolean visitRows = !context.getHints().contains(VisitHint.SKIP_ITERATION);

        // #13967 also remember the row var, because setRowIndex(-1) removes it from the request map
        // unconditionally, even when it belongs to another UIData that shares the var name and is
        // still rendering. A tree visit must leave the var exactly as it found it.
        int oldRowIndex = -1;
        String var = null;
        Object oldVarValue = null;
        boolean hadVarValue = false;
        if (visitRows) {
            oldRowIndex = getRowIndex();

            var = getVar();
            if (var != null) {
                Map<String, Object> requestMap = facesContext.getExternalContext().getRequestMap();
                hadVarValue = requestMap.containsKey(var);
                oldVarValue = requestMap.get(var);
            }

            setRowIndex(-1);
        }

        pushComponentToEL(facesContext, null);

        try {
            VisitResult result = context.invokeVisitCallback(this, callback);
            if (result == VisitResult.COMPLETE) {
                return true;
            }

            if (result == VisitResult.ACCEPT && doVisitChildren(context, visitRows)) {
                return visitFacets(context, callback, visitRows)
                        || visitColumnsAndColumnFacets(context, callback, visitRows)
                        || visitRows(context, callback, visitRows);
            }
        }
        finally {
            popComponentFromEL(facesContext);
            if (visitRows) {
                setRowIndex(oldRowIndex);

                // #13967 restore the var we found, which setRowIndex(oldRowIndex) only does when we
                // were standing on a row of our own
                if (var != null) {
                    Map<String, Object> requestMap = facesContext.getExternalContext().getRequestMap();
                    if (hadVarValue) {
                        requestMap.put(var, oldVarValue);
                    }
                    else {
                        requestMap.remove(var);
                    }
                }
            }
        }

        return false;
    }

    protected boolean doVisitChildren(VisitContext context, boolean visitRows) {
        // getSubtreeIdsToVisit() needs our row-less client id
        if (visitRows) {
            setRowIndex(-1);
        }
        return !context.getSubtreeIdsToVisit(this).isEmpty();
    }

    protected boolean visitFacets(VisitContext context, VisitCallback callback, boolean visitRows) {
        if (visitRows) {
            setRowIndex(-1);
        }
        if (getFacetCount() > 0) {
            for (UIComponent facet : getFacets().values()) {
                if (facet.visitTree(context, callback)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Captures the initial state of the descendants, which is the base for the per-row delta states of {@code rowStatePreserved}.
     */
    @Override
    public void markInitialState() {
        if (isRowStatePreserved() && getFacesContext().getAttributes().containsKey(StateManager.IS_BUILDING_INITIAL_STATE)) {
            _initialDescendantFullComponentState = saveDescendantInitialComponentStates(getFacesContext(), getChildren().iterator(), false);
        }
        super.markInitialState();
    }

    protected void restoreFullDescendantComponentStates(FacesContext context, Iterator<UIComponent> childIterator, Object state,
            boolean restoreChildFacets) {
        Iterator<? extends Object[]> descendantStateIterator = null;
        while (childIterator.hasNext()) {
            if (descendantStateIterator == null && state != null) {
                descendantStateIterator = ((Collection<? extends Object[]>) state).iterator();
            }
            UIComponent component = childIterator.next();

            // reset the client id (see spec 3.1.6)
            component.setId(component.getId());
            if (!component.isTransient()) {
                Object childState = null;
                Object descendantState = null;
                if (descendantStateIterator != null && descendantStateIterator.hasNext()) {
                    Object[] object = descendantStateIterator.next();
                    childState = object[0];
                    descendantState = object[1];
                }

                component.clearInitialState();
                component.restoreState(context, childState);
                component.markInitialState();

                restoreFullDescendantComponentStates(context, children(component, restoreChildFacets), descendantState, true);
            }
        }
    }

    protected Collection<Object[]> saveDescendantInitialComponentStates(FacesContext context, Iterator<UIComponent> childIterator,
            boolean saveChildFacets) {
        Collection<Object[]> childStates = null;
        while (childIterator.hasNext()) {
            if (childStates == null) {
                childStates = new ArrayList<>();
            }

            UIComponent child = childIterator.next();
            if (!child.isTransient()) {
                // [state of the child, state of its descendants]
                Object descendantState = saveDescendantInitialComponentStates(context, children(child, saveChildFacets), true);
                Object state = child.saveState(context);
                childStates.add(new Object[] {state, descendantState});
            }
        }
        return childStates;
    }

    protected Map<String, Object> saveFullDescendantComponentStates(FacesContext context, Map<String, Object> stateMap,
            Iterator<UIComponent> childIterator, boolean saveChildFacets) {
        while (childIterator.hasNext()) {
            UIComponent child = childIterator.next();
            if (!child.isTransient()) {
                stateMap = saveFullDescendantComponentStates(context, stateMap, children(child, saveChildFacets), true);
                Object state = child.saveState(context);
                if (state != null) {
                    if (stateMap == null) {
                        stateMap = new HashMap<>();
                    }
                    stateMap.put(child.getClientId(context), state);
                }
            }
        }
        return stateMap;
    }

    protected void restoreFullDescendantComponentDeltaStates(FacesContext context, Iterator<UIComponent> childIterator, Object state,
            Object initialState, boolean restoreChildFacets) {
        Map<String, Object> descendantStates = (Map<String, Object>) state;
        Iterator<? extends Object[]> descendantFullStateIterator = null;
        while (childIterator.hasNext()) {
            if (descendantFullStateIterator == null && initialState != null) {
                descendantFullStateIterator = ((Collection<? extends Object[]>) initialState).iterator();
            }
            UIComponent component = childIterator.next();

            // reset the client id (see spec 3.1.6)
            component.setId(component.getId());
            if (!component.isTransient()) {
                Object childInitialState = null;
                Object descendantInitialState = null;
                Object childState = descendantStates == null ? null : descendantStates.get(component.getClientId(context));
                if (descendantFullStateIterator != null && descendantFullStateIterator.hasNext()) {
                    Object[] object = descendantFullStateIterator.next();
                    childInitialState = object[0];
                    descendantInitialState = object[1];
                }

                component.clearInitialState();
                if (childInitialState != null) {
                    component.restoreState(context, childInitialState);
                    component.markInitialState();
                    component.restoreState(context, childState);
                }
                else {
                    component.restoreState(context, childState);
                    component.markInitialState();
                }

                restoreFullDescendantComponentDeltaStates(context, children(component, restoreChildFacets), state, descendantInitialState, true);
            }
        }
    }

    protected void restoreTransientDescendantComponentStates(FacesContext context, Iterator<UIComponent> childIterator, Map<String, Object> state,
            boolean restoreChildFacets) {
        while (childIterator.hasNext()) {
            UIComponent component = childIterator.next();

            // reset the client id (see spec 3.1.6)
            component.setId(component.getId());
            if (!component.isTransient()) {
                component.restoreTransientState(context, state == null ? null : state.get(component.getClientId(context)));
                restoreTransientDescendantComponentStates(context, children(component, restoreChildFacets), state, true);
            }
        }
    }

    protected Map<String, Object> saveTransientDescendantComponentStates(FacesContext context, Map<String, Object> childStates,
            Iterator<UIComponent> childIterator, boolean saveChildFacets) {
        while (childIterator.hasNext()) {
            UIComponent child = childIterator.next();
            if (!child.isTransient()) {
                childStates = saveTransientDescendantComponentStates(context, childStates, children(child, saveChildFacets), true);
                Object state = child.saveTransientState(context);
                if (state != null) {
                    if (childStates == null) {
                        childStates = new HashMap<>();
                    }
                    childStates.put(child.getClientId(context), state);
                }
            }
        }
        return childStates;
    }

    private static Iterator<UIComponent> children(UIComponent component, boolean includeFacets) {
        return includeFacets ? component.getFacetsAndChildren() : component.getChildren().iterator();
    }

    @Override
    public void restoreState(FacesContext context, Object state) {
        if (state == null) {
            return;
        }

        Object[] values = (Object[]) state;
        super.restoreState(context, values[0]);
        Object restoredRowStates = UIComponentBase.restoreAttachedState(context, values[1]);
        if (restoredRowStates == null) {
            _rowDeltaStates.clear();
        }
        else {
            _rowDeltaStates = (Map<String, Object>) restoredRowStates;
        }
    }

    private static void resetClientIds(UIComponent component) {
        Iterator<UIComponent> iterator = component.getFacetsAndChildren();
        while (iterator.hasNext()) {
            UIComponent child = iterator.next();
            resetClientIds(child);
            child.setId(child.getId());
        }
    }

    @Override
    public Object saveState(FacesContext context) {
        // MyFaces view pooling
        ComponentUtils.ViewPoolingResetMode viewPoolingResetMode = ComponentUtils.isViewPooling(context);
        if (viewPoolingResetMode != ComponentUtils.ViewPoolingResetMode.OFF) {
            if (viewPoolingResetMode == ComponentUtils.ViewPoolingResetMode.HARD) {
                _rowDeltaStates.clear();
            }
            _rowTransientStates.clear();
            _initialDescendantFullComponentState = null;

            baseClientId = null;
            isNested = null;
            oldVar = null;
        }

        resetClientIds(this);

        Object superState = super.saveState(context);
        if (initialStateMarked() && superState == null && _rowDeltaStates.isEmpty()) {
            return null;
        }
        return new Object[] {superState, UIComponentBase.saveAttachedState(context, _rowDeltaStates)};
    }

    protected void preDecode(FacesContext context) {
        setDataModel(null); // re-evaluate even with server-side state saving
        if (!keepSaved(context)) {
            getStateHelper().remove(PropertyKeys.saved);
        }
    }

    protected void preValidate(FacesContext context) {
        if (isNestedWithinIterator()) {
            setDataModel(null);
        }
    }

    protected void preUpdate(FacesContext context) {
        if (isNestedWithinIterator()) {
            setDataModel(null);
        }
    }

    protected void preEncode(FacesContext context) {
        setDataModel(null); // re-evaluate even with server-side state saving
        if (!keepSaved(context)) {
            getStateHelper().remove(PropertyKeys.saved);
        }
    }

    /**
     * The saved per-row state of the descendants must be kept if there are error messages or if this component is nested
     * within another iterator.
     */
    protected boolean keepSaved(FacesContext context) {
        return contextHasErrorMessages(context) || isNestedWithinIterator();
    }

    protected Boolean isNestedWithinIterator() {
        if (isNested == null) {
            isNested = ComponentUtils.isNestedWithinIterator(this);
        }
        return isNested;
    }

    protected boolean contextHasErrorMessages(FacesContext context) {
        FacesMessage.Severity sev = context.getMaximumSeverity();
        return sev != null && FacesMessage.SEVERITY_ERROR.compareTo(sev) >= 0;
    }

    protected void saveDescendantState() {
        FacesContext context = getFacesContext();
        if (getChildCount() > 0) {
            for (int i = 0; i < getChildCount(); i++) {
                saveDescendantState(getChildren().get(i), context);
            }
        }
        if (getFacetCount() > 0) {
            for (UIComponent facet : getFacets().values()) {
                saveDescendantState(facet, context);
            }
        }
    }

    protected void saveDescendantState(UIComponent component, FacesContext context) {
        Map<String, SavedState> saved = (Map<String, SavedState>) getStateHelper().get(PropertyKeys.saved);

        if (component instanceof EditableValueHolder || component instanceof UIForm) {
            String clientId = component.getClientId(context);
            SavedState state = saved == null ? null : saved.get(clientId);
            if (state == null) {
                state = new SavedState();
            }

            if (component instanceof EditableValueHolder input) {
                state.setValue(input.getLocalValue());
                state.setValid(input.isValid());
                state.setSubmittedValue(input.getSubmittedValue());
                state.setLocalValueSet(input.isLocalValueSet());
            }
            else {
                state.setSubmitted(((UIForm) component).isSubmitted());
            }

            if (state.hasDeltaState()) {
                getStateHelper().put(PropertyKeys.saved, clientId, state);
            }
            else if (saved != null) {
                getStateHelper().remove(PropertyKeys.saved, clientId);
            }
        }

        if (component.getChildCount() > 0) {
            for (UIComponent child : component.getChildren()) {
                saveDescendantState(child, context);
            }
        }
        if (component.getFacetCount() > 0) {
            for (UIComponent facet : component.getFacets().values()) {
                saveDescendantState(facet, context);
            }
        }
    }

    protected void restoreDescendantState() {
        FacesContext context = getFacesContext();
        if (getChildCount() > 0) {
            for (int i = 0; i < getChildCount(); i++) {
                restoreDescendantState(getChildren().get(i), context);
            }
        }
        if (getFacetCount() > 0) {
            for (UIComponent facet : getFacets().values()) {
                restoreDescendantState(facet, context);
            }
        }
    }

    protected void restoreDescendantState(UIComponent component, FacesContext context) {
        // forces the client id to be reset
        component.setId(component.getId());

        Map<String, SavedState> saved = (Map<String, SavedState>) getStateHelper().get(PropertyKeys.saved);
        if (component instanceof EditableValueHolder input) {
            SavedState state = saved == null ? null : saved.get(component.getClientId(context));
            if (state == null) {
                input.resetValue();
            }
            else {
                input.setValue(state.getValue());
                input.setValid(state.isValid());
                input.setSubmittedValue(state.getSubmittedValue());
                // must be set after setValue(), which always sets localValueSet to true
                input.setLocalValueSet(state.isLocalValueSet());
            }
        }
        else if (component instanceof UIForm form) {
            SavedState state = saved == null ? null : saved.get(component.getClientId(context));
            form.setSubmitted(state != null && state.getSubmitted());
        }

        if (component.getChildCount() > 0) {
            for (UIComponent child : component.getChildren()) {
                restoreDescendantState(child, context);
            }
        }
        if (component.getFacetCount() > 0) {
            for (UIComponent facet : component.getFacets().values()) {
                restoreDescendantState(facet, context);
            }
        }
    }
}

/**
 * Per-row state of an {@link EditableValueHolder} or {@link UIForm}.
 */
class SavedState implements Serializable {

    @Serial
    private static final long serialVersionUID = 2920252657338389849L;

    private Object submittedValue;
    private boolean submitted;
    private boolean valid = true;
    private Object value;
    private boolean localValueSet;

    Object getSubmittedValue() {
        return submittedValue;
    }

    void setSubmittedValue(Object submittedValue) {
        this.submittedValue = submittedValue;
    }

    boolean isValid() {
        return valid;
    }

    void setValid(boolean valid) {
        this.valid = valid;
    }

    Object getValue() {
        return value;
    }

    void setValue(Object value) {
        this.value = value;
    }

    boolean isLocalValueSet() {
        return localValueSet;
    }

    void setLocalValueSet(boolean localValueSet) {
        this.localValueSet = localValueSet;
    }

    boolean getSubmitted() {
        return submitted;
    }

    void setSubmitted(boolean submitted) {
        this.submitted = submitted;
    }

    boolean hasDeltaState() {
        return submittedValue != null || value != null || localValueSet || !valid || submitted;
    }

    @Override
    public String toString() {
        return "submittedValue: " + submittedValue + " value: " + value + " localValueSet: " + localValueSet;
    }
}

/**
 * Wraps an event with the row index of its source.
 */
class WrapperEvent extends FacesEvent {

    @Serial
    private static final long serialVersionUID = -1064272913195655452L;

    private final FacesEvent event;
    private final int rowIndex;

    WrapperEvent(UIComponent component, FacesEvent event, int rowIndex) {
        super(component);
        this.event = event;
        this.rowIndex = rowIndex;
    }

    FacesEvent getFacesEvent() {
        return event;
    }

    int getRowIndex() {
        return rowIndex;
    }

    @Override
    public PhaseId getPhaseId() {
        return event.getPhaseId();
    }

    @Override
    public void setPhaseId(PhaseId phaseId) {
        event.setPhaseId(phaseId);
    }

    @Override
    public boolean isAppropriateListener(FacesListener listener) {
        return false;
    }

    @Override
    public void processListener(FacesListener listener) {
        throw new IllegalStateException();
    }
}
