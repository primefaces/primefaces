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
package org.primefaces.model.filter;

import org.primefaces.model.MatchMode;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmptyFilterConstraintTest {

    private final FilterConstraint empty = FilterConstraints.of(MatchMode.EMPTY);
    private final FilterConstraint notEmpty = FilterConstraints.of(MatchMode.NOT_EMPTY);

    @Test
    void emptyValues() {
        for (Object value : new Object[] {null, "", "  ", Collections.emptyList(), new String[0]}) {
            assertTrue(empty.isMatching(null, value, null, null), String.valueOf(value));
            assertFalse(notEmpty.isMatching(null, value, null, null), String.valueOf(value));
        }
    }

    @Test
    void nonEmptyValues() {
        for (Object value : new Object[] {"a", 0, false, List.of("a"), new String[] {"a"}}) {
            assertFalse(empty.isMatching(null, value, null, null), String.valueOf(value));
            assertTrue(notEmpty.isMatching(null, value, null, null), String.valueOf(value));
        }
    }

    @Test
    void filterValueIsIgnored() {
        assertTrue(empty.isMatching(null, null, "a", null));
        assertTrue(notEmpty.isMatching(null, "b", "a", null));
    }
}
