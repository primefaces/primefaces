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
package org.primefaces.component.diagram;

import org.primefaces.cdk.api.FacesBehaviorEvent;
import org.primefaces.cdk.api.FacesBehaviorEvents;
import org.primefaces.cdk.api.FacesComponentBase;
import org.primefaces.cdk.api.Facet;
import org.primefaces.cdk.api.Property;
import org.primefaces.component.api.PrimeClientComponent;
import org.primefaces.component.api.PrimeUIData;
import org.primefaces.component.api.StyleAware;
import org.primefaces.event.diagram.ConnectEvent;
import org.primefaces.event.diagram.ConnectionChangeEvent;
import org.primefaces.event.diagram.DisconnectEvent;
import org.primefaces.event.diagram.PositionChangeEvent;

import jakarta.faces.component.UIComponent;

@FacesComponentBase
@FacesBehaviorEvents({
    @FacesBehaviorEvent(name = "connect", event = ConnectEvent.class, description = "Fires when elements are connected."),
    @FacesBehaviorEvent(name = "disconnect", event = DisconnectEvent.class, description = "Fires when elements are disconnected."),
    @FacesBehaviorEvent(name = "connectionChange", event = ConnectionChangeEvent.class, description = "Fires when a connection is changed."),
    @FacesBehaviorEvent(name = "positionChange", event = PositionChangeEvent.class, description = "Fires when an element position is changed.")
})
public abstract class DiagramBase extends PrimeUIData implements PrimeClientComponent, StyleAware {

    public static final String COMPONENT_FAMILY = "org.primefaces.component";

    public static final String DEFAULT_RENDERER = "org.primefaces.component.DiagramRenderer";

    public DiagramBase() {
        setRendererType(DEFAULT_RENDERER);
    }

    @Override
    public String getFamily() {
        return COMPONENT_FAMILY;
    }

    @Facet(description = "Allows customer rendering of HTML in the element.")
    public abstract UIComponent getElementFacet();

    @Override
    @Property(description = "Name of the iterator variable that references each element, only used by the element facet.")
    public String getVar() {
        return super.getVar();
    }

    @Override
    @Property(internal = true)
    public abstract String getRowIndexVar();

    @Override
    @Property(internal = true)
    public abstract int getFirst();

    @Override
    @Property(internal = true)
    public abstract boolean isLazy();

    @Override
    @Property(internal = true)
    public abstract int getRows();

    @Override
    @Property(internal = true)
    public abstract boolean isRowStatePreserved();
}
