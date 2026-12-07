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
package org.primefaces.component.contextmenu;

import org.primefaces.cdk.api.FacesComponentBase;
import org.primefaces.cdk.api.Facet;
import org.primefaces.cdk.api.Property;
import org.primefaces.component.api.PrimeClientComponent;
import org.primefaces.component.api.StyleAware;
import org.primefaces.component.api.TouchAware;
import org.primefaces.component.menu.AbstractMenu;

import jakarta.faces.component.UIComponent;

@FacesComponentBase
public abstract class ContextMenuBase extends AbstractMenu implements PrimeClientComponent, TouchAware, StyleAware {

    public static final String COMPONENT_FAMILY = "org.primefaces.component";

    public static final String DEFAULT_RENDERER = "org.primefaces.component.ContextMenuRenderer";

    public ContextMenuBase() {
        setRendererType(DEFAULT_RENDERER);
    }

    @Override
    public String getFamily() {
        return COMPONENT_FAMILY;
    }

    @Facet(description = "Allows custom HTML in the start of the menu.")
    public abstract UIComponent getStartFacet();

    @Facet(description = "Allows custom HTML in the end of the menu.")
    public abstract UIComponent getEndFacet();

    @Facet(description = "Allows custom HTML in the options of the menu.")
    public abstract UIComponent getOptionsFacet();

    @Property(description = "Id of the component to attach to")
    public abstract String getFor();

    @Override
    @Property(description = "Menu model instance to create menu programmatically.")
    public abstract org.primefaces.model.menu.MenuModel getModel();

    @Property(defaultValue = "false", description = "If true, prevents menu from being shown")
    public abstract boolean isDisabled();

    @Property(description = "Specific type of tree nodes to attach to.")
    public abstract String getNodeType();

    @Property(description = "Event to bind contextMenu display, default is contextmenu aka right click.")
    public abstract String getEvent();

    @Property(description = "Client side callback to execute before showing.")
    public abstract String getBeforeShow();

    @Property(defaultValue = "multiple", description = "Defines the selection behavior, e.g., \"single\" or \"multiple\".")
    public abstract String getSelectionMode();

    @Property(description = "Selector to filter the elements to attach the menu.")
    public abstract String getTargetFilter();

    @Property(defaultValue = "@(body)", description = "Search expression for the element to which the menu overlay is appended.")
    public abstract String getAppendTo();
}