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
package org.primefaces.integrationtests.dialog;

import org.primefaces.PrimeFaces;
import org.primefaces.event.CloseEvent;
import org.primefaces.event.SelectEvent;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;

import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

import lombok.Data;

@Named
@ViewScoped
@Data
public class Dialog011 implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    /** All received events, e.g. <code>[dialogClose:button]</code>. */
    private String log = "";

    public void open() {
        // a Map because DialogFrameworkOptions has no dismissibleMask
        Map<String, Object> options = Map.of("modal", true, "closeOnEscape", true, "dismissibleMask", true);
        PrimeFaces.current().dialog().openDynamic("dialog011Content", options, null);
    }

    public void close() {
        PrimeFaces.current().dialog().closeDynamic("value");
    }

    public void onDialogReturn(SelectEvent<String> event) {
        log += "[dialogReturn:" + event.getComponent().getId() + ":" + event.getObject() + "]";
    }

    public void onDialogClose(CloseEvent event) {
        log += "[dialogClose:" + event.getComponent().getId() + "]";
    }
}
