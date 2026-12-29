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
package org.primefaces.integrationtests.splitbutton;

import org.primefaces.model.menu.DefaultMenuItem;
import org.primefaces.model.menu.DefaultMenuModel;
import org.primefaces.model.menu.MenuModel;

import java.io.Serial;
import java.io.Serializable;

import jakarta.annotation.PostConstruct;
import jakarta.faces.event.ActionListener;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

import lombok.Data;

@Named
@ViewScoped
@Data
public class SplitButton002 implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    private String invoked = "none";
    private String nullValue;
    private MenuModel model;

    @PostConstruct
    public void init() {
        model = new DefaultMenuModel();
        model.getElements().add(createItem("modelHidden", false));
        model.getElements().add(createItem("modelFirst", true));
        model.getElements().add(createItem("modelSecond", true));
    }

    public ActionListener getListener() {
        return event -> invoked = "own";
    }

    public void invoke(String id) {
        invoked = id;
    }

    private DefaultMenuItem createItem(String id, boolean rendered) {
        return DefaultMenuItem.builder()
                .value(id)
                .command("#{splitButton002.invoke('" + id + "')}")
                .update("form:invoked")
                .rendered(rendered)
                .build();
    }
}
