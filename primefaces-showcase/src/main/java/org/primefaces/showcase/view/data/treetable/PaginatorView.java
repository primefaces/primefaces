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
package org.primefaces.showcase.view.data.treetable;

import org.primefaces.model.DefaultTreeNode;
import org.primefaces.model.TreeNode;
import org.primefaces.showcase.domain.Document;

import java.io.Serializable;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

@Named("ttPaginatorView")
@ViewScoped
public class PaginatorView implements Serializable {

    private TreeNode<Document> root;

    @PostConstruct
    public void init() {
        root = new DefaultTreeNode<>();

        for (int i = 0; i < 50; i++) {
            TreeNode<Document> node = new DefaultTreeNode<>(
                    new Document("Node " + i, String.valueOf((int) (ThreadLocalRandom.current().nextDouble() * 1000)), "Document"), root);

            for (int j = 0; j < 5; j++) {
                new DefaultTreeNode<>(
                        new Document("Node " + i + "." + j, String.valueOf((int) (ThreadLocalRandom.current().nextDouble() * 1000)), "Document"), node);
            }
        }
    }

    public TreeNode<Document> getRoot() {
        return root;
    }

    /**
     * Simulates the latency of a real datasource, so the loading bar of the table is visible.
     */
    public void onPage() throws InterruptedException {
        TimeUnit.MILLISECONDS.sleep(1500);
    }
}
