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
package org.primefaces.component.schedule;

import org.primefaces.cdk.api.FacesComponentInfo;
import org.primefaces.el.ValueExpressionAnalyzer;
import org.primefaces.event.SelectEvent;
import org.primefaces.event.schedule.ScheduleDropEvent;
import org.primefaces.event.schedule.ScheduleEntryMoveEvent;
import org.primefaces.event.schedule.ScheduleEntryResizeEvent;
import org.primefaces.event.schedule.ScheduleRangeEvent;
import org.primefaces.model.ScheduleEvent;
import org.primefaces.util.CalendarUtils;
import org.primefaces.util.Constants;
import org.primefaces.util.LocaleUtils;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Locale;
import java.util.Map;

import jakarta.el.ELContext;
import jakarta.el.ValueExpression;
import jakarta.faces.FacesException;
import jakarta.faces.application.ResourceDependency;
import jakarta.faces.component.FacesComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.AjaxBehaviorEvent;
import jakarta.faces.event.FacesEvent;

@FacesComponent(value = Schedule.COMPONENT_TYPE, namespace = Schedule.COMPONENT_FAMILY)
@FacesComponentInfo(description = "Schedule provides an Outlook Calendar, iCal like Faces component to manage events."
    + " Schedule is highly customizable featuring various views (month, day, week), built-in I18N, drag-drop, resize, customizable event dialog and skinning.")
@ResourceDependency(library = "primefaces", name = "components.css")
@ResourceDependency(library = "primefaces", name = "schedule/schedule.css")
@ResourceDependency(library = "primefaces", name = "moment/moment.js")
@ResourceDependency(library = "primefaces", name = "moment/moment-timezone-with-data.js")
@ResourceDependency(library = "primefaces", name = "jquery/jquery.js")
@ResourceDependency(library = "primefaces", name = "core.js")
@ResourceDependency(library = "primefaces", name = "components.js")
@ResourceDependency(library = "primefaces", name = "schedule/schedule.js")
public class Schedule extends ScheduleBaseImpl {

    public static final String COMPONENT_TYPE = "org.primefaces.component.Schedule";

    Locale calculateLocale(FacesContext facesContext) {
        return LocaleUtils.resolveLocale(facesContext, getLocale(), getClientId(facesContext));
    }

    public boolean isEventRequest(FacesContext context) {
        return context.getExternalContext().getRequestParameterMap().containsKey(getClientId(context) + "_event");
    }

    @Override
    public void queueEvent(FacesEvent event) {
        FacesContext context = getFacesContext();
        Map<String, String> params = context.getExternalContext().getRequestParameterMap();
        String eventName = params.get(Constants.RequestParams.PARTIAL_BEHAVIOR_EVENT_PARAM);
        String clientId = getClientId(context);

        if (isAjaxBehaviorEventSource(event)) {

            AjaxBehaviorEvent behaviorEvent = (AjaxBehaviorEvent) event;
            FacesEvent wrapperEvent = null;

            if (isAjaxBehaviorEvent(event, ClientBehaviorEventKeys.dateSelect, ClientBehaviorEventKeys.dateDblSelect)) {
                String selectedDateStr = params.get(clientId + "_selectedDate");
                ZoneId zoneId = CalendarUtils.calculateZoneId(this.getTimeZone());
                LocalDateTime selectedDate =  CalendarUtils.toLocalDateTime(zoneId, selectedDateStr);
                SelectEvent<?> selectEvent = new SelectEvent<>(this, behaviorEvent.getBehavior(), selectedDate);
                selectEvent.setPhaseId(behaviorEvent.getPhaseId());

                wrapperEvent = selectEvent;
            }
            else if (isAjaxBehaviorEvent(event, ClientBehaviorEventKeys.rangeSelect)) {
                String startDateStr = params.get(clientId + "_startDate");
                String endDateStr = params.get(clientId + "_endDate");
                ZoneId zoneId = CalendarUtils.calculateZoneId(this.getTimeZone());
                LocalDateTime startDate =  CalendarUtils.toLocalDateTime(zoneId, startDateStr);
                LocalDateTime endDate =  CalendarUtils.toLocalDateTime(zoneId, endDateStr);
                ScheduleRangeEvent selectEvent = new ScheduleRangeEvent(this, behaviorEvent.getBehavior(), startDate, endDate);
                selectEvent.setPhaseId(behaviorEvent.getPhaseId());
                wrapperEvent = selectEvent;
            }
            else if (isAjaxBehaviorEvent(event, ClientBehaviorEventKeys.eventSelect, ClientBehaviorEventKeys.eventDblSelect)) {
                String selectedEventId = params.get(clientId + "_selectedEventId");
                ScheduleEvent<?> selectedEvent = getValue().getEvent(selectedEventId);

                wrapperEvent = new SelectEvent<>(this, behaviorEvent.getBehavior(), selectedEvent);
            }
            else if (isAjaxBehaviorEvent(event, ClientBehaviorEventKeys.eventMove)) {
                String movedEventId = params.get(clientId + "_movedEventId");
                ScheduleEvent<?> movedEvent = getValue().getEvent(movedEventId);
                int yearDelta = Double.valueOf(params.get(clientId + "_yearDelta")).intValue();
                int monthDelta = Double.valueOf(params.get(clientId + "_monthDelta")).intValue();
                int dayDelta = Double.valueOf(params.get(clientId + "_dayDelta")).intValue();
                int minuteDelta = Double.valueOf(params.get(clientId + "_minuteDelta")).intValue();
                boolean allDay = Boolean.parseBoolean(params.get(clientId + "_allDay"));

                LocalDateTime startDate = movedEvent.getStartDate();
                LocalDateTime endDate = movedEvent.getEndDate();
                startDate = startDate.plusYears(yearDelta).plusMonths(monthDelta).plusDays(dayDelta).plusMinutes(minuteDelta);
                endDate = endDate.plusYears(yearDelta).plusMonths(monthDelta).plusDays(dayDelta).plusMinutes(minuteDelta);
                movedEvent.setAllDay(allDay);
                movedEvent.setStartDate(startDate);
                movedEvent.setEndDate(endDate);

                wrapperEvent = new ScheduleEntryMoveEvent(this, behaviorEvent.getBehavior(), movedEvent,
                        yearDelta, monthDelta, dayDelta, minuteDelta);
            }
            else if (isAjaxBehaviorEvent(event, ClientBehaviorEventKeys.eventResize)) {
                String resizedEventId = params.get(clientId + "_resizedEventId");
                ScheduleEvent<?> resizedEvent = getValue().getEvent(resizedEventId);

                int startDeltaYear = Double.valueOf(params.get(clientId + "_startDeltaYear")).intValue();
                int startDeltaMonth = Double.valueOf(params.get(clientId + "_startDeltaMonth")).intValue();
                int startDeltaDay = Double.valueOf(params.get(clientId + "_startDeltaDay")).intValue();
                int startDeltaMinute = Double.valueOf(params.get(clientId + "_startDeltaMinute")).intValue();

                LocalDateTime startDate = resizedEvent.getStartDate();
                startDate = startDate.plusYears(startDeltaYear).plusMonths(startDeltaMonth).plusDays(startDeltaDay).plusMinutes(startDeltaMinute);
                resizedEvent.setStartDate(startDate);

                int endDeltaYear = Double.valueOf(params.get(clientId + "_endDeltaYear")).intValue();
                int endDeltaMonth = Double.valueOf(params.get(clientId + "_endDeltaMonth")).intValue();
                int endDeltaDay = Double.valueOf(params.get(clientId + "_endDeltaDay")).intValue();
                int endDeltaMinute = Double.valueOf(params.get(clientId + "_endDeltaMinute")).intValue();

                LocalDateTime endDate = resizedEvent.getEndDate();
                endDate = endDate.plusYears(endDeltaYear).plusMonths(endDeltaMonth).plusDays(endDeltaDay).plusMinutes(endDeltaMinute);
                resizedEvent.setEndDate(endDate);

                wrapperEvent = new ScheduleEntryResizeEvent(this, behaviorEvent.getBehavior(), resizedEvent,
                        startDeltaYear, startDeltaMonth, startDeltaDay, startDeltaMinute,
                        endDeltaYear, endDeltaMonth, endDeltaDay, endDeltaMinute);
            }
            else if (isAjaxBehaviorEvent(event, ClientBehaviorEventKeys.drop)) {
                ZoneId zoneId = CalendarUtils.calculateZoneId(this.getTimeZone());
                LocalDateTime date = CalendarUtils.toLocalDateTime(zoneId, params.get(clientId + "_dropDate"));
                boolean allDay = Boolean.parseBoolean(params.get(clientId + "_dropAllDay"));
                String dragId = params.get(clientId + "_dragId");

                wrapperEvent = new ScheduleDropEvent(this, behaviorEvent.getBehavior(), date, allDay, dragId);
            }
            else if (isAjaxBehaviorEvent(event, ClientBehaviorEventKeys.viewChange)) {
                wrapperEvent = new SelectEvent<>(this, behaviorEvent.getBehavior(), getView());
            }

            if (wrapperEvent == null) {
                throw new FacesException("Component " + this.getClass().getName() + " does not support event " + eventName + "!");
            }

            wrapperEvent.setPhaseId(behaviorEvent.getPhaseId());

            super.queueEvent(wrapperEvent);
        }
        else {
            super.queueEvent(event);
        }
    }

    @Override
    public void processUpdates(FacesContext context) {
        if (!isRendered()) {
            return;
        }

        super.processUpdates(context);

        ELContext elContext = getFacesContext().getELContext();
        ValueExpression expr = ValueExpressionAnalyzer.getExpression(elContext,
                getValueExpression(PropertyKeys.view), true);
        if (expr != null) {
            if (!expr.isReadOnly(elContext)) {
                expr.setValue(elContext, getView());
            }
            getStateHelper().remove(PropertyKeys.view);
        }
    }
}