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
package org.primefaces.component.menu;

import org.primefaces.cdk.api.FacesComponentInfo;

import jakarta.faces.application.ResourceDependency;
import jakarta.faces.component.FacesComponent;

@FacesComponent(value = Menu.COMPONENT_TYPE, namespace = Menu.COMPONENT_FAMILY)
@FacesComponentInfo(description = "Menu is a navigation component with submenus and menuitems.")
@ResourceDependency(library = "primefaces", name = "components.css")
@ResourceDependency(library = "primefaces", name = "jquery/jquery.js")
@ResourceDependency(library = "primefaces", name = "core.js")
@ResourceDependency(library = "primefaces", name = "components.js")
public class Menu extends MenuBaseImpl {

    public static final String COMPONENT_TYPE = "org.primefaces.component.Menu";

    public static final String STATIC_CONTAINER_CLASS = "p-menu p-component p-component-content";
    public static final String DYNAMIC_CONTAINER_CLASS = "p-menu p-menu-dynamic p-component p-component-content";
    public static final String CONTAINER_MAXHEIGHT_CLASS = "p-menu-dynamic-maxheight";
    public static final String SUBMENU_TITLE_CLASS = "p-component-header";
    public static final String SUBMENU_HEADER_TOGGLE_ICON_CLASS = "p-icon p-menu-toggle-icon";
    public static final String TOGGLEABLE_MENU_CLASS = "p-menu-toggleable";
    public static final String SUBMENU_CHILD_CLASS = "p-submenu-child";
    public static final String LEVEL_ATTRIBUTE = "data-level";
}