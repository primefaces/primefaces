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
package org.primefaces.component.toggleswitch;

import org.primefaces.cdk.api.FacesRendererInfo;
import org.primefaces.renderkit.InputRenderer;
import org.primefaces.util.ComponentScriptBuilder;
import org.primefaces.util.ComponentUtils;
import org.primefaces.util.HTML;
import org.primefaces.util.LangUtils;

import java.io.IOException;

import jakarta.faces.context.FacesContext;
import jakarta.faces.context.ResponseWriter;
import jakarta.faces.render.FacesRenderer;

@FacesRenderer(rendererType = ToggleSwitch.DEFAULT_RENDERER, componentFamily = ToggleSwitch.COMPONENT_FAMILY)
@FacesRendererInfo
public class ToggleSwitchRenderer extends InputRenderer<ToggleSwitch> {

    @Override
    public void decode(FacesContext context, ToggleSwitch component) {
        if (!shouldDecode(component)) {
            return;
        }

        decodeBehaviors(context, component);

        String clientId = component.getClientId(context);
        String submittedValue = context.getExternalContext().getRequestParameterMap().get(clientId + "_input");
        boolean checked = isChecked(submittedValue);
        component.setSubmittedValue(checked);
    }

    @Override
    public void encodeEnd(FacesContext context, ToggleSwitch component) throws IOException {
        encodeMarkup(context, component);
        encodeScript(context, component);
    }

    protected void encodeMarkup(FacesContext context, ToggleSwitch component) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        String clientId = component.getClientId(context);
        boolean checked = Boolean.parseBoolean(ComponentUtils.getValueToRender(context, component));
        boolean disabled = component.isDisabled();
        String style = component.getStyle();
        String styleClass = getStyleClassBuilder(context)
                .add(ToggleSwitch.CONTAINER_CLASS)
                .add(component.getStyleClass())
                .add(checked, ToggleSwitch.CHECKED_CLASS)
                .add(disabled, "p-state-disabled")
                .add(component.isReadonly(), "p-state-readonly")
                .add(component.getOffIcon() != null, "p-toggleswitch-dual-icon")
                .build();

        writer.startElement("div", component);
        writer.writeAttribute("id", clientId, "id");
        writer.writeAttribute("class", styleClass, "styleClass");

        if (style != null) {
            writer.writeAttribute("style", style, "style");
        }

        encodeInput(context, component, clientId, checked);
        encodeSlider(context, component, checked);

        writer.endElement("div");
    }

    protected void encodeSlider(FacesContext context, ToggleSwitch component, boolean checked) throws IOException {
        ResponseWriter writer = context.getResponseWriter();

        String styleClass = getStyleClassBuilder(context)
                    .add(ToggleSwitch.SLIDER_CLASS)
                    .add(!component.isValid(), "p-state-error")
                    .build();

        writer.startElement("div", null);
        writer.writeAttribute("class", styleClass, null);

        writer.startElement("span", null);
        writer.writeAttribute("class", ToggleSwitch.HANDLER_CLASS, null);

        // on icon
        if (LangUtils.isNotEmpty(component.getOnIcon())) {
            writer.startElement("span", null);
            writer.writeAttribute("class", HTML.CUSTOM_ICON_CLASS + " " + component.getOnIcon(), null);
            writer.endElement("span");
        }

        // off icon
        if (LangUtils.isNotEmpty(component.getOffIcon())) {
            writer.startElement("span", null);
            writer.writeAttribute("class", HTML.CUSTOM_ICON_CLASS + " " + component.getOffIcon(), null);
            writer.endElement("span");
        }

        writer.endElement("span");

        writer.endElement("div");
    }

    protected void encodeInput(FacesContext context, ToggleSwitch component, String clientId, boolean checked) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        String inputId = clientId + "_input";
        String ariaLabel = component.getAriaLabel() != null ? component.getAriaLabel() : component.getLabel();

        writer.startElement("div", component);
        writer.writeAttribute("class", "p-hidden-accessible", null);

        writer.startElement("input", null);
        writer.writeAttribute("id", inputId, "id");
        writer.writeAttribute("name", inputId, null);
        writer.writeAttribute("type", "checkbox", null);
        writer.writeAttribute("autocomplete", "off", null);
        writer.writeAttribute(HTML.ARIA_LABEL, ariaLabel, null);

        if (checked && !component.isDisabled()) {
            writer.writeAttribute(HTML.ARIA_CHECKED, "true", null);
            writer.writeAttribute("checked", "checked", null);
        }

        renderValidationMetadata(context, component);
        renderAccessibilityAttributes(context, component);
        renderPassThruAttributes(context, component, HTML.TAB_INDEX);
        renderOnchange(context, component);
        renderDomEvents(context, component, HTML.BLUR_FOCUS_EVENTS);

        writer.endElement("input");

        writer.endElement("div");
    }

    protected void encodeScript(FacesContext context, ToggleSwitch component) throws IOException {
        ComponentScriptBuilder wb = getComponentScriptBuilder(context);
        wb.init("ToggleSwitch", component)
                .callback("confirmation", "function()", component.getConfirmationScript())
                .finish();
    }

    protected boolean isChecked(String value) {
        if (value == null) {
            return false;
        }
        return "on".equalsIgnoreCase(value) || "yes".equalsIgnoreCase(value) || "true".equalsIgnoreCase(value);
    }

    @Override
    public String getHighlighter() {
        return "toggleswitch";
    }
}

