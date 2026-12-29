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

import org.primefaces.cdk.api.FacesComponentInfo;
import org.primefaces.component.overlaypanel.OverlayPanel;
import org.primefaces.model.menu.MenuElement;
import org.primefaces.model.menu.MenuModel;
import org.primefaces.util.ComponentUtils;
import org.primefaces.util.HTML;
import org.primefaces.util.LangUtils;

import java.util.List;
import java.util.stream.Collectors;

import jakarta.faces.application.ResourceDependency;
import jakarta.faces.component.FacesComponent;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.AbortProcessingException;
import jakarta.faces.event.FacesEvent;

@FacesComponent(value = SplitButton.COMPONENT_TYPE, namespace = SplitButton.COMPONENT_FAMILY)
@FacesComponentInfo(description = "SplitButton displays a default command and additional ones in an overlay.")
@ResourceDependency(library = "primefaces", name = "components.css")
@ResourceDependency(library = "primefaces", name = "jquery/jquery.js")
@ResourceDependency(library = "primefaces", name = "core.js")
@ResourceDependency(library = "primefaces", name = "components.js")
public class SplitButton extends SplitButtonBaseImpl {

    public static final String COMPONENT_TYPE = "org.primefaces.component.SplitButton";

    public static final String STYLE_CLASS = "p-splitbutton p-buttonset p-component";
    public static final String BUTTON_TEXT_ICON_LEFT_BUTTON_CLASS = "p-button p-component p-state-default p-button-text-icon-left";
    public static final String BUTTON_TEXT_ICON_RIGHT_BUTTON_CLASS = "p-button p-component p-state-default p-button-text-icon-right";
    public static final String MENU_ICON_BUTTON_CLASS = "p-splitbutton-menubutton p-button p-component p-state-default p-button-icon-only";
    public static final String MENU_ICON_CLASS = "p-button-icon-left p-icon p-icon-dropdown p-splitbutton-dropdown-icon p-c";
    public static final String FILTER_ICON_CLASS = "p-icon p-icon-search p-splitbutton-filter-icon";
    public static final String BUTTON_TEXT_ONLY_BUTTON_CLASS = "p-button p-component p-state-default p-button-text-only";
    public static final String BUTTON_ICON_ONLY_BUTTON_CLASS = "p-button p-component p-state-default p-button-icon-only";
    public static final String SPLITBUTTON_CONTAINER_CLASS = "p-menu p-splitbuttonmenu p-menu-dynamic p-component p-component-content";
    public static final String LIST_WRAPPER_CLASS = "p-splitbuttonmenu-list-wrapper";

    private String confirmationScript;

    public String resolveStyleClass() {
        return resolveStyleClass(getValue(), getIcon(), isDisabled());
    }

    public String resolveStyleClass(Object value, String icon, boolean disabled) {
        boolean iconBlank = LangUtils.isBlank(icon);
        boolean valueBlank = value == null;
        boolean modelBlank = getModel() == null;
        String styleClass = "";

        if (modelBlank && !ComponentUtils.shouldRenderChildren(this)) {
            if (!valueBlank && iconBlank) {
                styleClass = HTML.BUTTON_TEXT_ONLY_BUTTON_CLASS;
            }
            else if (!valueBlank) {
                styleClass = getIconPos().equals("left")
                             ? HTML.BUTTON_TEXT_ICON_LEFT_BUTTON_CLASS
                             : HTML.BUTTON_TEXT_ICON_RIGHT_BUTTON_CLASS;
            }
            else if (!iconBlank) {
                styleClass = HTML.BUTTON_ICON_ONLY_BUTTON_CLASS;
            }
        }
        else if (!valueBlank && iconBlank) {
            styleClass = BUTTON_TEXT_ONLY_BUTTON_CLASS;
        }
        else if (!valueBlank) {
            styleClass = getIconPos().equals("left") ? BUTTON_TEXT_ICON_LEFT_BUTTON_CLASS : BUTTON_TEXT_ICON_RIGHT_BUTTON_CLASS;
        }
        else if (!iconBlank) {
            styleClass = BUTTON_ICON_ONLY_BUTTON_CLASS;
        }

        if (disabled) {
            styleClass = styleClass + " p-state-disabled";
        }

        if ("small".equals(getSize())) {
            styleClass = styleClass + " p-button-sm";
        }
        else if ("large".equals(getSize())) {
            styleClass = styleClass + " p-button-lg";
        }

        return styleClass;
    }

    @Override
    public void processDecodes(FacesContext context) {
        if (!isRendered() || isDisabled()) {
            return;
        }
        super.processDecodes(context);
    }

    @Override
    public boolean isPartialSubmitSet() {
        return (getStateHelper().get(PropertyKeys.partialSubmit) != null) || (this.getValueExpression(PropertyKeys.partialSubmit) != null);
    }

    @Override
    public boolean isResetValuesSet() {
        return (getStateHelper().get(PropertyKeys.resetValues) != null) || (this.getValueExpression(PropertyKeys.resetValues) != null);
    }

    @Override
    public boolean isAjaxified() {
        return isAjax();
    }

    @Override
    public List<MenuElement> getElements() {
        MenuModel model = getModel();
        if (model != null) {
            return model.getElements();
        }
        else {
            return getChildren().stream()
                        .filter(MenuElement.class::isInstance)
                        .filter(UIComponent::isRendered)
                        .map(MenuElement.class::cast)
                        .collect(Collectors.toList());
        }
    }

    public int getElementsCount() {
        List<MenuElement> elements = getElements();

        return (elements == null) ? 0 : elements.size();
    }

    /**
     * Whether the button has its own value, icon or command. If not, the first menu item is used as default command.
     * Only checks if the attributes are set and not the current value, so it does not change at runtime.
     *
     * @return true if the button has its own value, icon or command or a custom overlay
     */
    public boolean hasOwnCommand() {
        return isAttributeSet(PropertyKeys.value, getValue())
                || isAttributeSet(PropertyKeys.icon, getIcon())
                || isAttributeSet(PropertyKeys.onclick, getOnclick())
                || getActionExpression() != null
                || getActionListeners().length > 0
                || getClientBehaviors().containsKey("click")
                || getCustomOverlay() != null;
    }

    private boolean isAttributeSet(PropertyKeys key, Object value) {
        return value != null || getValueExpression(key) != null;
    }

    public OverlayPanel getCustomOverlay() {
        return getChildren().stream()
                    .filter(OverlayPanel.class::isInstance)
                    .filter(UIComponent::isRendered)
                    .map(OverlayPanel.class::cast)
                    .findAny()
                    .orElse(null);
    }

    @Override
    public void broadcast(FacesEvent event) throws AbortProcessingException {
        broadcastMenuActionEvent(event, getFacesContext(), super::broadcast);
    }

    @Override
    public boolean requiresConfirmation() {
        return confirmationScript != null;
    }

    @Override
    public String getConfirmationScript() {
        return confirmationScript;
    }

    @Override
    public void setConfirmationScript(String confirmationScript) {
        this.confirmationScript = confirmationScript;
    }

    @Override
    public String getDefaultEventName() {
        return "click";
    }

    public boolean isDynamicLoadRequest(FacesContext context) {
        return context.getExternalContext().getRequestParameterMap().containsKey(getClientId(context) + "_dynamicload");
    }
}
