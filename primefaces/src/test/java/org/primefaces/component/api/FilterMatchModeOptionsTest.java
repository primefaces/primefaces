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
import org.primefaces.component.datatable.DataTable;
import org.primefaces.mock.FacesContextMock;
import org.primefaces.model.DefaultLazyDataModel;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.MatchMode;
import org.primefaces.model.SortMeta;
import org.primefaces.model.filter.EqualsFilterConstraint;
import org.primefaces.model.filter.GreaterThanEqualsFilterConstraint;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.el.MethodExpression;
import jakarta.el.ValueExpression;
import jakarta.faces.FacesException;
import jakarta.faces.component.UIComponent;
import jakarta.faces.component.html.HtmlOutputText;
import jakarta.faces.context.FacesContext;
import jakarta.faces.convert.Converter;
import jakarta.faces.convert.ConverterException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

class FilterMatchModeOptionsTest {

    private FacesContext context;
    private DataTable table;

    @BeforeEach
    void setup() {
        context = new FacesContextMock();
        table = new DataTable();
        table.setId("table");
    }

    private Column column(Object options, String filterMatchMode) {
        Column column = new Column();
        column.setId("col" + table.getChildCount());
        column.setField("name");
        column.setFilterMatchModeOptions(options);
        column.setFilterMatchMode(filterMatchMode);
        table.getChildren().add(column);
        return column;
    }

    @Test
    void notSet() {
        assertTrue(FilterMatchModeOptions.resolve(context, table, column(null, null)).isEmpty());
    }

    @Test
    void presets() {
        assertEquals(FilterMatchModeOptions.TEXT, FilterMatchModeOptions.resolve(context, table, column("text", null)));
        assertEquals(FilterMatchModeOptions.NUMERIC, FilterMatchModeOptions.resolve(context, table, column("numeric", null)));
        assertEquals(FilterMatchModeOptions.DATE, FilterMatchModeOptions.resolve(context, table, column("date", null)));
    }

    @Test
    void noBooleanOrEnumPreset() {
        for (String preset : List.of("boolean", "enum")) {
            Column column = column(preset, null);
            assertThrows(FacesException.class, () -> FilterMatchModeOptions.resolve(context, table, column), preset);
        }
    }

    @Test
    void tableDefault() {
        table.setFilterMatchModeOptions("numeric");
        assertEquals(FilterMatchModeOptions.NUMERIC, FilterMatchModeOptions.resolve(context, table, column(null, null)));
        assertEquals(FilterMatchModeOptions.TEXT, FilterMatchModeOptions.resolve(context, table, column("text", null)));
        assertTrue(FilterMatchModeOptions.resolve(context, table, column("none", null)).isEmpty());
    }

    @Test
    void operatorList() {
        assertEquals(List.of(MatchMode.CONTAINS, MatchMode.STARTS_WITH, MatchMode.EQUALS),
                FilterMatchModeOptions.resolve(context, table, column(" contains, startsWith ,equals,contains", null)));
    }

    @Test
    void collection() {
        assertEquals(List.of(MatchMode.GREATER_THAN, MatchMode.LESS_THAN),
                FilterMatchModeOptions.resolve(context, table, column(List.of(MatchMode.GREATER_THAN, MatchMode.LESS_THAN), null)));
        assertTrue(FilterMatchModeOptions.resolve(context, table, column(Collections.emptyList(), null)).isEmpty());

        Column invalid = column(List.of("gt"), null);
        assertThrows(FacesException.class, () -> FilterMatchModeOptions.resolve(context, table, invalid));
    }

    @Test
    void unknownValue() {
        Column column = column("numerc", null);
        FacesException e = assertThrows(FacesException.class, () -> FilterMatchModeOptions.resolve(context, table, column));
        assertTrue(e.getMessage().contains("'numerc'"), e.getMessage());
    }

    @Test
    void unsupportedMatchModes() {
        for (String operator : List.of("in", "notIn", "global")) {
            Column column = column("equals," + operator, null);
            assertThrows(FacesException.class, () -> FilterMatchModeOptions.resolve(context, table, column), operator);
        }
    }

    @Test
    void rangeMatchModes() {
        assertEquals(List.of(MatchMode.EQUALS, MatchMode.BETWEEN, MatchMode.NOT_BETWEEN),
                FilterMatchModeOptions.resolve(context, table, column("equals,between,notBetween", null)));
        assertTrue(FilterMatchModeOptions.NUMERIC.containsAll(List.of(MatchMode.BETWEEN, MatchMode.NOT_BETWEEN)));
        assertTrue(FilterMatchModeOptions.DATE.containsAll(List.of(MatchMode.BETWEEN, MatchMode.NOT_BETWEEN)));
        assertFalse(FilterMatchModeOptions.TEXT.contains(MatchMode.BETWEEN));
        assertEquals(List.of(MatchMode.BETWEEN, MatchMode.NOT_BETWEEN),
                Arrays.stream(MatchMode.values()).filter(MatchMode::isRange).collect(Collectors.toList()));
    }

    @Test
    void emptyMatchModes() {
        assertEquals(List.of(MatchMode.EQUALS, MatchMode.EMPTY, MatchMode.NOT_EMPTY),
                FilterMatchModeOptions.resolve(context, table, column("equals,empty,notEmpty", null)));
        for (List<MatchMode> preset : List.of(FilterMatchModeOptions.TEXT, FilterMatchModeOptions.NUMERIC, FilterMatchModeOptions.DATE)) {
            assertTrue(preset.containsAll(List.of(MatchMode.EMPTY, MatchMode.NOT_EMPTY)), preset.toString());
        }
        Column column = integerColumn();
        assertNull(FilterMatchModeOptions.convertFilterValue(context, column, MatchMode.EMPTY, "42", null));
        assertNull(FilterMatchModeOptions.convertFilterValue(context, column, MatchMode.NOT_EMPTY, "42", null));
    }

    private static final class CustomLazyDataModel extends LazyDataModel<Object> {
        @Override
        public int count(Map<String, FilterMeta> filterBy) {
            return 0;
        }

        @Override
        public List<Object> load(int first, int pageSize, Map<String, SortMeta> sortBy, Map<String, FilterMeta> filterBy) {
            return Collections.emptyList();
        }
    }

    /**
     * A lazy table only offers the match modes of a preset its model supports: a custom LazyDataModel no empty / notEmpty by
     * default.
     */
    @Test
    void lazyModelSupportedMatchModes() {
        table.setValue(new CustomLazyDataModel());
        List<MatchMode> text = FilterMatchModeOptions.resolve(context, table, column("text", null));
        assertFalse(text.contains(MatchMode.EMPTY) || text.contains(MatchMode.NOT_EMPTY), text.toString());
        assertEquals(MatchMode.STARTS_WITH, text.get(0));
        assertFalse(FilterMatchModeOptions.resolve(context, table, column("numeric", null)).contains(MatchMode.EMPTY));
        assertEquals(List.of(MatchMode.EQUALS), FilterMatchModeOptions.resolve(context, table, column("equals", null)));

        table.setValue(new DefaultLazyDataModel<>());
        assertEquals(FilterMatchModeOptions.TEXT, FilterMatchModeOptions.resolve(context, table, column("text", null)));
        assertEquals(List.of(MatchMode.EQUALS, MatchMode.EMPTY),
                FilterMatchModeOptions.resolve(context, table, column("equals,empty", null)));
    }

    /**
     * A match mode configured explicitly, in a list or as filterMatchMode (also without a picker), which the LazyDataModel
     * does not support, fails instead of disappearing or being ignored by the model.
     */
    @Test
    void lazyModelUnsupportedExplicitMatchMode() {
        table.setValue(new CustomLazyDataModel());
        for (Object options : List.of("equals,empty,notEmpty", "notEmpty", List.of(MatchMode.EQUALS, MatchMode.EMPTY))) {
            Column column = column(options, null);
            FacesException e = assertThrows(FacesException.class, () -> FilterMatchModeOptions.resolve(context, table, column),
                    options.toString());
            assertLazyModelMessage(e, "filterMatchModeOptions");
        }
        // filterMatchMode, with a preset and without a picker
        for (Object options : Arrays.asList("text", null)) {
            Column column = column(options, "empty");
            FilterMeta filterMeta = FilterMeta.of(context, "row", column, false);
            FacesException e = assertThrows(FacesException.class, () -> FilterMatchModeOptions.apply(context, table, column, filterMeta),
                    String.valueOf(options));
            assertLazyModelMessage(e, "filterMatchMode");
        }

        // supported by DefaultLazyDataModel
        table.setValue(new DefaultLazyDataModel<>());
        Column column = column(null, "empty");
        FilterMeta filterMeta = FilterMeta.of(context, "row", column, false);
        FilterMatchModeOptions.apply(context, table, column, filterMeta);
        assertEquals(MatchMode.EMPTY, filterMeta.getMatchMode());
    }

    private static void assertLazyModelMessage(FacesException e, String attribute) {
        assertTrue(e.getMessage().contains(" in " + attribute + " of column "), e.getMessage());
        assertTrue(e.getMessage().contains(CustomLazyDataModel.class.getName()), e.getMessage());
        assertTrue(e.getMessage().contains("getSupportedMatchModes()"), e.getMessage());
    }

    @Test
    void customFilterHasNoPicker() {
        table.setFilterMatchModeOptions("text");

        Column facet = column("text", null);
        facet.getFacets().put("filter", new HtmlOutputText());
        assertTrue(FilterMatchModeOptions.resolve(context, table, facet).isEmpty());

        Column function = column(null, null);
        function.setFilterFunction(mock(MethodExpression.class));
        assertTrue(FilterMatchModeOptions.resolve(context, table, function).isEmpty());
    }

    @Test
    void customFilterFacetNotRenderedHasPicker() {
        HtmlOutputText filter = new HtmlOutputText();
        filter.setRendered(false);
        Column column = column("text", null);
        column.getFacets().put("filter", filter);
        // the renderer encodes the default filter input, so the column gets a picker
        assertEquals(FilterMatchModeOptions.TEXT, FilterMatchModeOptions.resolve(context, table, column));

        table.setRenderEmptyFacets(true);
        assertTrue(FilterMatchModeOptions.resolve(context, table, column).isEmpty());
    }

    @Test
    void filterByMatchMode() {
        Column column = column("numeric", null);
        FilterMeta filterMeta = FilterMeta.of(context, "row", column, false);
        FilterMatchModeOptions.apply(context, table, column, filterMeta);

        FilterMatchModeOptions.validateFilterByMatchMode(filterMeta, MatchMode.GREATER_THAN);
        FilterMatchModeOptions.validateFilterByMatchMode(filterMeta, MatchMode.BETWEEN);
        for (MatchMode matchMode : List.of(MatchMode.CONTAINS, MatchMode.EXACT)) {
            FacesException e = assertThrows(FacesException.class,
                    () -> FilterMatchModeOptions.validateFilterByMatchMode(filterMeta, matchMode));
            assertTrue(e.getMessage().contains("'" + matchMode.operator() + "'"), e.getMessage());
        }

        // no picker, no restriction
        FilterMeta noPicker = FilterMeta.of(context, "row", column(null, null), false);
        FilterMatchModeOptions.validateFilterByMatchMode(noPicker, MatchMode.BETWEEN);
    }

    @Test
    void initialMatchMode() {
        List<MatchMode> options = List.of(MatchMode.CONTAINS, MatchMode.STARTS_WITH);
        // filterMatchMode if set, also the default startsWith
        assertEquals(MatchMode.GREATER_THAN_EQUALS,
                FilterMatchModeOptions.initialMatchMode(column("numeric", "gte"), FilterMatchModeOptions.NUMERIC));
        assertEquals(MatchMode.STARTS_WITH, FilterMatchModeOptions.initialMatchMode(column(options, "startsWith"), options));
        // otherwise the first option, not the default startsWith
        assertEquals(MatchMode.CONTAINS, FilterMatchModeOptions.initialMatchMode(column(options, null), options));
        assertEquals(MatchMode.EQUALS, FilterMatchModeOptions.initialMatchMode(column("numeric", null), FilterMatchModeOptions.NUMERIC));
    }

    @Test
    void initialMatchModeNotAnOption() {
        for (String filterMatchMode : List.of("contains", "startsWith")) {
            Column column = column("numeric", filterMatchMode);
            FacesException e = assertThrows(FacesException.class,
                    () -> FilterMatchModeOptions.initialMatchMode(column, FilterMatchModeOptions.NUMERIC));
            assertTrue(e.getMessage().contains("'" + filterMatchMode + "'"), e.getMessage());
        }
    }

    @Test
    void apply() {
        Column column = column("numeric", "gte");
        FilterMeta filterMeta = FilterMeta.of(context, "row", column, false);

        FilterMatchModeOptions.apply(context, table, column, filterMeta);

        assertEquals(FilterMatchModeOptions.NUMERIC, filterMeta.getMatchModeOptions());
        assertEquals(MatchMode.GREATER_THAN_EQUALS, filterMeta.getMatchMode());
        assertInstanceOf(GreaterThanEqualsFilterConstraint.class, filterMeta.getConstraint());

        Column implicit = column("numeric", null);
        FilterMeta implicitMeta = FilterMeta.of(context, "row", implicit, false);
        FilterMatchModeOptions.apply(context, table, implicit, implicitMeta);
        assertEquals(MatchMode.EQUALS, implicitMeta.getMatchMode());
    }

    enum Color { RED, GREEN }

    /**
     * #13119 boolean, enum and LocalDate columns get the typed default filter, matched with equals unless filterMatchMode is
     * set.
     */
    @Test
    void filterType() {
        for (Class<?> type : List.of(boolean.class, Boolean.class, Color.class, LocalDate.class)) {
            Column column = column(null, null);
            FilterMeta filterMeta = FilterMeta.of(context, "row", column, false);
            FilterMatchModeOptions.applyFilterType(column, filterMeta, type);

            assertEquals(type == boolean.class ? Boolean.class : type, filterMeta.getFilterType(), type.getName());
            assertEquals(MatchMode.EQUALS, filterMeta.getMatchMode(), type.getName());
            assertInstanceOf(EqualsFilterConstraint.class, filterMeta.getConstraint(), type.getName());
        }

        Column notEquals = column(null, "notEquals");
        FilterMeta notEqualsMeta = FilterMeta.of(context, "row", notEquals, false);
        FilterMatchModeOptions.applyFilterType(notEquals, notEqualsMeta, Boolean.class);
        assertEquals(Boolean.class, notEqualsMeta.getFilterType());
        assertEquals(MatchMode.NOT_EQUALS, notEqualsMeta.getMatchMode());
    }

    @Test
    void noFilterType() {
        for (Class<?> type : Arrays.asList(null, String.class, Integer.class, int.class, LocalDateTime.class, Object.class)) {
            Column column = column(null, null);
            FilterMeta filterMeta = FilterMeta.of(context, "row", column, false);
            FilterMatchModeOptions.applyFilterType(column, filterMeta, type);

            assertNull(filterMeta.getFilterType(), String.valueOf(type));
            assertEquals(MatchMode.STARTS_WITH, filterMeta.getMatchMode(), String.valueOf(type));
        }
    }

    /**
     * #13119 a String filter value of a typed filter is converted with the column's converter (else the converter of the
     * type), a date from yyyy-MM-dd; a value that does not convert is no filter.
     */
    @Test
    void convertTypedFilterValue() {
        Column column = column(null, null);
        assertEquals(LocalDate.of(2026, 12, 19),
                FilterMatchModeOptions.convertTypedFilterValue(context, column, LocalDate.class, " 2026-12-19 "));
        assertNull(FilterMatchModeOptions.convertTypedFilterValue(context, column, LocalDate.class, "19.12.2026"));
        assertNull(FilterMatchModeOptions.convertTypedFilterValue(context, column, Color.class, " "));
        assertEquals(Color.GREEN, FilterMatchModeOptions.convertTypedFilterValue(context, column, Color.class, Color.GREEN));

        // the column's converter, e.g. with translated constants: not the name()
        column.setConverter(new Converter<Color>() {
            @Override
            public Color getAsObject(FacesContext context, UIComponent component, String value) {
                if ("Rot".equals(value)) {
                    return Color.RED;
                }
                throw new ConverterException("unknown color " + value);
            }

            @Override
            public String getAsString(FacesContext context, UIComponent component, Color value) {
                return value == Color.RED ? "Rot" : "Grün";
            }
        });
        assertEquals(Color.RED, FilterMatchModeOptions.convertTypedFilterValue(context, column, Color.class, "Rot"));
        assertNull(FilterMatchModeOptions.convertTypedFilterValue(context, column, Color.class, "RED"));
    }

    private Column integerColumn() {
        Column column = column("numeric", null);
        column.setConverter(new Converter<Integer>() {
            @Override
            public Integer getAsObject(FacesContext context, UIComponent component, String value) {
                try {
                    return value == null ? null : Integer.valueOf(value);
                }
                catch (NumberFormatException e) {
                    throw new ConverterException(e);
                }
            }

            @Override
            public String getAsString(FacesContext context, UIComponent component, Integer value) {
                return String.valueOf(value);
            }
        });
        return column;
    }

    @Test
    void convertSingleValue() {
        Column column = integerColumn();
        assertEquals(42, FilterMatchModeOptions.convertFilterValue(context, column, MatchMode.EQUALS, "42", null));
        assertNull(FilterMatchModeOptions.convertFilterValue(context, column, MatchMode.EQUALS, "x", null));
        assertNull(FilterMatchModeOptions.convertFilterValue(context, column, MatchMode.EQUALS, " ", null));
    }

    @Test
    void convertBetween() {
        Column column = integerColumn();
        assertEquals(List.of(1, 5), FilterMatchModeOptions.convertFilterValue(context, column, MatchMode.BETWEEN, " 1", "5 "));
        assertEquals(List.of(1, 5), FilterMatchModeOptions.convertFilterValue(context, column, MatchMode.NOT_BETWEEN, "1", "5"));
        // no open-ended ranges, and inactive if one value does not convert
        assertNull(FilterMatchModeOptions.convertFilterValue(context, column, MatchMode.BETWEEN, "1", " "));
        assertNull(FilterMatchModeOptions.convertFilterValue(context, column, MatchMode.BETWEEN, null, "5"));
        assertNull(FilterMatchModeOptions.convertFilterValue(context, column, MatchMode.BETWEEN, "1", "x"));
    }

    /**
     * With a match mode picker, a filterValue binding is only synced while its type can take the value of the picked match
     * mode, without a picker always.
     */
    @Test
    void isFilterValueBindingSynced() {
        FilterMeta between = filterMeta(MatchMode.BETWEEN, FilterMatchModeOptions.NUMERIC);
        assertTrue(FilterMatchModeOptions.isFilterValueBindingSynced(null, valueExpression(Object.class), between));
        assertTrue(FilterMatchModeOptions.isFilterValueBindingSynced(null, valueExpression(null), between));
        assertTrue(FilterMatchModeOptions.isFilterValueBindingSynced(null, valueExpression(List.class), between));
        assertTrue(FilterMatchModeOptions.isFilterValueBindingSynced(null, valueExpression(Collection.class), between));
        assertFalse(FilterMatchModeOptions.isFilterValueBindingSynced(null, valueExpression(Integer.class), between));
        assertFalse(FilterMatchModeOptions.isFilterValueBindingSynced(null, valueExpression(int.class), between));
        assertFalse(FilterMatchModeOptions.isFilterValueBindingSynced(null, valueExpression(Set.class), between));

        FilterMeta gte = filterMeta(MatchMode.GREATER_THAN_EQUALS, FilterMatchModeOptions.NUMERIC);
        assertTrue(FilterMatchModeOptions.isFilterValueBindingSynced(null, valueExpression(Object.class), gte));
        assertTrue(FilterMatchModeOptions.isFilterValueBindingSynced(null, valueExpression(Integer.class), gte));
        assertTrue(FilterMatchModeOptions.isFilterValueBindingSynced(null, valueExpression(int.class), gte));
        assertFalse(FilterMatchModeOptions.isFilterValueBindingSynced(null, valueExpression(List.class), gte));
        assertFalse(FilterMatchModeOptions.isFilterValueBindingSynced(null, valueExpression(Integer[].class), gte));

        // empty / notEmpty have no value: the binding keeps its value
        FilterMeta empty = filterMeta(MatchMode.EMPTY, FilterMatchModeOptions.NUMERIC);
        assertFalse(FilterMatchModeOptions.isFilterValueBindingSynced(null, valueExpression(Object.class), empty));
        assertFalse(FilterMatchModeOptions.isFilterValueBindingSynced(null, valueExpression(Integer.class), empty));

        // without a picker as before, e.g. between with a datePicker range facet and a List binding, or in with any binding
        FilterMeta fixed = filterMeta(MatchMode.BETWEEN, Collections.emptyList());
        assertTrue(FilterMatchModeOptions.isFilterValueBindingSynced(null, valueExpression(List.class), fixed));
        assertTrue(FilterMatchModeOptions.isFilterValueBindingSynced(null, valueExpression(Integer.class), fixed));
    }

    /**
     * A value read back from an Object binding (e.g. a Map for p:columns) must fit the picked match mode, an empty value
     * always fits and clears the filter.
     */
    @Test
    void fitsMatchMode() {
        FilterMeta between = filterMeta(MatchMode.BETWEEN, FilterMatchModeOptions.NUMERIC);
        assertTrue(FilterMatchModeOptions.fitsMatchMode(between, List.of(1, 5)));
        assertTrue(FilterMatchModeOptions.fitsMatchMode(between, null));
        assertTrue(FilterMatchModeOptions.fitsMatchMode(between, Collections.emptyList()));
        assertTrue(FilterMatchModeOptions.fitsMatchMode(between, " "));
        assertFalse(FilterMatchModeOptions.fitsMatchMode(between, 2500));
        assertFalse(FilterMatchModeOptions.fitsMatchMode(between, List.of(1)));
        assertFalse(FilterMatchModeOptions.fitsMatchMode(between, new Integer[] {1, 5}));

        FilterMeta gte = filterMeta(MatchMode.GREATER_THAN_EQUALS, FilterMatchModeOptions.NUMERIC);
        assertTrue(FilterMatchModeOptions.fitsMatchMode(gte, 2500));
        assertTrue(FilterMatchModeOptions.fitsMatchMode(gte, Collections.emptyList()));
        assertFalse(FilterMatchModeOptions.fitsMatchMode(gte, List.of(1, 5)));
        assertFalse(FilterMatchModeOptions.fitsMatchMode(gte, new Integer[] {1, 5}));

        // without a picker any value, as before
        FilterMeta in = filterMeta(MatchMode.IN, Collections.emptyList());
        assertTrue(FilterMatchModeOptions.fitsMatchMode(in, List.of("a", "b")));
        assertTrue(FilterMatchModeOptions.fitsMatchMode(filterMeta(MatchMode.BETWEEN, Collections.emptyList()), 2500));
    }

    private static FilterMeta filterMeta(MatchMode matchMode, List<MatchMode> options) {
        FilterMeta filterMeta = FilterMeta.builder().field("salary").matchMode(matchMode).build();
        filterMeta.setMatchModeOptions(options);
        return filterMeta;
    }

    private static ValueExpression valueExpression(Class<?> type) {
        ValueExpression valueExpression = mock(ValueExpression.class);
        doReturn(type).when(valueExpression).getType(null);
        return valueExpression;
    }
}
