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
package org.primefaces.integrationtests.treetable;

import org.primefaces.model.DefaultTreeNode;
import org.primefaces.model.TreeNode;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Node keys defined by the tag, the model is created again with {@link #reload()}.
 */
@Named
@ViewScoped
@Data
public class TreeTable015 implements Serializable {

    private static final long serialVersionUID = 1L;

    private List<Category> categories = new ArrayList<>();
    private TreeNode<Category> root;
    private List<TreeNode<Category>> selection;

    @PostConstruct
    public void init() {
        categories.add(new Category(20L, "B", new ArrayList<>(List.of(
                new Category(22L, "B2", new ArrayList<>()), new Category(21L, "B1", new ArrayList<>())))));
        categories.add(new Category(10L, "A", new ArrayList<>()));
        reload();
    }

    public void reload() {
        root = DefaultTreeNode.<Category>builder()
                .children(categories, Category::getChildren, (category, node) -> node.expanded(true))
                .build();
    }

    public void insert() {
        categories.add(0, new Category(30L, "C", new ArrayList<>()));
        categories.get(1).getChildren().add(0, new Category(23L, "B3", new ArrayList<>()));
        reload();
    }

    public String getSelectionText() {
        return selection == null ? "" : selection.stream().map(node -> node.getData().getName()).sorted().collect(Collectors.joining(","));
    }

    public String getNames() {
        List<String> names = new ArrayList<>();
        collect(categories, names);
        return names.stream().sorted().collect(Collectors.joining(","));
    }

    private static void collect(List<Category> categories, List<String> names) {
        for (Category category : categories) {
            names.add(category.getName());
            collect(category.getChildren(), names);
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Category implements Serializable {
        private static final long serialVersionUID = 1L;

        private Long id;
        private String name;
        private List<Category> children;
    }
}
