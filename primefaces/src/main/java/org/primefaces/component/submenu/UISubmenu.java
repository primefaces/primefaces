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
package org.primefaces.component.submenu;

import org.primefaces.cdk.api.FacesComponentInfo;
import org.primefaces.component.menu.AbstractMenu;
import org.primefaces.component.tieredmenu.TieredMenuRenderer;
import org.primefaces.model.menu.MenuElement;
import org.primefaces.util.ComponentUtils;

import java.util.List;
import java.util.stream.Collectors;

import jakarta.faces.component.FacesComponent;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;

@FacesComponent(value = UISubmenu.COMPONENT_TYPE, namespace = UISubmenu.COMPONENT_FAMILY)
@FacesComponentInfo(name = "submenu", description = "Submenu is nested in menu components and represents a sub menu items.")
public class UISubmenu extends UISubmenuBaseImpl {

    public static final String COMPONENT_TYPE = "org.primefaces.component.UISubmenu";

    @Override
    public void processDecodes(FacesContext context) {
        if (!isRendered() || isDisabled() && isDisabledSupported(context)) {
            return;
        }
        super.processDecodes(context);
    }

    /**
     * Only the tiered menus (e.g. Menubar, ContextMenu) disable a submenu, the items are still available in the other menus (e.g. Menu, MegaMenu).
     */
    private boolean isDisabledSupported(FacesContext context) {
        UIComponent parent = getParent();
        while (parent != null && !(parent instanceof AbstractMenu)) {
            parent = parent.getParent();
        }
        return parent != null
                && ComponentUtils.getUnwrappedRenderer(context, parent.getFamily(), parent.getRendererType()) instanceof TieredMenuRenderer;
    }

    @Override
    public List<MenuElement> getElements() {
        return getChildren().stream()
                    .filter(MenuElement.class::isInstance)
                    .map(MenuElement.class::cast)
                    .collect(Collectors.toList());
    }

    @Override
    public int getElementsCount() {
        return getChildCount();
    }
}