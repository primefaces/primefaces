/**
 * The type for the two lists comprising the pick list, i.e. whether a list contain the source or target items.
 */
export type ListName = "source" | "target";

/**
 * Indicates how an item was transferred from one list to the other.
 * - `command`: The item was transferred as a result of the user clicking one of the command buttons next to the
 *   lists.
 * - `dblclick`: The item was transferred as a result of a double click by the user.
 * - `dragdrop`: The item was transferred as a result of a drag&drop interaction by the user.
 * - `checkbox`: The item was transferred as a result of a checkbox click by the user.
 */
export type TransferType = "command" | "dblclick" | "dragdrop" | "checkbox";

/**
 * Available modes for filtering the options of a pick list. When `custom` is set, a `filterFunction` must be
 * specified.
 */
export type FilterMatchMode = "startsWith" | "contains" | "endsWith" | "custom";

/**
 * Details about the pick list items that were transferred.
 */
export interface TransferData {
    /** Items that were transferred from one list to the other. */
    items: JQuery;
    /** List from which the items were transferred. */
    from: JQuery;
    /** List to which the items were transferred. */
    to: JQuery;
    /** Type of the action that caused the items to be transferred. */
    type: TransferType;
}

/**
 * The configuration for the {@link PickList} component.
 */
export interface PickListCfg extends PrimeFaces.component.BaseComponentCfg {
    /** Whether items can be moved via drag and drop, `false` disables it. */
    dragDrop: boolean;
    /** Name of the animation to display. */
    effect: string;
    /** Speed of the animation. */
    effectSpeed: string;
    /** Whether the item values are escaped for HTML. */
    escapeValue: boolean;
    /** Delay to wait in milliseconds before sending each filter query. Default is `300`. */
    filterDelay: number;
    /** Client side event to invoke picklist filtering for input fields. Default is `keyup`. */
    filterEvent: string;
    /** Defines if filtering would be done using normalized values. */
    filterNormalize: boolean;
    /**
     * A custom filter function that is used when `filterMatchMode` is set to `custom`.
     * @param itemLabel The label of the currently selected text.
     * @param filterValue The value to search for.
     * @returns `true` if the item label matches the filter value, or `false` otherwise.
     */
    filterFunction: (itemLabel: string, filterValue: string) => boolean;
    /** Mode of the filter. When set to `custom`, a `filterFunction` must be specified. */
    filterMatchMode: FilterMatchMode;
    /**
     * Callback that is invoked when items are transferred from one list to the other, with the pick list as `this`.
     * @param transferData Details about the pick list items that were transferred.
     */
    onTransfer: (this: PickList, transferData: TransferData) => void;
    /** When true, a checkbox is displayed next to each item. */
    showCheckbox: boolean;
    /** Specifies visibility of reorder buttons of source list. */
    showSourceControls: boolean;
    /** Specifies visibility of reorder buttons of target list. */
    showTargetControls: boolean;
    /** Position of the element in the tabbing order. */
    tabindex: string;
    /** Whether an item is transferred when it is clicked with the checkbox. */
    transferOnCheckboxClick: boolean;
    /** Whether an item is transferred when it is double clicked, `false` disables it. */
    transferOnDblclick: boolean;
}

/**
 * __PrimeFaces PickList Component__
 *
 * PickList is used for transferring data between two different collections.
 */
export class PickList<Cfg extends PickListCfg = PickListCfg> extends PrimeFaces.component.BaseComponent<Cfg> {
    /** The DOM element for the aria region with the `aria-*` attributes */
    ariaRegion: JQuery = $();
    /** The DOM elements for the checkboxes next to each pick list item. */
    checkboxes: JQuery = $();
    /** UI state indicating whether a checkbox was just clicked. */
    checkboxClick?: boolean;
    /** The currently selected item. */
    cursorItem?: JQuery | null;
    /** Whether the user is currently transferring an item via drag&drop. */
    dragging?: boolean;
    /** The filter that was selected and is currently used. */
    filterMatcher?: PickListCfg["filterFunction"];
    /** Map between the available filter types and the filter implementation. */
    filterMatchers: Partial<Record<FilterMatchMode, PickListCfg["filterFunction"]>> = {};
    /** The DOM element for the currently focused pick list item, if any. */
    focusedItem: JQuery | null = null;
    /** Whether the focus is being moved to a list from a button which got disabled. */
    keepingFocus: boolean = false;
    /** The DOM elements for the pick list items in the source and target list. */
    items: JQuery = $();
    /** When sorting items: to which list the items belong. */
    itemListName?: ListName;
    /** The DOM element for the filter input for the source list. */
    sourceFilter?: JQuery;
    /** The DOM element for the hidden input storing the value of the source list. */
    sourceInput: JQuery = $();
    /** The DOM element for the source list. */
    sourceList: JQuery = $();
    /** The DOM element for the filter input for the target list. */
    targetFilter?: JQuery;
    /** The DOM element for the hidden input storing the value of the target list. */
    targetInput: JQuery = $();
    /** The DOM element for the target list. */
    targetList: JQuery = $();

    override init(cfg: PrimeFaces.component.PartialComponentCfg<Cfg>): void {
        super.init(cfg);

        this.cfg.transferOnDblclick = this.cfg.transferOnDblclick !== false;
        this.cfg.transferOnCheckboxClick = this.cfg.transferOnCheckboxClick || false;

        this.sourceList = this.jq.find('ul.p-picklist-source');
        this.targetList = this.jq.find('ul.p-picklist-target');
        this.sourceInput = $(this.jqId + '_source');
        this.targetInput = $(this.jqId + '_target');
        this.items = this.jq.find('.p-picklist-item:not(.p-state-disabled)');
        if(this.cfg.showCheckbox) {
            this.checkboxes = this.items.find('div.p-chkbox > div.p-chkbox-box');
        }
        this.focusedItem = null;
        this.keepingFocus = false;
        this.ariaRegion = $(this.jqId + '_ariaRegion');

        const sourceCaption = this.sourceList.prev('.p-picklist-caption'),
            targetCaption = this.targetList.prev('.p-picklist-caption');
        let captionText: string | null = null;

        if(sourceCaption.length) {
            captionText = sourceCaption.text();

            this.sourceList.attr('aria-label', captionText);
            this.sourceInput.attr('title', captionText);
        }

        if(targetCaption.length) {
            captionText = targetCaption.text();

            this.targetList.attr('aria-label', captionText);
            this.targetInput.attr('title', captionText);
        }

        this.setTabIndex();

        //generate input options
        this.generateItems(this.sourceList, this.sourceInput);
        this.generateItems(this.targetList, this.targetInput);

        //always bind button events and labels
        this.bindButtonEvents();

        if(this.cfg.disabled) {
            $(this.jqId + ' li.p-picklist-item').addClass('p-state-disabled');
            $(this.jqId + ' button').attr('disabled', 'disabled').addClass('p-state-disabled');
            $(this.jqId + ' .p-picklist-filter-container').addClass('p-state-disabled').children('input').attr('disabled', 'disabled');
        }
        else {
            this.bindDragDopEvents();

            this.bindItemEvents();

            this.bindFilterEvents();

            this.bindKeyEvents();

            this.updateButtonsState();

            this.updateListRole();
        }
    }

    /**
     * Sets up the drag and drop event listeners for reordering and transferring pick list items between source and target lists.
     * Only enabled for non-touch devices.
     * @see PrimeFaces.env.isTouchable
     */
    private bindDragDopEvents(): void {
        let reordered = true;

        // #13131 always disable drag and drop on touch devices
        const dragDropDisabled = (this.cfg.dragDrop === false) || PrimeFaces.env.isTouchable(this.cfg);

        //Sortable lists
        PrimeFaces.interactions.sortable($(this.jqId + ' ul'), {
            cancel: '.p-state-disabled,.p-chkbox-box',
            connectWith: this.jqId + ' .p-picklist-list',
            disabled: dragDropDisabled,
            revert: 1,
            helper: 'clone',
            placeholder: "p-picklist-item p-state-highlight",
            forcePlaceholderSize: true,
            update: (_event, ui: PrimeFaces.interactions.SortableUi) => {
                this.unselectItem(ui.item);

                this.saveState();
                if(reordered) {
                    this.fireReorderEvent();
                    reordered = false;
                }
            },
            receive: (_event, ui: PrimeFaces.interactions.SortableUi) => {
                const parentList = ui.item.parents('ul.p-picklist-list:first');
                const item = ui.item;

                if (this.cfg.transferOnCheckboxClick) {
                    if (parentList.hasClass('p-picklist-source')) {
                        this.unselectCheckbox(item.find('div.p-chkbox-box'));
                    }
                    else {
                        this.selectCheckbox(item.find('div.p-chkbox-box'));
                    }
                }

                this.fireTransferEvent(item, ui.sender!, parentList, 'dragdrop');
            },

            start: (_event, ui: PrimeFaces.interactions.SortableUi) => {
                this.itemListName = this.getListName(ui.item);
                this.dragging = true;
            },

            stop: () => {
                this.dragging = false;
            },

            beforeStop: (_event, ui: PrimeFaces.interactions.SortableUi) => {
                if(this.itemListName !== this.getListName(ui.item)) {
                    reordered = false;
                }
                else {
                    reordered = true;
                }
            }
        });
    }

    /**
     * Sets up the event listeners for selecting and transferring pick list items.
     */
    private bindItemEvents(): void {
        this.items.on('mouseover.pickList', (e) => {
            $(e.currentTarget).addClass('p-state-hover');
        })
        .on('mouseout.pickList', (e) => {
            $(e.currentTarget).removeClass('p-state-hover');
        })
        .on('mousedown.pickList', (e) => {
            const item = $(e.currentTarget).closest('li.p-picklist-item');
            this.focusedItem = item;
        })
        .on('click.pickList', (e) => {
            //stop propagation
            if(this.checkboxClick||this.dragging) {
                this.checkboxClick = false;
                return;
            }

            const item = $(e.currentTarget),
            parentList = item.parent(),
            metaKey = (e.metaKey||e.ctrlKey);

            if(!e.shiftKey) {
                if(!metaKey) {
                    this.unselectAll();
                }

                if(metaKey && item.hasClass('p-state-highlight')) {
                    this.unselectItem(item, true);
                }
                else {
                    this.selectItem(item, true);
                    this.cursorItem = item;
                }
            }
            else {
                this.unselectAll();

                if(this.cursorItem && (this.cursorItem.parent().is(item.parent()))) {
                    const currentItemIndex = item.index(),
                    cursorItemIndex = this.cursorItem.index(),
                    startIndex = (currentItemIndex > cursorItemIndex) ? cursorItemIndex : currentItemIndex,
                    endIndex = (currentItemIndex > cursorItemIndex) ? (currentItemIndex + 1) : (cursorItemIndex + 1);

                    for(let i = startIndex ; i < endIndex; i++) {
                        const it = parentList.children('li.p-picklist-item').eq(i);

                        if(it.is(':visible')) {
                            if(i === (endIndex - 1))
                                this.selectItem(it, true);
                            else
                                this.selectItem(it);
                        }
                    }
                }
                else {
                    this.selectItem(item, true);
                    this.cursorItem = item;
                }
            }

            /* For keyboard navigation */
            this.removeOutline();
            this.focusedItem = item;
            // #15476 only re-trigger focus if the list does not already own it, otherwise
            // the focus handler runs twice and the screen reader announces the item twice
            if (!parentList.is(document.activeElement as Element)) {
                parentList.trigger('focus.pickList');
            }
            else {
                parentList.children('.p-picklist-outline').removeClass('p-picklist-outline');
                item.addClass('p-picklist-outline');
                this.updateAriaRegion();
            }
        });

        if (this.cfg.transferOnDblclick) {
            this.items.on('dblclick.pickList', (e) => {
                const item = $(e.currentTarget);

                if ($(e.currentTarget).parent().hasClass('p-picklist-source')) {
                    this.transfer(item, this.sourceList, this.targetList, 'dblclick');
                }
                else {
                    this.transfer(item, this.targetList, this.sourceList, 'dblclick');
                }

                /* For keyboard navigation */
                this.removeOutline();
                this.focusedItem = null;

                PrimeFaces.clearSelection();
            });
        }

        if(this.cfg.showCheckbox) {
            this.checkboxes.off().on('mouseenter.pickList', (e) => {
                $(e.currentTarget).addClass('p-state-hover');
            })
            .on('mouseleave.pickList', (e) => {
                $(e.currentTarget).removeClass('p-state-hover');
            })
            .on('mousedown.pickList', (e) => {
                const item = $(e.currentTarget).closest('li.p-picklist-item');
                this.focusedItem = item;
            })
            .on('click.pickList', (e) => {
                this.checkboxClick = true;

                const item = $(e.currentTarget).closest('li.p-picklist-item');
                if (this.cfg.transferOnCheckboxClick) {
                    if (item.parent().hasClass('p-picklist-source')) {
                        this.transfer(item, this.sourceList, this.targetList, 'checkbox', () => {
                            this.unselectItem(item);
                        });
                    }
                    else {
                        this.transfer(item, this.targetList, this.sourceList, 'checkbox', () => {
                            this.unselectItem(item);
                        });
                    }
                }
                else {
                    if (item.hasClass('p-state-highlight')) {
                        this.unselectItem(item, true);
                    }
                    else {
                        this.selectItem(item, true);
                    }
                    this.focusedItem = item;
                }
            });
        }
    }

    /**
     * Sets up the keyboard event listeners for navigating the pick list via keyboard keys.
     */
    private bindKeyEvents(): void {
        const listSelector = 'ul.p-picklist-source, ul.p-picklist-target';

        this.jq.off('focus.pickList blur.pickList keydown.pickList', listSelector).on('focus.pickList', listSelector, null, (e) => {
            // #15525 when the focus is moved here from a disabled button, the transfer or move is announced instead of
            // the item, and the list keeps its scroll position (e.g. after a click on "Move to Target" with the mouse)
            const keepingFocus = this.keepingFocus;
            const list = $(e.currentTarget);
            // #15525 an item focused before (e.g. by a checkbox click) may have been moved to the other list since
            if (this.focusedItem && !this.focusedItem.parent().is(list)) {
                this.focusedItem = null;
            }
            this.focusedItem = this.focusedItem || this.findFocusableItem(list);
            const focusedItem = this.focusedItem;

            list.children('.p-picklist-outline').removeClass('p-picklist-outline');

            PrimeFaces.queueTask(() => {
                // #15525 not when the focused item changed meanwhile, e.g. by a transfer which moved the focus here again
                if (focusedItem && this.focusedItem === focusedItem) {
                    if (!keepingFocus) {
                        PrimeFaces.scrollInView(list, focusedItem);
                    }
                    focusedItem.addClass('p-picklist-outline');
                    if (!keepingFocus) {
                        this.updateAriaRegion();
                    }
                }
            }, 100);
        })
        .on('blur.pickList', listSelector, null, (e) => {
            this.removeOutline();
            // #15525 also when the focused item was already set to an item of the other list, e.g. by a mousedown there
            $(e.currentTarget).children('.p-picklist-outline').removeClass('p-picklist-outline');
            this.focusedItem = null;
            // #15476 clear the live region so the item is announced again on next focus
            this.ariaRegion.text('');
        })
        .on('keydown.pickList', listSelector, null, (e) => {
            const list = $(e.currentTarget);

            // #15525 the list may have got the focus while its items were still hidden, e.g. during a transfer
            if (!this.focusedItem || !this.focusedItem.parent().is(list)) {
                this.focusedItem = this.findFocusableItem(list);
            }
            if(!this.focusedItem) {
                return;
            }

            switch((e as JQuery.TriggeredEvent & { code?: string }).code) {
                case 'ArrowUp':
                    this.removeOutline();

                    if(!this.focusedItem.hasClass('p-state-highlight')) {
                        this.selectItem(this.focusedItem);
                    }
                    else {
                        const prevItem = this.focusedItem.prevAll('.p-picklist-item:visible:first');
                        if(prevItem.length) {
                            this.unselectAll();
                            this.selectItem(prevItem);
                            this.focusedItem = prevItem;

                            PrimeFaces.scrollInView(list, this.focusedItem);
                        }
                    }
                    // #15525 keep the focus indicator on the focused item
                    this.focusedItem.addClass('p-picklist-outline');
                    this.updateAriaRegion();
                    e.preventDefault();
                break;

                case 'ArrowDown':
                    this.removeOutline();

                    if(!this.focusedItem.hasClass('p-state-highlight')) {
                        this.selectItem(this.focusedItem);
                    }
                    else {
                        const nextItem = this.focusedItem.nextAll('.p-picklist-item:visible:first');
                        if(nextItem.length) {
                            this.unselectAll();
                            this.selectItem(nextItem);
                            this.focusedItem = nextItem;

                            PrimeFaces.scrollInView(list, this.focusedItem);
                        }
                    }
                    // #15525 keep the focus indicator on the focused item
                    this.focusedItem.addClass('p-picklist-outline');
                    this.updateAriaRegion();
                    e.preventDefault();
                break;

                case 'Enter':
                case 'NumpadEnter':
                case 'Space':
                    if(this.focusedItem && this.focusedItem.hasClass('p-state-highlight')) {
                        const transferredItem = this.focusedItem;
                        // #15525 keep navigating with the keys from the neighbour of the moved item, looked up before
                        // the move, as without an effect the item is moved to the other list right away
                        const followingItem = transferredItem.nextAll('.p-picklist-item:visible:first');
                        const nextItem = followingItem.length ? followingItem : transferredItem.prevAll('.p-picklist-item:visible:first');
                        transferredItem.trigger('dblclick.pickList');
                        if (this.cfg.transferOnDblclick) {
                            if (nextItem.length) {
                                // the only selected item, so pressing Enter again moves it alone; not announced, the
                                // transfer is
                                this.items.filter('.p-state-highlight').not(transferredItem).not(nextItem)
                                    .each((_i, el) => this.unselectItem($(el)));
                                this.selectItem(nextItem);
                                this.focusedItem = nextItem.addClass('p-picklist-outline');
                                PrimeFaces.scrollInView(list, nextItem);
                            }
                            else {
                                this.focusedItem = null;
                                this.focusList([list.is(this.sourceList) ? this.targetList : this.sourceList], true);
                            }
                        }
                    }
                    e.preventDefault();
                break;
                default:
                    // #3304 find first item matching the character typed
                    if (PrimeFaces.utils.isPrintableKey(e)) {
                        const keyChar = e.key!.toLowerCase();
                        list.children('.p-picklist-item').each((_i, el) => {
                            const item = $(el),
                                itemLabel = item.attr('data-item-label');
                            if (itemLabel && itemLabel.toLowerCase().indexOf(keyChar) === 0) {
                                this.removeOutline();
                                this.unselectAll();
                                this.selectItem(item);
                                this.focusedItem = item;
                                PrimeFaces.scrollInView(list, this.focusedItem);
                                this.focusedItem.addClass('p-picklist-outline');
                                this.updateAriaRegion();
                                e.preventDefault();
                                return false;
                            }
                            return undefined;
                        });
                    }
            }
        });
    }

    /**
     * Finds the item of the given list to start the keyboard navigation at: the first selected or the first shown item.
     * @param list The source or target list.
     * @returns The item, or `null` if the list has no shown items, e.g. while the items moved to it are still hidden.
     */
    private findFocusableItem(list: JQuery): JQuery | null {
        let item = list.children('.p-picklist-item.p-state-highlight:visible:first');
        if (!item.length) {
            item = list.children('.p-picklist-item:visible:first');
        }
        return item.length ? item : null;
    }

    /**
     * Removes the outline from the item that is currently focused.
     */
    private removeOutline(): void {
        if(this.focusedItem && this.focusedItem.hasClass('p-picklist-outline')) {
            this.focusedItem.removeClass('p-picklist-outline');
        }
    }

    /**
     * Select the given pick list item in the source or target list.
     * @param item A picklist item to select, with the class `p-picklist-item`.
     * @param silent `true` to imit triggering event listeners and behaviors, or `false` otherwise.
     */
    selectItem(item: JQuery, silent?: boolean): void {
        item.addClass('p-state-highlight');

        if(this.cfg.showCheckbox && !this.cfg.transferOnCheckboxClick) {
            this.selectCheckbox(item.find('div.p-chkbox-box'));
        }

        if(silent) {
            this.fireItemSelectEvent(item);
        }

        this.updateButtonsState();
    }

    /**
     * Unselect the given pick list item in the source or target list.
     * @param item A picklist item to unselect, with the class `p-picklist-item`.
     * @param silent `true` to imit triggering event listeners and behaviors, or `false` otherwise.
     */
    unselectItem(item: JQuery, silent?: boolean): void {
        item.removeClass('p-state-hover');
        item.removeClass('p-state-highlight');

        if(this.cfg.showCheckbox) {
            const chkbox = item.find('div.p-chkbox-box');
            chkbox.removeClass('p-state-hover');

            if (!this.cfg.transferOnCheckboxClick) {
                this.unselectCheckbox(item.find('div.p-chkbox-box'));
            }
        }

        if(silent) {
            this.fireItemUnselectEvent(item);
        }

        this.updateButtonsState();
    }

    /**
     * Unselects all items in the source and target list.
     */
    unselectAll(): void {
        const selectedItems = this.items.filter('.p-state-highlight');
        for(let i = 0; i < selectedItems.length; i++) {
            this.unselectItem(selectedItems.eq(i));
        }
    }

    /**
     * Selects the given checkbox that belongs to a pick list item.
     * @param chkbox The hidden checkbox of a pick list item that was selected.
     */
    private selectCheckbox(chkbox: JQuery): void {
        chkbox.addClass('p-state-active').children('span.p-chkbox-icon').addClass('p-checkbox-checked-icon');
    }

    /**
     * Unselects the given checkbox that belongs to a pick list item.
     * @param chkbox The hidden checkbox of a pick list item that was unselected.
     */
    private unselectCheckbox(chkbox: JQuery): void {
        chkbox.removeClass('p-state-active').children('span.p-chkbox-icon').removeClass('p-checkbox-checked-icon');
    }

    /**
     * Stores the current items in the given list in a hidden form field. Used for submitting the current value of this
     * pick list.
     * @param list The source or target list with items to store.
     * @param input The hidden form field where the items are stored.
     */
    private generateItems(list: JQuery, input: JQuery): void {
        list.children('.p-picklist-item').each((_i, el) => {
            const item = $(el),
            itemLabel = item.attr('data-item-label') ? PrimeFaces.escapeHTML(item.attr('data-item-label') as string) : '',
            option = $('<option selected="selected"></option>');
            let itemValue = item.attr('data-item-value');

            if (this.cfg.escapeValue) {
               itemValue = PrimeFaces.escapeHTML(itemValue as string);
            }
            option.prop('value', itemValue).text(itemLabel);
            input.append(option);
        });
    }

    /**
     * Sets tup the event listeners for when the command buttons (move up, move down etc.) are pressed.
     */
    private bindButtonEvents(): void {
        //visuals
        PrimeFaces.skinButton(this.jq.find('.p-button'));

        //events
        const moveToTarget = $(this.jqId + ' .p-picklist-button-add');
        const moveToTargetAria = this.getAriaLabel('moveToTarget');
        moveToTarget.attr('title', moveToTargetAria).find('.p-button-text').text(moveToTargetAria);
        moveToTarget.on("click", () => {
            this.add();
        });

        const moveAllToTarget = $(this.jqId + ' .p-picklist-button-add-all');
        const moveAllToTargetAria = this.getAriaLabel('moveAllToTarget');
        moveAllToTarget.attr('title', moveAllToTargetAria).find('.p-button-text').text(moveAllToTargetAria);
        moveAllToTarget.on("click", () => {
            this.addAll();
        });

        const moveToSource = $(this.jqId + ' .p-picklist-button-remove');
        const moveToSourceAria = this.getAriaLabel('moveToSource');
        moveToSource.attr('title', moveToSourceAria).find('.p-button-text').text(moveToSourceAria);
        moveToSource.on("click", () => {
            this.remove();
        });

        const moveAllToSource = $(this.jqId + ' .p-picklist-button-remove-all');
        const moveAllToSourceAria = this.getAriaLabel('moveAllToSource');
        moveAllToSource.attr('title', moveAllToSourceAria).find('.p-button-text').text(moveAllToSourceAria);
        moveAllToSource.on("click", () => {
            this.removeAll();
        });

        const moveUpAria = this.getAriaLabel('moveUp');
        const moveDownAria = this.getAriaLabel('moveDown');
        const moveTopAria = this.getAriaLabel('moveTop');
        const moveBottomAria = this.getAriaLabel('moveBottom');

        if(this.cfg.showSourceControls) {
            const moveUpSource = $(this.jqId + ' .p-picklist-source-controls .p-picklist-button-move-up');
            moveUpSource.attr('title', moveUpAria).find('.p-button-text').text(moveUpAria);
            moveUpSource.on("click", () => {
                this.moveUp(this.sourceList);
            });
            const moveTopSource = $(this.jqId + ' .p-picklist-source-controls .p-picklist-button-move-top');
            moveTopSource.attr('title', moveTopAria).find('.p-button-text').text(moveTopAria);
            moveTopSource.on("click", () => {
                this.moveTop(this.sourceList);
            });
            const moveDownSource = $(this.jqId + ' .p-picklist-source-controls .p-picklist-button-move-down');
            moveDownSource.attr('title', moveDownAria).find('.p-button-text').text(moveDownAria);
            moveDownSource.on("click", () => {
                this.moveDown(this.sourceList);
            });
            const moveBottomSource = $(this.jqId + ' .p-picklist-source-controls .p-picklist-button-move-bottom');
            moveBottomSource.attr('title', moveBottomAria).find('.p-button-text').text(moveBottomAria);
            moveBottomSource.on("click", () => {
                this.moveBottom(this.sourceList);
            });
        }

        if(this.cfg.showTargetControls) {
            const moveUpTarget = $(this.jqId + ' .p-picklist-target-controls .p-picklist-button-move-up');
            moveUpTarget.attr('title', moveUpAria).find('.p-button-text').text(moveUpAria);
            moveUpTarget.on("click", () => {
                this.moveUp(this.targetList);
            });
            const moveTopTarget = $(this.jqId + ' .p-picklist-target-controls .p-picklist-button-move-top');
            moveTopTarget.attr('title', moveTopAria).find('.p-button-text').text(moveTopAria);
            moveTopTarget.on("click", () => {
                this.moveTop(this.targetList);
            });
            const moveDownTarget = $(this.jqId + ' .p-picklist-target-controls .p-picklist-button-move-down');
            moveDownTarget.attr('title', moveDownAria).find('.p-button-text').text(moveDownAria);
            moveDownTarget.on("click", () => {
                this.moveDown(this.targetList);
            });
            const moveBottomTarget = $(this.jqId + ' .p-picklist-target-controls .p-picklist-button-move-bottom');
            moveBottomTarget.attr('title', moveBottomAria).find('.p-button-text').text(moveBottomAria);
            moveBottomTarget.on("click", () => {
                this.moveBottom(this.targetList);
            });
        }
    }

    /**
     * Sets up all event listeners for filtering the source and target lists.
     */
    private bindFilterEvents(): void {
        this.cfg.filterEvent = this.cfg.filterEvent||'keyup';
        this.cfg.filterDelay = this.cfg.filterDelay||300;
        this.setupFilterMatcher();

        this.sourceFilter = $(this.jqId + '_source_filter');
        this.targetFilter = $(this.jqId + '_target_filter');

        PrimeFaces.skinInput(this.sourceFilter);
        this.bindTextFilter(this.sourceFilter);

        PrimeFaces.skinInput(this.targetFilter);
        this.bindTextFilter(this.targetFilter);
    }

    /**
     * Sets up the event listeners for when text is entered into the filter input of the source or target list.
     * @param filter The filter input of the source or target list.
     */
    private bindTextFilter(filter: JQuery): void {
        if(this.cfg.filterEvent === 'enter') {
            this.bindEnterKeyFilter(filter);
        }
        else {
            this.bindFilterEvent(filter);
        }
    }

    /**
     * Sets up the event listeners for when the enter key is pressed while inside a filter input of the source or target
     * list.
     * @param filter The filter input of the source or target list.
     */
    private bindEnterKeyFilter(filter: JQuery): void {
        filter.on('keyup', (e) => {
            if (PrimeFaces.utils.blockEnterKey(e)) {
                this.filter((e.currentTarget as HTMLInputElement).value, this.getFilteredList($(e.currentTarget)));
            }
        });
    }

    /**
     * Sets up the event listeners for filtering the source and target lists.
     * @param filter The filter input of the source or target list.
     */
    private bindFilterEvent(filter: JQuery): void {
        //prevent form submit on enter key
        filter.on(this.cfg.filterEvent as string, (e) => {
            if (PrimeFaces.utils.ignoreFilterKey(e) || PrimeFaces.utils.blockEnterKey(e)) {
                return;
            }

            const input = $(e.currentTarget);

            PrimeFaces.debounce(() => this.filter(input.val() as string, this.getFilteredList(input)), this.cfg.filterDelay);
        });
    }

    /**
     * Finds and stores the filter function which is to be used for filtering the options of this pick list.
     */
    private setupFilterMatcher(): void {
        this.cfg.filterMatchMode = this.cfg.filterMatchMode||'startsWith';
        this.filterMatchers = {
            'startsWith': this.startsWithFilter
            ,'contains': this.containsFilter
            ,'endsWith': this.endsWithFilter
            ,'custom': this.cfg.filterFunction
        };

        this.filterMatcher = this.filterMatchers[this.cfg.filterMatchMode];
    }

    /**
     * Filters the available options in the source or target list.
     * @param value A value against which the available options are matched.
     * @param list The source or target list that is to be filtered.
     * @param animate If it should be animated.
     */
    filter(value: string, list: JQuery, animate?: boolean): void {
        const normalize = this.cfg.filterNormalize as boolean,
            filterValue = PrimeFaces.toSearchable(PrimeFaces.trim(value), true, normalize),
            items = list.children('li.p-picklist-item'),
            animated = animate || this.isAnimated();

        let shownItems = 0;

        if(filterValue === '') {
            items.filter(':hidden').show();
            shownItems = items.length;
        }
        else {
            for(let i = 0; i < items.length; i++) {
                const item = items.eq(i),
                itemLabel = PrimeFaces.toSearchable(item.attr('data-item-label') as string, false, normalize),
                matches = this.filterMatcher!(itemLabel, filterValue);

                if(matches) {
                    shownItems++;
                    if(animated) {
                        item.fadeIn('fast');
                    }
                    else {
                        item.show();
                    }
                }
                else if(animated) {
                    item.fadeOut('fast');
                }
                else {
                    item.hide();
                }
            }
        }

        // #15525 a menu without items is announced as an empty menu, the fading items are not done yet
        shownItems > 0 ? list.attr('role', 'menu') : list.removeAttr('role');
    }

    /**
     * Implementation of a {@link PickListCfg.filterFunction} that matches the given option when it starts with
     * the given search text.
     * @param value Text of an option.
     * @param filter Value of the filter.
     * @returns `true` when the text of the options starts with the filter value, or `false` otherwise.
     */
    startsWithFilter(value: string, filter: string): boolean {
        return value.toLowerCase().indexOf(filter) === 0;
    }

    /**
     * Implementation of a {@link PickListCfg.filterFunction} that matches the given option when it contains
     * the given search text.
     * @param value Text of an option.
     * @param filter Value of the filter.
     * @returns `true` when the text of the contains the filter value, or `false` otherwise.
     */
    containsFilter(value: string, filter: string): boolean {
        return value.toLowerCase().indexOf(filter) !== -1;
    }

    /**
     * Implementation of a {@link PickListCfg.filterFunction} that matches the given option when it ends with
     * the given search text.
     * @param value Text of an option.
     * @param filter Value of the filter.
     * @returns `true` when the text of the options ends with the filter value, or `false` otherwise.
     */
    endsWithFilter(value: string, filter: string): boolean {
        return value.indexOf(filter, value.length - filter.length) !== -1;
    }

    /**
     * Finds the list belonging to the given filter input.
     * @param filter The filter input of either the target or source list.
     * @returns The list to which the given filter input applies.
     */
    private getFilteredList(filter: JQuery): JQuery {
        return filter.hasClass('p-source-filter-input') ? this.sourceList : this.targetList;
    }

    /**
     * Adds all selected items in the source list by transferring them to the target list.
     */
    add(): void {
        const items = this.sourceList.children('li.p-picklist-item.p-state-highlight');

        this.transfer(items, this.sourceList, this.targetList, 'command');
    }

    /**
     * Adds all items to the target list by transferring all items from the source list to the target list.
     */
    addAll(): void {
        const items = this.sourceList.children('li.p-picklist-item:visible:not(.p-state-disabled)');

        this.transfer(items, this.sourceList, this.targetList, 'command');
    }

    /**
     * Removes all selected items in the target list by transferring them to the source list.
     */
    remove(): void {
        const items = this.targetList.children('li.p-picklist-item.p-state-highlight');

        this.transfer(items, this.targetList, this.sourceList, 'command');
    }

    /**
     * Removes all items in the target list by transferring all items from the target list to the source list.
     */
    removeAll(): void {
        const items = this.targetList.children('li.p-picklist-item:visible:not(.p-state-disabled)');

        this.transfer(items, this.targetList, this.sourceList, 'command');
    }

    /**
     * Moves the items that are currently selected up by one.
     * @param list The source or target list with items to move up.
     */
    moveUp(list: JQuery): void {
        const animated = this.isAnimated(),
        items = list.children('.p-state-highlight'),
        itemsCount = items.length;
        let movedCount = 0;

        // #15515 like OrderList, move nothing if a selected item is already at the top:
        // otherwise the announced count is wrong and the animated move never saves the new order
        if(itemsCount && !items.is(':first-child')) {
            this.announce(this.getAriaLabel('movedUp', undefined, { count: String(itemsCount) }));

            items.each((_i, el) => {
                const item = $(el);

                if(!item.is(':first-child')) {

                    if(animated) {
                        PrimeFaces.effects.hide(item, this.cfg.effect, { duration: this.cfg.effectSpeed, complete: () => {
                            PrimeFaces.effects.show(item.insertBefore(item.prev()), this.cfg.effect, { duration: this.cfg.effectSpeed, complete: () => {
                                movedCount++;

                                if(movedCount === itemsCount) {
                                    this.saveState();
                                    this.fireReorderEvent();
                                }
                            } });
                        } });
                    }
                    else {
                        item.hide().insertBefore(item.prev()).show();
                    }

                }
            });

            if(!animated) {
                this.saveState();
                this.fireReorderEvent();
            }
        }

    }

    /**
     * Moves the items that are currently selected to the top of the source of target list.
     * @param list The source or target list with items to move to the top.
     */
    moveTop(list: JQuery): void {
        const animated = this.isAnimated(),
        items = list.children('.p-state-highlight'),
        itemsCount = items.length;
        let movedCount = 0;

        // #15515 like OrderList, move nothing if a selected item is already at the top:
        // otherwise the announced count is wrong and the animated move never saves the new order
        if(itemsCount && !items.is(':first-child')) {
            this.announce(this.getAriaLabel('movedTop', undefined, { count: String(itemsCount) }));

            items.each((_i, el) => {
                const item = $(el);

                if(!item.is(':first-child')) {

                    if(animated) {
                        PrimeFaces.effects.hide(item, this.cfg.effect, { duration: this.cfg.effectSpeed, complete: () => {
                            PrimeFaces.effects.show(item.prependTo(item.parent()), this.cfg.effect, { duration: this.cfg.effectSpeed, complete: () => {
                                movedCount++;

                                if(movedCount === itemsCount) {
                                    this.saveState();
                                    this.fireReorderEvent();
                                }
                            } });
                        } });
                    }
                    else {
                        item.hide().prependTo(item.parent()).show();
                    }
                }
            });

            if(!animated) {
                this.saveState();
                this.fireReorderEvent();
            }
        }
    }

    /**
     * Moves the items that are currently selected down by one.
     * @param list The source or target list with items to move down.
     */
    moveDown(list: JQuery): void {
        const animated = this.isAnimated(),
        items = list.children('.p-state-highlight'),
        itemsCount = items.length;
        let movedCount = 0;

        // #15515 like OrderList, move nothing if a selected item is already at the bottom:
        // otherwise the announced count is wrong and the animated move never saves the new order
        if(itemsCount && !items.is(':last-child')) {
            this.announce(this.getAriaLabel('movedDown', undefined, { count: String(itemsCount) }));

            $(items.get().reverse()).each((_i, el) => {
                const item = $(el);

                if(!item.is(':last-child')) {
                    if(animated) {
                        PrimeFaces.effects.hide(item, this.cfg.effect, { duration: this.cfg.effectSpeed, complete: () => {
                            PrimeFaces.effects.show(item.insertAfter(item.next()), this.cfg.effect, { duration: this.cfg.effectSpeed, complete: () => {
                                movedCount++;

                                if(movedCount === itemsCount) {
                                    this.saveState();
                                    this.fireReorderEvent();
                                }
                            } });
                        } });
                    }
                    else {
                        item.hide().insertAfter(item.next()).show();
                    }
                }

            });

            if(!animated) {
                this.saveState();
                this.fireReorderEvent();
            }
        }
    }

    /**
     * Moves the items that are currently selected to the bottom of the source of target list.
     * @param list The source or target list with items to move to the bottom.
     */
    moveBottom(list: JQuery): void {
        const animated = this.isAnimated(),
        items = list.children('.p-state-highlight'),
        itemsCount = items.length;
        let movedCount = 0;

        // #15515 like OrderList, move nothing if a selected item is already at the bottom:
        // otherwise the announced count is wrong and the animated move never saves the new order
        if(itemsCount && !items.is(':last-child')) {
            this.announce(this.getAriaLabel('movedBottom', undefined, { count: String(itemsCount) }));

            items.each((_i, el) => {
                const item = $(el);

                if(!item.is(':last-child')) {

                    if(animated) {
                        PrimeFaces.effects.hide(item, this.cfg.effect, { duration: this.cfg.effectSpeed, complete: () => {
                            PrimeFaces.effects.show(item.appendTo(item.parent()), this.cfg.effect, { duration: this.cfg.effectSpeed, complete: () => {
                                movedCount++;

                                if(movedCount === itemsCount) {
                                    this.saveState();
                                    this.fireReorderEvent();
                                }
                            } });
                        } });
                    }
                    else {
                        item.hide().appendTo(item.parent()).show();
                    }
                }

            });

            if(!animated) {
                this.saveState();
                this.fireReorderEvent();
            }
        }
    }

    /**
     * Saves the current state of this component, i.e. to which list the items are currently assigned. Clears inputs and
     * repopulates them from the list states.
     */
    private saveState(): void {
        this.sourceInput.children().remove();
        this.targetInput.children().remove();

        this.generateItems(this.sourceList, this.sourceInput);
        this.generateItems(this.targetList, this.targetInput);
        this.cursorItem = null;
    }

    /**
     * Transfers the given items from the source or target list to the other list.
     * @param items Items that were transferred from one list to the other.
     * @param from List from which the items were transferred.
     * @param to List to which the items were transferred.
     * @param type Type of the action that caused the items to be transferred.
     * @param callback after transfer finished.
     */
    transfer(items: JQuery, from: JQuery, to: JQuery, type: TransferType, callback?: () => void): void {
        this.toggleDragDrop(false);
        const $this = this;
        const itemsCount = items.length;
        let transferCount = 0;

        // a moved item is not the focused item of its former list anymore, e.g. after a checkbox click,
        // otherwise it keeps the focus indicator in the other list
        if(this.focusedItem && items.is(this.focusedItem)) {
            this.removeOutline();
            this.focusedItem = null;
        }

        if(this.isAnimated()) {
            PrimeFaces.effects.hide(items, this.cfg.effect, { duration: this.cfg.effectSpeed, complete: function() {
                // #15525 moved before it gets unselected, so the buttons and the focus are updated with the moved item
                const item = $(this).appendTo(to);
                $this.unselectItem(item);

                if ($this.cfg.transferOnCheckboxClick) {
                    if (from.hasClass('p-picklist-source')) {
                        $this.selectCheckbox(item.find('div.p-chkbox-box'));
                    }
                    else {
                        $this.unselectCheckbox(item.find('div.p-chkbox-box'));
                    }
                }

                PrimeFaces.effects.show(item, $this.cfg.effect, { duration: $this.cfg.effectSpeed, complete: function() {
                    transferCount++;

                    //fire transfer when all items are transferred
                    if(transferCount == itemsCount) {
                        $this.saveState();
                        $this.fireTransferEvent(items, from, to, type);
                    }
                } });

                if (callback) {
                    callback.call($this);
                }
            } });
        }
        else {
            // #15525 moved before they get unselected, so the buttons and the focus are updated with the moved items
            items.hide().appendTo(to);

            if(this.cfg.showCheckbox) {
                items.each((_i, el) => {
                    const item = $(el);
                    this.unselectItem(item);

                    if (this.cfg.transferOnCheckboxClick) {
                        if (from.hasClass('p-picklist-source')) {
                            this.selectCheckbox(item.find('div.p-chkbox-box'));
                        }
                        else {
                            this.unselectCheckbox(item.find('div.p-chkbox-box'));
                        }
                    }
                });
            }

            items.show();

            this.saveState();
            this.fireTransferEvent(items, from, to, type);

            if (callback) {
                callback.call($this);
            }
        }
    }

    /**
     * Triggers the behavior for when pick list items are transferred from the source to the target list or vice-versa.
     * @param items Items that were transferred from one list to the other.
     * @param from List from which the items were transferred.
     * @param to List to which the items were transferred.
     * @param type Type of the action that caused the items to be transferred.
     */
    private fireTransferEvent(items: JQuery, from: JQuery, to: JQuery, type: TransferType): void {
        // #15492 announce the completed transfer to screen readers
        this.announce(this.getAriaLabel(from.hasClass('p-picklist-source') ? 'movedToTarget' : 'movedToSource', undefined, { count: String(items.length) }));
        // #15525 all items are shown now, also after an animated or a drag and drop transfer
        this.updateListRole();

        if(this.cfg.onTransfer) {
            const obj = {} as TransferData;
            obj.items = items;
            obj.from = from;
            obj.to = to;
            obj.type = type;

            this.cfg.onTransfer.call(this, obj);
        }

        if(this.hasBehavior('transfer')) {
            const isAdd = from.hasClass('p-picklist-source');

            const options = {
                params: [
                    {name: this.id + '_add', value: isAdd}
                ] as PrimeFaces.ajax.RequestParameter[],
                oncomplete: () => {
                    this.refilterSource();
                    this.refilterTarget();
                    this.toggleDragDrop(true);
                    this.updateButtonsState();
                }
            };

            items.each((_index, item) => {
                options.params.push({name: this.id + '_transferred', value: $(item).attr('data-item-value')});
            });

            this.callBehavior('transfer', options);
        }
        else {
            this.toggleDragDrop(true);
            this.updateButtonsState();
        }

        this.fireInputChanged();
    }

    /**
     * Finds the type of the given list, i.e. whether the list represents the source or target list.
     * @param element A list element to check.
     * @returns Whether the element represents the source or target list.
     */
    private getListName(element: JQuery): ListName {
        return element.parent().hasClass("p-picklist-source") ? "source" : "target";
    }

    /**
     * Triggers the behavior for when pick list items are selected.
     * @param item A pick list item that was selected.
     */
    private fireItemSelectEvent(item: JQuery): void {
        if(this.hasBehavior('select')) {
            const listName = this.getListName(item),
            inputContainer = (listName === "source") ? this.sourceInput : this.targetInput,
            ext = {
                params: [
                    {name: this.id + '_itemIndex', value: item.index()},
                    {name: this.id + '_listName', value: listName}
                ],
                onstart: () => {
                    if(!inputContainer.children().length) {
                        return false;
                    }
                    // the AJAX request is only aborted when onstart returns false
                    return true;
                }
            };

            this.callBehavior('select', ext);
        }
    }

    /**
     * Triggers the behavior for when pick list items are unselected.
     * @param item A pick list item that was unselected.
     */
    private fireItemUnselectEvent(item: JQuery): void {
        if(this.hasBehavior('unselect')) {
            const ext = {
                params: [
                    {name: this.id + '_itemIndex', value: item.index()},
                    {name: this.id + '_listName', value: this.getListName(item)}
                ]
            };

            this.callBehavior('unselect', ext);
        }
    }

    /**
     * Triggers the behavior for when pick list items are reordered.
     */
    private fireReorderEvent(): void {
        this.callBehavior('reorder');
        this.fireInputChanged();
        this.updateButtonsState();
    }

    /**
     * Triggers change events on the input fields.
     */
    private fireInputChanged(): void {
        // #11540: trigger change events on inputs for form handling
        this.targetInput.trigger("change");
        this.sourceInput.trigger("change");
    }

    /**
     * Checks whether UI actions of this pick list are animated.
     * @returns A truthy value if this pick list is animated, or a falsy value otherwise.
     */
    isAnimated(): boolean | "" | undefined {
        return (this.cfg.effect && this.cfg.effect != 'none');
    }

    /**
     * Applies the tab index to this pick list component.
     */
    private setTabIndex(): void {
        const tabindex = (this.cfg.disabled) ? '-1' : this.getTabIndex();
        this.sourceList.attr('tabindex', tabindex);
        this.targetList.attr('tabindex', tabindex);
        $(this.jqId + ' button').attr('tabindex', tabindex);
        $(this.jqId + ' .p-picklist-filter-container > input').attr('tabindex', tabindex);
    }

    /**
     * Finds the tab index of this pick list component.
     * @returns The tab index of this pick list.
     */
    private getTabIndex(): string {
        return this.cfg.tabindex||'0';
    }

    /**
     * Updates the state of all buttons of this pick list, such as whether they are disabled or enabled.
     */
    private updateButtonsState(): void {
        this.updateButtons();
    }

    /**
     * Moves the focus from a button which got disabled (e.g. "Move All to Target" after moving all items) to a list,
     * instead of letting it fall back to the document body, where screen readers lose their position. A list is used
     * instead of another button, as pressing a button again (e.g. "Move All to Target" after "Move to Target") would
     * move items unexpectedly.
     * @param button The disabled button which had the focus.
     */
    private keepFocus(button: JQuery): void {
        // the list the button worked on first, e.g. the list the items were moved from
        const fromTarget = button.is('.p-picklist-button-remove, .p-picklist-button-remove-all')
            || button.closest('.p-picklist-target-controls').length > 0;
        this.focusList(fromTarget ? [this.targetList, this.sourceList] : [this.sourceList, this.targetList]);
    }

    /**
     * Moves the focus to the first of the given lists which can take it, without announcing its focused item.
     * @param lists The source and target list in the order to try them.
     * @param force `true` to focus a list which is still empty, as the items moved to it are still being animated.
     */
    private focusList(lists: JQuery[], force?: boolean): void {
        // an empty list is not focusable
        const list = lists.find((l) => l.length && (force || l.attr('tabindex') !== '-1'));
        if (list) {
            // start at the selected or the first item of the list
            this.focusedItem = null;
            // the transfer or move is announced, not the item the list focuses
            this.keepingFocus = true;
            try {
                // without scrolling, e.g. after a click on "Move to Target" with the mouse
                list[0]!.focus({ preventScroll: true });
            }
            finally {
                this.keepingFocus = false;
            }
        }
    }

    /**
     * Enables or disables the buttons of this pick list depending on the items and the selection of the lists.
     */
    private updateButtons(): void {
        // the lists first, a button which gets disabled moves the focus to a list which can take it
        const sourceHasItems = this.sourceList.find('li.p-picklist-item:not(.p-state-disabled)').length > 0;
        const targetHasItems = this.targetList.find('li.p-picklist-item:not(.p-state-disabled)').length > 0;
        this.sourceList.attr('tabindex', sourceHasItems ? this.getTabIndex() : '-1');
        this.targetList.attr('tabindex', targetHasItems ? this.getTabIndex() : '-1');

        const addButton = $(this.jqId + ' .p-picklist-button-add');
        const sourceListButtons = $(this.jqId + ' .p-picklist-source-controls .p-button');
        const sourceSelectedItems = this.sourceList.find('li.p-state-highlight');
        if (sourceSelectedItems.length) {
            this.enableButton(addButton);

            // Handle move-up and move-down buttons separately
            const sourceMoveUpButton = $(this.jqId + ' .p-picklist-source-controls .p-picklist-button-move-up');
            const sourceMoveDownButton = $(this.jqId + ' .p-picklist-source-controls .p-picklist-button-move-down');
            const sourceMoveTopButton = $(this.jqId + ' .p-picklist-source-controls .p-picklist-button-move-top');
            const sourceMoveBottomButton = $(this.jqId + ' .p-picklist-source-controls .p-picklist-button-move-bottom');

            // Get first and last selected items
            const firstSelectedItem = sourceSelectedItems.first();
            const lastSelectedItem = sourceSelectedItems.last();

            // Check if first selected item is the first child (can't move up)
            if (firstSelectedItem.is(':first-child')) {
                this.disableButton(sourceMoveUpButton);
                this.disableButton(sourceMoveTopButton);
            }
            else {
                this.enableButton(sourceMoveUpButton);
                this.enableButton(sourceMoveTopButton);
            }

            // Check if last selected item is the last child (can't move down)
            if (lastSelectedItem.is(':last-child')) {
                this.disableButton(sourceMoveDownButton);
                this.disableButton(sourceMoveBottomButton);
            }
            else {
                this.enableButton(sourceMoveDownButton);
                this.enableButton(sourceMoveBottomButton);
            }
        }
        else {
            this.disableButton(addButton);
            this.disableButton(sourceListButtons);
        }

        const removeButton = $(this.jqId + ' .p-picklist-button-remove');
        const targetListButtons = $(this.jqId + ' .p-picklist-target-controls .p-button');
        const targetSelectedItems = this.targetList.find('li.p-state-highlight');
        if (targetSelectedItems.length) {
            this.enableButton(removeButton);

            // Handle move-up and move-down buttons separately
            const targetMoveUpButton = $(this.jqId + ' .p-picklist-target-controls .p-picklist-button-move-up');
            const targetMoveDownButton = $(this.jqId + ' .p-picklist-target-controls .p-picklist-button-move-down');
            const targetMoveTopButton = $(this.jqId + ' .p-picklist-target-controls .p-picklist-button-move-top');
            const targetMoveBottomButton = $(this.jqId + ' .p-picklist-target-controls .p-picklist-button-move-bottom');

            // Get first and last selected items
            const firstSelectedItem = targetSelectedItems.first();
            const lastSelectedItem = targetSelectedItems.last();

            // Check if first selected item is the first child (can't move up)
            if (firstSelectedItem.is(':first-child')) {
                this.disableButton(targetMoveUpButton);
                this.disableButton(targetMoveTopButton);
            }
            else {
                this.enableButton(targetMoveUpButton);
                this.enableButton(targetMoveTopButton);
            }

            // Check if last selected item is the last child (can't move down)
            if (lastSelectedItem.is(':last-child')) {
                this.disableButton(targetMoveDownButton);
                this.disableButton(targetMoveBottomButton);
            }
            else {
                this.enableButton(targetMoveDownButton);
                this.enableButton(targetMoveBottomButton);
            }
        }
        else {
            this.disableButton(removeButton);
            this.disableButton(targetListButtons);
        }

        const addAllButton = $(this.jqId + ' .p-picklist-button-add-all');
        if (sourceHasItems) {
            this.enableButton(addAllButton);
        }
        else {
            this.disableButton(addAllButton);
        }

        const removeAllButton = $(this.jqId + ' .p-picklist-button-remove-all');
        if (targetHasItems) {
            this.enableButton(removeAllButton);
        }
        else {
            this.disableButton(removeAllButton);
        }
    }

    /**
     * Reapply filtering the current source list.
     */
    private refilterSource(): void {
        this.filter(this.sourceFilter!.val() as string, this.sourceList, false);
    }

    /**
     * Reapply filtering to the current target list.
     */
    private refilterTarget(): void {
        this.filter(this.targetFilter!.val() as string, this.targetList, false);
    }

    /**
     * Disables the given button belonging to this pick list.
     * @param button A button to disable.
     */
    private disableButton(button: JQuery): void {
        // #15525 #15607 move the focus to a list before the button is disabled, so it never falls back to the body,
        // where screen readers lose their position and announce a surrounding dialog again
        const focusedButton = button.filter((_i, el) => el === document.activeElement);
        if (focusedButton.length) {
            this.keepFocus(focusedButton);
        }
        if (button.hasClass('p-state-focus')) {
            button.trigger("blur");
        }

        button.attr('disabled', 'disabled').addClass('p-state-disabled');
        button.attr('tabindex', '-1');
    }

    /**
     * Enables the given button belonging to this pick list.
     * @param button A button to enable.
     */
    private enableButton(button: JQuery): void {
        button.prop('disabled', false).removeClass('p-state-disabled');
        button.attr('tabindex', this.getTabIndex());
    }

    /**
     * Enables or disables drag and drop functionality for the pick list items.
     * Has no effect on touch devices where drag and drop is always disabled.
     * @param enable Set to true to enable drag and drop, false to disable
     */
    private toggleDragDrop(enable: boolean = false): void {
        if (PrimeFaces.env.isTouchable(this.cfg)) {
            return;
        }
        if (enable) {
            PrimeFaces.interactions.enable($(this.jqId + ' ul'), 'sortable');
        }
        else {
            PrimeFaces.interactions.disable($(this.jqId + ' ul'), 'sortable');
        }
    }

    /**
     * Updates the `role` attribute of the source and target pick list items.
     */
    private updateListRole(): void {
        this.hasShownItems(this.sourceList) ? this.sourceList.attr('role', 'menu') : this.sourceList.removeAttr('role');
        this.hasShownItems(this.targetList) ? this.targetList.attr('role', 'menu') : this.targetList.removeAttr('role');
    }

    /**
     * Checks whether the given list has items which are not hidden, e.g. by a filter. Unlike `:visible`, this does not
     * depend on the pick list itself being displayed, e.g. in a hidden dialog (#15525).
     * This relies on the inline `display` style: an item which is fading out still counts until its animation is done.
     * So this must only be called when no show or hide effect is running, e.g. from {@link fireTransferEvent} after
     * the transfer animation completed.
     * @param list The source or target list.
     * @returns `true` if the list has items which are not hidden.
     */
    private hasShownItems(list: JQuery): boolean {
        return list.children('li').filter((_i, el) => el.style.display !== 'none').length > 0;
    }

    /**
     * Announces the given text to screen readers via the aria live region.
     * @param text The text to announce.
     */
    private announce(text: string): void {
        const region = this.ariaRegion;
        // clear first, otherwise repeating the same action (e.g. move up twice) is not announced again
        region.text('');
        PrimeFaces.queueTask(() => {
            region.text(text);
        }, 100);
    }

    /**
     * Updates the `aria-grion` with the focused label text.
     */
    private updateAriaRegion(): void {
        if (!this.focusedItem || !this.focusedItem.length) {
            return;
        }
        let labelText = this.focusedItem.data('item-label');
        labelText = (labelText === undefined || labelText === null) ? '' : String(labelText);
        // #15476 do not touch the live region if the label did not change, any DOM mutation
        // of an aria-live region causes screen readers to announce it again
        if (this.ariaRegion.text() === labelText) {
            return;
        }
        this.ariaRegion.text(labelText);
    }

}
