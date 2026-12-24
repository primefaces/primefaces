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
package org.primefaces.component.notificationbar;

import org.primefaces.cdk.api.FacesComponentBase;
import org.primefaces.cdk.api.Property;
import org.primefaces.component.api.PrimeClientComponent;
import org.primefaces.component.api.StyleAware;

import jakarta.faces.component.UIComponentBase;

@FacesComponentBase
public abstract class NotificationBarBase extends UIComponentBase implements PrimeClientComponent, StyleAware {

    public static final String COMPONENT_FAMILY = "org.primefaces.component";

    public static final String DEFAULT_RENDERER = "org.primefaces.component.NotificationBarRenderer";

    public NotificationBarBase() {
        setRendererType(DEFAULT_RENDERER);
    }

    @Override
    public String getFamily() {
        return COMPONENT_FAMILY;
    }

    @Property(defaultValue = "top", description = "Position of the notification bar, valid values are \"top\" and \"bottom\".",
            allowedValues = {"top", "bottom"})
    public abstract String getPosition();

    @Property(defaultValue = "fade", description = "Effect to use when showing/hiding the notification bar, valid values are \"fade\", \"slide\" and \"none\".",
            allowedValues = {"fade", "slide", "none"})
    public abstract String getEffect();

    @Property(defaultValue = "normal", description = "Speed of the effect, valid values are \"slow\", \"normal\" and \"fast\".",
            allowedValues = {"slow", "normal", "fast"})
    public abstract String getEffectSpeed();

    @Property(defaultValue = "false", description = "Displays the notification bar automatically on page load.")
    public abstract boolean isAutoDisplay();
}