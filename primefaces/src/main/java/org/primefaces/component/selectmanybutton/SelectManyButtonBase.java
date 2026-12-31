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
package org.primefaces.component.selectmanybutton;

import org.primefaces.cdk.api.FacesBehaviorEvent;
import org.primefaces.cdk.api.FacesBehaviorEvents;
import org.primefaces.cdk.api.FacesComponentBase;
import org.primefaces.cdk.api.Facet;
import org.primefaces.cdk.api.Property;
import org.primefaces.component.api.PrimeClientComponent;
import org.primefaces.component.api.PrimeSelect;
import org.primefaces.component.api.StyleAware;

import jakarta.faces.component.UIComponent;
import jakarta.faces.component.UISelectMany;
import jakarta.faces.event.AjaxBehaviorEvent;

@FacesComponentBase
@FacesBehaviorEvents({
    @FacesBehaviorEvent(name = "change", event = AjaxBehaviorEvent.class, description = "Fires when the value of the button changes.", defaultEvent = true)
})
public abstract class SelectManyButtonBase extends UISelectMany implements PrimeClientComponent, StyleAware, PrimeSelect {

    public static final String COMPONENT_FAMILY = "org.primefaces.component";

    public static final String DEFAULT_RENDERER = "org.primefaces.component.SelectManyButtonRenderer";

    public SelectManyButtonBase() {
        setRendererType(DEFAULT_RENDERER);
    }

    @Override
    public String getFamily() {
        return COMPONENT_FAMILY;
    }

    @Facet(description = "Custom content of the selectmanybutton.")
    public abstract UIComponent getCustomFacet();

    @Property(description = "Flag indicating whether the component should be disabled.",
            defaultValue = "false")
    public abstract boolean isDisabled();

    @Property(description = "User presentable name.")
    public abstract String getLabel();

    @Property(description = "Layout of the buttons, valid values are 'default', 'separated' (individual buttons with a gap) or 'custom'.",
            allowedValues = {"default", "separated", "custom"})
    public abstract String getLayout();

    @Property(description = "Client side callback to execute on state change.")
    public abstract String getOnchange();

    @Property(description = "Position of the element in the tabbing order.")
    public abstract String getTabindex();

    @Property(description = "Defines the size of the button, valid values are \"small\" and \"large\".",
            allowedValues = {"small", "large"})
    public abstract String getSize();
}