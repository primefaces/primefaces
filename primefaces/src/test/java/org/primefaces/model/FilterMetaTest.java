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
package org.primefaces.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FilterMetaTest {

    @Test
    void requiresValue() {
        assertEquals(List.of(MatchMode.EMPTY, MatchMode.NOT_EMPTY),
                Arrays.stream(MatchMode.values()).filter(m -> !m.requiresValue()).collect(Collectors.toList()));
    }

    @Test
    void activeWithValue() {
        FilterMeta filterMeta = FilterMeta.builder().field("name").matchMode(MatchMode.CONTAINS).build();
        assertFalse(filterMeta.isActive());
        filterMeta.setFilterValue(" ");
        assertFalse(filterMeta.isActive());
        filterMeta.setFilterValue(Collections.emptyList());
        assertFalse(filterMeta.isActive());
        filterMeta.setFilterValue("a");
        assertTrue(filterMeta.isActive());
    }

    @Test
    void activeWithoutValue() {
        for (MatchMode matchMode : List.of(MatchMode.EMPTY, MatchMode.NOT_EMPTY)) {
            FilterMeta filterMeta = FilterMeta.builder().field("name").matchMode(matchMode).build();
            assertTrue(filterMeta.isActive(), matchMode.operator());
        }
        FilterMeta noMatchMode = FilterMeta.builder().field("name").matchMode(MatchMode.EMPTY).build();
        noMatchMode.setMatchMode(null);
        assertFalse(noMatchMode.isActive());
    }

    @Test
    void supportedMatchModes() {
        LazyDataModel<Object> custom = new LazyDataModel<>() {
            @Override
            public int count(Map<String, FilterMeta> filterBy) {
                return 0;
            }

            @Override
            public List<Object> load(int first, int pageSize, Map<String, SortMeta> sortBy, Map<String, FilterMeta> filterBy) {
                return Collections.emptyList();
            }
        };
        EnumSet<MatchMode> withValue = EnumSet.complementOf(EnumSet.of(MatchMode.EMPTY, MatchMode.NOT_EMPTY));
        assertEquals(withValue, custom.getSupportedMatchModes());
        assertEquals(EnumSet.allOf(MatchMode.class), new DefaultLazyDataModel<>().getSupportedMatchModes());
        assertEquals(EnumSet.allOf(MatchMode.class), new JPALazyDataModel<>().getSupportedMatchModes());
    }
}
