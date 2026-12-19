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

import org.primefaces.cdk.api.Property;
import org.primefaces.component.column.Column;
import org.primefaces.component.headerrow.HeaderRow;
import org.primefaces.expression.SearchExpressionUtils;
import org.primefaces.model.ColumnMeta;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.MatchMode;
import org.primefaces.model.SortMeta;
import org.primefaces.model.filter.FilterConstraints;
import org.primefaces.util.ComponentUtils;
import org.primefaces.util.EditableValueHolderState;
import org.primefaces.util.FacetUtils;
import org.primefaces.util.LangUtils;
import org.primefaces.util.LocaleUtils;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

import jakarta.el.ELContext;
import jakarta.el.MethodExpression;
import jakarta.el.ValueExpression;
import jakarta.faces.FacesException;
import jakarta.faces.component.UIComponent;
import jakarta.faces.component.UINamingContainer;
import jakarta.faces.component.ValueHolder;
import jakarta.faces.component.search.SearchExpressionHint;
import jakarta.faces.context.FacesContext;
import jakarta.faces.convert.ConverterException;

public interface UITable<T extends UITableState> extends ColumnAware, MultiViewStateAware<T> {

    /**
     * ID of the global filter component
     */
    String GLOBAL_FILTER_COMPONENT_ID = "globalFilter";

    String getVar();

    String getClientId(FacesContext context);


    default Map<String, FilterMeta> initFilterBy(FacesContext context) {
        Map<String, FilterMeta> filterBy = new LinkedHashMap<>();

        // build columns filterBy
        forEachColumn(c -> {
            FilterMeta meta = FilterMeta.of(context, getVar(), c, isFilterNormalize());
            if (meta != null) {
                applyFilterMatchModeOptions(context, c, meta);
                filterBy.put(meta.getColumnKey(), meta);
            }

            return true;
        });

        // merge internal filterBy with user filterBy
        Object userFilterBy = getFilterBy();
        if (userFilterBy != null) {
            updateFilterByWithUserFilterBy(context, filterBy, userFilterBy);
        }

        // build global filterBy
        updateFilterByWithGlobalFilter(context, filterBy);

        setFilterByAsMap(filterBy);

        return filterBy;
    }

    default void updateFilterByWithMVS(FacesContext context, Map<String, FilterMeta> tsFilterBy) {
        for (Map.Entry<String, FilterMeta> entry : tsFilterBy.entrySet()) {
            FilterMeta intlFilterBy = getFilterByAsMap().get(entry.getKey());
            if (intlFilterBy != null) {
                FilterMeta tsFilterMeta = entry.getValue();
                intlFilterBy.setFilterValue(tsFilterMeta.getFilterValue());
                // restore the match mode picked by the user, if it can still be picked
                if (intlFilterBy.getMatchModeOptions().contains(tsFilterMeta.getMatchMode())) {
                    intlFilterBy.setMatchMode(tsFilterMeta.getMatchMode());
                    intlFilterBy.setConstraint(FilterConstraints.of(tsFilterMeta.getMatchMode()));
                }
            }
            // #7325 restore global filter value
            if (FilterMeta.GLOBAL_FILTER_KEY.equals(entry.getKey())) {
                UIComponent globalFilterComponent = SearchExpressionUtils.contextlessResolveComponent(
                        context, (UIComponent) this, GLOBAL_FILTER_COMPONENT_ID);
                if (globalFilterComponent instanceof ValueHolder holder) {
                    holder.setValue(entry.getValue().getFilterValue());
                }
            }
        }
    }

    /**
     * Writes the filter values into the writable {@code filterValue} bindings of the columns (#8992).
     *
     * @param context the {@link FacesContext}
     */
    default void updateFilterValueBindings(FacesContext context) {
        ELContext elContext = context.getELContext();
        forEachFilterValueBinding(elContext, (filter, ve) -> ve.setValue(elContext, filter.getFilterValue()));
    }

    /**
     * Reads the filter values from the writable {@code filterValue} bindings of the columns (#9990).
     * Like the value of an input, a writable binding is the source of truth, as the model behind it might have changed
     * since the filter was applied. Skipped for a filter request of this table, as the value entered by the user wins there.
     *
     * @param context the {@link FacesContext}
     * @return {@code true} if a filter value changed
     */
    default boolean refreshFilterValuesFromBindings(FacesContext context) {
        String clientId = getClientId(context);
        if (context.getExternalContext().getRequestParameterMap().containsKey(clientId + "_filtering")) {
            return false;
        }

        ELContext elContext = context.getELContext();
        AtomicBoolean changed = new AtomicBoolean();
        forEachFilterValueBinding(elContext, (filter, ve) -> {
            Object value = ve.getValue(elContext);
            if (filter.getFilterType() != null) {
                // #13119 e.g. a String binding of a typed filter: equals needs the type of the column
                value = FilterMatchModeOptions.convertTypedFilterValue(context, findColumn(filter.getColumnKey()), filter.getFilterType(), value);
            }
            // #7427 e.g. a single value an Object binding (a Map for p:columns) got from the bean while between is picked
            if (!FilterMatchModeOptions.fitsMatchMode(filter, value)) {
                return;
            }
            Object oldValue = filter.getFilterValue();
            filter.setFilterValue(value);
            if (!Objects.equals(oldValue, filter.getFilterValue())) {
                changed.set(true);
            }
        });
        return changed.get();
    }

    private void forEachFilterValueBinding(ELContext elContext, BiConsumer<FilterMeta, ValueExpression> callback) {
        for (FilterMeta filter : getFilterByAsMap().values()) {
            UIColumn column = findColumn(filter.getColumnKey());
            ValueExpression ve = column == null ? null : column.getValueExpression(Column.PropertyKeys.filterValue.toString());
            if (ve == null) {
                continue;
            }
            DynamicColumn dynamicColumn = column instanceof DynamicColumn dc ? dc : null;
            if (dynamicColumn != null) {
                dynamicColumn.applyStatelessModel();
            }
            try {
                // #7427 with a match mode picker, only a binding that can take the value of the picked match mode is synced
                if (!ve.isReadOnly(elContext) && FilterMatchModeOptions.isFilterValueBindingSynced(elContext, ve, filter)) {
                    callback.accept(filter, ve);
                }
            }
            finally {
                if (dynamicColumn != null) {
                    dynamicColumn.cleanStatelessModel();
                }
            }
        }
    }

    default void updateFilterByWithUserFilterBy(FacesContext context, Map<String, FilterMeta> intlFilterBy, Object usrFilterBy) {

        Collection<FilterMeta> filterByTmp;
        if (usrFilterBy instanceof FilterMeta meta) {
            filterByTmp = Collections.singletonList(meta);
        }
        else if (!(usrFilterBy instanceof Collection)) {
            throw new FacesException("filterBy expects a single or a collection of FilterMeta");
        }
        else {
            filterByTmp = (Collection<FilterMeta>) usrFilterBy;
        }

        for (FilterMeta userFM : filterByTmp) {
            FilterMeta intlFM = intlFilterBy.values().stream()
                    .filter(o -> Objects.equals(o.getField(), userFM.getField()) || Objects.equals(o.getColumnKey(), userFM.getColumnKey()))
                    .findAny()
                    .orElseThrow(() -> new FacesException("No column with field '" + userFM.getField()
                            + "' or columnKey '" + userFM.getColumnKey() + "' has been found"));

            ValueExpression filterByVE = userFM.getFilterBy();
            if (filterByVE == null) {
                filterByVE = UIColumn.createValueExpressionFromField(context, getVar(), userFM.getField());

                intlFM.setFilterBy(filterByVE);
                intlFM.setFilterByGenerated(true);
            }
            else {
                intlFM.setFilterBy(filterByVE);
            }

            // like filterMatchMode, the match mode must be one of the column's filterMatchModeOptions
            FilterMatchModeOptions.validateFilterByMatchMode(intlFM, userFM.getMatchMode());

            Object filterValue = userFM.getFilterValue();
            if (intlFM.getFilterType() != null) {
                // #13119 e.g. "true" for a typed filter: equals needs the type of the column
                filterValue = FilterMatchModeOptions.convertTypedFilterValue(context, findColumn(intlFM.getColumnKey()), intlFM.getFilterType(),
                        filterValue);
            }
            intlFM.setFilterValue(filterValue);
            intlFM.setConstraint(userFM.getConstraint());
            intlFM.setMatchMode(userFM.getMatchMode());
        }
    }

    default void updateFilterByWithGlobalFilter(FacesContext context, Map<String, FilterMeta> filterBy) {
        // #globalFilter sets the default value, which will be assigned to the "globalFilter" input
        String globalFilterDefaultValue = getGlobalFilter();
        // if #globalFilter is set, the "globalFilter" is mandatory
        Set<SearchExpressionHint> hints = LangUtils.isBlank(globalFilterDefaultValue)
                ? SearchExpressionUtils.hintsIgnoreNoResult()
                : null;
        UIComponent globalFilterComponent = SearchExpressionUtils.contextlessResolveComponent(
                context, (UIComponent) this, GLOBAL_FILTER_COMPONENT_ID, hints);
        if (globalFilterComponent != null) {
            if (globalFilterComponent instanceof ValueHolder holder) {
                holder.setValue(globalFilterDefaultValue);
            }
            FilterMeta globalFilterBy = FilterMeta.of(globalFilterDefaultValue, getGlobalFilterFunction(), isFilterNormalize());
            filterBy.put(globalFilterBy.getColumnKey(), globalFilterBy);
        }
    }

    default boolean isColumnFilterable(FacesContext context, UIColumn column) {
        Map<String, FilterMeta> filterBy = getFilterByAsMap();
        if (filterBy.containsKey(column.getColumnKey())) {
            return true;
        }

        // lazy init - happens in cases where the column is initially not rendered
        FilterMeta f = FilterMeta.of(context, getVar(), column, isFilterNormalize());
        if (f != null) {
            applyFilterMatchModeOptions(context, column, f);
            filterBy.put(f.getColumnKey(), f);
        }
        setFilterByAsMap(filterBy);

        return f != null;
    }

    default void updateFilterByValuesWithFilterRequest(FacesContext context, Map<String, FilterMeta> filterBy) {
        Map<String, String> params = context.getExternalContext().getRequestParameterMap();
        char separator = UINamingContainer.getSeparatorChar(context);

        FilterMeta globalFilter = filterBy.get(FilterMeta.GLOBAL_FILTER_KEY);
        if (globalFilter != null) {
            String componentIdPrefix = ((UIComponent) this).getClientId(context) + separator + FilterMeta.GLOBAL_FILTER_KEY;
            String filterValue = params.entrySet().stream()
                    .filter(e -> e.getKey() != null && e.getKey().startsWith(componentIdPrefix))
                    .map(e -> e.getValue())
                    .findFirst().orElse(null);
            globalFilter.setFilterValue(filterValue);
        }

        forEachColumn(column -> {
            FilterMeta filterMeta = filterBy.get(column.getColumnKey());
            if (filterMeta == null || filterMeta.isGlobalFilter()) {
                return true;
            }

            if (column instanceof DynamicColumn dynamicColumn) {
                dynamicColumn.applyModel();
            }

            EditableValueHolderState editableValueHolderState = column.getFilterValueHolder(context);

            Object filterValue;
            if (editableValueHolderState != null) {
                filterValue = editableValueHolderState.getValue();
            }
            else {
                String columnClientId = column instanceof DynamicColumn
                        ? column.getContainerClientId(context)
                        : column.getClientId(context);
                filterValue = params.get(columnClientId + separator + "filter");

                // only a match mode offered by the picker is accepted
                List<MatchMode> matchModeOptions = filterMeta.getMatchModeOptions();
                if (!matchModeOptions.isEmpty()) {
                    String operator = params.get(columnClientId + separator + "filterMatchMode");
                    matchModeOptions.stream()
                            .filter(m -> m.operator().equals(operator))
                            .findFirst()
                            .ifPresent(m -> {
                                filterMeta.setMatchMode(m);
                                filterMeta.setConstraint(FilterConstraints.of(m));
                            });

                    // between / notBetween get a List of the values of both inputs
                    filterValue = FilterMatchModeOptions.convertFilterValue(context, column, filterMeta.getMatchMode(), (String) filterValue,
                            params.get(columnClientId + separator + "filter_to"));
                }
                else if (filterMeta.getFilterType() != null) {
                    // the typed default filter (#13119): the converter the options are rendered with, yyyy-MM-dd for a date
                    filterValue = FilterMatchModeOptions.convertTypedFilterValue(context, column, filterMeta.getFilterType(), filterValue);
                }
                else {
                    try {
                        // if no custom filter provided and conversion necessary, use UIColumn#converter instead
                        filterValue = ComponentUtils.getConvertedValue(context, column.asUIComponent(), column.getConverter(), filterValue);
                    }
                    catch (ConverterException ex) {
                        filterValue = null;
                    }
                }
            }

            if (filterValue != null) {
                // this is not absolutely necessary, but in case the result is null, it prevents to execution of the next statement
                filterValue = FilterMeta.resetToNullIfEmpty(filterValue);
            }

            if (filterValue != null && filterValue.getClass().isArray()) {
                ValueExpression columnFilterValueVE = column.getValueExpression(Column.PropertyKeys.filterValue.toString());
                if (columnFilterValueVE != null && List.class.isAssignableFrom(columnFilterValueVE.getType(context.getELContext()))) {
                    filterValue = Arrays.asList((Object[]) filterValue);
                }
            }

            filterMeta.setFilterValue(filterValue);

            return true;
        });
    }

    /**
     * Resolves the match mode options of a column, see {@link FilterMatchModeOptions#apply}.
     */
    private void applyFilterMatchModeOptions(FacesContext context, UIColumn column, FilterMeta filterMeta) {
        if (isFilterMatchModeOptionsSupported()) {
            FilterMatchModeOptions.apply(context, this, column, filterMeta);
            // the typed default filter (#13119) is rendered by the same tables as the match mode picker
            FilterMatchModeOptions.applyFilterType(context, this, column, filterMeta);
        }
    }

    /**
     * Whether the columns of this table support {@code filterMatchModeOptions} (a match mode picker for the column filter).
     *
     * @return {@code false} by default, the tables that support it override it
     */
    default boolean isFilterMatchModeOptionsSupported() {
        return false;
    }

    /**
     * The initial match mode of a column filter with a match mode picker: the column's {@code filterMatchMode} if it is set,
     * otherwise its first {@code filterMatchModeOptions}. The picker returns to it when the filters are cleared.
     *
     * @param column the column, its {@link FilterMeta} must have match mode options
     * @return the initial match mode
     */
    default MatchMode getInitialFilterMatchMode(UIColumn column) {
        return FilterMatchModeOptions.initialMatchMode(column, getFilterByAsMap().get(column.getColumnKey()).getMatchModeOptions());
    }

    default Object getFilterValue(UIColumn column) {
        return getFilterByAsMap().get(column.getColumnKey()).getFilterValue();
    }

    @Property(description = "Property to be used for filtering.")
    Object getFilterBy();

    void setFilterBy(Object filterBy);

    boolean isFilterByAsMapDefined();

    Map<String, FilterMeta> getFilterByAsMap();

    void setFilterByAsMap(Map<String, FilterMeta> sortBy);

    /**
     * Returns actives filter meta.
     * @return map with {@link FilterMeta#getField()} as key and {@link FilterMeta} as value
     */
    default Map<String, FilterMeta> getActiveFilterMeta() {
        return getFilterByAsMap().values().stream()
                .filter(FilterMeta::isActive)
                .collect(Collectors.toMap(FilterMeta::getField, Function.identity()));
    }

    @Property(description = "Value of the global filter to use when filtering by default.")
    String getGlobalFilter();

    void setGlobalFilter(String globalFilter);

    @Property(description = "Custom implementation to globally filter a value against a constraint.")
    MethodExpression getGlobalFilterFunction();

    void setGlobalFilterFunction(MethodExpression globalFilterFunction);

    @Property(defaultValue = "false",
            description = "When true this will hide all column filters and allow all columns to be filtered by global filter only.")
    boolean isGlobalFilterOnly();

    void setGlobalFilterOnly(boolean globalFilterOnly);

    @Property(defaultValue = "false",
            description = "Defines if filtering would be done using normalized values (accents will be removed from characters).")
    boolean isFilterNormalize();

    /**
     * The default {@code filterMatchModeOptions} for all columns, see the column attribute.
     *
     * @return a String, a {@code Collection<MatchMode>} or {@code null}
     */
    default Object getFilterMatchModeOptions() {
        return null;
    }

    /**
     * Whether facets are rendered even if all of their children are not rendered, see {@code FacetUtils#shouldRenderFacet}.
     *
     * @return {@code false} by default, tables with the attribute {@code renderEmptyFacets} return its value
     */
    default boolean isRenderEmptyFacets() {
        return false;
    }

    default Map<String, SortMeta> initSortBy(FacesContext context) {
        Map<String, SortMeta> sortBy = new LinkedHashMap<>();
        AtomicBoolean sorted = new AtomicBoolean();

        HeaderRow headerRow = getHeaderRow();
        if (headerRow != null) {
            SortMeta meta = SortMeta.of(context, getVar(), headerRow);
            sortBy.put(meta.getColumnKey(), meta);
            sorted.set(true);
        }

        forEachColumn(c -> {
            SortMeta meta = SortMeta.of(context, getVar(), c);
            if (meta != null) {
                sorted.set(sorted.get() || meta.isActive());
                sortBy.put(meta.getColumnKey(), meta);
            }

            return true;
        });

        // merge internal sortBy with user sortBy
        Object userSortBy = getSortBy();
        if (userSortBy != null) {
            updateSortByWithUserSortBy(context, sortBy, userSortBy, sorted);
        }

        setSortByAsMap(sortBy);

        return sortBy;
    }

    default void updateSortByWithMVS(Map<String, SortMeta> tsSortBy) {
        for (Map.Entry<String, SortMeta> entry : tsSortBy.entrySet()) {
            SortMeta intlSortBy = getSortByAsMap().get(entry.getKey());
            if (intlSortBy != null) {
                SortMeta tsSortMeta = entry.getValue();
                intlSortBy.setPriority(tsSortMeta.getPriority());
                intlSortBy.setOrder(tsSortMeta.getOrder());
            }
        }
    }

    default void updateSortByWithUserSortBy(FacesContext context, Map<String, SortMeta> intlSortBy, Object usrSortBy, AtomicBoolean sorted) {
        Collection<SortMeta> sortBy;
        if (usrSortBy instanceof SortMeta meta) {
            sortBy = Collections.singletonList(meta);
        }
        else if (!(usrSortBy instanceof Collection)) {
            throw new FacesException("sortBy expects a single or a collection of SortMeta");
        }
        else {
            sortBy = (Collection<SortMeta>) usrSortBy;
        }

        for (SortMeta userSM : sortBy) {
            SortMeta intlSM = intlSortBy.values().stream()
                    .filter(o -> Objects.equals(o.getField(), userSM.getField()) || Objects.equals(o.getColumnKey(), userSM.getColumnKey()))
                    .findAny()
                    .orElseThrow(() -> new FacesException("No column with field '" + userSM.getField()
                            + "' or columnKey '" + userSM.getColumnKey() + "' has been found"));

            ValueExpression sortByVE = userSM.getSortBy();
            if (sortByVE == null) {
                sortByVE = UIColumn.createValueExpressionFromField(context, getVar(), userSM.getField());
            }

            intlSM.setPriority(userSM.getPriority());
            intlSM.setOrder(userSM.getOrder());
            intlSM.setSortBy(sortByVE);
            intlSM.setFunction(userSM.getFunction());
            sorted.set(sorted.get() || userSM.isActive());
        }
    }

    default SortMeta getHighestPriorityActiveSortMeta() {
        return getSortByAsMap().values().stream()
                .filter(SortMeta::isActive)
                .min(Comparator.comparingInt(SortMeta::getPriority))
                .orElse(null);
    }

    /**
     * Returns the {@link SortMeta} defining the row group boundaries used by header and summary rows.
     * Grouping is defined explicitly by an enabled header row or by a column with <code>groupRow</code>; only when
     * neither is present it falls back to the active sort, so the group does not depend on sort priority.
     * A disabled header row never defines the group.
     *
     * @return the grouping {@link SortMeta} or <code>null</code> if rows are not grouped
     */
    default SortMeta getGroupByMeta() {
        Map<String, SortMeta> sortBy = getSortByAsMap();
        HeaderRow headerRow = getHeaderRow();
        boolean headerRowEnabled = headerRow != null && headerRow.isEnabled();

        for (SortMeta meta : sortBy.values()) {
            if (headerRowEnabled && meta.isHeaderRow() && meta.isActive()) {
                return meta;
            }
        }

        AtomicReference<SortMeta> groupRowMeta = new AtomicReference<>();
        forEachColumn(column -> {
            if (column.isGroupRow()) {
                SortMeta meta = sortBy.get(column.getColumnKey());
                if (meta != null && meta.isActive()) {
                    groupRowMeta.set(meta);
                    return false;
                }
            }

            return true;
        });

        SortMeta meta = groupRowMeta.get();
        if (meta != null) {
            return meta;
        }

        return sortBy.values().stream()
                .filter(SortMeta::isActive)
                .filter(m -> headerRowEnabled || !m.isHeaderRow())
                .min(Comparator.comparingInt(SortMeta::getPriority))
                .orElse(null);
    }

    /**
     * Returns actives sort meta. See {@link SortMeta#compareTo(SortMeta)}
     * @return map with {@link SortMeta#getField()} as key and {@link SortMeta} as value
     */
    default Map<String, SortMeta> getActiveSortMeta() {
        return getSortByAsMap().values().stream()
                .filter(SortMeta::isActive)
                .sorted()
                .collect(Collectors.toMap(SortMeta::getField, Function.identity(), (o1, o2) -> o1, LinkedHashMap::new));
    }

    default boolean isSortingCurrentlyActive() {
        return getSortByAsMap().values().stream().anyMatch(SortMeta::isActive);
    }

    default boolean isColumnSortable(FacesContext context, UIColumn column) {
        Map<String, SortMeta> sortBy = getSortByAsMap();
        if (sortBy.containsKey(column.getColumnKey())) {
            return true;
        }

        // lazy init - happens in cases where the column is initially not rendered
        SortMeta s = SortMeta.of(context, getVar(), column);
        if (s != null) {
            sortBy.put(s.getColumnKey(), s);
        }
        setSortByAsMap(sortBy);

        return s != null;
    }

    default String getSortMetaAsString() {
        // a header row has no column header the client could map its sort order to; not from getActiveSortMeta, which
        // merges by field and would drop a column sharing its field with the header row
        return getSortByAsMap().values().stream()
                .filter(m -> m.isActive() && !m.isHeaderRow())
                .sorted()
                .map(SortMeta::getColumnKey)
                .collect(Collectors.joining("','", "['", "']"));
    }

    default boolean isSortingEnabled() {
        return !getSortByAsMap().isEmpty();
    }

    default HeaderRow getHeaderRow() {
        return null;
    }

    Map<String, SortMeta> getSortByAsMap();

    void setSortByAsMap(Map<String, SortMeta> sortBy);

    default boolean isFilteringEnabled() {
        return isFilterByAsMapDefined() && !getFilterByAsMap().isEmpty();
    }

    @Property(description = "Property to be used for sorting.")
    Object getSortBy();

    void setSortBy(Object sortBy);

    default void decodeColumnTogglerState(FacesContext context) {
        String columnTogglerStateParam = context.getExternalContext().getRequestParameterMap()
                .get(getClientId(context) + "_columnTogglerState");
        if (columnTogglerStateParam == null) {
            return;
        }

        Map<String, ColumnMeta> columMeta = getColumnMeta();
        columMeta.values().forEach(s -> s.setVisible(null));

        if (LangUtils.isNotBlank(columnTogglerStateParam)) {
            String[] columnStates = columnTogglerStateParam.split(",");
            for (String columnState : columnStates) {
                if (LangUtils.isBlank(columnState)) {
                    continue;
                }
                int seperatorIndex = columnState.lastIndexOf('_');
                String columnKey = columnState.substring(0, seperatorIndex);
                boolean visible = Boolean.parseBoolean(columnState.substring(seperatorIndex + 1));

                ColumnMeta meta = columMeta.computeIfAbsent(columnKey, ColumnMeta::new);
                meta.setVisible(visible);
            }
        }

        if (isMultiViewState()) {
            UITableState state = getMultiViewState(true);
            state.setColumnMeta(columMeta);
        }
    }

    default void decodeColumnResizeState(FacesContext context) {
        String columnResizeStateParam = context.getExternalContext().getRequestParameterMap()
                .get(getClientId(context) + "_resizableColumnState");
        if (columnResizeStateParam == null) {
            return;
        }

        Map<String, ColumnMeta> columMeta = getColumnMeta();
        columMeta.values().forEach(s -> s.setWidth(null));

        String tableWidth = null;

        if (LangUtils.isNotBlank(columnResizeStateParam)) {
            String[] columnStates = columnResizeStateParam.split(",");
            for (String columnState : columnStates) {
                if (LangUtils.isBlank(columnState)) {
                    continue;
                }

                if ((getClientId(context) + "_tableWidthState").equals(columnState)) {
                    tableWidth = columnState;
                    setWidth(tableWidth);
                }
                else {
                    int seperatorIndex = columnState.lastIndexOf('_');
                    String columnKey = columnState.substring(0, seperatorIndex);
                    String width = columnState.substring(seperatorIndex + 1);

                    ColumnMeta meta = columMeta.computeIfAbsent(columnKey, ColumnMeta::new);
                    meta.setWidth(width);
                }
            }
        }

        if (isMultiViewState()) {
            UITableState state = getMultiViewState(true);
            state.setWidth(tableWidth);
            state.setColumnMeta(columMeta);
        }
    }

    String getWidth();

    void setWidth(String width);

    default void decodeColumnDisplayOrderState(FacesContext context) {
        Map<String, String> params = context.getExternalContext().getRequestParameterMap();
        String columnOrderParam = params.get(getClientId(context) + "_columnOrder");
        if (LangUtils.isBlank(columnOrderParam)) {
            return;
        }

        Map<String, ColumnMeta> columMeta = getColumnMeta();
        columMeta.values().forEach(s -> s.setDisplayPriority(0));

        String[] columnKeys = columnOrderParam.split(",");
        for (int i = 0; i < columnKeys.length; i++) {
            String columnKey = columnKeys[i];
            if (LangUtils.isBlank(columnKey)) {
                continue;
            }

            ColumnMeta meta = columMeta.computeIfAbsent(columnKey, ColumnMeta::new);
            meta.setDisplayPriority(i);
        }

        if (isMultiViewState()) {
            UITableState ts = getMultiViewState(true);
            ts.setColumnMeta(columMeta);
        }
    }

    default String getColumnsWidthForClientSide() {
        return getColumnMeta().entrySet()
                .stream()
                .filter(e -> LangUtils.isNotBlank(e.getValue().getWidth()))
                .map(e -> e.getKey() + '_' + e.getValue().getWidth())
                .collect(Collectors.joining(","));
    }

    default Object getFieldValue(FacesContext context, UIColumn column) {
        return UIColumn.createValueExpressionFromField(context, getVar(), column.getField()).getValue(context.getELContext());
    }

    default String getConvertedFieldValue(FacesContext context, UIColumn column) {
        Object value = UIColumn.createValueExpressionFromField(context, getVar(), column.getField()).getValue(context.getELContext());
        return ComponentUtils.getConvertedAsString(context, column.asUIComponent(), column.getConverter(), value);
    }

    default boolean isFilteringCurrentlyActive() {
        return getFilterByAsMap().values().stream().anyMatch(FilterMeta::isActive);
    }

    /**
     * Recalculates filteredValue after adding, updating or removing object to/from a filtered UITable.
     */
    void filterAndSort();

    /**
     * Resets all column related state after adding/removing/moving columns.
     */
    default void resetColumns() {
        setColumns(null);
        setSortByAsMap(null);
        setFilterByAsMap(null);
        setColumnMeta(null);
    }

    default boolean hasFooterColumn() {
        for (int i = 0; i < getChildCount(); i++) {
            UIComponent child = getChildren().get(i);
            if (child.isRendered() && (child instanceof UIColumn column)) {

                if (column.getFooterText() != null || FacetUtils.shouldRenderFacet(column.getFooterFacet())) {
                    return true;
                }
            }
        }

        return false;
    }

    default Locale resolveDataLocale(FacesContext context) {
        return LocaleUtils.resolveLocale(context, getDataLocale(), getClientId(context));
    }

    int getChildCount();

    List<UIComponent> getChildren();

    @Property(implicitDefaultValue = "The view locale", description = "Locale to be used in features such as sorting.")
    Object getDataLocale();
}
