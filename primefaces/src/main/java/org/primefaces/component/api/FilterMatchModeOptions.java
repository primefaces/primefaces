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

import org.primefaces.component.column.Column;
import org.primefaces.component.columns.Columns;
import org.primefaces.context.PrimeApplicationContext;
import org.primefaces.el.ValueExpressionAnalyzer;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.MatchMode;
import org.primefaces.model.filter.FilterConstraints;
import org.primefaces.util.ComponentUtils;
import org.primefaces.util.FacetUtils;
import org.primefaces.util.LangUtils;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.Temporal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import jakarta.el.ELContext;
import jakarta.el.ValueExpression;
import jakarta.el.ValueReference;
import jakarta.faces.FacesException;
import jakarta.faces.component.UIComponent;
import jakarta.faces.component.UIData;
import jakarta.faces.context.FacesContext;
import jakarta.faces.convert.ConverterException;

/**
 * Resolves the match modes an end user may pick for a column filter, as configured by the {@code filterMatchModeOptions}
 * attribute of the column or (as default for all columns) of the table. Only used by {@link UITable}, for tables that
 * support it ({@link UITable#isFilterMatchModeOptionsSupported()}).
 * <p>
 * Supported values: not set or {@code none} (no picker), {@code auto} (preset derived from the column's value type), a preset
 * ({@code text}, {@code numeric}, {@code date}), a comma-separated list of {@link MatchMode} operators (e.g.
 * {@code contains,startsWith,equals}), or a {@code Collection<MatchMode>}.
 * <p>
 * The picked match mode is submitted per column as request parameter {@code <column clientId>:filterMatchMode} with every
 * filter request and only accepted if it is one of the column's options. Picking another match mode always sends a filter
 * request, also with an empty filter value, so the server side {@link FilterMeta} (and with it AJAX updates and the multi view
 * state) always knows the picked match mode.
 * <p>
 * {@code between} / {@code notBetween} get a {@link java.util.List} as filter value (see {@link #convertFilterValue}): the
 * values of the filter input and of a second input {@code <column clientId>:filter_to}. {@code empty} / {@code notEmpty} get
 * no filter value, the filter is active without one ({@link FilterMeta#isActive()}).
 * <p>
 * A table with a {@link LazyDataModel} only offers the match modes of a preset the model supports
 * ({@link LazyDataModel#getSupportedMatchModes()}); a match mode it does not support in an explicit list or as
 * {@code filterMatchMode} fails.
 */
final class FilterMatchModeOptions {

    static final String ATTRIBUTE = "filterMatchModeOptions";

    static final String NONE = "none";
    static final String AUTO = "auto";

    static final List<MatchMode> TEXT = List.of(
            MatchMode.STARTS_WITH, MatchMode.NOT_STARTS_WITH, MatchMode.ENDS_WITH, MatchMode.NOT_ENDS_WITH,
            MatchMode.CONTAINS, MatchMode.NOT_CONTAINS, MatchMode.EXACT, MatchMode.NOT_EXACT,
            MatchMode.EMPTY, MatchMode.NOT_EMPTY);

    static final List<MatchMode> NUMERIC = List.of(
            MatchMode.EQUALS, MatchMode.NOT_EQUALS, MatchMode.LESS_THAN, MatchMode.LESS_THAN_EQUALS,
            MatchMode.GREATER_THAN, MatchMode.GREATER_THAN_EQUALS, MatchMode.BETWEEN, MatchMode.NOT_BETWEEN,
            MatchMode.EMPTY, MatchMode.NOT_EMPTY);

    static final List<MatchMode> DATE = NUMERIC;

    /**
     * Match modes that are not offered by the picker: {@code global} is no column filter, {@code in} / {@code notIn} need a
     * collection, e.g. from a filter facet.
     */
    private static final Set<MatchMode> UNSUPPORTED = Set.of(MatchMode.GLOBAL, MatchMode.IN, MatchMode.NOT_IN);

    private FilterMatchModeOptions() {
        // NOOP
    }

    /**
     * Resolves the match mode options of a column and applies the initial match mode (see {@link #initialMatchMode}) to its
     * {@link FilterMeta}.
     *
     * @param context the {@link FacesContext}
     * @param table the table
     * @param column the column
     * @param filterMeta the column's {@link FilterMeta}
     * @throws FacesException if {@code filterMatchMode} is set but not one of the options or not supported by the table's
     *         {@link LazyDataModel}
     */
    static void apply(FacesContext context, UITable<?> table, UIColumn column, FilterMeta filterMeta) {
        if (isFilterMatchModeSet(column)) {
            // also without a picker: the model would get a match mode it may ignore, e.g. empty
            checkSupportedByModel(table, column, MatchMode.of(column.getFilterMatchMode()), "filterMatchMode");
        }

        List<MatchMode> options = resolve(context, table, column);
        filterMeta.setMatchModeOptions(options);
        if (options == null || options.isEmpty()) {
            return;
        }

        MatchMode matchMode = initialMatchMode(column, options);
        filterMeta.setMatchMode(matchMode);
        filterMeta.setConstraint(FilterConstraints.of(matchMode));
    }

    /**
     * The initial match mode of a column with a match mode picker: the column's {@code filterMatchMode} if it is set, otherwise
     * the first option (not the default {@code startsWith}).
     *
     * @param column the column
     * @param options the column's match mode options, not empty
     * @return the initial match mode
     * @throws FacesException if {@code filterMatchMode} is set but not one of the options
     */
    static MatchMode initialMatchMode(UIColumn column, List<MatchMode> options) {
        if (!isFilterMatchModeSet(column)) {
            return options.get(0);
        }

        MatchMode matchMode = MatchMode.of(column.getFilterMatchMode());
        if (!options.contains(matchMode)) {
            throw new FacesException("filterMatchMode '" + column.getFilterMatchMode() + "' of column '" + column.getColumnKey()
                    + "' is not one of its filterMatchModeOptions " + operators(options));
        }
        return matchMode;
    }

    /**
     * Checks the match mode of a {@link FilterMeta} passed with the {@code filterBy} attribute of the table: like
     * {@code filterMatchMode}, it must be one of the column's options.
     *
     * @param filterMeta the column's {@link FilterMeta}
     * @param matchMode the match mode of the {@code filterBy} {@link FilterMeta}
     * @throws FacesException if the column has a match mode picker and the match mode is not one of its options
     */
    static void validateFilterByMatchMode(FilterMeta filterMeta, MatchMode matchMode) {
        List<MatchMode> options = filterMeta.getMatchModeOptions();
        if (!options.isEmpty() && !options.contains(matchMode)) {
            throw new FacesException("Match mode '" + (matchMode == null ? null : matchMode.operator()) + "' of the filterBy for column '"
                    + filterMeta.getColumnKey() + "' is not one of its filterMatchModeOptions " + operators(options));
        }
    }

    /**
     * Converts the submitted filter value of a column with a match mode picker with the column's converter. {@code between} /
     * {@code notBetween} get a {@link List} of the two values {@code value} and {@code valueTo}.
     *
     * @param context the {@link FacesContext}
     * @param column the column
     * @param matchMode the column's match mode
     * @param value the submitted filter value
     * @param valueTo the submitted second filter value, only used by {@code between} / {@code notBetween}
     * @return the filter value, {@code null} if it is empty or does not convert (a range is only active if both of its values
     *         convert) or if the match mode needs no value
     */
    static Object convertFilterValue(FacesContext context, UIColumn column, MatchMode matchMode, String value, String valueTo) {
        if (!matchMode.requiresValue()) {
            return null;
        }
        try {
            if (matchMode.isRange()) {
                if (LangUtils.isBlank(value) || LangUtils.isBlank(valueTo)) {
                    return null;
                }
                Object from = convert(context, column, value.trim());
                Object to = convert(context, column, valueTo.trim());
                return from == null || to == null ? null : Arrays.asList(from, to);
            }
            return convert(context, column, value);
        }
        catch (ConverterException e) {
            return null;
        }
    }

    /**
     * Converts a String filter value of a typed default filter (#13119) to its {@link FilterMeta#getFilterType() type}: a
     * {@link LocalDate} from yyyy-MM-dd (the format of the date input), a {@link Boolean} or an {@link Enum} with the
     * column's converter, otherwise with the converter of the type, like the options of the select are rendered.
     *
     * @param context the {@link FacesContext}
     * @param column the column
     * @param filterType the type of the typed filter
     * @param value the filter value, only a String is converted
     * @return the converted value, {@code null} if it is empty or does not convert
     */
    static Object convertTypedFilterValue(FacesContext context, UIColumn column, Class<?> filterType, Object value) {
        if (!(value instanceof String string)) {
            return value;
        }
        if (LangUtils.isBlank(string)) {
            return null;
        }
        try {
            if (filterType == LocalDate.class) {
                return LocalDate.parse(string.trim());
            }
            Object converter = column.getConverter() != null ? column.getConverter() : ComponentUtils.getConverter(context, filterType);
            return ComponentUtils.getConvertedValue(context, column.asUIComponent(), converter, string);
        }
        catch (ConverterException | DateTimeParseException e) {
            return null;
        }
    }

    private static Object convert(FacesContext context, UIColumn column, String value) {
        return ComponentUtils.getConvertedValue(context, column.asUIComponent(), column.getConverter(), value);
    }

    /**
     * Whether the {@code filterValue} binding of a column is synced with the filter (written and read back): with a match mode
     * picker only while its type can take the value of the picked match mode, a {@code List} of between / notBetween an
     * {@code Object} or {@code List} binding, the single value of the other match modes a binding that is not a collection.
     * Never while a match mode without a value (e.g. empty) is picked: the binding keeps its value. Without a picker always,
     * as before.
     */
    static boolean isFilterValueBindingSynced(ELContext elContext, ValueExpression filterValueVE, FilterMeta filterMeta) {
        if (filterMeta.getMatchModeOptions().isEmpty()) {
            return true;
        }
        if (!filterMeta.getMatchMode().requiresValue()) {
            return false;
        }
        Class<?> type = filterValueVE.getType(elContext);
        if (type == null || type == Object.class) {
            return true;
        }
        if (filterMeta.getMatchMode().isRange()) {
            return type.isAssignableFrom(List.class);
        }
        return !Collection.class.isAssignableFrom(type) && !type.isArray();
    }

    /**
     * Whether a value read back from a synced {@code filterValue} binding fits the picked match mode: always an empty value
     * (it clears the filter), a {@code List} of two values for between / notBetween, a single value for the other match
     * modes. Needed for an {@code Object} binding (e.g. a {@code Map} for {@code p:columns}), which is synced with every
     * match mode, so the bean may put any value into it. Without a picker any value fits, as before.
     */
    static boolean fitsMatchMode(FilterMeta filterMeta, Object filterValue) {
        if (filterMeta.getMatchModeOptions().isEmpty() || FilterMeta.isEmpty(filterValue)) {
            return true;
        }
        if (filterMeta.getMatchMode().isRange()) {
            return filterValue instanceof List<?> values && values.size() == 2;
        }
        return !(filterValue instanceof Collection) && !filterValue.getClass().isArray();
    }

    /**
     * Whether {@code filterMatchMode} is set, the getters of {@link Column} and {@link Columns} return the default otherwise.
     */
    private static boolean isFilterMatchModeSet(UIColumn column) {
        UIComponent component = column.asUIComponent();
        if (component instanceof Column c) {
            return c.isFilterMatchModeSet();
        }
        if (component instanceof Columns c) {
            return c.isFilterMatchModeSet();
        }
        return LangUtils.isNotBlank(column.getFilterMatchMode());
    }

    /**
     * Resolves the match modes an end user may pick for a column filter.
     *
     * @param context the {@link FacesContext}
     * @param table the table, its {@code filterMatchModeOptions} is the default for all columns
     * @param column the column
     * @return the match modes in the order of the picker, empty if the column gets no picker
     * @throws FacesException if the configured value is invalid, or an explicit match mode is not supported by the table's
     *         {@link LazyDataModel}
     */
    static List<MatchMode> resolve(FacesContext context, UITable<?> table, UIColumn column) {
        List<MatchMode> options = resolveConfigured(context, table, column);
        LazyDataModel<?> model = lazyModel(table);
        if (!options.isEmpty() && model != null) {
            // a preset: e.g. empty / notEmpty, which a custom LazyDataModel has to support explicitly (explicit lists are validated)
            Set<MatchMode> supported = model.getSupportedMatchModes();
            return options.stream().filter(supported::contains).toList();
        }
        return options;
    }

    private static LazyDataModel<?> lazyModel(UITable<?> table) {
        return table instanceof UIData data && data.getValue() instanceof LazyDataModel<?> model ? model : null;
    }

    /**
     * Checks that the table's {@link LazyDataModel}, if any, supports a match mode configured explicitly for a column.
     *
     * @throws FacesException if the model does not support it
     */
    private static void checkSupportedByModel(UITable<?> table, UIColumn column, MatchMode matchMode, String attribute) {
        LazyDataModel<?> model = lazyModel(table);
        if (model != null && !model.getSupportedMatchModes().contains(matchMode)) {
            throw new FacesException("Match mode '" + matchMode.operator() + "' in " + attribute + " of column '" + column.getColumnKey()
                    + "' is not supported by the LazyDataModel " + model.getClass().getName()
                    + ", override getSupportedMatchModes() once it handles it");
        }
    }

    private static List<MatchMode> resolveConfigured(FacesContext context, UITable<?> table, UIColumn column) {
        // a custom filter (facet or function) does not filter by match mode, same check as the renderer
        if (FacetUtils.shouldRenderFacet(column.getFilterFacet(), table.isRenderEmptyFacets()) || column.getFilterFunction() != null) {
            return Collections.emptyList();
        }

        Object value = column.asUIComponent().getAttributes().get(ATTRIBUTE);
        if (isUnset(value)) {
            value = table.getFilterMatchModeOptions();
        }
        if (isUnset(value)) {
            return Collections.emptyList();
        }

        if (value instanceof Collection<?> collection) {
            List<MatchMode> options = new ArrayList<>(collection.size());
            for (Object option : collection) {
                if (!(option instanceof MatchMode matchMode)) {
                    throw new FacesException("filterMatchModeOptions of column '" + column.getColumnKey()
                            + "' must be a String or a Collection<MatchMode>, but contains " + option);
                }
                options.add(matchMode);
            }
            return validate(table, column, options);
        }

        if (!(value instanceof String)) {
            throw new FacesException("filterMatchModeOptions of column '" + column.getColumnKey()
                    + "' must be a String or a Collection<MatchMode>, but is " + value.getClass().getName());
        }

        String options = ((String) value).trim();
        switch (options) {
            case NONE:
                return Collections.emptyList();
            case AUTO:
                return resolveAuto(context, table, column);
            case "text":
                return TEXT;
            case "numeric":
                return NUMERIC;
            case "date":
                return DATE;
            default:
                return validate(table, column, parseOperators(column, options));
        }
    }

    private static boolean isUnset(Object value) {
        return value == null || value instanceof String string && LangUtils.isBlank(string);
    }

    private static List<MatchMode> parseOperators(UIColumn column, String options) {
        List<MatchMode> matchModes = new ArrayList<>();
        for (String operator : options.split(",")) {
            try {
                matchModes.add(MatchMode.of(operator.trim()));
            }
            catch (UnsupportedOperationException e) {
                throw new FacesException("Unknown value '" + operator.trim() + "' in filterMatchModeOptions '" + options
                        + "' of column '" + column.getColumnKey() + "'. Valid values are none, auto, text, numeric, date"
                        + " or a comma-separated list of match modes, e.g. contains,startsWith,equals", e);
            }
        }
        return matchModes;
    }

    private static List<MatchMode> validate(UITable<?> table, UIColumn column, List<MatchMode> options) {
        for (MatchMode matchMode : options) {
            if (UNSUPPORTED.contains(matchMode)) {
                throw new FacesException("Match mode '" + matchMode.operator() + "' in filterMatchModeOptions of column '"
                        + column.getColumnKey() + "' is not supported by the match mode picker");
            }
            checkSupportedByModel(table, column, matchMode, ATTRIBUTE);
        }
        return List.copyOf(new LinkedHashSet<>(options));
    }

    private static List<String> operators(List<MatchMode> options) {
        return options.stream().map(MatchMode::operator).toList();
    }

    /**
     * The preset for the column's value type: text, numeric or date. Numeric and date values are compared with the converted
     * filter value, so without a converter the column gets no picker. Other types (e.g. boolean, enum) get no picker.
     */
    private static List<MatchMode> resolveAuto(FacesContext context, UITable<?> table, UIColumn column) {
        Class<?> type = resolveColumnType(context, table, column);
        if (type == null) {
            return Collections.emptyList();
        }
        if (type == String.class || type == Character.class || type == char.class) {
            return TEXT;
        }

        List<MatchMode> preset;
        if (type != boolean.class && type.isPrimitive() || Number.class.isAssignableFrom(type)) {
            preset = NUMERIC;
        }
        else if (Date.class.isAssignableFrom(type) || Temporal.class.isAssignableFrom(type) && Comparable.class.isAssignableFrom(type)) {
            preset = DATE;
        }
        else {
            return Collections.emptyList();
        }
        return column.getConverter() == null ? Collections.emptyList() : preset;
    }

    /**
     * Sets the typed default filter of a column without a custom filter (facet or function) and without a match mode picker:
     * a column whose type resolves to {@code boolean} / {@link Boolean}, an {@link Enum} or {@link LocalDate} gets a select
     * (all / yes / no, all / constants) or a native date input instead of the text input (#13119). Its match mode is
     * {@code equals}, unless {@code filterMatchMode} is set.
     *
     * @param context the {@link FacesContext}
     * @param table the table
     * @param column the column
     * @param filterMeta the column's {@link FilterMeta}, its match mode options already resolved
     */
    static void applyFilterType(FacesContext context, UITable<?> table, UIColumn column, FilterMeta filterMeta) {
        if (!filterMeta.getMatchModeOptions().isEmpty()
                || FacetUtils.shouldRenderFacet(column.getFilterFacet(), table.isRenderEmptyFacets())
                || column.getFilterFunction() != null) {
            return;
        }
        applyFilterType(column, filterMeta, resolveColumnType(context, table, column));
        if (filterMeta.getFilterType() != null) {
            // e.g. filterValue="true" on the column
            filterMeta.setFilterValue(convertTypedFilterValue(context, column, filterMeta.getFilterType(), filterMeta.getFilterValue()));
        }
    }

    /**
     * Sets the typed default filter for the resolved type, see {@link #applyFilterType(FacesContext, UITable, UIColumn, FilterMeta)}.
     *
     * @param column the column
     * @param filterMeta the column's {@link FilterMeta}
     * @param type the resolved type of the column, {@code null} if it cannot be resolved
     */
    static void applyFilterType(UIColumn column, FilterMeta filterMeta, Class<?> type) {
        Class<?> filterType = type == boolean.class ? Boolean.class : type;
        if (filterType != Boolean.class && filterType != LocalDate.class && (filterType == null || !filterType.isEnum())) {
            return;
        }

        filterMeta.setFilterType(filterType);
        if (!isFilterMatchModeSet(column)) {
            filterMeta.setMatchMode(MatchMode.EQUALS);
            filterMeta.setConstraint(FilterConstraints.of(MatchMode.EQUALS));
        }
    }

    /**
     * Resolves the type of the column's property without row data: the row type is the element type of the table's
     * {@code value} property, the column's {@code field} (or the field resolved from {@code filterBy}) is then resolved as
     * (nested) bean property on it.
     *
     * @return the type or {@code null} if it cannot be resolved
     */
    private static Class<?> resolveColumnType(FacesContext context, UITable<?> table, UIColumn column) {
        try {
            ValueExpression valueVE = ((UIComponent) table).getValueExpression("value");
            if (valueVE == null) {
                return null;
            }

            ValueReference reference = ValueExpressionAnalyzer.getReference(context.getELContext(), valueVE);
            if (reference == null || reference.getBase() == null || reference.getProperty() == null) {
                return null;
            }

            Class<?> rowType = LangUtils.getTypeFromCollectionProperty(reference.getBase(), String.valueOf(reference.getProperty()));
            if (rowType == null) {
                return null;
            }

            String field = column.getField();
            if (LangUtils.isBlank(field)) {
                ValueExpression filterByVE = column.getValueExpression(Column.PropertyKeys.filterBy.name());
                field = filterByVE == null ? null : column.resolveField(context, filterByVE);
            }
            if (LangUtils.isBlank(field)) {
                return null;
            }

            return PrimeApplicationContext.getCurrentInstance(context).getPropertyDescriptorResolver().get(rowType, field).getPropertyType();
        }
        catch (RuntimeException e) {
            return null;
        }
    }
}
