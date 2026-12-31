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
package org.primefaces.component.api;

import org.primefaces.event.CloseEvent;
import org.primefaces.event.SelectEvent;
import org.primefaces.util.Constants;

import java.util.Map;
import java.util.function.Consumer;

import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.AjaxBehaviorEvent;
import jakarta.faces.event.FacesEvent;

public interface DialogReturnAware {

    String EVENT_DIALOG_RETURN = "dialogReturn";
    String ATTRIBUTE_DIALOG_RETURN_SCRIPT = "data-dialogreturn";
    String EVENT_DIALOG_CLOSE = "dialogClose";
    String ATTRIBUTE_DIALOG_CLOSE_SCRIPT = "data-dialogclose";

    default boolean isDialogReturnEvent(FacesEvent event, FacesContext context) {
        if (event instanceof AjaxBehaviorEvent) {
            Map<String, String> params = context.getExternalContext().getRequestParameterMap();
            String eventName = params.get(Constants.RequestParams.PARTIAL_BEHAVIOR_EVENT_PARAM);

            return EVENT_DIALOG_RETURN.equals(eventName);
        }
        return false;
    }

    default boolean isDialogCloseEvent(FacesEvent event, FacesContext context) {
        if (event instanceof AjaxBehaviorEvent) {
            Map<String, String> params = context.getExternalContext().getRequestParameterMap();
            String eventName = params.get(Constants.RequestParams.PARTIAL_BEHAVIOR_EVENT_PARAM);

            return EVENT_DIALOG_CLOSE.equals(eventName);
        }
        return false;
    }

    default void queueDialogReturnEvent(FacesEvent event, FacesContext context, UIComponent source, Consumer<FacesEvent> queueEvent) {
        Map<String, String> params = context.getExternalContext().getRequestParameterMap();
        AjaxBehaviorEvent behaviorEvent = (AjaxBehaviorEvent) event;
        Map<String, Object> session = context.getExternalContext().getSessionMap();
        String dcid = params.get(source.getClientId(context) + "_pfdlgcid");
        Object selectedValue = session.remove(Constants.DialogFramework.RETURN_VALUE_PREFIX + dcid);

        queueEvent.accept(new SelectEvent<>(source, behaviorEvent.getBehavior(), selectedValue));
    }

    default void queueDialogCloseEvent(FacesEvent event, UIComponent source, Consumer<FacesEvent> queueEvent) {
        CloseEvent closeEvent = new CloseEvent(source, ((AjaxBehaviorEvent) event).getBehavior());
        closeEvent.setPhaseId(event.getPhaseId());

        queueEvent.accept(closeEvent);
    }
}
