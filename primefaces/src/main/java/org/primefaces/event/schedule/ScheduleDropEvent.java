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
package org.primefaces.event.schedule;

import org.primefaces.event.AbstractAjaxBehaviorEvent;

import java.io.Serial;
import java.time.LocalDateTime;

import jakarta.faces.component.UIComponent;
import jakarta.faces.component.behavior.Behavior;

/**
 * Fired when an external element is dropped onto a droppable schedule.
 */
public class ScheduleDropEvent extends AbstractAjaxBehaviorEvent {

    @Serial private static final long serialVersionUID = 1L;

    private final LocalDateTime date;
    private final boolean allDay;
    private final String dragId;

    public ScheduleDropEvent(UIComponent component, Behavior behavior, LocalDateTime date, boolean allDay, String dragId) {
        super(component, behavior);
        this.date = date;
        this.allDay = allDay;
        this.dragId = dragId;
    }

    /**
     * @return the date (and time, unless dropped on an all-day slot) the element was dropped on
     */
    public LocalDateTime getDate() {
        return date;
    }

    /**
     * @return whether the element was dropped on an all-day slot (e.g. a day of the month view)
     */
    public boolean isAllDay() {
        return allDay;
    }

    /**
     * @return the id of the dropped element, or an empty string if it has none
     */
    public String getDragId() {
        return dragId;
    }
}
