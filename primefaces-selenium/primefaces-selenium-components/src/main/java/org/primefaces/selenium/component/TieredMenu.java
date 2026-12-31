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
package org.primefaces.selenium.component;

import org.primefaces.selenium.PrimeExpectedConditions;
import org.primefaces.selenium.PrimeSelenium;
import org.primefaces.selenium.component.base.AbstractComponent;

import java.time.Duration;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.interactions.PointerInput;

/**
 * Component wrapper for the PrimeFaces {@code p:tieredMenu}.
 */
public abstract class TieredMenu extends AbstractComponent {

    /**
     * Is this menu displayed as an overlay.
     *
     * @return true if overlay false if inline
     */
    public boolean isOverlay() {
        return getClientConfiguration().optBoolean("overlay", false);
    }

    /**
     * Shows the overlay menu.
     */
    public void show() {
        if (isOverlay() && !isDisplayed()) {
            PrimeSelenium.executeScript(getClientComponentScript() + ".show();");
            PrimeSelenium.waitGui().until(PrimeExpectedConditions.visibleAndAnimationComplete(this));
        }
    }

    /**
     * Hides the overlay menu.
     */
    public void hide() {
        if (isOverlay() && isDisplayed()) {
            PrimeSelenium.executeScript(getClientComponentScript() + ".hide();");
            PrimeSelenium.waitGui().until(PrimeExpectedConditions.invisibleAndAnimationComplete(this));
        }
    }

    /**
     * Are the submenus opened by hovering their parent.
     *
     * @return true if the toggle event is {@code hover}
     */
    public boolean isToggleEventHover() {
        return "hover".equals(getClientConfiguration().optString("toggleEvent", "hover"));
    }

    /**
     * Are the submenus opened by clicking their parent.
     *
     * @return true if the toggle event is {@code click}
     */
    public boolean isToggleEventClick() {
        return "click".equals(getClientConfiguration().optString("toggleEvent", "hover"));
    }

    /**
     * Is the first level of submenus displayed on hover, without having to click a root submenu first.
     * Only relevant if {@link #isToggleEventHover()}.
     *
     * @return true if auto display is enabled
     */
    public boolean isAutoDisplay() {
        return getClientConfiguration().optBoolean("autoDisplay", true);
    }

    /**
     * Finds a displayed menuitem or submenu by its label, on any level of this menu.
     *
     * @param value the label
     * @return the {@code li.p-menuitem} element
     */
    public WebElement findMenuitemByValue(String value) {
        return findMenuitemByValue(this, value);
    }

    /**
     * Finds a displayed menuitem or submenu by its label within a parent. Menuitems of a closed submenu are not found.
     *
     * @param parentElt the parent, usually the submenu returned by {@link #selectMenuitemByValue(String)}
     * @param value the label
     * @return the {@code li.p-menuitem} element
     */
    public WebElement findMenuitemByValue(WebElement parentElt, String value) {
        return parentElt.findElements(By.cssSelector("ul > li.p-menuitem")).stream()
                .filter(e -> value.equals(getMenuitemLabel(e)))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("no menuitem with value '" + value + "'"));
    }

    /**
     * Gets the label of a menuitem: the text of its own link only, so the text of an open submenu is not included.
     *
     * @param menuitem the {@code li.p-menuitem} element
     * @return the label
     */
    protected String getMenuitemLabel(WebElement menuitem) {
        List<WebElement> links = menuitem.findElements(By.xpath("./a"));
        return links.isEmpty() ? menuitem.getText() : links.get(0).getText();
    }

    /**
     * Selects a displayed menuitem or submenu by its label, see {@link #selectMenuitemByValue(WebElement, String)}.
     *
     * @param value the label
     * @return the {@code li.p-menuitem} element
     */
    public WebElement selectMenuitemByValue(String value) {
        return selectMenuitemByValue(this, value);
    }

    /**
     * Selects a displayed menuitem or submenu by its label within a parent. A submenu is opened if it is not open yet,
     * a regular menuitem is clicked (guarded if it is AJAXified).
     *
     * @param parentElt the parent, usually the submenu returned by {@link #selectMenuitemByValue(String)}
     * @param value the label
     * @return the {@code li.p-menuitem} element
     */
    public WebElement selectMenuitemByValue(WebElement parentElt, String value) {
        WebElement elt = findMenuitemByValue(parentElt, value);
        WebElement link = elt.findElement(By.xpath("./a"));

        // a disabled submenu has no child list
        if (!elt.findElements(By.xpath("./ul")).isEmpty()) {
            openSubmenu(elt, link);
        }
        else {
            movePointerTo(link);
            if (isAjaxified(link, "onclick")) {
                PrimeSelenium.guardAjax(link).click();
            }
            else {
                link.click();
            }
        }

        return elt;
    }

    /**
     * Is the given submenu open.
     *
     * @param submenu the submenu, as returned by {@link #findMenuitemByValue(String)}
     * @return true if its menuitems are displayed
     */
    public boolean isSubmenuOpen(WebElement submenu) {
        return "true".equals(submenu.findElement(By.xpath("./a")).getDomAttribute("aria-expanded"))
                && submenu.findElement(By.xpath("./ul")).isDisplayed();
    }

    private void openSubmenu(WebElement submenu, WebElement link) {
        if (isSubmenuOpen(submenu)) {
            return;
        }

        if (isToggleEventClick() || (!isAutoDisplay() && !isActive())) {
            movePointerTo(link);
            link.click();
        }
        else {
            if (isAutoDisplay() && isRootMenuitem(submenu)) {
                // the pointer may already be on the link (e.g. after a page reload), then moving to it would not be a hover
                // not to 0,0: WebDriver resets its pointer to it on page load, so this would not be a move
                movePointer(PointerInput.Origin.viewport(), 1, 1);
                PrimeSelenium.waitGui().until(driver ->
                        Boolean.FALSE.equals(PrimeSelenium.executeScript("return arguments[0].matches(':hover');", link)));
            }
            movePointerTo(link);
        }

        PrimeSelenium.waitGui().until(driver -> isSubmenuOpen(submenu));
    }

    /**
     * With {@code autoDisplay="false"} submenus react to hover only after a root submenu was clicked.
     */
    private boolean isActive() {
        return Boolean.TRUE.equals(PrimeSelenium.executeScript("return " + getClientComponentScript() + ".active === true;"));
    }

    private boolean isRootMenuitem(WebElement menuitem) {
        return !PrimeSelenium.hasCssClass(menuitem.findElement(By.xpath("..")), "p-menu-child");
    }

    /**
     * Moves the pointer onto the element. Also required before a click: Firefox does not update the pointer position used by
     * {@link Actions} on {@link WebElement#click()}, so the next move would start outside of the menu and close it.
     */
    private void movePointerTo(WebElement element) {
        PrimeSelenium.executeScript("arguments[0].scrollIntoView({block: 'nearest', inline: 'nearest'});", element);
        movePointer(PointerInput.Origin.fromElement(element), 0, 0);
    }

    /**
     * Moves the pointer without intermediate steps, as crossing other menuitems on the way would open or close their submenus.
     * {@link Actions#moveToElement(WebElement)} always moves gradually.
     */
    private void movePointer(PointerInput.Origin origin, int x, int y) {
        Actions actions = new Actions(getWebDriver());
        actions.tick(actions.getActivePointer().createPointerMove(Duration.ZERO, origin, x, y)).perform();
    }
}
