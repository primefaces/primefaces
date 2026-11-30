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
package org.primefaces.component.tristatecheckbox;

import org.primefaces.cdk.api.FacesComponentInfo;

import jakarta.faces.application.ResourceDependency;
import jakarta.faces.component.FacesComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.ValueChangeEvent;

@FacesComponent(value = TriStateCheckbox.COMPONENT_TYPE, namespace = TriStateCheckbox.COMPONENT_FAMILY)
@FacesComponentInfo(description = "TriStateCheckbox is a checkbox with 3 states: true, false, and unselected.")
@ResourceDependency(library = "primefaces", name = "components.css")
@ResourceDependency(library = "primefaces", name = "jquery/jquery.js")
@ResourceDependency(library = "primefaces", name = "jquery/jquery-plugins.js")
@ResourceDependency(library = "primefaces", name = "core.js")
@ResourceDependency(library = "primefaces", name = "components.js")
public class TriStateCheckbox extends TriStateCheckboxBaseImpl {

    public static final String COMPONENT_TYPE = "org.primefaces.component.TriStateCheckbox";
    public static final String UI_ICON = "ui-icon ";

    /**
     * Submitted value marking the empty (null) state, to distinguish it from a request where the input was not decoded.
     */
    public static final String EMPTY_SUBMITTED_VALUE = "";

    @Override
    public void validate(FacesContext context) {
        if (isDisabled() || isReadonly()) {
            return;
        }

        Object submittedValue = getSubmittedValue();
        if (EMPTY_SUBMITTED_VALUE.equals(submittedValue)) {
            // explicitly submitted empty state -> set the model to null
            Boolean newValue = null;

            validateValue(context, newValue);

            Object previousValue = getValue();
            setValue(newValue);
            setSubmittedValue(null);
            if (compareValues(previousValue, newValue)) {
                queueEvent(new ValueChangeEvent(this, previousValue, newValue));
            }
            return;
        }

        // Boolean.TRUE / Boolean.FALSE -> default UIInput validation and model update
        // null -> input was not decoded (e.g. TreeTable expand/collapse) -> UIInput skips it and keeps the model value
        super.validate(context);
    }
}