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
package org.primefaces.component.outputpanel;

import org.primefaces.cdk.api.FacesBehaviorEvent;
import org.primefaces.cdk.api.FacesBehaviorEvents;
import org.primefaces.cdk.api.FacesComponentBase;
import org.primefaces.cdk.api.Facet;
import org.primefaces.cdk.api.Property;
import org.primefaces.component.api.PrimeClientComponent;
import org.primefaces.component.api.StyleAware;

import jakarta.faces.component.UIComponent;
import jakarta.faces.component.UIPanel;
import jakarta.faces.event.AjaxBehaviorEvent;

@FacesComponentBase
@FacesBehaviorEvents({
    @FacesBehaviorEvent(name = "load", event = AjaxBehaviorEvent.class, description = "Fires when the panel content is loaded.", defaultEvent = true)
})
public abstract class OutputPanelBase extends UIPanel implements PrimeClientComponent, StyleAware {

    public static final String COMPONENT_FAMILY = "org.primefaces.component";

    public static final String DEFAULT_RENDERER = "org.primefaces.component.OutputPanelRenderer";

    public OutputPanelBase() {
        setRendererType(DEFAULT_RENDERER);
    }

    @Override
    public String getFamily() {
        return COMPONENT_FAMILY;
    }

    @Facet(description = "Deprecated, use p:deferred instead. Facet to render when the panel is loading.", deprecated = true)
    public abstract UIComponent getLoadingFacet();

    @Property(defaultValue = "false", description = "Deprecated, use p:deferred instead. When true, panel content is loaded lazily.", deprecated = true)
    public abstract boolean isDeferred();

    @Property(defaultValue = "load", description = "Deprecated, use p:deferred instead."
            + " Mode of deferred loading, valid values are \"load\" and \"visible\".", deprecated = true,
            allowedValues = {"load", "visible"})
    public abstract String getDeferredMode();

    @Property(defaultValue = "block", description = "Layout of the panel, valid values are \"block\" and \"inline\".",
            allowedValues = {"block", "inline"})
    public abstract String getLayout();

    @Property(description = "Deprecated, use p:deferred instead. Whether the panel content is loaded.", deprecated = true)
    public abstract Boolean getLoaded();

}