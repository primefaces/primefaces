import { Menu, type MenuCfg } from "./menu.base.js";

/**
 * The direction in which to navigate, either to the next menu item
 * or to the previous menu item.
 */
export type NavigationDirection = "prev" | "next";

/**
 * The configuration for the {@link  PlainMenu} component.
 * 
 * You can access this configuration via {@link PlainMenu.cfg | cfg}. Please note that this
 * configuration is usually meant to be read-only and should not be modified.
 */
export interface PlainMenuCfg extends MenuCfg {
    /**
     * When enabled, menu state is saved globally across pages. If disabled then state
     * is stored per view/page.
     */
    statefulGlobal: boolean;
    /**
     * `true` if grouped items can be toggled (expanded / collapsed), or `false` otherwise.
     */
    toggleable: boolean;
}

/**
 * __PrimeFaces PlainMenu Component__
 * 
 * Menu is a navigation component with sub menus and menu items.
 * 
 * @typeParam Cfg Type of the configuration object.
 */
export class PlainMenu<Cfg extends PlainMenuCfg = PlainMenuCfg> extends Menu<Cfg> {
    /**
     * A list with the ID of each menu item (with children) that is collapsed.
     */
    collapsedIds: string[] = [];

    /**
     * DOM elements with the links of each menu item.
     */
    menuitemLinks: JQuery = $();

    /**
     * DOM elements with the headers of each menu item (with children).
     */
    headers: JQuery = $();

    /**
     * Name of the HTML5 Local Store that is used to store the state of this plain menu (expanded / collapsed
     * menu items).
     */
    stateKey: string = "";

    override init(cfg: PrimeFaces.component.PartialComponentCfg<Cfg>): void {
        super.init(cfg);

        this.menuitemLinks = this.jq.find('.p-menuitem-link:not(.p-state-disabled)');
        this.headers = this.jq.find('> .p-menu-list > .p-component-header');

        // restore the collapsed submenus first, the initial tab stop must be a visible item
        this.bindToggleable();
        this.bindEvents();
        this.bindOverlay();
    }

    /**
     * Binds the necessary events for the menu if it is toggleable. This includes setting up the state management
     * by initializing the storage key and restoring the state from storage.
     */
    private bindToggleable(): void {
        if (!this.cfg.toggleable) return;
        
        var $this = this;
        this.cfg.statefulGlobal = Boolean(this.cfg.statefulGlobal);
        // Initialize collapsedIds with currently collapsed headers
        this.collapsedIds = this.headers.filter(function() {
            return $(this).attr('aria-expanded') === 'false';
        }).map(function() {
            return $(this).attr('id') ?? '';
        }).get().filter(function(id) {
            return id !== '';
        });
        this.createStorageKey();
        this.restoreState();

        this.headers.on('mouseover.menu', function() {
            $(this).addClass('p-state-hover');
        }).on('mouseout.menu', function() {
            $(this).removeClass('p-state-hover');
        }).on('click.menu', function(e) {
            var header = $(this);

            if (header.attr('aria-expanded') === 'true') {
                $this.collapseSubmenu(header, true);
            } else {
                $this.expandSubmenu(header, true);
            }

            PrimeFaces.clearSelection();
            e.preventDefault();
        });
    }

    /**
     * Binds overlay-specific event handlers if the overlay configuration is enabled.
     * This includes hiding the menu on certain key presses or clicks, and managing focus.
     */
    private bindOverlay(): void {
        if (this.cfg.overlay) {
            // Hide menu when any menu item link is clicked
            this.menuitemLinks.on("click", () => {
                this.hide();
            });

            // Handle keyboard navigation for overlay
            const keydownEvent = 'keydown.p-menu.' + this.id;
            this.trigger.off(keydownEvent).on(keydownEvent, (e) => {
                switch (e.key) {
                    case 'ArrowDown':
                        if (!this.jq.is(':visible')) {
                            this.show();
                        }
                        e.preventDefault();
                        break;

                    case 'Tab':
                        if (this.jq.is(':visible')) {
                            this.hide();
                        }
                        break;
                }
            });
        } else {
            // Handle focus events for the menu
            this.jq.off('focusout.menu focusin.menu').on({
                "focusout.menu": (e: JQuery.FocusEventBase) => {
                    if (!(e.relatedTarget instanceof Element) || !this.jq.has(e.relatedTarget).length) {
                        this.resetFocusState();
                    }
                },
                "focusin.menu": (e: JQuery.FocusEventBase) => {
                    if (e.relatedTarget instanceof Element && !this.jq.has(e.relatedTarget).length) {
                        this.focus(this.menuitemLinks.filter(':visible:not([disabled])').first(), e);
                    }
                }
            });
        }
    }
 
    /**
     * Binds event handlers to menu item links for interaction via mouse and keyboard.
     * This includes setting the initial focus, handling mouse enter and leave, click events,
     * and keyboard navigation using arrow keys, space, and enter.
     */
    private bindEvents(): void {
        var $this = this;

        // Set the first focusable menu item
        this.resetFocusState();

        // Bind mouse events to highlight items without changing browser focus
        this.menuitemLinks.on("mouseenter.menu", function() {
            $(this).addClass('p-state-hover');
        }).on("mouseleave.menu", function() {
            $(this).removeClass('p-state-hover');
        }).on("click.menu", function(e) {
            $this.focus($(this), e);
        });

        // Bind keyboard navigation events
        this.menuitemLinks.on('keydown.menu', function(e) {
            var currentLink = $this.menuitemLinks.filter('.p-state-active:first');
            switch (e.code) {
                case 'Home':
                case 'PageUp':
                    $this.navigateMenu(e, currentLink, 'prev', 'last');
                    e.preventDefault();
                    break;
                case 'End':
                case 'PageDown':
                    $this.navigateMenu(e, currentLink, 'next', 'last');
                    e.preventDefault();
                    break;
                case 'ArrowUp':
                    $this.navigateMenu(e, currentLink, 'prev', 'first');
                    e.preventDefault();
                    break;
                case 'ArrowDown':
                    $this.navigateMenu(e, currentLink, 'next', 'first');
                    e.preventDefault();
                    break;
                case 'Space':
                case 'Enter':
                case 'NumpadEnter':
                    currentLink.trigger('click');
                    PrimeFaces.utils.openLink(e, currentLink);
                    break;
                case 'Escape':
                    $this.hide();
                    if ($this.cfg.overlay) {
                        $this.trigger.trigger('focus');
                    }
                    break;
            }
        });
    }

    /**
     * Resets the focus state of the menu.
     * This method sets the first focusable menu item and removes hover and active states for non-overlay menus.
     */
    private resetFocusState(): void {
        // Set the first focusable menu item
        this.resetFocus(true);

        // Clear transient hover and active states for non-overlay menus
        if (!this.cfg.overlay) {
            this.menuitemLinks.removeClass('p-state-hover p-state-active');
        }
    }

    /**
     * Navigates the menu items in the specified direction ('prev' or 'next').
     * @param event - The event that triggered the focus.
     * @param currentLink The currently focused menu item link.
     * @param direction The direction to navigate ('prev' or 'next').
     * @param firstOrLast The first or last item to navigate to ('first' or 'last').
     */
    private navigateMenu(event: JQuery.TriggeredEvent, currentLink: JQuery, direction: NavigationDirection, firstOrLast: string): void {
        const targetItem = currentLink.parent()[`${direction}All`]('.p-menuitem:visible:not(:has(.p-state-disabled)):' + firstOrLast);
        if (targetItem.length) {
            this.unfocus(currentLink, event);
            this.focus(targetItem.children('.p-menuitem-link'), event);
        }
    }

    /**
     * Create the key where the state for this component is stored.  By default it is stored per view. Override this 
     * method to change the behavior to be global.
     */
    createStorageKey(): void {
        this.stateKey = PrimeFaces.createStorageKey(this.getId(), 'PlainMenu', this.cfg.statefulGlobal ?? false);
    }

    /**
     * Collapses the given sub menu so that the children of that sub menu are not visible anymore.
     * @param header Menu item with children to collapse.
     * @param stateful `true` if the new state of this menu (which items are collapsed and expanded) should
     * be saved (in an HTML5 Local Store), `false` otherwise. 
     */
    collapseSubmenu(header: JQuery, stateful?: boolean): void {
        header.attr('aria-expanded', "false");
        this.updateVisibility();

        if (stateful) {
            this.collapsedIds.push(header.attr('id') ?? "");
            this.saveState();
        }
    }

    /**
     * Expands the given sub menu so that the children of that sub menu become visible.
     * @param header Menu item with children to expand.
     * @param stateful `true` if the new state of this menu (which items are collapsed and expanded) should
     * be saved (in an HTML5 Local Store), `false` otherwise. 
     */
    expandSubmenu(header: JQuery, stateful?: boolean): void {
        header.attr('aria-expanded', "true");
        this.updateVisibility();

        if (stateful) {
            var id = header.attr('id');
            this.collapsedIds = $.grep(this.collapsedIds, function(value) {
                return (value !== id);
            });
            this.saveState();
        }
    }

    /**
     * Shows or hides the elements of all submenus. The list is flat, `data-level` is the nesting depth: an element is
     * hidden when any of its parent submenus is collapsed.
     */
    private updateVisibility(): void {
        let collapsedLevel = Infinity;

        this.jq.find('> .p-menu-list > li').each((_, el) => {
            const level = Number(el.dataset.level ?? 0);
            const visible = level <= collapsedLevel;

            // root elements are never hidden by a submenu
            if (level > 0) {
                $(el).toggle(visible);
            }
            if (visible) {
                collapsedLevel = el.getAttribute('aria-expanded') === 'false' ? level : Infinity;
            }
        });

        // keep the menu reachable by keyboard when the item with the tab stop was hidden
        if (!this.menuitemLinks.filter(':visible:not([tabindex="-1"])').length) {
            this.resetFocusState();
        }
    }

    /**
     * Saves the current state (expanded / collapsed menu items) of this plain menu. Used to preserve the state during
     * AJAX updates as well as between page reloads. The state is stored in an HTML5 Local Store.
     */
    private saveState(): void {
        localStorage.setItem(this.stateKey, this.collapsedIds.join(','));
    }

    /**
     * Restores that state as stored by `saveState`. Usually called after an AJAX update and on page load.
     * When no state was stored yet, the expanded / collapsed state rendered by the server is kept.
     */
    private restoreState(): void {
        var collapsedIdsAsString = localStorage.getItem(this.stateKey);

        // only override the state rendered by the server when a state was stored before,
        // an empty stored value is a valid state and means "nothing is collapsed"
        if (collapsedIdsAsString !== null) {
            this.collapsedIds = collapsedIdsAsString ? collapsedIdsAsString.split(',') : [];
        }

        // Iterate through headers once: collapse items in collapsedIds, expand others
        var $this = this;
        this.headers.each(function() {
            var header = $(this);
            var id = header.attr('id');
            if (id) {
                if ($this.collapsedIds.indexOf(id) !== -1) {
                    $this.collapseSubmenu(header, false);
                } else {
                    $this.expandSubmenu(header, false);
                }
            }
        });
    }

    /**
     * Clear the saved state (collapsed / expanded menu items) of this plain menu.
     */
    clearState(): void {
        localStorage.removeItem(this.stateKey);
    }
}
