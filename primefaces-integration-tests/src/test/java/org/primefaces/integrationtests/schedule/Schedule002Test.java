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
package org.primefaces.integrationtests.schedule;

import org.primefaces.selenium.AbstractPrimePage;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.Messages;
import org.primefaces.selenium.component.Schedule;
import org.primefaces.selenium.component.model.Msg;
import org.primefaces.selenium.junit.AbstractPrimePageTest;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.FindBy;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Schedule002Test extends AbstractPrimePageTest {

    @Test
    @Order(1)
    @DisplayName("Schedule: GitHub #64 drop an external element onto the schedule")
    void dropExternalElement(Page page) {
        // Arrange
        Schedule schedule = page.schedule;
        // first visible day: always in the top row, whereas "today" may be below the viewport late in the month
        WebElement day = schedule.findElement(By.cssSelector(".fc-daygrid-day"));
        LocalDate date = LocalDate.parse(day.getAttribute("data-date"));

        // Act
        Actions actions = new Actions(page.getWebDriver())
                .clickAndHold(page.item)
                .moveByOffset(5, 5)
                .moveToElement(day)
                .moveByOffset(1, 1)
                .release();
        PrimeSelenium.guardAjax(actions.build()).perform();

        // Assert
        Msg msg = page.messages.getMessage(0);
        assertEquals("Dropped", msg.getSummary());
        assertEquals("item1 " + date.atStartOfDay() + " true", msg.getDetail());
        PrimeSelenium.waitGui().until(d -> schedule.getEventElement("item1") != null);
        assertNoJavascriptErrors();
    }

    public static class Page extends AbstractPrimePage {
        @FindBy(id = "form:msgs")
        Messages messages;

        @FindBy(id = "item1")
        WebElement item;

        @FindBy(id = "form:schedule")
        Schedule schedule;

        @Override
        public String getLocation() {
            return "schedule/schedule002.xhtml";
        }
    }
}
