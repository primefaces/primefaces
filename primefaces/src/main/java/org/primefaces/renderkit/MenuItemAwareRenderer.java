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
package org.primefaces.renderkit;

import org.primefaces.behavior.confirm.ConfirmBehavior;
import org.primefaces.component.api.AjaxSource;
import org.primefaces.component.api.ClientBehaviorRenderingMode;
import org.primefaces.component.api.DialogReturnAware;
import org.primefaces.component.api.MenuItemAware;
import org.primefaces.component.api.UIOutcomeTarget;
import org.primefaces.component.divider.Divider;
import org.primefaces.component.menu.Menu;
import org.primefaces.component.menuitem.UIMenuItem;
import org.primefaces.event.MenuActionEvent;
import org.primefaces.model.menu.BaseMenuModel;
import org.primefaces.model.menu.MenuElement;
import org.primefaces.model.menu.MenuGroup;
import org.primefaces.model.menu.MenuItem;
import org.primefaces.model.menu.Separator;
import org.primefaces.util.ComponentTraversalUtils;
import org.primefaces.util.Constants;
import org.primefaces.util.HTML;
import org.primefaces.util.LangUtils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

import jakarta.faces.component.UIComponent;
import jakarta.faces.component.UIForm;
import jakarta.faces.component.behavior.ClientBehavior;
import jakarta.faces.component.behavior.ClientBehaviorContext;
import jakarta.faces.component.behavior.ClientBehaviorHolder;
import jakarta.faces.context.FacesContext;
import jakarta.faces.context.ResponseWriter;
import jakarta.faces.event.PhaseId;

public class MenuItemAwareRenderer<T extends UIComponent> extends OutcomeTargetRenderer<T> {

    private static final Logger LOGGER = Logger.getLogger(MenuItemAwareRenderer.class.getName());

    @Override
    public void decode(FacesContext context, T component) {
        decodeDynamicMenuItem(context, component);
    }

    protected boolean isMenuItemLink(FacesContext context, UIComponent source, MenuItem menuitem) {
        return LangUtils.isNotBlank(menuitem.getUrl()) || LangUtils.isNotBlank(menuitem.getOutcome());
    }

    protected boolean isMenuItemSubmitting(FacesContext context, UIComponent source, MenuItem menuitem) {
        boolean submitting;

        // #1 first check for assigned server side callbacks
        submitting = menuitem.getFunction() != null || LangUtils.isNotBlank(menuitem.getCommand());
        if (!submitting && menuitem instanceof UIMenuItem item) {
            submitting = item.getActionExpression() != null
                    || item.getActionListeners().length > 0;
        }

        // 2# AJAX
        if (!submitting && menuitem.isAjax()) {
            submitting = menuitem.isResetValues()
                    || LangUtils.isNotBlank(menuitem.getUpdate())
                    || LangUtils.isNotBlank(menuitem.getProcess());
        }

        return submitting;
    }

    protected void encodeOnClick(FacesContext context, UIComponent source, MenuItem menuitem) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        setConfirmationScript(context, menuitem);

        //GET
        if (isMenuItemLink(context, source, menuitem)) {
            String targetURL = getTargetURL(context, (UIOutcomeTarget) menuitem);
            writer.writeAttribute("href", targetURL, null);

            if (menuitem.getTarget() != null) {
                writer.writeAttribute("target", menuitem.getTarget(), null);
            }
        }
        //POST
        else {
            writer.writeAttribute("href", "#", null);
        }

        String onclick = buildMenuItemOnclick(context, source, menuitem);
        if (onclick != null) {
            if (menuitem.requiresConfirmation()) {
                writer.writeAttribute("data-pfconfirmcommand", onclick, null);
                writer.writeAttribute("onclick", menuitem.getConfirmationScript(), "onclick");
            }
            else {
                writer.writeAttribute("onclick", onclick, null);
            }
        }

        encodeDialogBehaviors(context, menuitem);
    }

    /**
     * Builds the script which executes the command of the menu item, including its own <code>onclick</code>.
     *
     * @param context the FacesContext
     * @param source the menu component
     * @param menuitem the menu item
     * @return the script or <code>null</code> if there is nothing to execute
     */
    protected String buildMenuItemOnclick(FacesContext context, UIComponent source, MenuItem menuitem) {
        String onclick = menuitem.getOnclick();

        if (isMenuItemSubmitting(context, source, menuitem)) {
            String menuClientId = source.getClientId(context);
            UIForm form = ComponentTraversalUtils.closestForm(source);
            if (form == null) {
                LOGGER.log(Level.FINE, () -> "Menu '" + menuClientId
                            + "' should be inside a form or should reference a form via its form attribute."
                            + " We will try to find a fallback form on the client side.");
            }

            String command;
            if (menuitem.isDynamic()) {
                Map<String, List<String>> params = menuitem.getParams();
                if (params == null) {
                    params = new LinkedHashMap<>();
                }

                params.put(menuClientId + "_menuid", Collections.singletonList(menuitem.getId()));

                command = menuitem.isAjax()
                        ? buildAjaxRequest(context, source, (AjaxSource) menuitem, form, params)
                        : buildNonAjaxRequest(context, source, form, menuClientId, params, true);
            }
            else {
                command = menuitem.isAjax()
                        ? buildAjaxRequest(context, (UIComponent & AjaxSource) menuitem, form)
                        : buildNonAjaxRequest(context, ((UIComponent) menuitem), form, ((UIComponent) menuitem).getClientId(context), true);
            }

            if (isMenuItemLink(context, source, menuitem)) {
                // allow CTRL+CLICK link to open new tab
                command = "if(PF.metaKey(event)){return true};" + command;
            }
            onclick = (onclick == null) ? command : onclick + ";" + command;
        }

        return onclick;
    }

    protected void encodeDialogBehaviors(FacesContext context, MenuItem menuitem) throws IOException {
        ResponseWriter writer = context.getResponseWriter();

        if (menuitem instanceof DialogReturnAware) {
            List<ClientBehaviorContext.Parameter> behaviorParams = new ArrayList<>(1);
            behaviorParams.add(new ClientBehaviorContext.Parameter(Constants.CLIENT_BEHAVIOR_RENDERING_MODE, ClientBehaviorRenderingMode.UNOBTRUSIVE));
            String dialogReturnBehavior = getEventBehaviors(context, (ClientBehaviorHolder) menuitem, DialogReturnAware.EVENT_DIALOG_RETURN,
                    behaviorParams);
            if (dialogReturnBehavior != null) {
                writer.writeAttribute(DialogReturnAware.ATTRIBUTE_DIALOG_RETURN_SCRIPT, dialogReturnBehavior, null);
            }

            String dialogCloseBehavior = getEventBehaviors(context, (ClientBehaviorHolder) menuitem, DialogReturnAware.EVENT_DIALOG_CLOSE,
                    behaviorParams);
            if (dialogCloseBehavior != null) {
                writer.writeAttribute(DialogReturnAware.ATTRIBUTE_DIALOG_CLOSE_SCRIPT, dialogCloseBehavior, null);
            }
        }
    }

    protected void encodeSeparator(FacesContext context, Separator separator) throws IOException {
        encodeSeparator(context, separator, 0, true);
    }

    protected void encodeSeparator(FacesContext context, Separator separator, int level, boolean visible) throws IOException {
        if (!separator.isRendered()) {
            return;
        }

        ResponseWriter writer = context.getResponseWriter();
        String style = getStyleBuilder(context)
                .add(separator.getStyle())
                .add(!visible, "display", "none")
                .build();
        String styleClass;

        if (separator instanceof Divider divider) {
            String layout = divider.getLayout();
            String align = divider.getAlign();
            String type = divider.getType();
            boolean isHorizontal = "horizontal".equals(layout);
            boolean isVertical = "vertical".equals(layout);
            styleClass = getStyleClassBuilder(context)
                    .add(Divider.STYLE_CLASS)
                    .add(separator.getStyleClass())
                    .add(isHorizontal, Divider.HORIZONTAL_CLASS)
                    .add(isVertical, Divider.VERTICAL_CLASS)
                    .add("solid".equals(type), Divider.SOLID_CLASS)
                    .add("dashed".equals(type), Divider.DASHED_CLASS)
                    .add("dotted".equals(type), Divider.DOTTED_CLASS)
                    .add(isHorizontal && (align == null || "left".equals(align)), Divider.ALIGN_LEFT_CLASS)
                    .add(isHorizontal && "right".equals(align), Divider.ALIGN_RIGHT_CLASS)
                    .add((isHorizontal && "center".equals(align)) || (isVertical && (align == null || "center".equals(align))), Divider.ALIGN_CENTER_CLASS)
                    .add(isVertical && "top".equals(align), Divider.ALIGN_TOP_CLASS)
                    .add(isVertical && "bottom".equals(align), Divider.ALIGN_BOTTOM_CLASS)
                    .build();
        }

        else {
            styleClass = getStyleClassBuilder(context)
                    .add(Divider.STYLE_CLASS)
                    .add(Divider.HORIZONTAL_CLASS)
                    .add(Divider.SOLID_CLASS)
                    .add(separator.getStyleClass())
                    .build();
        }

        //title
        writer.startElement("li", null);
        writer.writeAttribute(HTML.ARIA_ROLE, HTML.ARIA_ROLE_SEPARATOR, null);
        writer.writeAttribute("class", styleClass, null);
        if (level > 0) {
            writer.writeAttribute(Menu.LEVEL_ATTRIBUTE, level, null);
        }
        if (LangUtils.isNotBlank(style)) {
            writer.writeAttribute("style", style, null);
        }

        writer.endElement("li");
    }

    protected void setConfirmationScript(FacesContext context, MenuItem item) {
        setConfirmationScript(context, item, item.getClientId());
    }

    protected void setConfirmationScript(FacesContext context, MenuItem item, String sourceId) {
        if (item instanceof ClientBehaviorHolder holder) {
            Map<String, List<ClientBehavior>> behaviors = holder.getClientBehaviors();
            List<ClientBehavior> clickBehaviors = (behaviors == null) ? null : behaviors.get("click");

            if (clickBehaviors != null && !clickBehaviors.isEmpty()) {
                for (int i = 0; i < clickBehaviors.size(); i++) {
                    ClientBehavior clientBehavior = clickBehaviors.get(i);
                    if (clientBehavior instanceof ConfirmBehavior) {
                        ClientBehaviorContext cbc = ClientBehaviorContext.createClientBehaviorContext(
                                context, (UIComponent) item, "click", sourceId, Collections.emptyList());
                        clientBehavior.getScript(cbc);
                        break;
                    }
                }
            }
        }
    }

    protected MenuItem findMenuItemById(List<MenuElement> elements, String id) {
        if (elements == null || elements.isEmpty()) {
            return null;
        }
        for (int i = 0; i < elements.size(); i++) {
            MenuElement element = elements.get(i);
            String menuId = element.getId();
            if (menuId != null) {
                menuId = menuId.split(Pattern.quote(BaseMenuModel.COORDINATES_SEPARATOR))[0];
            }
            if (Objects.equals(menuId, id)) {
                return (MenuItem) element;
            }
            if (element instanceof MenuGroup group) {
                MenuItem result = findMenuItemById(group.getElements(), id);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }

    protected MenuItem findMenuItemByCoordinates(List<MenuElement> elements, String coords) {
        if (elements == null || elements.isEmpty()) {
            return null;
        }

        String[] paths = coords.split(BaseMenuModel.ID_SEPARATOR);
        if (paths.length == 0) {
            return null;
        }

        int childIndex = Integer.parseInt(paths[0]);
        if (childIndex >= elements.size()) {
            return null;
        }

        MenuElement childElement = elements.get(childIndex);

        if (paths.length == 1) {
            return (MenuItem) childElement;
        }
        else {
            String relativeIndex = coords.substring(coords.indexOf(BaseMenuModel.ID_SEPARATOR) + 1);
            return findMenuItemByCoordinates(((MenuGroup) childElement).getElements(), relativeIndex);
        }
    }

    /**
     * Decode menu item not present in Faces tree but added using model attribute.
     * ID is in format UUID|COORDS.
     *
     * @param context the FacesContext
     * @param component the menu component
     * @return true if a menu item has been decoded, otherwise false
     */
    protected boolean decodeDynamicMenuItem(FacesContext context, UIComponent component) {
        String clientId = component.getClientId(context);
        Map<String, String> params = context.getExternalContext().getRequestParameterMap();

        String menuid = params.get(clientId + "_menuid");
        if (menuid == null) {
            return false;
        }

        // split the UUID|COORDINATES by |
        String[] ids = menuid.split(Pattern.quote(BaseMenuModel.COORDINATES_SEPARATOR));
        if (ids.length == 0) {
            return false;
        }
        String uuid = ids[0];
        String coordinates = ids.length == 2 ? ids[1] : null;

        List<MenuElement> elements = ((MenuItemAware) component).getElements();
        MenuItem menuitem = findMenuItemById(elements, uuid);
        if (menuitem == null && coordinates != null) {
            // #8867 fallback to old PF logic for RequestScoped
            menuitem = findMenuItemByCoordinates(elements, coordinates);
        }

        // skip removed/disabled/not rendered menu items
        if (menuitem != null && !menuitem.isDisabled() && isMenuItemRendered(elements, menuitem)) {
            MenuActionEvent event = new MenuActionEvent(component, menuitem);

            if (menuitem.isImmediate()) {
                event.setPhaseId(PhaseId.APPLY_REQUEST_VALUES);
            }
            else {
                event.setPhaseId(PhaseId.INVOKE_APPLICATION);
            }

            component.queueEvent(event);
        }

        return true;
    }

    protected boolean shouldBeRendered(FacesContext context, MenuItemAware abstractMenu) {
        return abstractMenu.getElements().stream().anyMatch(me -> shouldBeRendered(context, me));
    }

    protected boolean shouldBeRendered(FacesContext context, MenuElement menuElement) {
        if (menuElement instanceof MenuGroup group) {
            return group.getElements().stream().anyMatch(me -> shouldBeRendered(context, me));
        }
        else if (menuElement instanceof Separator) {
            return false;
        }
        else {
            try {
                if (menuElement instanceof UIComponent component) {
                    component.pushComponentToEL(context, component);
                }
                return menuElement.isRendered();
            }
            finally {
                if (menuElement instanceof UIComponent component) {
                    component.popComponentFromEL(context);
                }
            }
        }
    }

    /**
     * Checks if the menu item and all groups it is nested in are rendered and not disabled.
     * Faces never decodes components which are not rendered, the same must apply to menu items addressed by the "_menuid" parameter.
     *
     * @param elements the elements to search the menu item in
     * @param menuitem the menu item
     * @return true if the menu item and all its parents are rendered and not disabled
     */
    private boolean isMenuItemRendered(List<MenuElement> elements, MenuItem menuitem) {
        if (elements == null) {
            return false;
        }
        for (MenuElement element : elements) {
            if (isElementRendered(element) && !isGroupDisabled(element)
                    && (element == menuitem || element instanceof MenuGroup group && isMenuItemRendered(group.getElements(), menuitem))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks if the items of the group are not available because the group is disabled.
     *
     * @param element the menu element
     * @return true if the renderer supports disabled groups and the group is disabled
     */
    protected boolean isGroupDisabled(MenuElement element) {
        return false;
    }

    private boolean isElementRendered(MenuElement element) {
        if (element instanceof UIComponent component) {
            FacesContext context = FacesContext.getCurrentInstance();
            component.pushComponentToEL(context, component);
            try {
                return component.isRendered();
            }
            finally {
                component.popComponentFromEL(context);
            }
        }
        return element.isRendered();
    }
}
