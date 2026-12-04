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
package org.primefaces.showcase.view.data;

import org.primefaces.event.schedule.ScheduleDropEvent;
import org.primefaces.model.DefaultScheduleEvent;
import org.primefaces.model.DefaultScheduleModel;
import org.primefaces.model.ScheduleModel;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;

@Named
@ViewScoped
public class ScheduleExternalDropView implements Serializable {

    private final ScheduleModel eventModel = new DefaultScheduleModel();

    /**
     * The external events by the id of their element.
     */
    private final Map<String, String> externalEvents = new LinkedHashMap<>();

    private final String serverTimeZone = ZoneId.systemDefault().toString();

    private boolean removeAfterDrop;

    public ScheduleExternalDropView() {
        for (int i = 1; i <= 5; i++) {
            externalEvents.put("external-event-" + i, "My Event " + i);
        }
    }

    public void onDrop(ScheduleDropEvent event) {
        String title = externalEvents.get(event.getDragId());
        if (title == null) {
            return;
        }

        LocalDateTime start = event.getDate();
        eventModel.addEvent(DefaultScheduleEvent.builder()
                .title(title)
                .startDate(start)
                .endDate(event.isAllDay() ? start.plusDays(1) : start.plusHours(1))
                .allDay(event.isAllDay())
                .build());

        if (removeAfterDrop) {
            externalEvents.remove(event.getDragId());
        }

        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO, "Event dropped",
                title + " on " + start + (event.isAllDay() ? " (all day)" : "")));
    }

    public ScheduleModel getEventModel() {
        return eventModel;
    }

    public Map<String, String> getExternalEvents() {
        return externalEvents;
    }

    public String getServerTimeZone() {
        return serverTimeZone;
    }

    public boolean isRemoveAfterDrop() {
        return removeAfterDrop;
    }

    public void setRemoveAfterDrop(boolean removeAfterDrop) {
        this.removeAfterDrop = removeAfterDrop;
    }
}
