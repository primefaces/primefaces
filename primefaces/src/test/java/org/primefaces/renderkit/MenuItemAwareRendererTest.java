/*
 * The MIT License
 *
 * Copyright (c) 2009-2025 PrimeTek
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
package org.primefaces.renderkit;

import org.primefaces.component.menu.Menu;
import org.primefaces.component.menuitem.UIMenuItem;
import org.primefaces.component.submenu.UISubmenu;
import org.primefaces.event.MenuActionEvent;
import org.primefaces.mock.ExternalContextMock;
import org.primefaces.mock.FacesContextMock;
import org.primefaces.model.menu.DefaultMenuItem;
import org.primefaces.model.menu.DefaultMenuModel;
import org.primefaces.model.menu.DefaultSubMenu;
import org.primefaces.model.menu.MenuItem;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import javax.faces.context.ExternalContext;
import javax.faces.context.FacesContext;
import javax.faces.event.FacesEvent;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class MenuItemAwareRendererTest extends MenuItemAwareRenderer {

    @Test
    public void testIsMenuItemSubmitting() {
        DefaultMenuItem item = null;

        item = new DefaultMenuItem();
        item.setOncomplete("test");
        Assertions.assertFalse(isMenuItemSubmitting(null, null, item));

        item = new DefaultMenuItem();
        item.setCommand("#{test.test()}");
        Assertions.assertTrue(isMenuItemSubmitting(null, null, item));

        item = new DefaultMenuItem();
        item.setFunction((menuitem) -> {
            return "test";
        });
        Assertions.assertTrue(isMenuItemSubmitting(null, null, item));

        item = new DefaultMenuItem();
        item.setUpdate("test");
        Assertions.assertTrue(isMenuItemSubmitting(null, null, item));

        item = new DefaultMenuItem();
        item.setProcess("test");
        Assertions.assertTrue(isMenuItemSubmitting(null, null, item));

        item = new DefaultMenuItem();
        item.setProcess("test");
        item.setAjax(false);
        Assertions.assertFalse(isMenuItemSubmitting(null, null, item));

        item = new DefaultMenuItem();
        item.setResetValues(true);
        item.setAjax(false);
        Assertions.assertFalse(isMenuItemSubmitting(null, null, item));
    }

    @Test
    void decodeModelSkipsNotRenderedAndDisabledItems() {
        DefaultMenuItem visible = createModelItem(true);
        DefaultMenuItem hidden = createModelItem(false);
        DefaultMenuItem disabled = createModelItem(true);
        disabled.setDisabled(true);
        DefaultMenuItem hiddenSubmenuItem = createModelItem(true);
        DefaultSubMenu hiddenSubmenu = new DefaultSubMenu();
        hiddenSubmenu.setRendered(false);
        hiddenSubmenu.getElements().add(hiddenSubmenuItem);
        DefaultMenuItem visibleSubmenuItem = createModelItem(true);
        DefaultMenuItem hiddenInVisibleSubmenu = createModelItem(false);
        DefaultSubMenu visibleSubmenu = new DefaultSubMenu();
        visibleSubmenu.getElements().add(visibleSubmenuItem);
        visibleSubmenu.getElements().add(hiddenInVisibleSubmenu);

        DefaultMenuModel model = new DefaultMenuModel();
        model.getElements().add(visible);
        model.getElements().add(hidden);
        model.getElements().add(disabled);
        model.getElements().add(hiddenSubmenu);
        model.getElements().add(visibleSubmenu);
        model.generateUniqueIds();
        TestMenu menu = new TestMenu();
        menu.setModel(model);

        Assertions.assertSame(visible, decodeMenuItem(menu, visible.getId()));
        Assertions.assertSame(visible, decodeMenuItem(menu, "unknown|0"));
        Assertions.assertNull(decodeMenuItem(menu, hidden.getId()));
        Assertions.assertNull(decodeMenuItem(menu, "unknown|1"));
        Assertions.assertNull(decodeMenuItem(menu, disabled.getId()));
        Assertions.assertNull(decodeMenuItem(menu, "unknown|2"));
        Assertions.assertNull(decodeMenuItem(menu, hiddenSubmenuItem.getId()));
        Assertions.assertNull(decodeMenuItem(menu, "unknown|3_0"));
        Assertions.assertSame(visibleSubmenuItem, decodeMenuItem(menu, visibleSubmenuItem.getId()));
        Assertions.assertSame(visibleSubmenuItem, decodeMenuItem(menu, "unknown|4_0"));
        Assertions.assertNull(decodeMenuItem(menu, hiddenInVisibleSubmenu.getId()));
        Assertions.assertNull(decodeMenuItem(menu, "unknown|4_1"));
    }

    @Test
    void decodeChildrenSkipsNotRenderedAndDisabledItems() {
        UIMenuItem visible = createChildItem("visible", true);
        UIMenuItem hidden = createChildItem("hidden", false);
        UIMenuItem disabled = createChildItem("disabled", true);
        disabled.setDisabled(true);
        UIMenuItem hiddenSubmenuItem = createChildItem("hiddenSubmenuItem", true);
        UISubmenu hiddenSubmenu = new UISubmenu();
        hiddenSubmenu.setRendered(false);
        hiddenSubmenu.getChildren().add(hiddenSubmenuItem);
        UIMenuItem visibleSubmenuItem = createChildItem("visibleSubmenuItem", true);
        UIMenuItem hiddenInVisibleSubmenu = createChildItem("hiddenInVisibleSubmenu", false);
        UISubmenu visibleSubmenu = new UISubmenu();
        visibleSubmenu.getChildren().add(visibleSubmenuItem);
        visibleSubmenu.getChildren().add(hiddenInVisibleSubmenu);

        TestMenu menu = new TestMenu();
        menu.getChildren().add(visible);
        menu.getChildren().add(hidden);
        menu.getChildren().add(disabled);
        menu.getChildren().add(hiddenSubmenu);
        menu.getChildren().add(visibleSubmenu);

        Assertions.assertSame(visible, decodeMenuItem(menu, "visible"));
        Assertions.assertSame(visible, decodeMenuItem(menu, "unknown|0"));
        Assertions.assertNull(decodeMenuItem(menu, "hidden"));
        Assertions.assertNull(decodeMenuItem(menu, "unknown|1"));
        Assertions.assertNull(decodeMenuItem(menu, "disabled"));
        Assertions.assertNull(decodeMenuItem(menu, "unknown|2"));
        Assertions.assertNull(decodeMenuItem(menu, "hiddenSubmenuItem"));
        Assertions.assertNull(decodeMenuItem(menu, "unknown|3_0"));
        Assertions.assertSame(visibleSubmenuItem, decodeMenuItem(menu, "visibleSubmenuItem"));
        Assertions.assertSame(visibleSubmenuItem, decodeMenuItem(menu, "unknown|4_0"));
        Assertions.assertNull(decodeMenuItem(menu, "hiddenInVisibleSubmenu"));
        Assertions.assertNull(decodeMenuItem(menu, "unknown|4_1"));
    }

    private DefaultMenuItem createModelItem(boolean rendered) {
        DefaultMenuItem item = new DefaultMenuItem();
        item.setRendered(rendered);
        return item;
    }

    private UIMenuItem createChildItem(String id, boolean rendered) {
        UIMenuItem item = new UIMenuItem();
        item.setId(id);
        item.setRendered(rendered);
        return item;
    }

    private MenuItem decodeMenuItem(TestMenu menu, String menuid) {
        ExternalContext externalContext = new ExternalContextMock() {
            @Override
            public Map<String, String> getRequestParameterMap() {
                return Collections.singletonMap("menu_menuid", menuid);
            }
        };
        FacesContext context = new FacesContextMock() {
            @Override
            public ExternalContext getExternalContext() {
                return externalContext;
            }
        };

        menu.event.set(null);
        decode(context, menu);
        FacesEvent event = menu.event.get();
        return event == null ? null : ((MenuActionEvent) event).getMenuItem();
    }

    private static class TestMenu extends Menu {

        private final AtomicReference<FacesEvent> event = new AtomicReference<>();

        @Override
        public String getClientId(FacesContext context) {
            return "menu";
        }

        @Override
        public void queueEvent(FacesEvent event) {
            this.event.set(event);
        }
    }
}
