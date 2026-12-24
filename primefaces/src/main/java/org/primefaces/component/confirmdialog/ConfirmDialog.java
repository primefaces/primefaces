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
package org.primefaces.component.confirmdialog;

import org.primefaces.cdk.api.FacesComponentInfo;

import jakarta.faces.application.ResourceDependency;
import jakarta.faces.component.FacesComponent;

@FacesComponent(value = ConfirmDialog.COMPONENT_TYPE, namespace = ConfirmDialog.COMPONENT_FAMILY)
@FacesComponentInfo(description = "ConfirmDialog is a dialog component used to display confirmation messages.")
@ResourceDependency(library = "primefaces", name = "components.css")
@ResourceDependency(library = "primefaces", name = "jquery/jquery.js")
@ResourceDependency(library = "primefaces", name = "core.js")
@ResourceDependency(library = "primefaces", name = "components.js")
public class ConfirmDialog extends ConfirmDialogBaseImpl {

    public static final String COMPONENT_TYPE = "org.primefaces.component.ConfirmDialog";

    public static final String DIALOG_CLASS = "p-confirm-dialog p-dialog p-component p-hidden-container";
    public static final String BOX_CLASS = "p-dialog-box p-component-content";
    public static final String BUTTONPANE_CLASS = "p-dialog-buttonpane p-dialog-footer p-component-content";
    public static final String SEVERITY_ICON_CLASS = "p-confirm-dialog-severity-icon";
    public static final String MESSAGE_CLASS = "p-confirm-dialog-message";

}