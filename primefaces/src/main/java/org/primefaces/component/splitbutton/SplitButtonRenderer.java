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
package org.primefaces.component.splitbutton;

import org.primefaces.cdk.api.FacesRendererInfo;
import org.primefaces.component.api.MenuItemAware;
import org.primefaces.component.api.UIOutcomeTarget;
import org.primefaces.component.menu.AbstractMenu;
import org.primefaces.component.menu.Menu;
import org.primefaces.component.menubutton.MenuButton;
import org.primefaces.component.overlaypanel.OverlayPanel;
import org.primefaces.expression.SearchExpressionUtils;
import org.primefaces.model.menu.MenuElement;
import org.primefaces.model.menu.MenuGroup;
import org.primefaces.model.menu.MenuItem;
import org.primefaces.model.menu.MenuModel;
import org.primefaces.model.menu.Separator;
import org.primefaces.model.menu.Submenu;
import org.primefaces.renderkit.MenuItemAwareRenderer;
import org.primefaces.util.ComponentScriptBuilder;
import org.primefaces.util.ComponentTraversalUtils;
import org.primefaces.util.EscapeUtils;
import org.primefaces.util.HTML;
import org.primefaces.util.LangUtils;
import org.primefaces.util.SharedStringBuilder;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import jakarta.faces.FacesException;
import jakarta.faces.component.UIComponent;
import jakarta.faces.component.UIForm;
import jakarta.faces.context.FacesContext;
import jakarta.faces.context.ResponseWriter;
import jakarta.faces.event.ActionEvent;
import jakarta.faces.render.FacesRenderer;

@FacesRenderer(rendererType = SplitButton.DEFAULT_RENDERER, componentFamily = SplitButton.COMPONENT_FAMILY)
@FacesRendererInfo
public class SplitButtonRenderer extends MenuItemAwareRenderer<SplitButton> {

    private static final String SB_BUILD_ONCLICK = SplitButtonRenderer.class.getName() + "#buildOnclick";

    @Override
    public void decode(FacesContext context, SplitButton component) {
        if (component.isDisabled()) {
            return;
        }

        boolean menuItemDecoded = decodeDynamicMenuItem(context, component);
        if (!menuItemDecoded) {
            String clientId = component.getClientId(context);
            Map<String, String> params = context.getExternalContext().getRequestParameterMap();
            String param = component.isAjax() ? clientId : clientId + "_button";
            if (params.containsKey(param)) {
                component.queueEvent(new ActionEvent(component));
            }
        }

        OverlayPanel customOverlay = component.getCustomOverlay();
        if (customOverlay != null) {
            customOverlay.getRenderer().decode(context, customOverlay);
        }
    }

    @Override
    public void encodeEnd(FacesContext context, SplitButton component) throws IOException {
        MenuModel model = component.getModel();
        if (model != null && component.getElementsCount() > 0) {
            model.generateUniqueIds();
        }

        if (component.isDynamic() && component.isDynamicLoadRequest(context)) {
            String menuId = component.getClientId(context) + "_menu";
            encodeMenu(context, component, menuId);
        }
        else {
            encodeMarkup(context, component);
            encodeScript(context, component);
        }
    }

    protected void encodeMarkup(FacesContext context, SplitButton component) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        String clientId = component.getClientId(context);
        String menuId = clientId + "_menu";
        String menuButtonId = clientId + "_menuButton";
        String buttonId = clientId + "_button";
        String styleClass = component.getStyleClass();
        styleClass = styleClass == null ? SplitButton.STYLE_CLASS : SplitButton.STYLE_CLASS + " " + styleClass;

        boolean hasOverlay = shouldBeRendered(context, component);

        writer.startElement("div", component);
        writer.writeAttribute("id", clientId, "id");
        writer.writeAttribute("class", styleClass, "id");
        if (component.getStyle() != null) {
            writer.writeAttribute("style", component.getStyle(), "id");
        }

        MenuItem defaultItem = findDefaultItem(component);
        boolean hasElements;
        if (component.hasOwnCommand()) {
            encodeDefaultButton(context, component, buttonId);
            hasElements = component.getElementsCount() > 0;
        }
        else {
            // without any item only the container is rendered, so it can still be updated
            if (defaultItem != null) {
                encodeDefaultItem(context, component, defaultItem, buttonId);
            }
            hasElements = hasOtherMenuItem(component.getElements(), defaultItem);
        }

        OverlayPanel customOverlay = component.getCustomOverlay();
        if (customOverlay != null || hasElements) {
            encodeMenuIcon(context, component, menuButtonId, menuId, hasOverlay);
            if (hasOverlay && !component.isDynamic()) {
                encodeMenu(context, component, menuId);
            }
        }

        writer.endElement("div");

        if (customOverlay != null) {
            customOverlay.setFor(clientId);
            customOverlay.getRenderer().encodeEnd(context, customOverlay);
        }
    }

    protected void encodeDefaultButton(FacesContext context, SplitButton component, String id) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        String icon = component.getIcon();
        String onclick = buildOnclick(context, component);

        // confirm dialog expects data-pfconfirmcommand attribute on div instead of button
        if (LangUtils.isNotEmpty(onclick)) {
            if (component.requiresConfirmation()) {
                writer.writeAttribute("data-pfconfirmcommand", onclick, null);
            }
        }

        writer.startElement("button", component);
        writer.writeAttribute("id", id, "id");
        writer.writeAttribute("name", id, "name");
        writer.writeAttribute("class", component.resolveStyleClass(), "styleClass");

        if (!onclick.isEmpty()) {
            if (component.requiresConfirmation()) {
                writer.writeAttribute("onclick", component.getConfirmationScript(), "onclick");
                // data-pfconfirmcommand is added to the div
            }
            else {
                writer.writeAttribute("onclick", onclick, "onclick");
            }
        }

        // GitHub #9381 ignore style as its applied to parent div
        List<String> attrs = new ArrayList<>(HTML.BUTTON_WITHOUT_CLICK_ATTRS);
        attrs.remove("style");
        renderPassThruAttributes(context, component, attrs);

        if (component.isDisabled()) {
            writer.writeAttribute("disabled", "disabled", "disabled");
        }

        encodeButtonIcon(context, component, icon);

        //text
        writer.startElement("span", null);
        writer.writeAttribute("class", HTML.BUTTON_TEXT_CLASS, null);

        renderButtonValue(writer, true, component.getValue(), component.getTitle(), component.getAriaLabel());

        writer.endElement("span");

        writer.endElement("button");
    }

    /**
     * Encodes the default button with the value and command of a menu item, see {@link SplitButton#hasOwnCommand()}.
     */
    protected void encodeDefaultItem(FacesContext context, SplitButton component, MenuItem menuitem, String id) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        boolean disabled = component.isDisabled() || menuitem.isDisabled();

        // the item is not part of the menu, "this" is the button
        setConfirmationScript(context, menuitem, "this");

        boolean isLink = isMenuItemLink(context, component, menuitem);
        boolean isSubmitting = isMenuItemSubmitting(context, component, menuitem);
        String onclick = buildMenuItemOnclick(context, component, menuitem);
        if (isLink && !isSubmitting) {
            String target = menuitem.getTarget() == null ? "_self" : menuitem.getTarget();
            String open = "window.open('" + EscapeUtils.forJavaScript(getTargetURL(context, (UIOutcomeTarget) menuitem))
                    + "','" + EscapeUtils.forJavaScript(target) + "')";
            onclick = onclick == null ? open : onclick + ";" + open;
        }

        // the native submit only knows the button and not the item, so it must never happen without the script of the item
        boolean isSubmit = isSubmitting && !isLink && !menuitem.isDisabled() && !menuitem.requiresConfirmation();

        writer.startElement("button", component);
        writer.writeAttribute("id", id, "id");
        writer.writeAttribute("name", id, "name");
        writer.writeAttribute("type", isSubmit ? "submit" : "button", null);
        writer.writeAttribute("class", component.resolveStyleClass(menuitem.getValue(), menuitem.getIcon(), disabled), "styleClass");
        if (menuitem.getTitle() != null) {
            writer.writeAttribute("title", menuitem.getTitle(), null);
        }
        if (menuitem.getAriaLabel() != null) {
            writer.writeAttribute(HTML.ARIA_LABEL, menuitem.getAriaLabel(), null);
        }

        // style is applied to the parent div, title and type depend on the item
        List<String> attrs = new ArrayList<>(HTML.BUTTON_WITHOUT_CLICK_ATTRS);
        attrs.removeAll(List.of("style", "title", "type"));
        renderPassThruAttributes(context, component, attrs);

        if (onclick != null && !menuitem.isDisabled()) {
            if (menuitem.requiresConfirmation()) {
                writer.writeAttribute("data-pfconfirmcommand", onclick, null);
                writer.writeAttribute("onclick", menuitem.getConfirmationScript(), "onclick");
            }
            else {
                writer.writeAttribute("onclick", onclick, "onclick");
            }
        }

        if (disabled) {
            writer.writeAttribute("disabled", "disabled", "disabled");
        }

        encodeButtonIcon(context, component, menuitem.getIcon());

        //text, has the ID of the item as it is the source of the AJAX request and looked up by the dialog framework
        writer.startElement("span", null);
        writer.writeAttribute("id", menuitem.getClientId(), null);
        writer.writeAttribute("class", HTML.BUTTON_TEXT_CLASS, null);
        encodeDialogBehaviors(context, menuitem);
        renderButtonValue(writer, true, menuitem.getValue(), menuitem.getTitle(), menuitem.getAriaLabel());
        writer.endElement("span");

        writer.endElement("button");
    }

    protected void encodeButtonIcon(FacesContext context, SplitButton component, String icon) throws IOException {
        if (!isValueBlank(icon)) {
            ResponseWriter writer = context.getResponseWriter();
            String defaultIconClass = component.getIconPos().equals("left") ? HTML.BUTTON_LEFT_ICON_CLASS : HTML.BUTTON_RIGHT_ICON_CLASS;

            writer.startElement("span", null);
            writer.writeAttribute("class", defaultIconClass + " " + icon, null);
            writer.endElement("span");
        }
    }

    /**
     * Finds the menu item which is used as default command.
     *
     * @param component the SplitButton
     * @return the menu item or <code>null</code> if the SplitButton has its own command or there is no item
     */
    protected MenuItem findDefaultItem(SplitButton component) {
        return component.hasOwnCommand() ? null : findFirstMenuItem(component.getElements());
    }

    private MenuItem findFirstMenuItem(List<MenuElement> elements) {
        if (elements == null) {
            return null;
        }
        for (MenuElement element : elements) {
            if (!element.isRendered()) {
                continue;
            }
            // items with custom content have no value and command which could be used for the button
            if (element instanceof MenuItem menuItem && !menuItem.shouldRenderChildren()) {
                return menuItem;
            }
            if (element instanceof MenuGroup group) {
                MenuItem menuItem = findFirstMenuItem(group.getElements());
                if (menuItem != null) {
                    return menuItem;
                }
            }
        }
        return null;
    }

    private boolean hasOtherMenuItem(List<MenuElement> elements, MenuItem defaultItem) {
        return elements != null && elements.stream()
                .filter(MenuElement::isRendered)
                .anyMatch(e -> e instanceof MenuGroup group
                        ? hasOtherMenuItem(group.getElements(), defaultItem)
                        : e instanceof MenuItem && e != defaultItem);
    }

    protected void encodeMenuIcon(FacesContext context, SplitButton component, String id, String menuId, boolean hasOverlay) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        String buttonClass = SplitButton.MENU_ICON_BUTTON_CLASS;
        if (component.isDisabled()) {
            buttonClass += " p-state-disabled";
        }
        if ("small".equals(component.getSize())) {
            buttonClass += " p-button-sm";
        }
        else if ("large".equals(component.getSize())) {
            buttonClass += " p-button-lg";
        }

        writer.startElement("button", component);
        writer.writeAttribute("id", id, null);
        writer.writeAttribute("name", id, null);
        writer.writeAttribute("type", "button", null);
        writer.writeAttribute("class", buttonClass, null);
        writer.writeAttribute(HTML.ARIA_HASPOPUP, hasOverlay ? "menu" : "false", null);
        writer.writeAttribute(HTML.ARIA_CONTROLS, menuId, null);
        writer.writeAttribute(HTML.ARIA_EXPANDED, "false", null);

        if (component.isDisabled()) {
            writer.writeAttribute("disabled", "disabled", "disabled");
        }

        //icon
        writer.startElement("span", null);
        writer.writeAttribute("class", SplitButton.MENU_ICON_CLASS, null);
        writer.endElement("span");

        //text
        writer.startElement("span", null);
        writer.writeAttribute("class", HTML.BUTTON_TEXT_CLASS, null);
        writer.writeText(getIconOnlyButtonText(component.getTitle(), component.getAriaLabel()), null);
        writer.endElement("span");

        writer.endElement("button");
    }

    protected void encodeScript(FacesContext context, SplitButton component) throws IOException {
        MenuItem defaultItem = findDefaultItem(component);
        ComponentScriptBuilder wb = getComponentScriptBuilder(context);
        wb.init("SplitButton", component)
            .attr("appendTo", SearchExpressionUtils.resolveOptionalClientIdForClientSide(context, component, component.getAppendTo()));

        if (component.isFilter()) {
            wb.attr("filter", true)
                    .attr("filterMatchMode", component.getFilterMatchMode(), null)
                    .nativeAttr("filterFunction", component.getFilterFunction(), null)
                    .attr("filterNormalize", component.isFilterNormalize(), false)
                    .attr("filterInputAutoFocus", component.isFilterInputAutoFocus(), true);
        }

        wb.attr("disableOnAjax", component.isDisableOnAjax(), true)
            .attr("disabledAttr", component.isDisabled(), false)
            .attr("dynamic", component.isDynamic(), false)
            .attr("defaultItemDisabled", defaultItem != null && defaultItem.isDisabled(), false)
            .finish();
    }

    protected String buildOnclick(FacesContext context, SplitButton component) throws IOException {
        StringBuilder onclick = SharedStringBuilder.get(context, SB_BUILD_ONCLICK);
        if (component.getOnclick() != null) {
            onclick.append(component.getOnclick()).append(";");
        }

        if (component.isAjax()) {
            onclick.append(buildAjaxRequest(context, component));
        }
        else {
            UIForm form = ComponentTraversalUtils.closestForm(component);
            if (form == null) {
                throw new FacesException("SplitButton : \"" + component.getClientId(context) + "\" must be inside a form element");
            }

            onclick.append(buildNonAjaxRequest(context, component, form, null, false));
        }

        String onclickBehaviors = getEventBehaviors(context, component, "click", null);
        if (onclickBehaviors != null) {
            onclick.append(onclickBehaviors).append(";");
        }

        return onclick.toString();
    }

    protected void encodeMenu(FacesContext context, SplitButton component, String menuId) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        String menuStyleClass = component.getMenuClass();
        menuStyleClass = (menuStyleClass == null) ? SplitButton.SPLITBUTTON_CONTAINER_CLASS : SplitButton.SPLITBUTTON_CONTAINER_CLASS + " " + menuStyleClass;

        writer.startElement("div", null);
        writer.writeAttribute("id", menuId, null);
        writer.writeAttribute("class", menuStyleClass, "styleClass");
        writer.writeAttribute(HTML.ARIA_LABELLEDBY, component.getClientId(context), null);
        writer.writeAttribute("tabindex", "-1", null);

        if (component.isFilter()) {
            encodeFilter(context, component);
        }

        writer.startElement("div", null);
        writer.writeAttribute("class", SplitButton.LIST_WRAPPER_CLASS, "styleClass");

        writer.startElement("ul", null);
        writer.writeAttribute("class", MenuButton.LIST_CLASS, "styleClass");
        writer.writeAttribute(HTML.ARIA_ROLE, HTML.ARIA_ROLE_MENU, null);

        encodeElements(context, component, component.getElements(), false);

        writer.endElement("ul");
        writer.endElement("div");

        writer.endElement("div");
    }

    protected void encodeElements(FacesContext context, SplitButton component, List<MenuElement> elements, boolean isSubmenu)
            throws IOException {

        ResponseWriter writer = context.getResponseWriter();
        MenuItem defaultItem = findDefaultItem(component);
        // without the default item the list could start with a separator
        boolean skipSeparator = defaultItem != null && (!isSubmenu || elements.contains(defaultItem));

        for (MenuElement element : elements) {
            if (skipSeparator) {
                if (element instanceof Separator) {
                    continue;
                }
                skipSeparator = !hasOtherMenuItem(List.of(element), defaultItem);
            }

            if (element instanceof MenuItem menuItem) {
                if (menuItem.isRendered() && menuItem != defaultItem) {
                    String containerStyle = menuItem.getContainerStyle();
                    String containerStyleClass = menuItem.getContainerClass();
                    containerStyleClass = (containerStyleClass == null) ? Menu.MENUITEM_CLASS : Menu.MENUITEM_CLASS + " " + containerStyleClass;

                    if (isSubmenu) {
                        containerStyleClass = containerStyleClass + " " + Menu.SUBMENU_CHILD_CLASS;
                    }

                    writer.startElement("li", null);
                    writer.writeAttribute("class", containerStyleClass, null);
                    writer.writeAttribute(HTML.ARIA_ROLE, HTML.ARIA_ROLE_NONE, null);
                    if (containerStyle != null) {
                        writer.writeAttribute("style", containerStyle, null);
                    }
                    encodeMenuItem(context, component, menuItem);
                    writer.endElement("li");
                }
            }
            else if (element instanceof Submenu submenu) {
                encodeSubmenu(context, component, submenu);
            }
            else if (element instanceof Separator separator) {
                encodeSeparator(context, separator);
            }
        }
    }

    protected void encodeMenuItem(FacesContext context, SplitButton component, MenuItem menuitem) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        String icon = menuitem.getIcon();
        String title = menuitem.getTitle();

        if (menuitem.shouldRenderChildren()) {
            renderChildren(context, (UIComponent) menuitem);
        }
        else {
            boolean disabled = menuitem.isDisabled();

            writer.startElement("a", null);
            writer.writeAttribute("id", menuitem.getClientId(), null);
            writer.writeAttribute("tabindex", "-1", null);
            writer.writeAttribute(HTML.ARIA_ROLE, HTML.ARIA_ROLE_MENUITEM, null);
            if (title != null) {
                writer.writeAttribute("title", title, null);
            }

            String styleClass = menuitem.getStyleClass();
            styleClass = styleClass == null ? AbstractMenu.MENUITEM_LINK_CLASS : AbstractMenu.MENUITEM_LINK_CLASS + " " + styleClass;
            styleClass = disabled ? styleClass + " p-state-disabled" : styleClass;

            writer.writeAttribute("class", styleClass, null);

            if (menuitem.getStyle() != null) {
                writer.writeAttribute("style", menuitem.getStyle(), null);
            }

            if (disabled) {
                writer.writeAttribute("href", "#", null);
                writer.writeAttribute("onclick", "return false;", null);
            }
            else {
                encodeOnClick(context, component, menuitem);
            }

            if (icon != null) {
                writer.startElement("span", null);
                writer.writeAttribute("class", AbstractMenu.MENUITEM_ICON_CLASS + " " + icon, null);
                writer.writeAttribute(HTML.ARIA_HIDDEN, "true", null);
                writer.endElement("span");
            }

            if (menuitem.getValue() != null) {
                writer.startElement("span", null);
                writer.writeAttribute("class", AbstractMenu.MENUITEM_TEXT_CLASS, null);
                writer.writeText(menuitem.getValue(), "value");
                writer.endElement("span");
            }

            writer.endElement("a");
        }
    }

    protected void encodeSubmenu(FacesContext context, SplitButton component, Submenu submenu) throws IOException {
        if (!submenu.isRendered()) {
            return;
        }

        // the default item was the only one of this submenu
        MenuItem defaultItem = findDefaultItem(component);
        if (defaultItem != null && !hasOtherMenuItem(submenu.getElements(), defaultItem)) {
            return;
        }

        ResponseWriter writer = context.getResponseWriter();
        String label = submenu.getLabel();
        String style = submenu.getStyle();
        String styleClass = submenu.getStyleClass();
        styleClass = styleClass == null ? Menu.SUBMENU_TITLE_CLASS : Menu.SUBMENU_TITLE_CLASS + " " + styleClass;

        writer.startElement("li", null);
        writer.writeAttribute("class", styleClass, null);
        if (style != null) {
            writer.writeAttribute("style", style, null);
        }

        writer.startElement("h3", null);

        if (label != null) {
            writer.writeText(label, "value");
        }

        writer.endElement("h3");

        writer.endElement("li");

        encodeElements(context, component, submenu.getElements(), true);
    }

    protected void encodeFilter(FacesContext context, SplitButton component) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        String id = component.getClientId(context) + "_filter";

        writer.startElement("div", null);
        writer.writeAttribute("class", "p-splitbuttonmenu-filter-container", null);

        writer.startElement("input", null);
        writer.writeAttribute("class", "p-splitbuttonmenu-filter p-inputfield p-inputtext p-component p-state-default", null);
        writer.writeAttribute("id", id, null);
        writer.writeAttribute("name", id, null);
        writer.writeAttribute("type", "text", null);
        writer.writeAttribute("autocomplete", "off", null);

        if (component.getFilterPlaceholder() != null) {
            writer.writeAttribute("placeholder", component.getFilterPlaceholder(), null);
        }

        writer.startElement("span", null);
        writer.writeAttribute("class", SplitButton.FILTER_ICON_CLASS, id);
        writer.endElement("span");

        writer.endElement("input");

        writer.endElement("div");
    }

    @Override
    public void encodeChildren(FacesContext facesContext, SplitButton component) throws IOException {
        //Do nothing
    }

    @Override
    public boolean getRendersChildren() {
        return true;
    }

    @Override
    protected boolean shouldBeRendered(FacesContext context, MenuItemAware container) {
        SplitButton button = (SplitButton) container;
        boolean  rendered = button.getCustomOverlay() != null;
        rendered = rendered || super.shouldBeRendered(context, button);
        return rendered;
    }
}
