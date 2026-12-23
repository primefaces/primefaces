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
package org.primefaces.integrationtests.menu;

import org.primefaces.model.menu.DefaultMenuItem;
import org.primefaces.model.menu.DefaultMenuModel;
import org.primefaces.model.menu.DefaultSubMenu;
import org.primefaces.model.menu.MenuModel;

import java.io.Serializable;

import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

import lombok.Data;

@Named
@ViewScoped
@Data
public class Menu003 implements Serializable {

    private static final long serialVersionUID = 1L;

    private boolean admin;
    private String invoked = "none";
    private MenuModel model;

    @PostConstruct
    public void init() {
        model = new DefaultMenuModel();
        model.getElements().add(createItem("modelVisible", true));
        model.getElements().add(createItem("modelHidden", admin));
        model.getElements().add(DefaultSubMenu.builder()
                .id("modelHiddenSubmenu")
                .label("Hidden Submenu")
                .rendered(admin)
                .addElement(createItem("modelInHiddenSubmenu", true))
                .build());
        model.getElements().add(DefaultSubMenu.builder()
                .id("modelVisibleSubmenu")
                .label("Visible Submenu")
                .addElement(createItem("modelInVisibleSubmenu", true))
                .addElement(createItem("modelHiddenInVisibleSubmenu", admin))
                .build());
    }

    public void invoke(String id) {
        invoked = id;
    }

    private DefaultMenuItem createItem(String id, boolean rendered) {
        return DefaultMenuItem.builder()
                .id(id)
                .value(id)
                .command("#{menu003.invoke('" + id + "')}")
                .update("form:invoked")
                .rendered(rendered)
                .build();
    }
}
