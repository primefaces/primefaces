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
package org.primefaces.integrationtests.datatable;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * GitHub #9990: every asset keeps its own filter value, bound via {@code filterValue}.
 */
@Named
@ViewScoped
@Data
public class DataTable068 implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    private List<Asset> assets = List.of(
            new Asset("Asset 1", List.of("Java", "Kotlin", "Python", "Ruby"), null),
            new Asset("Asset 2", List.of("Go", "Rust", "Scala", "Swift"), "Rust"));
    private Asset current = assets.get(0);

    public void select(int index) {
        current = assets.get(index);
    }

    @Data
    @AllArgsConstructor
    public static class Asset implements Serializable {

        @Serial private static final long serialVersionUID = 1L;

        private String name;
        private List<String> languages;
        private String filter;
    }
}
