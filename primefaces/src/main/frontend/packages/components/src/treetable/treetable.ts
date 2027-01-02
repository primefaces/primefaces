import type { PaginationState, PaginatorCfg } from "../paginator/paginator.js";

/**
 * Indicates how a row may be selected.
 * - `single`: Only a single row may be selected at any time by clicking on it. Selecting another row will
 * unselect the currently selected row.
 * - `multiple`: Multiple rows can be selected via clicking while holding the ctrl or shift key.
 * - `checkbox`: One or more rows can be selected by clicking on the checkbox next to each row.
 */
export type SelectionMode = "single" | "multiple" | "checkbox";

/**
 * The available sort order types for the tree table, see {@link TreeTable.SORT_ORDER}.
 */
export type SortOrder = "ASCENDING" | "DESCENDING" | "UNSORTED";

/**
 * If cell editing mode is enabled, whether the cell editors are loaded lazily.
 * - `eager`: Cell editors are loaded with the original page load or when the tree table is loaded.
 * - `lazy`: Cell editors are loaded via AJAX when inline editing is requested.
 */
export type CellEditMode = "eager" | "lazy";

/**
 * How the data in a tree table can be edited.
 * - `row`: A row is switched to edit mode and all cells can be edited at once.
 * - `cell`: An individual cell is switched to edit mode and can be edited.
 */
export type EditMode = "row" | "cell";

/**
 * Defines which rows are expanded when the expand icon next to a row is clicked.
 * - `self`: Only the row itself is expanded.
 * - `children`: The row and its children are expanded.
 */
export type ExpandMode = "children" | "self";

/**
 * The resize behavior of the columns.
 * - `fit`: The width of the next column changes, the width of the table stays the same.
 * - `expand`: The width of the table changes.
 */
export type ResizeMode = "fit" | "expand";

/**
 * Describes a sorting operation of the tree table.
 */
export interface SortMeta {
    /** ID of the column to sort by. */
    col: string;
    /** How to sort by the column, one of the values of {@link TreeTable.SORT_ORDER}. */
    order: number;
}

/**
 * The configuration for the {@link TreeTable} component.
 */
export interface TreeTableCfg extends PrimeFaces.component.DeferredComponentCfg {
    /** When true columns can be unsorted upon clicking sort. */
    allowUnsorting: boolean;
    /** Whether cell editors are loaded lazily. */
    cellEditMode: CellEditMode;
    /** Separator text to use in output mode of editable cells with multiple components. */
    cellSeparator: string;
    /** Disables text selection on row click. */
    disabledTextSelection: boolean;
    /** If editing is enables and whether entire rows or individual cells can be edited. */
    editMode: EditMode;
    /** Whether data in this data table can be edited. */
    editable: boolean;
    /** Event that triggers row/cell editing. */
    editInitEvent: string;
    /** Prefix of the event namespace used by the tree table. */
    event: string;
    /**
     * Updates children only when set to `children` or the node itself with children when set to `self` on node
     * expand.
     */
    expandMode: ExpandMode;
    /** Whether filtering is enabled on this tree table. */
    filter: boolean;
    /** Delay in milliseconds the filtering. */
    filterDelay: number;
    /** Event that trigger the tree table to be filtered. */
    filterEvent: string;
    /** Columns are resized live in this mode without using a resize helper. */
    liveResize: boolean;
    /** Whether multi sort (filtering by multiple columns) is enabled. */
    multiSort: boolean;
    /** Whether native checkbox elements should be used for selection. */
    nativeElements: boolean;
    /** Type of the row nodes of this tree table. */
    nodeType: string;
    /** When pagination is enabled: The paginator configuration for the paginator. */
    paginator: PrimeFaces.component.PartialComponentCfg<PaginatorCfg>;
    /** Defines if selections should propagate up. */
    propagateSelectionUp: boolean;
    /** Defines if selections should propagate down. */
    propagateSelectionDown: boolean;
    /** Defines if columns can be resized or not. */
    resizableColumns: boolean;
    /** Defines the resize behavior of the columns. */
    resizeMode: ResizeMode;
    /** Saves the changes in cell editing on blur, when set to false changes are discarded. */
    saveOnCellBlur: boolean;
    /** Height of scrollable data, e.g. `200`, `50%` or `20vh`. */
    scrollHeight: string;
    /** Width of scrollable data, e.g. `200` or `50%`. */
    scrollWidth: string;
    /** Whether or not the data should be scrollable. */
    scrollable: boolean;
    /** How rows may be selected. */
    selectionMode: SelectionMode;
    /** `true` if sorting is enabled on the data table, `false` otherwise. */
    sorting: boolean;
    /** IDs of the columns by which to order. Order by the first column, then by the second, etc. */
    sortMetaOrder: string[];
    /** Sticky header stays in window viewport during scrolling. */
    stickyHeader: boolean;
}

/**
 * __PrimeFaces TreeTable Component__
 *
 * TreeTable is used for displaying hierarchical data in tabular format.
 */
export class TreeTable<Cfg extends TreeTableCfg = TreeTableCfg> extends PrimeFaces.component.DeferredComponent<Cfg> {

    /**
     * Map between the sort order names and the multiplier for the comparator.
     */
    static SORT_ORDER: Record<SortOrder, -1 | 0 | 1> = {
        ASCENDING: 1,
        DESCENDING: -1,
        UNSORTED: 0
    };

    /** Localized message for sorting items in ascending order. */
    ascMessage?: string;
    /** Localized message for sorting items in descending order. */
    descMessage?: string;
    /** The DOM element for the main TABLE element. */
    bodyTable: JQuery = $();
    /** The DOM element for the clone of the table head. */
    clone: JQuery = $();
    /** Whether the width of all columns needs to stay fixed. */
    columnWidthsFixed?: boolean;
    /** DOM element of the table cell for which the context menu was opened, set by the data table. */
    contextMenuCell?: JQuery;
    /** The DOM element for the currently selected cell, when using inline editing. */
    currentCell?: JQuery | null;
    /**
     * The DOM element for the row at the cursor position, used for selecting multiple rows when holding the shift
     * key.
     */
    cursorNode?: JQuery;
    /** The DOM element for the TD columns in the table footer. */
    footerCols: JQuery = $();
    /** The DOM element for the TABLE element of the footer. */
    footerTable: JQuery = $();
    /** The DOM element for the TH columns in the header. */
    headerCols: JQuery = $();
    /** The DOM element for the TABLE element of the header. */
    headerTable: JQuery = $();
    /** The DOM element for the hidden input storing the selected rows. */
    jqSelection: JQuery = $();
    /** CSS unit for the right margin of this tree table, determined from the scrollbar width. */
    marginRight?: string;
    /** Localized message for displaying the rows unsorted. */
    otherMessage?: string;
    /** The paginator component instance used for filtering. */
    paginator?: PrimeFaces.Component<"Paginator">;
    /** Whether the scroll height was specified in percent. */
    percentageScrollHeight?: boolean | "";
    /** Whether the scroll width was specified in percent. */
    percentageScrollWidth?: boolean | "";
    /** The height of the visible scroll area relative to the total height of this tree table. */
    relativeHeight?: number;
    /** Array storing the current widths for each resizable column. */
    resizableState?: string[];
    /** The set-timeout timer ID of the timer used for resizing. */
    resizeTimeout?: number;
    /** INPUT element storing the current widths for each resizable column. */
    resizableStateHolder?: JQuery;
    /** The DOM element for the draggable handle for resizing columns. */
    resizerHelper: JQuery = $();
    /** The DOM element for the scrollable DIV with the body table. */
    scrollBody: JQuery = $();
    /** The DOM element for the scrollable DIV with the footer table. */
    scrollFooter: JQuery = $();
    /** The DOM element for the container DIV of the footer table. */
    scrollFooterBox: JQuery = $();
    /** The DOM element for the scrollable DIV with the header table. */
    scrollHeader: JQuery = $();
    /** The DOM element for the container DIV of the header table. */
    scrollHeaderBox: JQuery = $();
    /** The DOM element for the hidden input storing the current scroll position. */
    scrollStateHolder?: JQuery;
    /** The value of the {@link scrollStateHolder}. */
    scrollStateVal?: string | null;
    /** A list of node paths of the currently selected rows. */
    selections: string[] = [];
    /** The DOM elements for the list of sortable columns. */
    sortableColumns: JQuery = $();
    /** List of criteria by which to filter this table. */
    sortMeta: SortMeta[] = [];
    /** The DOM element for the container with the sticky header. */
    stickyContainer: JQuery = $();
    /** The DOM element for the table body of this tree table. */
    tbody: JQuery = $();
    /** The DOM element for the table header of this tree table. */
    thead: JQuery = $();
    /** The DOM element for the clone of the table header. */
    theadClone: JQuery = $();

    override init(cfg: PrimeFaces.component.PartialComponentCfg<Cfg>): void {
        super.init(cfg);
        this.thead = $(this.jqId + '_head');
        this.tbody = $(this.jqId + '_data');
        this.cfg.expandMode = this.cfg.expandMode || "children";
        this.cfg.propagateSelectionUp = (this.cfg.propagateSelectionUp === undefined) ? true : this.cfg.propagateSelectionUp;
        this.cfg.propagateSelectionDown = (this.cfg.propagateSelectionDown === undefined) ? true : this.cfg.propagateSelectionDown;

        this.renderDeferred();
    }

    protected override _render(): void {
        if (this.cfg.scrollable) {
            this.setupScrolling();
        }

        if (this.cfg.filter) {
            this.setupFiltering();
        }

        if (this.cfg.resizableColumns) {
            this.resizableStateHolder = $(this.jqId + '_resizableColumnState');
            this.resizableState = [];

            if (this.resizableStateHolder.attr('value')) {
                this.resizableState = (this.resizableStateHolder.val() as string).split(',');
            }

            this.setupResizableColumns();
        }

        if (this.cfg.stickyHeader) {
            PrimeFaces.queueTask(() => { this.setupStickyHeader(); }, 1);
        }

        if (this.cfg.editable) {
            this.bindEditEvents();
        }

        this.bindEvents();
    }

    override refresh(cfg: PrimeFaces.component.PartialComponentCfg<Cfg>): void {
        this.columnWidthsFixed = false;
        this.scrollStateVal = this.scrollStateHolder ? this.scrollStateHolder.val() as string | undefined : null;

        super.refresh(cfg);
    }

    /**
     * Sets up all event listeners that are required by this component.
     */
    bindEvents(): void {
        const togglerSelector = '> tr > td:first-child > .p-treetable-toggler';

        //expand and collapse
        this.tbody.off('click.treeTable-toggle', togglerSelector)
            .on('click.treeTable-toggle', togglerSelector, null, (e) => {
                const toggler = $(e.currentTarget),
                    node = toggler.closest('tr');

                if (!node.data('processing')) {
                    node.data('processing', true);

                    if (node.attr('aria-expanded') !== 'true')
                        this.expandNode(node);
                    else
                        this.collapseNode(node);
                }
            });

        //selection
        if (this.cfg.selectionMode) {
            this.jqSelection = $(this.jqId + '_selection');
            const selectionValue = this.jqSelection.val() as string;
            this.selections = selectionValue === "" ? [] : selectionValue.split(',');
            this.cfg.disabledTextSelection = this.cfg.disabledTextSelection === false ? false : true;

            this.bindSelectionEvents();
        }

        if (this.cfg.sorting) {
            this.bindSortEvents();
        }

        if (this.cfg.paginator) {
            this.cfg.paginator.paginate = (newState: PaginationState) => {
                this.handlePagination(newState);
            };

            this.paginator = new PrimeFaces.component.Paginator();
            this.paginator.init(this.cfg.paginator);
            this.paginator.bindSwipeEvents(this.jq, this.cfg);
        }

        //double click
        if (this.hasBehavior('dblselect')) {
            const rowSelector = '> tr.p-treetable-selectable-node';
            this.tbody.off('dblclick.treeTable', rowSelector).on('dblclick.treeTable', rowSelector, null, (e) => {
                this.onRowDblclick(e, $(e.currentTarget));
            });
        }
    }

    /**
     * Sets up all event listeners required for the standard filters. Also skins the filter inputs.
     */
    setupFiltering(): void {
        const filterColumns = this.thead.find('> tr > th.p-filter-column');
        this.cfg.filterEvent = this.cfg.filterEvent || 'keyup';
        this.cfg.filterDelay = this.cfg.filterDelay || 300;

        filterColumns.children('.p-column-filter').each((_i, el) => {
            const filter = $(el);

            if (filter.is("input[type='search']")) {
                PrimeFaces.skinInput(filter);
                this.bindTextFilter(filter);
            }
            else {
                PrimeFaces.skinSelect(filter);
                this.bindChangeFilter(filter);
            }
        });
        // ARIA labels for filters
        filterColumns.each((_i, el) => {
            const filterColumn = $(el);
            const filter = filterColumn.find(':input');
            const title = filterColumn.find('.p-column-title');

            if (filter && title) {
                filter.attr('aria-label', this.getLabel('filter') + " " + title.text());
            }
        });
    }

    /**
     * Clear the filter input of this tree table and shows all rows again.
     */
    clearFilters(): void {
        const resetInputFields = (inputFields: JQuery): void => {
            inputFields.val('');
        };

        const resetComponent = (componentElement: JQuery): void => {
            const component = PrimeFaces.getComponentById(componentElement.attr('id')!);
            if (component && 'resetValue' in component && typeof component.resetValue === 'function') {
                component.resetValue(true);
            } else {
                resetInputFields(componentElement.find(':input:not(:disabled):not([readonly]), textarea:not(:disabled):not([readonly])'));
            }
        };

        const standardFilters = this.thead.find('> tr > th.p-filter-column > .p-column-filter:not(:disabled):not([readonly])');
        resetInputFields(standardFilters);

        const customFilters = this.thead.find('> tr > th.p-filter-column > .p-column-customfilter');
        customFilters.each((_i, el) => {
            const componentElement = $(el).find('.p-component');
            if (componentElement.length > 0) {
                resetComponent(componentElement);
            } else {
                resetInputFields($(el).find(':input:not(:disabled):not([readonly]), textarea:not(:disabled):not([readonly])'));
            }
        });

        const globalFilter = $(this.jqId + '\\:globalFilter');
        resetInputFields(globalFilter);

        this.filter();
    }

    /**
     * Sets up the event listeners required for filtering this tree table, filtering either when enter is pressed or
     * when the {@link TreeTableCfg.filterEvent | configured event} occurs.
     * @param filter The filter input field.
     */
    bindTextFilter(filter: JQuery): void {
        if (this.cfg.filterEvent === 'enter')
            this.bindEnterKeyFilter(filter);
        else
            this.bindFilterEvent(filter);

        // #8113 clear 'x' event handler
        this.bindClearFilterEvent(filter);

        // #7562 draggable columns cannot be filtered with touch
        if (PrimeFaces.env.isTouchable(this.cfg)) {
            filter.on('touchstart', (e) => {
                e.stopPropagation();
            });
        }
    }

    /**
     * Sets up the event listeners required for filtering this tree table when the filter input has changed.
     * @param filter The filter input field.
     */
    bindChangeFilter(filter: JQuery): void {
        filter.on('change', () => {
            this.filter();
        });
    }

    /**
     * Sets up the event listeners required for filtering this tree table when the enter key is pressed.
     * @param filter The filter input field.
     */
    bindEnterKeyFilter(filter: JQuery): void {
        filter.off('keydown').on('keydown', (e) => {
            if (PrimeFaces.utils.blockEnterKey(e)) {
                this.filter();
            }
        });
    }

    /**
     * Sets up the 'search' event which for HTML5 text search fields handles the clear 'x' button.
     * @param filter INPUT element of the text filter.
     */
    bindClearFilterEvent(filter: JQuery): void {
        filter.off('search').on('search', (e) => {
            // only care when 'X'' is clicked
            if ($(e.currentTarget).val() == "") {
                this.filter();
            }
        });
    }

    /**
     * Sets up the event listeners required for filtering this tree table.
     * @param filter The filter input field.
     */
    bindFilterEvent(filter: JQuery): void {
        filter.on(this.cfg.filterEvent + '.treeTable', (e) => {
            //prevent form submit on enter key
            if (e.key && (PrimeFaces.utils.ignoreFilterKey(e) || PrimeFaces.utils.blockEnterKey(e))) {
                return;
            }

            PrimeFaces.debounce(() => this.filter(), this.cfg.filterDelay);
        });
    }

    /**
     * Reads the current value of the filter input and performs a filtering operation. Sends an AJAX requests to the
     * server and updates this tree table with the result. Also invokes the appropriate behaviors.
     */
    filter(): void {
        const options: PrimeFaces.ajax.Configuration = {
            source: this.getId(),
            update: this.getId(),
            process: this.getId(),
            formId: this.getParentFormId(),
            params: [{ name: this.id + '_filtering', value: true },
                { name: this.id + '_encodeFeature', value: true }],
            onsuccess: (responseXML, status, xhr) => {
                PrimeFaces.ajax.Response.handle(responseXML, status, xhr, {
                    component: this,
                    handle: (content) => {
                        this.tbody.html(content);
                    }
                });

                return true;
            },
            oncomplete: (_xhr, _status, args) => {
                const paginator = this.getPaginator();
                if (args && args.totalRecords !== undefined) {
                    if (paginator) {
                        paginator.setTotalRecords(args.totalRecords as number);
                    }
                }
            }
        };

        PrimeFaces.utils.trackLoading(this, options);

        if (this.hasBehavior('filter')) {
            this.callBehavior('filter', options);
        }
        else {
            PrimeFaces.ajax.Request.handle(options);
        }
    }

    /**
     * Handles a pagination event by updating this tree table and invoking the appropriate behaviors.
     * @param newState The new pagination state to apply.
     */
    handlePagination(newState: PaginationState): void {
        const options: PrimeFaces.ajax.Configuration = {
            source: this.getId(),
            update: this.getId(),
            process: this.getId(),
            params: [
                { name: this.id + '_encodeFeature', value: true },
                { name: this.id + '_pagination', value: true },
                { name: this.id + '_first', value: newState.first },
                { name: this.id + '_rows', value: newState.rows }
            ],
            onsuccess: (responseXML, status, xhr) => {
                PrimeFaces.ajax.Response.handle(responseXML, status, xhr, {
                    component: this,
                    handle: (content) => {
                        this.tbody.html(content);
                    }
                });

                return true;
            },
            oncomplete: () => {
                this.paginator!.cfg.page = newState.page;
                this.paginator!.updateUI();
            }
        };

        PrimeFaces.utils.trackLoading(this, options);

        if (this.hasBehavior('page')) {
            this.callBehavior('page', options);
        }
        else {
            PrimeFaces.ajax.Request.handle(options);
        }
    }

    /**
     * Returns the paginator instance if any is exists.
     * @return The paginator instance for this component, or `undefined` if paging is not enabled.
     */
    getPaginator(): PrimeFaces.Component<"Paginator"> | undefined {
        return this.paginator;
    }

    /**
     * Sets up all events listeners required for selecting one or multiple rows of this tree table.
     */
    bindSelectionEvents(): void {
        const rowSelector = '> tr.p-treetable-selectable-node';

        this.tbody.off('mouseenter.treeTable mouseleave.treeTable click.treeTable', rowSelector)
            .on('mouseenter.treeTable', rowSelector, null, (e) => {
                $(e.currentTarget).addClass('p-state-hover');
            })
            .on('mouseleave.treeTable', rowSelector, null, (e) => {
                $(e.currentTarget).removeClass('p-state-hover');
            })
            .on('click.treeTable', rowSelector, null, (e) => {
                this.onRowClick(e, $(e.currentTarget));
            });

        if (this.isCheckboxSelection()) {
            const checkboxSelector = this.cfg.nativeElements ? '> tr.p-treetable-selectable-node > td:first-child :checkbox' :
                '> tr.p-treetable-selectable-node > td:first-child div.p-checkbox-box';

            this.tbody.off('click.treeTable-checkbox mouseenter.treeTable-checkbox mouseleave.treeTable-checkbox', checkboxSelector)
                .on('mouseenter.treeTable-checkbox', checkboxSelector, null, (e) => {
                    $(e.currentTarget).addClass('p-state-hover');
                })
                .on('mouseleave.treeTable-checkbox', checkboxSelector, null, (e) => {
                    $(e.currentTarget).removeClass('p-state-hover');
                })
                .on('click.treeTable-checkbox', checkboxSelector, null, (e) => {
                    const node = $(e.currentTarget).closest('tr.p-treetable-selectable-node');
                    this.toggleCheckboxNode(node);
                });


            //initial partial selected visuals
            if (this.cfg.nativeElements) {
                this.indeterminateNodes(this.tbody.children('tr.p-treetable-partialselected'));
            }
        }
    }

    /**
     * Sets up all events listeners required for sorting the rows of this tree table.
     */
    bindSortEvents(): void {
        let hasAriaSort = false;

        this.cfg.multiSort = this.cfg.multiSort || false;
        this.cfg.allowUnsorting = this.cfg.allowUnsorting || false;
        this.sortMeta = [];

        //aria messages
        this.ascMessage = this.getAriaLabel('datatable.sort.ASC');
        this.descMessage = this.getAriaLabel('datatable.sort.DESC');
        if (this.cfg.allowUnsorting) {
            this.otherMessage = this.getAriaLabel('datatable.sort.NONE');
        }
        else {
            this.otherMessage = this.getAriaLabel('datatable.sort.ASC');
        }

        this.sortableColumns = this.thead.find('> tr > th.p-sortable-column');

        this.sortableColumns.each((_i, el) => {
            const columnHeader = $(el),
                columnHeaderId = columnHeader.attr('id')!,
                sortIcon = columnHeader.children('span.p-treetable-sort-icon'),
                ariaLabel = columnHeader.attr('aria-label');
            let sortOrder: number | null = null;

            if (sortIcon.hasClass('p-treetable-sort-asc-icon')) {
                sortOrder = TreeTable.SORT_ORDER.ASCENDING;
                columnHeader.attr('aria-label', this.getSortMessage(ariaLabel, this.descMessage));
                if (!hasAriaSort) {
                    columnHeader.attr('aria-sort', 'ascending');
                    hasAriaSort = true;
                }
            }
            else if (sortIcon.hasClass('p-treetable-sort-desc-icon')) {
                sortOrder = TreeTable.SORT_ORDER.DESCENDING;
                columnHeader.attr('aria-label', this.getSortMessage(ariaLabel, this.otherMessage));
                if (!hasAriaSort) {
                    columnHeader.attr('aria-sort', 'descending');
                    hasAriaSort = true;
                }
            }
            else {
                sortOrder = TreeTable.SORT_ORDER.UNSORTED;
                columnHeader.attr('aria-label', this.getSortMessage(ariaLabel, this.ascMessage));
                if (!hasAriaSort) {
                    columnHeader.attr('aria-sort', 'other');
                    hasAriaSort = true;
                }
            }

            columnHeader.data('sortorder', sortOrder);

            if (this.cfg.multiSort && this.cfg.sortMetaOrder) {
                const resolvedSortMetaIndex = $.inArray(columnHeaderId, this.cfg.sortMetaOrder);

                this.sortMeta[resolvedSortMetaIndex] = {
                    col: columnHeaderId,
                    order: sortOrder
                };
            }
        });

        this.sortableColumns.on('mouseenter.treeTable', (e) => {
            $(e.currentTarget).addClass('p-state-hover');
        })
        .on('mouseleave.treeTable', (e) => {
            $(e.currentTarget).removeClass('p-state-hover');
        })
        .on('click.treeTable', (e, metaKeyOn?: boolean) => {
            if (!this.shouldSort(e, e.currentTarget)) {
                return;
            }

            PrimeFaces.clearSelection();

            const columnHeader = $(e.currentTarget),
                sortOrderData = columnHeader.data('sortorder'),
                sortOrder = (sortOrderData === TreeTable.SORT_ORDER.UNSORTED) ? TreeTable.SORT_ORDER.ASCENDING :
                    (sortOrderData === TreeTable.SORT_ORDER.ASCENDING) ? TreeTable.SORT_ORDER.DESCENDING :
                        this.cfg.allowUnsorting ? TreeTable.SORT_ORDER.UNSORTED : TreeTable.SORT_ORDER.ASCENDING,
                metaKey = e.metaKey || e.ctrlKey || metaKeyOn;

            if (!this.cfg.multiSort || !metaKey) {
                this.sortMeta = [];
            }

            this.addSortMeta({
                col: columnHeader.attr('id')!,
                order: sortOrder
            });

            this.sort(columnHeader, sortOrder, this.cfg.multiSort && metaKey);
        });

        this.updateSortPriorityIndicators();
    }

    override bindContextMenu(
        menuComponent: PrimeFaces.component.ContextMenuLikeComponent,
        targetComponent: this,
        targetId: string,
        cfg: PrimeFaces.component.PartialComponentCfg<PrimeFaces.component.ContextMenuLikeComponentCfg>
    ): void {
        const targetSelector = targetId + ' .p-treetable-data > ' + (cfg.nodeType ? 'tr.p-treetable-selectable-node.' + cfg.nodeType : 'tr.p-treetable-selectable-node');
        const targetEvent = cfg.event + '.treetable' + this.id;

        $(document).off(targetEvent, targetSelector).on(targetEvent, targetSelector, null, (e) => {
            const isContextMenuDelayed = targetComponent.onRowRightClick(e, $(e.currentTarget), () => {
                menuComponent.show(e);
            });

            if (isContextMenuDelayed) {
                e.preventDefault();
                e.stopPropagation();
            }
        });
        this.addDestroyListener(() => {
            $(document).off(targetEvent);
        });
    }

    /**
     * Sets up the CSS and event listeners for the sticky header feature, if it is enabled.
     */
    setupStickyHeader(): void {
        const table = this.thead.parent(),
            offset = table.offset()!,
            orginTableContent = this.jq.children('table');

        this.stickyContainer = $('<div class="p-treetable p-treetable-sticky p-component"><table></table></div>');
        this.clone = this.thead.clone(false);
        this.stickyContainer.children('table').append(table.children('colgroup').clone(), this.thead);
        table.append(this.clone);

        this.stickyContainer.css({
            position: 'absolute',
            width: table.outerWidth() + 'px',
            top: offset.top + 'px',
            left: offset.left + 'px',
            'z-index': PrimeFaces.nextZindex()
        });

        this.jq.prepend(this.stickyContainer);

        if (this.cfg.resizableColumns) {
            this.relativeHeight = 0;
        }

        PrimeFaces.utils.registerScrollHandler(this, 'scroll.' + this.id + '_align', () => {
            const scrollTop = $(window).scrollTop()!,
                tableOffset = table.offset()!;

            if (scrollTop > tableOffset.top) {
                this.stickyContainer.css({
                    'position': 'fixed',
                    'top': '0px'
                })
                .addClass('p-sticky');

                if (this.cfg.resizableColumns) {
                    this.relativeHeight = scrollTop - tableOffset.top;
                }

                if (scrollTop >= (tableOffset.top + this.tbody.height()!))
                    this.stickyContainer.hide();
                else
                    this.stickyContainer.show();
            }
            else {
                this.stickyContainer.css({
                    'position': 'absolute',
                    'top': tableOffset.top + 'px'
                })
                .removeClass('p-sticky');

                if (this.stickyContainer.is(':hidden')) {
                    this.stickyContainer.show();
                }

                if (this.cfg.resizableColumns) {
                    this.relativeHeight = 0;
                }
            }
        });

        PrimeFaces.utils.registerResizeHandler(this, 'resize.sticky-' + this.id, null, (e) => {
            const _delay = e.data.delay || 0;

            if (_delay !== null && typeof _delay === 'number' && _delay > -1) {
                if (this.resizeTimeout) {
                    clearTimeout(this.resizeTimeout);
                }

                this.stickyContainer.hide();
                this.resizeTimeout = PrimeFaces.queueTask(() => {
                    this.stickyContainer.css('left', orginTableContent.offset()!.left + 'px');
                    this.stickyContainer.width(table.outerWidth()!);
                    this.stickyContainer.show();
                }, _delay);
            }
            else {
                this.stickyContainer.width(table.outerWidth()!);
            }
        // @ts-expect-error registerResizeHandler passes params as the event data, it is not typed as such
        }, { delay: null });

        //filter support
        this.clone.find('.p-column-filter').prop('disabled', true);
    }

    /**
     * Sets up all events listeners required for editing entire rows or individual cells.
     */
    bindEditEvents(): void {
        this.cfg.cellSeparator = this.cfg.cellSeparator || ' ';
        this.cfg.saveOnCellBlur = (this.cfg.saveOnCellBlur === false) ? false : true;

        if (this.cfg.editMode === 'row') {
            // the links, not their icons: a click on the padding of a link counts too
            const rowEditorSelector = '> tr > td > div.p-row-editor > a';
            this.tbody.off('click.treetable', rowEditorSelector)
                .on('click.treetable', rowEditorSelector, null, (e) => {
                    const element = $(e.currentTarget),
                        row = element.closest('tr');

                    // tr.p-row-editing swaps pencil and check / close (treetable.css)
                    if (element.hasClass('p-row-editor-pencil')) {
                        this.switchToRowEdit(row);
                    }
                    else if (element.hasClass('p-row-editor-check')) {
                        this.saveRowEdit(row);
                    }
                    else if (element.hasClass('p-row-editor-close')) {
                        this.cancelRowEdit(row);
                    }

                    e.preventDefault();
                });
        }
        else if (this.cfg.editMode === 'cell') {
            this.jq.addClass('p-treetable-cell-edit');

            const cellSelector = '> tr > td.p-editable-column';
            const editEvent = (this.cfg.editInitEvent !== 'click') ? this.cfg.editInitEvent + '.treetable-cell click.treetable-cell' : 'click.treetable-cell';

            this.tbody.off(editEvent, cellSelector)
                .on(editEvent, cellSelector, null, (e) => {
                    if (!$(e.target).is('span.p-treetable-toggler.p-c')) {
                        const item = $(e.currentTarget);
                        const cell = item.hasClass('p-editable-column') ? item : item.closest('.p-editable-column');

                        if (!cell.hasClass('p-cell-editing') && e.type === this.cfg.editInitEvent) {
                            this.showCellEditor($(e.currentTarget));
                        }
                    }
                });

            // save/cancel on mouseup to queue the event request before whatever was clicked reacts
            $(document).off('mouseup.treetable-cell-blur' + this.id)
                .on('mouseup.treetable-cell-blur' + this.id, (e: JQuery.TriggeredEvent) => {
                    // ignore if not editing
                    if (!this.currentCell)
                        return;

                    const currentCell = $(this.currentCell);
                    const target = $(e.target);

                    // ignore clicks inside edited cell
                    if (currentCell.is(target) ||
                        // @ts-expect-error @types/jquery is wrong, "has" accepts a JQuery instance
                        currentCell.has(target).length)
                        return;

                    // ignore clicks inside input overlays like calendar popups etc
                    let ignoredOverlay = '.p-input-overlay, .p-editor-popup, #keypad-div, .clr-picker';
                    // and menus - in case smth like menubutton is inside the table
                    ignoredOverlay += ', .p-menuitem, .p-menuitem-link';
                    // and blockers
                    ignoredOverlay += ', .p-blockui, .blockUI';
                    if (target.is(ignoredOverlay) || target.closest(ignoredOverlay).length)
                        return;

                    if (this.cfg.saveOnCellBlur)
                        this.saveCell(this.currentCell);
                    else
                        this.doCellEditCancelRequest(this.currentCell);
                });
            this.addDestroyListener(() => {
                $(document).off('mouseup.treetable-cell-blur' + this.id);
            });
        }
    }

    /**
     * Sort this tree table by the given column, either in ascending or descending order.
     * @param columnHeader A column to sort by, must be a TH element of the THEAD.
     * @param order Whether to sort the rows in ascending or descending order, one of the values of
     * {@link TreeTable.SORT_ORDER}.
     * @param multi `true` if sorting by multiple columns is enabled, or `false` otherwise.
     */
    sort(columnHeader: JQuery, order: number, multi?: boolean): void {
        const options: PrimeFaces.ajax.Configuration = {
            source: this.getId(),
            update: this.getId(),
            process: this.getId(),
            formId: this.getParentFormId(),
            params: [
                { name: this.id + '_encodeFeature', value: true },
                { name: this.id + '_sorting', value: true }
            ],
            onsuccess: (responseXML, status, xhr) => {
                PrimeFaces.ajax.Response.handle(responseXML, status, xhr, {
                    component: this,
                    handle: (content) => {
                        this.tbody.html(content);

                        if (!multi) {
                            columnHeader.siblings().filter('.p-state-active').removeData('sortorder').removeClass('p-state-active')
                                .find('.p-treetable-sort-icon').removeClass('p-treetable-sort-asc-icon p-treetable-sort-desc-icon');
                        }

                        columnHeader.addClass('p-state-active').data('sortorder', order);
                        const sortIcon = columnHeader.find('.p-treetable-sort-icon'),
                            ariaLabel = columnHeader.attr('aria-label');

                        if (order === TreeTable.SORT_ORDER.DESCENDING) {
                            sortIcon.removeClass('p-treetable-sort-asc-icon').addClass('p-treetable-sort-desc-icon');
                            columnHeader.attr('aria-sort', 'descending').attr('aria-label', this.getSortMessage(ariaLabel, this.otherMessage));
                            $(PrimeFaces.escapeClientId(columnHeader.attr('id') + '_clone')).attr('aria-sort', 'descending')
                                .attr('aria-label', this.getSortMessage(ariaLabel, this.otherMessage));
                        } else if (order === TreeTable.SORT_ORDER.ASCENDING) {
                            sortIcon.removeClass('p-treetable-sort-desc-icon').addClass('p-treetable-sort-asc-icon');
                            columnHeader.attr('aria-sort', 'ascending').attr('aria-label', this.getSortMessage(ariaLabel, this.descMessage));
                            $(PrimeFaces.escapeClientId(columnHeader.attr('id') + '_clone')).attr('aria-sort', 'ascending')
                                .attr('aria-label', this.getSortMessage(ariaLabel, this.descMessage));
                        } else {
                            sortIcon.removeClass('p-treetable-sort-asc-icon p-treetable-sort-desc-icon');
                            columnHeader.removeClass('p-state-active').attr('aria-sort', 'other')
                                .attr('aria-label', this.getSortMessage(ariaLabel, this.ascMessage));
                            $(PrimeFaces.escapeClientId(columnHeader.attr('id') + '_clone')).attr('aria-sort', 'other')
                                .attr('aria-label', this.getSortMessage(ariaLabel, this.ascMessage));
                        }

                        this.updateSortPriorityIndicators();
                    }
                });

                return true;
            },
            oncomplete: (_xhr, _status, args) => {
                if (this.cfg.selectionMode && args!.selection) {
                    this.selections = (args!.selection as string).split(',');
                    this.writeSelections();
                }
            }
        };

        options.params!.push({ name: this.id + '_sortKey', value: this.joinSortMetaOption('col') });
        options.params!.push({ name: this.id + '_sortDir', value: this.joinSortMetaOption('order') });

        PrimeFaces.utils.trackLoading(this, options);

        if (this.hasBehavior('sort')) {
            this.callBehavior('sort', options);
        }
        else {
            PrimeFaces.ajax.Request.handle(options);
        }
    }

    /**
     * Expands the given row of this tree table.
     * @param node A node to expand, must be a TR element.
     */
    expandNode(node: JQuery): void {
        const nodePath = node.attr('data-nodepath'),
            options: PrimeFaces.ajax.Configuration = {
                source: this.getId(),
                process: this.getId(),
                update: this.getId(),
                params: [
                    { name: this.id + '_encodeFeature', value: true },
                    { name: this.id + '_expand', value: nodePath }
                ],
                onsuccess: (responseXML, status, xhr) => {
                    PrimeFaces.ajax.Response.handle(responseXML, status, xhr, {
                        component: this,
                        handle: (content) => {
                            if (this.cfg.expandMode === "self")
                                node.replaceWith(content);
                            else
                                node.after(content);

                            node.attr('aria-expanded', 'true');
                            this.indeterminateNodes(this.tbody.children('tr.p-treetable-partialselected'));

                            if (this.cfg.scrollable) {
                                this.alignScrollBody();
                            }
                        }
                    });

                    return true;
                },
                oncomplete: (_xhr, _status, args) => {
                    node.data('processing', false);
                    this.updateVerticalScroll();
                    this.addDescendantsToSelection(args);
                }
            };

        PrimeFaces.utils.trackLoading(this, options, node);

        if (this.hasBehavior('expand')) {
            this.callBehavior('expand', options);
        }
        else {
            PrimeFaces.ajax.Request.handle(options);
        }
    }

    /**
     * Collapses the given row of this tree table.
     * @param node A node to collapse, must be a TR element.
     */
    collapseNode(node: JQuery): void {
        const nodePath = node.attr('data-nodepath'),
            nextNodes = node.nextAll();

        for (let i = 0; i < nextNodes.length; i++) {
            const nextNode = nextNodes.eq(i),
                nextNodePath = nextNode.attr('data-nodepath')!;

            if (nextNodePath.indexOf(nodePath + '_') === 0) {
                nextNode.remove();
            }
            else {
                break;
            }
        }

        node.attr('aria-expanded', 'false');
        node.data('processing', false);

        if (this.cfg.scrollable) {
            this.alignScrollBody();
        }

        const options: PrimeFaces.ajax.Configuration = {
            source: this.getId(),
            process: this.getId(),
            update: this.getId(),
            params: [
                { name: this.id + '_encodeFeature', value: true },
                { name: this.id + '_collapse', value: nodePath }
            ],
            onsuccess: (responseXML, status, xhr) => {
                PrimeFaces.ajax.Response.handle(responseXML, status, xhr, {
                    component: this,
                    handle: () => {
                        // do nothing
                    }
                });

                return true;
            },
            oncomplete: () => {
                this.updateVerticalScroll();
            }
        };

        if (this.hasBehavior('collapse')) {
            this.callBehavior('collapse', options);
        }
        else {
            PrimeFaces.ajax.Request.handle(options);
        }
    }

    /**
     * Callback for when a row was clicked. Selects or unselects the row, if that feature is enabled.
     * @param event The click event that occurred.
     * @param node The node that was clicked.
     */
    onRowClick(event: JQuery.TriggeredEvent, node: JQuery): void {
        if ($(event.target).is('td,span:not(.p-c)')) {
            const selected = node.hasClass('p-state-highlight'),
                metaKey = event.metaKey || event.ctrlKey || PrimeFaces.env.isTouchable(this.cfg),
                shiftKey = event.shiftKey;

            if (this.isCheckboxSelection()) {
                this.toggleCheckboxNode(node);
            }
            else {
                if (selected && metaKey) {
                    this.unselectNode(node);
                }
                else {
                    if (this.isSingleSelection() || (this.isMultipleSelection() && !metaKey)) {
                        this.unselectAllNodes();
                    }

                    if (this.isMultipleSelection() && shiftKey) {
                        this.selectNodesInRange(node);
                    }
                    else {
                        this.selectNode(node);
                        this.cursorNode = node;
                    }
                }
            }

            if (this.cfg.disabledTextSelection) {
                PrimeFaces.clearSelection();
            }
        }
    }

    /**
     * Callback for a double click event on a node.
     * @param event The click event that occurred.
     * @param node The node that was clicked.
     */
    onRowDblclick(event: JQuery.TriggeredEvent, node: JQuery): void {
        const selected = node.hasClass('p-state-highlight'),
            nodePath = node.attr('data-nodepath')!;

        if (this.isCheckboxSelection()) {
            if (!selected) {
                this.toggleCheckboxNode(node);
            }
        }
        else {
            if (this.isSingleSelection() || !selected) {
                this.unselectAllNodes();
            }
            this.selectNode(node, true);
        }

        this.fireSelectEvent(nodePath, 'dblselect');

        if (this.cfg.disabledTextSelection) {
            PrimeFaces.clearSelection();
        }
    }

    /**
     * Callback for when a right click was performed on a node. Selects or unselects the row, if that feature is
     * enabled.
     * @param event The click event that occurred.
     * @param node The node that was clicked.
     * @param fnShowMenu Optional callback function invoked when the menu was opened.
     * @return true to hide the native browser context menu, false to display it
     */
    onRowRightClick(event: JQuery.TriggeredEvent, node: JQuery, fnShowMenu?: () => void): boolean {
        const selected = node.hasClass('p-state-highlight'),
            nodePath = node.attr('data-nodepath')!;

        if (this.isCheckboxSelection()) {
            if (!selected) {
                this.toggleCheckboxNode(node);
            }
        }
        else {
            if (this.isSingleSelection() || !selected) {
                this.unselectAllNodes();
            }
            this.selectNode(node, true);
        }

        this.fireSelectEvent(nodePath, 'contextMenu', fnShowMenu);

        if (this.cfg.disabledTextSelection) {
            PrimeFaces.clearSelection();
        }

        return this.hasBehavior('contextMenu');
    }

    /**
     * Sends a select event on server side to invoke a select listener if defined.
     * @param nodePath Node path of the node that was selected.
     * @param behaviorEvent Name of the event to fire.
     * @param fnShowMenu Optional callback function invoked when the menu was opened.
     */
    fireSelectEvent(nodePath: string, behaviorEvent: string, fnShowMenu?: () => void): void {
        if (this.hasBehavior(behaviorEvent)) {
            const ext: Partial<PrimeFaces.ajax.ConfigurationExtender> = {
                params: [{ name: this.id + '_instantSelection', value: nodePath }
                ],
                oncomplete: () => {
                    if (typeof fnShowMenu === "function") {
                        fnShowMenu();
                    }
                }
            };

            this.callBehavior(behaviorEvent, ext);
        }
        else {
            if (typeof fnShowMenu === "function") {
                fnShowMenu();
            }
        }
    }

    /**
     * Selects the given row. The {@link TreeTableCfg.selectionMode} must not be set to `checkbox`.
     * @param node A row to select, must be a TR element.
     * @param silent If set to `true`, does not trigger event listeners.
     */
    selectNode(node: JQuery, silent?: boolean): void {
        const nodePath = node.attr('data-nodepath')!;

        node.removeClass('p-treetable-partialselected').addClass('p-state-highlight').attr('aria-selected', 'true');
        this.addToSelection(nodePath);
        this.writeSelections();

        if (this.isCheckboxSelection()) {
            if (this.cfg.nativeElements)
                node.find('> td:first-child > :checkbox').prop('checked', true).prop('indeterminate', false).addClass('p-state-active');
            else
                node.find('> td:first-child > div.p-checkbox > div.p-checkbox-box').addClass('p-state-active').children('span.p-checkbox-icon').removeClass('p-checkbox-indeterminate-icon').addClass('p-checkbox-checked-icon');
        }

        if (!silent) {
            this.fireSelectNodeEvent(nodePath);
        }
    }

    /**
     * Unselects the given row. The {@link TreeTableCfg.selectionMode} must not be set to `checkbox`.
     * @param node A row to unselect, must be a TR element.
     * @param silent If set to `true`, does not trigger event listeners.
     */
    unselectNode(node: JQuery, silent?: boolean): void {
        const nodePath = node.attr('data-nodepath')!;

        node.removeClass('p-state-highlight p-treetable-partialselected').attr('aria-selected', 'false');
        this.removeSelection(nodePath);
        this.writeSelections();

        if (this.isCheckboxSelection()) {
            if (this.cfg.nativeElements)
                node.find('> td:first-child > :checkbox').prop('checked', false).prop('indeterminate', false).removeClass('p-state-active');
            else
                node.find('> td:first-child > div.p-checkbox > div.p-checkbox-box').removeClass('p-state-active').children('span.p-checkbox-icon').removeClass('p-checkbox-checked-icon p-checkbox-indeterminate-icon');
        }

        if (!silent) {
            this.fireUnselectNodeEvent(nodePath);
        }
    }

    /**
     * Unselects all selected rows. The {@link TreeTableCfg.selectionMode} must not be set to `checkbox`.
     */
    unselectAllNodes(): void {
        const selectedNodes = this.tbody.children('tr.p-state-highlight');
        for (let i = 0; i < selectedNodes.length; i++) {
            this.unselectNode(selectedNodes.eq(i), true);
        }

        this.selections = [];
        this.writeSelections();
    }

    /**
     * Selects all rows between the current row and the row that was just clicked. Used for multiple selections while
     * the shift key is pressed.
     * @param node A row that was just clicked.
     */
    selectNodesInRange(node: JQuery): void {
        if (this.cursorNode) {
            this.unselectAllNodes();

            const currentNodeIndex = node.index(),
                cursorNodeIndex = this.cursorNode.index(),
                startIndex = (currentNodeIndex > cursorNodeIndex) ? cursorNodeIndex : currentNodeIndex,
                endIndex = (currentNodeIndex > cursorNodeIndex) ? (currentNodeIndex + 1) : (cursorNodeIndex + 1),
                nodes = this.tbody.children();

            for (let i = startIndex; i < endIndex; i++) {
                this.selectNode(nodes.eq(i), true);
            }
        }
        else {
            this.selectNode(node);
        }
    }

    /**
     * Sets the `indeterminate` attribute of the given rows to `true`.
     * @param nodes List of rows to process.
     */
    indeterminateNodes(nodes: JQuery): void {
        for (let i = 0; i < nodes.length; i++) {
            nodes.eq(i).find('> td:first-child > :checkbox').prop('indeterminate', true);
        }
    }

    /**
     * When the {@link TreeTableCfg.selectionMode} is set to `checkbox`: select the given row if is is currently
     * unselected, or unselects it otherwise.
     * @param node A row to toggle, must be a TR element.
     */
    toggleCheckboxNode(node: JQuery): void {
        const selected = node.hasClass('p-state-highlight'),
            nodePath = node.attr('data-nodepath')!;

        //toggle itself
        if (selected)
            this.unselectNode(node, true);
        else
            this.selectNode(node, true);

        //propagate down
        const skippedNodePaths: string[] = [];
        if (this.cfg.propagateSelectionDown) {
            const descendants = this.getDescendants(node);
            let skippedNodePath: string | null = null;

            for (let i = 0; i < descendants.length; i++) {
                const descendant = descendants[i]!,
                    descendantNodePath = descendant.attr('data-nodepath')!;

                // descendants are in depth-first order, so everything below a skipped node is still skipped
                if (skippedNodePath && descendantNodePath.indexOf(skippedNodePath + '_') === 0) {
                    continue;
                }
                skippedNodePath = null;

                // a non-selectable node and its subtree are never changed by the propagation, neither selected nor
                // unselected, just like TreeSelection#select does on the server side, see #14798
                if (!descendant.hasClass('p-treetable-selectable-node')) {
                    skippedNodePath = descendantNodePath;
                    skippedNodePaths.push(descendantNodePath);
                    continue;
                }

                if (selected)
                    this.unselectNode(descendant, true);
                else
                    this.selectNode(descendant, true);
            }
        }

        if (selected) {
            this.removeDescendantsFromSelection(nodePath, skippedNodePaths);
        }

        //propagate up
        if (this.cfg.propagateSelectionUp) {
            const parentNode = this.getParent(node);
            if (parentNode) {
                this.propagateUp(parentNode);
            }
        }

        this.writeSelections();

        if (selected)
            this.fireUnselectNodeEvent(nodePath);
        else
            this.fireSelectNodeEvent(nodePath);
    }

    /**
     * Finds all descendants of the given row, i.e. all children, grandchildren etc.
     * @param node A node for which to get the descendants.
     * @return The descendants of the given row, each as its own jQuery instance. An empty array in case the row does
     * not have descendants.
     */
    getDescendants(node: JQuery): JQuery[] {
        const nodePath = node.attr('data-nodepath'),
            nextNodes = node.nextAll(),
            descendants: JQuery[] = [];

        for (let i = 0; i < nextNodes.length; i++) {
            const nextNode = nextNodes.eq(i),
                nextNodePath = nextNode.attr('data-nodepath')!;

            if (nextNodePath.indexOf(nodePath + '_') === 0) {
                descendants.push(nextNode);
            }
            else {
                break;
            }
        }

        return descendants;
    }

    /**
     * Finds the children of the given row.
     * @param node A row for which to find the children.
     * @return The children of the given row, each as its own jQuery instance. An empty array in case the row does not
     * have children.
     */
    getChildren(node: JQuery): JQuery[] {
        const nodePath = node.attr('data-nodepath'),
            nextNodes = node.nextAll(),
            children: JQuery[] = [];

        for (let i = 0; i < nextNodes.length; i++) {
            const nextNode = nextNodes.eq(i),
                nextNodeParentNodePath = nextNode.attr('data-parent-nodepath');

            if (nextNodeParentNodePath === nodePath) {
                children.push(nextNode);
            }
        }

        return children;
    }

    /**
     * Propagates a select or unselect event up to the parents of the given row.
     * @param node A node that was selected or unselected.
     */
    propagateUp(node: JQuery): void {
        // a non-selectable node must never be selected by the propagation either, see #14798
        if (!node.hasClass('p-treetable-selectable-node')) {
            const parentNode = this.getParent(node);
            if (parentNode) {
                this.propagateUp(parentNode);
            }
            return;
        }

        const children = this.getChildren(node),
            checkbox = this.cfg.nativeElements ? node.find('> td:first-child > :checkbox') :
                node.find('> td:first-child > div.p-checkbox > div.p-checkbox-box > span.p-checkbox-icon');
        let allSelected = true,
            partialSelected = false,
            hasSelectableChild = false;

        for (let i = 0; i < children.length; i++) {
            const child = children[i]!,
                childSelected = child.hasClass('p-state-highlight');

            // a non-selectable child can never be selected via its checkbox, so it must not keep its parent from
            // being fully selected, see #14798
            if (!child.hasClass('p-treetable-selectable-node')) {
                continue;
            }

            hasSelectableChild = true;
            allSelected = allSelected && childSelected;
            partialSelected = partialSelected || childSelected || child.hasClass('p-treetable-partialselected');
        }

        if (!hasSelectableChild) {
            // without any selectable child there is nothing to derive the state of the node from, so it is kept
        }
        else if (allSelected) {
            node.removeClass('p-treetable-partialselected');
            this.selectNode(node, true);
        }
        else if (partialSelected) {
            node.removeClass('p-state-highlight').addClass('p-treetable-partialselected').attr('aria-selected', 'false');

            if (this.cfg.nativeElements)
                checkbox.prop('indeterminate', true).removeClass('p-state-active');
            else
                checkbox.removeClass('p-checkbox-checked-icon').addClass('p-checkbox-indeterminate-icon').closest('.p-checkbox-box').removeClass('p-state-active');

            this.removeSelection(node.attr('data-nodepath')!);
        }
        else {
            node.removeClass('p-state-highlight p-treetable-partialselected').attr('aria-selected', 'false');

            if (this.cfg.nativeElements)
                checkbox.prop('indeterminate', false).prop('checked', false).removeClass('p-state-active');
            else
                checkbox.removeClass('p-checkbox-checked-icon p-checkbox-indeterminate-icon').closest('.p-checkbox-box').removeClass('p-state-active');

            this.removeSelection(node.attr('data-nodepath')!);
        }

        const parent = this.getParent(node);
        if (parent) {
            this.propagateUp(parent);
        }
    }

    /**
     * Finds the parent row of the given row of this tree table.
     * @param node A row for which to find the parent.
     * @return The parent of the given row, or `null` if it does not have a parent.
     */
    getParent(node: JQuery): JQuery | null {
        const parent = $(this.jqId + '_node_' + node.attr('data-parent-nodepath'));

        return parent.length === 1 ? parent : null;
    }

    /**
     * Removes all children of the given row from the list of currently selected rows.
     * @param nodePath A row with children that were unselected.
     * @param keptNodePaths Node paths of non-selectable descendants which, together with their own descendants, keep
     * their selection state.
     */
    removeDescendantsFromSelection(nodePath: string, keptNodePaths?: string[]): void {
        keptNodePaths = keptNodePaths || [];
        this.selections = $.grep(this.selections, (value) => {
            if (value.indexOf(nodePath + '_') !== 0) {
                return true;
            }

            for (let i = 0; i < keptNodePaths.length; i++) {
                if (value === keptNodePaths[i] || value.indexOf(keptNodePaths[i] + '_') === 0) {
                    return true;
                }
            }

            return false;
        });
    }

    /**
     * Removes the given row from the list of currently selected rows.
     * @param nodePath A row that was unselected.
     */
    removeSelection(nodePath: string): void {
        this.selections = $.grep(this.selections, (value) => {
            return value !== nodePath;
        });
    }

    /**
     * Adds the given row to the list of currently selected rows.
     * @param nodePath A row that was selected.
     */
    addToSelection(nodePath: string): void {
        if (!this.isSelected(nodePath)) {
            this.selections.push(nodePath);
        }
    }

    /**
     * Checks whether the given row is currently selected.
     * @param nodePath Node path of a row to check.
     * @return Whether the given row is selected.
     */
    isSelected(nodePath: string): boolean {
        return PrimeFaces.inArray(this.selections, nodePath);
    }

    /**
     * Checks whether only a single row of this tree table can be selected via clicking.
     * @return `true` if the {@link TreeTableCfg.selectionMode} is set to `single`, or `false` otherwise.
     */
    isSingleSelection(): boolean {
        return this.cfg.selectionMode == 'single';
    }

    /**
     * Checks whether multiple rows of this tree table may be selected.
     * @return `true` if the {@link TreeTableCfg.selectionMode} is set to `multiple`, or `false` otherwise.
     */
    isMultipleSelection(): boolean {
        return this.cfg.selectionMode == 'multiple';
    }

    /**
     * Checks whether rows of this tree table are selected via checkboxes.
     * @return `true` if the {@link TreeTableCfg.selectionMode} is set to `checkbox`, or `false` otherwise.
     */
    isCheckboxSelection(): boolean {
        return this.cfg.selectionMode == 'checkbox';
    }

    /**
     * Saves the currently selected rows in the hidden input field.
     */
    writeSelections(): void {
        this.jqSelection.val(this.selections.join(','));
    }

    /**
     * Adds the descendants to the selection which the server selected, as they are not rendered or were just loaded.
     * @param args Callback parameters of the response.
     */
    addDescendantsToSelection(args: PrimeFaces.ajax.PrimeFacesArgs | undefined): void {
        if (args && args.descendantNodePaths) {
            const nodePaths = (args.descendantNodePaths as string).split(',');
            for (let i = 0; i < nodePaths.length; i++) {
                this.addToSelection(nodePaths[i]!);
            }
            this.writeSelections();
        }
    }

    /**
     * Callback for when a node was selected. Invokes the appropriate behaviors.
     * @param nodePath Node path of the row that was selected.
     */
    fireSelectNodeEvent(nodePath: string): void {
        if (this.isCheckboxSelection()) {
            const options: PrimeFaces.ajax.Configuration = {
                source: this.getId(),
                process: this.getId()
            };

            options.params = [
                { name: this.id + '_instantSelection', value: nodePath }
            ];

            const checkboxSelector = this.cfg.nativeElements ? '> tr.p-treetable-selectable-node > td:first-child :checkbox' :
                '> tr.p-treetable-selectable-node > td:first-child div.p-checkbox-box';
            const checkboxes = this.tbody.find(checkboxSelector).addClass('p-state-disabled');

            options.oncomplete = (_xhr, _status, args) => {
                this.addDescendantsToSelection(args);

                checkboxes.removeClass('p-state-disabled');
            };

            if (this.hasBehavior('select')) {
                this.callBehavior('select', options);
            }
            else {
                PrimeFaces.ajax.Request.handle(options);
            }
        }
        else {
            this.fireSelectEvent(nodePath, 'select');
        }
    }

    /**
     * Callback for when a node was unselected. Invokes the appropriate behaviors.
     * @param nodePath Node path of the row that was unselected.
     */
    fireUnselectNodeEvent(nodePath: string): void {
        if (this.hasBehavior('unselect')) {
            const ext = {
                params: [
                    { name: this.id + '_instantUnselection', value: nodePath }
                ]
            };

            this.callBehavior('unselect', ext);
        }
    }

    /**
     * Initializes scrolling and sets up the appropriate event handlers.
     */
    setupScrolling(): void {
        this.scrollHeader = this.jq.children('div.p-treetable-scrollable-header');
        this.scrollBody = this.jq.children('div.p-treetable-scrollable-body');
        this.scrollFooter = this.jq.children('div.p-treetable-scrollable-footer');
        this.scrollStateHolder = $(this.jqId + '_scrollState');
        this.scrollHeaderBox = this.scrollHeader.children('div.p-treetable-scrollable-header-box');
        this.scrollFooterBox = this.scrollFooter.children('div.p-treetable-scrollable-footer-box');
        this.headerTable = this.scrollHeaderBox.children('table');
        this.bodyTable = this.scrollBody.children('table');
        this.footerTable = this.scrollFooterBox.children('table');
        this.headerCols = this.headerTable.find('> thead > tr > th');
        this.footerCols = this.footerTable.find('> tfoot > tr > td');
        this.percentageScrollHeight = this.cfg.scrollHeight && (this.cfg.scrollHeight.indexOf('%') !== -1);
        this.percentageScrollWidth = this.cfg.scrollWidth && (this.cfg.scrollWidth.indexOf('%') !== -1);

        if (this.cfg.scrollHeight) {
            if (this.cfg.scrollHeight.indexOf('%') !== -1) {
                this.adjustScrollHeight();
            }

            if (this.cfg.scrollHeight.indexOf('vh') !== -1) {
                this.applyViewPortScrollHeight();
            }

            this.marginRight = this.getScrollbarWidth() + 'px';
            this.scrollHeaderBox.css('margin-right', this.marginRight);
            this.scrollFooterBox.css('margin-right', this.marginRight);
            this.alignScrollBody();
        }

        this.fixColumnWidths();

        if (this.cfg.scrollWidth) {
            if (this.cfg.scrollWidth.indexOf('%') !== -1) {
                this.adjustScrollWidth();
            }
            else {
                this.setScrollWidth(parseInt(this.cfg.scrollWidth));
            }
        }

        this.cloneHead();

        this.restoreScrollState();

        this.updateVerticalScroll();

        this.scrollBody.on('scroll.treeTable', () => {
            const scrollLeft = this.scrollBody.scrollLeft()!;
            this.scrollHeaderBox.css('margin-left', -scrollLeft + 'px');
            this.scrollFooterBox.css('margin-left', -scrollLeft + 'px');

            this.saveScrollState();
        });

        this.scrollHeader.on('scroll.treeTable', () => {
            this.scrollHeader.scrollLeft(0);
        });

        this.scrollFooter.on('scroll.treeTable', () => {
            this.scrollFooter.scrollLeft(0);
        });

        PrimeFaces.utils.registerResizeHandler(this, 'resize.' + this.id + '_align', this.jq, () => {
            if (this.percentageScrollHeight) {
                this.adjustScrollHeight();
            }
            if (this.percentageScrollWidth) {
                this.adjustScrollWidth();
            }
        });

        // the container width also changes without a window resize, e.g. when a sidebar collapses
        if (this.percentageScrollWidth) {
            PrimeFaces.utils.registerWidthChangeHandler(this, this.jq.parent(), () => this.adjustScrollWidth());
        }
    }

    /**
     * Clones a table header and removes duplicate IDs.
     * @param thead The head (`THEAD`) of the table to clone.
     * @param table The table to which the head belongs.
     * @return The cloned table head.
     */
    cloneTableHeader(thead: JQuery, table: JQuery): JQuery {
        const clone = thead.clone();
        clone.find('th').each((_i, el) => {
            const header = $(el);
            header.attr('id', header.attr('id') + '_clone');
            header.children().not('.p-column-title').remove();
            header.children('.p-column-title').children().remove();
        });
        clone.removeAttr('id').addClass('p-treetable-scrollable-theadclone').height(0).prependTo(table);

        return clone;
    }

    /**
     * Creates and stores a cloned copy of the table head(er), and sets up some event handlers.
     */
    cloneHead(): void {
        if (this.theadClone) {
            this.theadClone.remove();
        }
        this.theadClone = this.cloneTableHeader(this.headerTable.children('thead'), this.bodyTable);
    }

    /**
     * Applies the desired width to all columns.
     */
    fixColumnWidths(): void {
        if (!this.columnWidthsFixed) {
            if (this.cfg.scrollable) {
                this.headerCols.each((_i, el) => {
                    const headerCol = $(el),
                        colIndex = headerCol.index();
                    let width: number | string = headerCol.width()!;

                    if (this.resizableState) {
                        width = this.findColWidthInResizableState(headerCol.attr('id')!) || width;
                    }

                    headerCol.width(width);

                    if (this.footerCols.length > 0) {
                        const footerCol = this.footerCols.eq(colIndex);
                        footerCol.width(width);
                    }
                });
            }
            else {
                const columns = this.jq.find('> table > thead > tr > th'),
                    visibleColumns = columns.filter(':visible'),
                    hiddenColumns = columns.filter(':hidden');

                this.setColumnsWidth(visibleColumns);
                /* IE fixes */
                this.setColumnsWidth(hiddenColumns);
            }

            this.columnWidthsFixed = true;
        }
    }

    /**
     * Applies the appropriated width to all given column elements.
     * @param columns A list of column elements.
     */
    setColumnsWidth(columns: JQuery): void {
        if (columns.length) {
            columns.each((_i, el) => {
                const col = $(el),
                    colStyle = col[0]!.style;
                let width: number | string = colStyle.width || col.width()!;

                if (this.resizableState) {
                    width = this.findColWidthInResizableState(col.attr('id')!) || width;
                }

                col.width(width);
            });
        }
    }

    /**
     * Computes and saves the resizable state of this data table, ie. which columns have got which width. May be used
     * later to restore the current column width after an AJAX update.
     * @param columnHeader Element of a column header of this data table.
     * @param nextColumnHeader Element of the column header next to the given column header.
     * @param table The element for this data table.
     * @param newWidth New width to be applied.
     * @param nextColumnWidth Width of the column next to the given column header.
     */
    updateResizableState(columnHeader: JQuery, nextColumnHeader: JQuery, table: JQuery, newWidth: number, nextColumnWidth: number | null): void {
        const expandMode = (this.cfg.resizeMode === 'expand'),
            currentColumnId = columnHeader.attr('id')!,
            nextColumnId = nextColumnHeader.attr('id')!,
            tableId = this.id + "_tableWidthState",
            currentColumnState = currentColumnId + '_' + newWidth,
            nextColumnState = nextColumnId + '_' + nextColumnWidth,
            tableState = tableId + '_' + parseInt(table.css('width'));
        let currentColumnMatch = false,
            nextColumnMatch = false,
            tableMatch = false;

        for (let i = 0; i < this.resizableState!.length; i++) {
            const state = this.resizableState![i]!;
            if (state.indexOf(currentColumnId) === 0) {
                this.resizableState![i] = currentColumnState;
                currentColumnMatch = true;
            }
            else if (!expandMode && state.indexOf(nextColumnId) === 0) {
                this.resizableState![i] = nextColumnState;
                nextColumnMatch = true;
            }
            else if (expandMode && state.indexOf(tableId) === 0) {
                this.resizableState![i] = tableState;
                tableMatch = true;
            }
        }

        if (!currentColumnMatch) {
            this.resizableState!.push(currentColumnState);
        }

        if (!expandMode && !nextColumnMatch) {
            this.resizableState!.push(nextColumnState);
        }

        if (expandMode && !tableMatch) {
            this.resizableState!.push(tableState);
        }

        this.resizableStateHolder!.val(this.resizableState!.join(','));
    }

    /**
     * Finds the saved width of the given column. The width of resizable columns may be saved to restore it after an
     * AJAX update.
     * @param id ID of a column
     * @return The saved width of the given column in pixels. `null` when the given column does not exist.
     */
    findColWidthInResizableState(id: string): string | null {
        for (let i = 0; i < this.resizableState!.length; i++) {
            const state = this.resizableState![i]!;
            if (state.indexOf(id) === 0) {
                return state.substring(state.lastIndexOf('_') + 1, state.length);
            }
        }

        return null;
    }

    /**
     * Adjust the view and scrolling position for the current height of the table.
     */
    adjustScrollHeight(): void {
        const relativeHeight = this.jq.parent().innerHeight()! * (parseInt(this.cfg.scrollHeight!) / 100),
            tableHeaderHeight = this.jq.children('.p-treetable-header').outerHeight(true)!,
            tableFooterHeight = this.jq.children('.p-treetable-footer').outerHeight(true)!,
            scrollersHeight = (this.scrollHeader.outerHeight(true)! + this.scrollFooter.outerHeight(true)!),
            height = (relativeHeight - (scrollersHeight + tableHeaderHeight + tableFooterHeight));

        this.scrollBody.height(height);
    }

    /**
     * Sets the height of the scroll body to the value of this component's configuration.
     */
    applyViewPortScrollHeight(): void {
        this.scrollBody.height(this.cfg.scrollHeight!);
    }

    /**
     * Adjust the view and scrolling position for the current width of the table.
     */
    adjustScrollWidth(): void {
        const width = parseInt(String(this.jq.parent().innerWidth()! * (parseInt(this.cfg.scrollWidth!) / 100)));
        this.setScrollWidth(width);
    }

    /**
     * Applies the given outer width to an element.
     * @param element An element to modify.
     * @param width The new (outer) width for the element.
     */
    setOuterWidth(element: JQuery, width: number): void {
        const diff = element.outerWidth()! - element.width()!;
        element.width(width - diff);
    }

    /**
     * Checks if there is any vertical overflow present currently.
     * @return `true` if there is overflow in the vertical y direction, or a falsy value otherwise.
     */
    hasVerticalOverflow(): boolean | "" | undefined {
        return (this.cfg.scrollHeight && this.bodyTable.outerHeight()! > this.scrollBody.outerHeight()!);
    }

    /**
     * Adjust the view for the given scrollbar width.
     * @param width The width of the scrollbar.
     */
    setScrollWidth(width: number): void {
        this.jq.children('.p-component-header').each((_i, el) => {
            this.setOuterWidth($(el), width);
        });
        this.scrollHeader.width(width);
        this.scrollBody.css('padding-right', '0px').width(width);
        this.scrollFooter.width(width);
    }

    /**
     * Aligns the scroll body element, taking into account the width of the scrollbar.
     */
    alignScrollBody(): void {
        if (!this.cfg.scrollWidth) {
            if (this.hasVerticalOverflow())
                this.scrollBody.css('padding-right', '0px');
            else
                this.scrollBody.css('padding-right', this.getScrollbarWidth() + 'px');
        }
    }

    /**
     * Attempts to find a width for the scrollbar of the browser.
     * @return An estimate in pixels for the width of the native scrollbar.
     */
    getScrollbarWidth(): number {
        return PrimeFaces.calculateScrollbarWidth();
    }

    /**
     * Reads the scroll position from the hidden input element and applies it.
     */
    restoreScrollState(): void {
        const scrollState = this.scrollStateVal || this.scrollStateHolder!.val() as string,
            scrollValues = scrollState.split(',');

        this.scrollBody.scrollLeft(Number(scrollValues[0]));
        this.scrollBody.scrollTop(Number(scrollValues[1]));
        this.scrollStateVal = null;
    }

    /**
     * Stores the current scroll position in a hidden input element.
     */
    saveScrollState(): void {
        const scrollState = this.scrollBody.scrollLeft() + ',' + this.scrollBody.scrollTop();

        this.scrollStateHolder!.val(scrollState);
    }

    /**
     * Sets up the draggable with the appropriate event listeners for resizing columns.
     */
    setupResizableColumns(): void {
        // #15642 measure the widths on the first resize, the container may get its final width after rendering;
        // restored widths are applied right away
        if (this.resizableState?.length) {
            this.fixColumnWidths();
        }

        if (!this.cfg.liveResize) {
            this.resizerHelper = $('<div class="p-column-resizer-helper p-state-highlight"></div>').appendTo(this.jq);
        }

        this.thead.find('> tr > th.p-resizable-column:not(:last-child)').prepend('<span class="p-column-resizer">&nbsp;</span>');
        const resizers = this.thead.find('> tr > th > span.p-column-resizer');

        PrimeFaces.interactions.draggable(resizers, {
            axis: 'x',
            start: () => {
                this.fixColumnWidths();

                if (this.cfg.liveResize) {
                    this.jq.css('cursor', 'col-resize');
                }
                else {
                    const header = this.cfg.stickyHeader ? this.clone : this.thead;
                    let height = this.cfg.scrollable ? this.scrollBody.height()! : header.parent().height()! - header.height()! - 1;

                    if (this.cfg.stickyHeader) {
                        height = height - this.relativeHeight!;
                    }

                    this.resizerHelper.height(height);
                    this.resizerHelper.show();
                }
            },
            drag: (event, ui: PrimeFaces.interactions.DraggableUi) => {
                if (this.cfg.liveResize) {
                    this.resize(event, ui);
                }
                else {
                    this.resizerHelper.offset({
                        left: ui.helper.offset()!.left + ui.helper.width()! / 2,
                        top: this.thead.offset()!.top + this.thead.height()!
                    });
                }
            },
            stop: (event, ui: PrimeFaces.interactions.DraggableUi) => {
                const columnHeader = ui.helper.parent();
                ui.helper.css('left', '');

                if (this.cfg.liveResize) {
                    this.jq.css('cursor', 'default');
                } else {
                    this.resize(event, ui);
                    this.resizerHelper.hide();
                }

                const options: PrimeFaces.ajax.Configuration = {
                    source: this.getId(),
                    process: this.getId(),
                    params: [
                        { name: this.id + '_colResize', value: true },
                        { name: this.id + '_columnId', value: columnHeader.attr('id') },
                        { name: this.id + '_width', value: parseInt(String(columnHeader.width())) },
                        { name: this.id + '_height', value: parseInt(String(columnHeader.height())) }
                    ]
                };

                if (this.hasBehavior('colResize')) {
                    this.callBehavior('colResize', options);
                }

                if (this.cfg.stickyHeader) {
                    this.reclone();
                }
            },
            containment: this.jq
        });
    }

    /**
     * Callback for when a row was resized. Adjust the column widths.
     * @param event Event that triggered the resize.
     * @param ui Details about the resize.
     */
    resize(event: JQuery.TriggeredEvent, ui: PrimeFaces.interactions.DraggableUi): void {
        const columnHeader = ui.helper.parent(),
            nextColumnHeader = columnHeader.next(),
            table = this.thead.parent(),
            expandMode = (this.cfg.resizeMode === 'expand');
        let change: number,
            newWidth: number,
            nextColumnWidth: number;

        if (this.cfg.liveResize) {
            change = columnHeader.outerWidth()! - (event.pageX! - columnHeader.offset()!.left);
            newWidth = (columnHeader.width()! - change);
            nextColumnWidth = (nextColumnHeader.width()! + change);
        }
        else {
            change = (ui.position.left - ui.originalPosition.left);
            newWidth = (columnHeader.width()! + change);
            nextColumnWidth = (nextColumnHeader.width()! - change);
        }

        const tableWidthChange = change > 0 ? -change : change;
        // the minimum width of a column, like in the DataTable (it was the scrollbar width, which is 0 for overlay scrollbars)
        const minWidth = parseInt(columnHeader.css('min-width')) || 15;
        if (newWidth > minWidth && nextColumnWidth > minWidth || (expandMode && newWidth > minWidth)) {
            if (expandMode) {
                table.width(table.width()! + tableWidthChange);
                setTimeout(() => {
                    columnHeader.width(newWidth);
                }, 1);
            }
            else {
                columnHeader.width(newWidth);
                nextColumnHeader.width(nextColumnWidth);
                this.updateResizableState(columnHeader, nextColumnHeader, table, newWidth, nextColumnWidth);
            }
            const colIndex = columnHeader.index();

            if (this.cfg.scrollable) {
                const cloneTable = this.theadClone.parent();

                if (expandMode) {
                    //body
                    cloneTable.width(cloneTable.width()! + tableWidthChange);

                    //footer
                    this.footerTable.width(this.footerTable.width()! + change);

                    setTimeout(() => {
                        this.theadClone.find(PrimeFaces.escapeClientId(columnHeader.attr('id') + '_clone')).width(newWidth);   //body
                        this.footerCols.eq(colIndex).width(newWidth);                                                          //footer
                    }, 1);
                } else {
                    this.theadClone.find(PrimeFaces.escapeClientId(columnHeader.attr('id') + '_clone')).width(newWidth);
                    this.theadClone.find(PrimeFaces.escapeClientId(nextColumnHeader.attr('id') + '_clone')).width(nextColumnWidth);

                    if (this.footerCols.length > 0) {
                        const footerCol = this.footerCols.eq(colIndex),
                            nextFooterCol = footerCol.next();

                        footerCol.width(newWidth);
                        nextFooterCol.width(nextColumnWidth);
                    }
                }
            }
        }
    }

    /**
     * Removes the cloned table header and create a new clone.
     */
    reclone(): void {
        this.clone.remove();
        this.clone = this.thead.clone(false);
        this.jq.children('table').append(this.clone);
    }

    /**
     * Switches a row to edit mode and displays the editors for that row.
     * @param row A row for which to activate the editors. Must be a TR element.
     */
    switchToRowEdit(row: JQuery): void {
        this.showRowEditors(row);

        if (this.hasBehavior('rowEditInit')) {
            const nodePath = row.attr('data-nodepath')!;

            const ext = {
                params: [{ name: this.id + '_rowEditIndex', value: nodePath }]
            };

            this.callBehavior('rowEditInit', ext);
        }
    }

    /**
     * Hides the row and display the row editors.
     * @param row A row for which to show the editors.
     */
    showRowEditors(row: JQuery): void {
        row.addClass('p-state-highlight p-row-editing').children('td.p-editable-column').each((_i, el) => {
            const column = $(el);

            column.find('.p-cell-editor-output').hide();
            column.find('.p-cell-editor-input').show();
        });
    }

    /**
     * When a row is currently being edited: Saves the edited row and hides the editors.
     * @param rowEditor A row to save, must be a TR element.
     */
    saveRowEdit(rowEditor: JQuery): void {
        this.doRowEditRequest(rowEditor, 'save');
    }

    /**
     * When a row is currently being edited: cancels row editing and discards the entered data.
     * @param rowEditor A row for which to cancel editing, must be a TR element.
     */
    cancelRowEdit(rowEditor: JQuery): void {
        this.doRowEditRequest(rowEditor, 'cancel');
    }

    /**
     * Sends an AJAX request to the server to handle a row save or cancel event.
     * @param rowEditor The inline editor with data that needs to be saved or discarded.
     * @param action The action to perform, either `save` or `cancel`.
     */
    doRowEditRequest(rowEditor: JQuery, action: "save" | "cancel"): void {
        const row = rowEditor.closest('tr'),
            nodePath = row.attr('data-nodepath')!,
            expanded = row.hasClass('p-expanded-row'),
            options: PrimeFaces.ajax.Configuration = {
                source: this.getId(),
                process: this.getId(),
                update: this.getId(),
                formId: this.getParentFormId(),
                params: [{ name: this.id + '_rowEditIndex', value: nodePath },
                    { name: this.id + '_rowEditAction', value: action },
                    { name: this.id + '_encodeFeature', value: true }],
                onsuccess: (responseXML, status, xhr) => {
                    PrimeFaces.ajax.Response.handle(responseXML, status, xhr, {
                        component: this,
                        handle: (content) => {
                            if (expanded) {
                                this.collapseRow(row);
                            }

                            this.updateRows(row, content);
                        }
                    });

                    return true;
                },
                oncomplete: (_xhr, _status, args) => {
                    if (args && args.validationFailed) {
                        this.invalidateRow(nodePath);
                    }
                }
            };

        if (action === 'save') {
            this.getRowEditors(row).each((_i, el) => {
                options.params!.push({ name: el.id, value: el.id });
            });
        }

        if (action === 'save' && this.hasBehavior('rowEdit')) {
            this.callBehavior('rowEdit', options);
        }
        else if (action === 'cancel' && this.hasBehavior('rowEditCancel')) {
            this.callBehavior('rowEditCancel', options);
        }
        else {
            PrimeFaces.ajax.Request.handle(options);
        }
    }

    /**
     * Updates a row with the given HTML content.
     * @param row A row to update.
     * @param content The new HTML content of the row.
     */
    updateRows(row: JQuery, content: string | HTMLElement | HTMLElement[] | JQuery): void {
        // the descendants of the row, a prefix match alone would also remove the descendants of e.g. "10" for "1"
        const nodePath = row.attr('data-nodepath');
        this.tbody.children('tr').filter((_i, el) => {
            const parentNodePath = $(el).attr('data-parent-nodepath');
            return parentNodePath !== undefined && (parentNodePath === nodePath || parentNodePath.indexOf(nodePath + '_') === 0);
        }).remove();
        row.replaceWith(content);
    }

    /**
     * Callback for when validation did not succeed. Switches all editors of the given row to the error state.
     * @param nodePath Node path of the row.
     */
    invalidateRow(nodePath: string): void {
        this.tbody.children('tr').filter('[data-nodepath="' + nodePath + '"]').addClass('p-component-content p-row-editing p-state-error');
    }

    /**
     * Finds all editors of a row.
     * @param row A row for which to find all cell editors.
     * @return All cell editors of the given row.
     */
    getRowEditors(row: JQuery): JQuery {
        return row.find('div.p-cell-editor');
    }

    /**
     * Collapses the given row of this tree table after saving the contents of an inline editor.
     * @param row A row to collapse.
     */
    collapseRow(row: JQuery): void {
        row.removeClass('p-expanded-row').next('.p-expanded-row-content').remove();
    }

    /**
     * Activates the inline editor for the given cell.
     * @param c The cell TD element for which to activate the inline editor. If not given, the
     * {@link contextMenuCell} is used.
     */
    showCellEditor(c?: JQuery | null): void {
        let cell: JQuery;

        if (c) {
            cell = c;

            //remove contextmenu selection highlight
            if (this.contextMenuCell) {
                this.contextMenuCell.parent().removeClass('p-state-highlight');
            }
        }
        else {
            cell = this.contextMenuCell!;
        }

        const editorInput = cell.find('> .p-cell-editor > .p-cell-editor-input');
        if (editorInput.length !== 0 && editorInput.children().length === 0 && this.cfg.editMode === 'cell') {
            // for lazy cellEditMode
            this.cellEditInit(cell);
        }
        else {
            this.showCurrentCell(cell);

            if (this.hasBehavior('cellEditInit')) {
                const cellInfo = this.getCellMeta(cell);
                const ext = {
                    params: [{ name: this.id + '_cellInfo', value: cellInfo }]
                };
                this.callBehavior('cellEditInit', ext);
            }
        }
    }

    /**
     * Makes the inline cell visible and sets up the appropriate event listeners.
     * @param cell The cell TD element for which to activate inline editing mode.
     */
    showCurrentCell(cell: JQuery): void {
        if (this.currentCell) {
            if (this.cfg.saveOnCellBlur)
                this.saveCell(this.currentCell);
            else if (!this.currentCell.is(cell))
                this.doCellEditCancelRequest(this.currentCell);
        }

        this.currentCell = cell;

        const cellEditor = cell.children('div.p-cell-editor'),
            displayContainer = cellEditor.children('div.p-cell-editor-output'),
            inputContainer = cellEditor.children('div.p-cell-editor-input'),
            inputs = inputContainer.find(':input:enabled'),
            multi = inputs.length > 1;

        cell.addClass('p-state-highlight p-cell-editing');
        displayContainer.hide();
        inputContainer.show();
        inputs.eq(0).trigger('focus').trigger('select');

        //metadata
        if (multi) {
            const oldValues = [];
            for (let i = 0; i < inputs.length; i++) {
                oldValues.push(inputs.eq(i).val());
            }

            cell.data('multi-edit', true);
            cell.data('old-value', oldValues);
        }
        else {
            cell.data('multi-edit', false);
            cell.data('old-value', inputs.eq(0).val() as string);
        }

        //bind events on demand
        if (!cell.data('edit-events-bound')) {
            cell.data('edit-events-bound', true);

            inputs.on('keydown.treetable-cell', (e) => {
                const shiftKey = e.shiftKey,
                    key = e.key,
                    input = $(e.currentTarget);

                if (key === 'Enter') {
                    this.saveCell(cell);

                    e.preventDefault();
                }
                else if (key === 'Tab') {
                    if (multi) {
                        const focusIndex = shiftKey ? input.index() - 1 : input.index() + 1;

                        if (focusIndex < 0 || (focusIndex === inputs.length)) {
                            this.tabCell(cell, !shiftKey);
                        } else {
                            inputs.eq(focusIndex).trigger('focus');
                        }
                    }
                    else {
                        this.tabCell(cell, !shiftKey);
                    }

                    e.preventDefault();
                }
                else if (key === 'Escape') {
                    this.doCellEditCancelRequest(cell);
                    e.preventDefault();
                }
            })
            .on('focus.treetable-cell click.treetable-cell', () => {
                this.currentCell = cell;
            });
        }
    }

    /**
     * Callback for when the tab key is pressed, switches (focuses) to the next or previous cell editor.
     * @param cell The currently focused cell.
     * @param forward `true` to move to the next cell, or `false` to move to the previous cell.
     */
    tabCell(cell: JQuery, forward: boolean): void {
        let targetCell = forward ? cell.nextAll('td.p-editable-column:first') : cell.prevAll('td.p-editable-column:first');
        if (targetCell.length == 0) {
            const tabRow = forward ? cell.parent().next() : cell.parent().prev();
            targetCell = forward ? tabRow.children('td.p-editable-column:first') : tabRow.children('td.p-editable-column:last');
        }

        this.showCellEditor(targetCell);
    }

    /**
     * Saves the current data entered into a cell's inline editor. Checks whether the data has changed and if so, sends
     * it to the server.
     * @param cell A cell with an inline editor to save.
     */
    saveCell(cell: JQuery): void {
        const inputs = cell.find('div.p-cell-editor-input :input:enabled');
        let changed = false;

        if (cell.data('multi-edit')) {
            const oldValues = cell.data('old-value');
            for (let i = 0; i < inputs.length; i++) {
                if (inputs.eq(i).val() != oldValues[i]) {
                    changed = true;
                    break;
                }
            }
        }
        else {
            changed = (inputs.eq(0).val() != cell.data('old-value'));
        }

        if (changed)
            this.doCellEditRequest(cell);
        else
            this.viewMode(cell);

        if (this.cfg.saveOnCellBlur) {
            this.currentCell = null;
        }
    }

    /**
     * Switch from edit mode to view mode, Hides the inline editor and displays the data.
     * @param cell The cell with an activate inline editor to hide.
     */
    viewMode(cell: JQuery): void {
        const cellEditor = cell.children('div.p-cell-editor'),
            editableContainer = cellEditor.children('div.p-cell-editor-input'),
            displayContainer = cellEditor.children('div.p-cell-editor-output');

        cell.removeClass('p-cell-editing p-state-error p-state-highlight');
        displayContainer.show();
        editableContainer.hide();
        cell.removeData('old-value').removeData('multi-edit');

        if (this.cfg.cellEditMode === "lazy") {
            editableContainer.children().remove();
        }
    }

    /**
     * When the inline editor a cell is active and the user wants to save the changes: send the newly entered data to
     * the server and hide the editor.
     * @param cell The cell with an inline editor to be saved.
     */
    doCellEditRequest(cell: JQuery): void {
        const cellEditor = cell.children('.p-cell-editor'),
            cellEditorId = cellEditor.attr('id')!,
            cellInfo = this.getCellMeta(cell);

        const options: PrimeFaces.ajax.Configuration = {
            source: this.getId(),
            process: this.getId(),
            update: this.getId(),
            params: [{ name: this.id + '_encodeFeature', value: true },
                { name: this.id + '_cellInfo', value: cellInfo },
                { name: cellEditorId, value: cellEditorId }],
            onsuccess: (responseXML, status, xhr) => {
                PrimeFaces.ajax.Response.handle(responseXML, status, xhr, {
                    component: this,
                    handle: (content) => {
                        cellEditor.children('.p-cell-editor-output').html(content);
                    }
                });

                return true;
            },
            oncomplete: (_xhr, _status, args) => {
                if (args!.validationFailed)
                    cell.addClass('p-state-error');
                else
                    this.viewMode(cell);
            }
        };

        if (this.hasBehavior('cellEdit')) {
            this.callBehavior('cellEdit', options);
        }
        else {
            PrimeFaces.ajax.Request.handle(options);
        }
    }

    /**
     * When the inline editor a cell is active and the user requests a cancel: discards the data and loads the
     * original content of the cell.
     * @param cell The cell for which editing should be canceled.
     */
    doCellEditCancelRequest(cell: JQuery): void {
        const cellEditor = cell.children('.p-cell-editor'),
            cellIndex = cell.index(),
            cellInfo = cell.closest('tr').attr('data-nodepath')! + ',' + cellIndex;

        this.currentCell = null;

        const options: PrimeFaces.ajax.Configuration = {
            source: this.getId(),
            process: this.getId(),
            update: this.getId(),
            params: [{ name: this.id + '_encodeFeature', value: true },
                { name: this.id + '_cellEditCancel', value: true },
                { name: this.id + '_cellInfo', value: cellInfo }],
            onsuccess: (responseXML, status, xhr) => {
                PrimeFaces.ajax.Response.handle(responseXML, status, xhr, {
                    component: this,
                    handle: (content) => {
                        cellEditor.children('.p-cell-editor-input').html(content);
                    }
                });

                return true;
            },
            oncomplete: () => {
                this.viewMode(cell);
                cell.data('edit-events-bound', false);
            }
        };

        if (this.hasBehavior('cellEditCancel')) {
            this.callBehavior('cellEditCancel', options);
        }
        else {
            PrimeFaces.ajax.Request.handle(options);
        }
    }

    /**
     * When activating the inline editor of a cell, starts an AJAX request to fetch the editor's HTML. Also invokes
     * the appropriate behaviors.
     * @param cell The cell for which inline editing should be activated.
     */
    cellEditInit(cell: JQuery): void {
        const cellEditor = cell.children('.p-cell-editor'),
            cellInfo = this.getCellMeta(cell);

        const options: PrimeFaces.ajax.Configuration = {
            source: this.getId(),
            process: this.getId(),
            update: this.getId(),
            global: false,
            params: [{ name: this.id + '_encodeFeature', value: true },
                { name: this.id + '_cellEditInit', value: true },
                { name: this.id + '_cellInfo', value: cellInfo }],
            onsuccess: (responseXML, status, xhr) => {
                PrimeFaces.ajax.Response.handle(responseXML, status, xhr, {
                    component: this,
                    handle: (content) => {
                        cellEditor.children('.p-cell-editor-input').html(content);
                    }
                });

                return true;
            },
            oncomplete: () => {
                cell.data('edit-events-bound', false);
                this.showCurrentCell(cell);
            }
        };

        if (this.hasBehavior('cellEditInit')) {
            this.callBehavior('cellEditInit', options);
        }
        else {
            PrimeFaces.ajax.Request.handle(options);
        }
    }

    /**
     * Retrieves the meta data of the given cell.
     * @param cell A cell to inspect.
     * @return The meta data for the given cell.
     */
    getCellMeta(cell: JQuery): string {
        const cellIndex = cell.index(),
            cellInfo = cell.closest('tr').attr('data-nodepath')! + ',' + cellIndex;
        return cellInfo;
    }

    /**
     * Updates the vertical scroll position and adjusts the margin.
     * Also toggles CSS classes on the scroll body to indicate horizontal/vertical overflow.
     */
    updateVerticalScroll(): void {
        if (this.cfg.scrollable && this.cfg.scrollHeight) {
            if (this.bodyTable.outerHeight()! < this.scrollBody.outerHeight()!) {
                this.scrollHeaderBox.css('margin-right', '0px');
                this.scrollFooterBox.css('margin-right', '0px');
            }
            else {
                this.scrollHeaderBox.css('margin-right', this.marginRight!);
                this.scrollFooterBox.css('margin-right', this.marginRight!);
            }
        }

        // Add or remove CSS classes based on scroll overflow direction
        if (!this.scrollBody || !this.scrollBody[0]) {
            return;
        }
        const el = this.scrollBody[0];
        const hasHorizontalScroll = el.scrollWidth > el.clientWidth;
        const hasVerticalScroll = el.scrollHeight > el.clientHeight;

        el.classList.toggle('p-scrollable-x', hasHorizontalScroll);
        el.classList.toggle('p-scrollable-y', hasVerticalScroll);
    }

    /**
     * Checks whether the tree table should be sorted.
     * @param event Event that occurred.
     * @param column Column that was clicked.
     * @return Whether the tree table should be sorted.
     */
    shouldSort(event: JQuery.TriggeredEvent, column: Element): boolean {
        if (this.isEmpty()) {
            return false;
        }

        const target = $(event.target);
        if (target.closest('.p-column-customfilter', column).length) {
            return false;
        }

        return target.is('th,span');
    }

    /**
     * Checks whether any data is currently displayed.
     * @return Whether there is any data displayed currently.
     */
    isEmpty(): boolean {
        return this.tbody.children('tr.p-treetable-empty-message').length === 1;
    }

    /**
     * Adds the given sorting to the list of sortings. Each sorting describes a column by which to sort. This data table
     * may be sorted by multiple columns.
     * @param meta Sorting to add.
     */
    addSortMeta(meta: SortMeta): void {
        this.sortMeta = $.grep(this.sortMeta, (value) => {
            return value.col !== meta.col;
        });

        this.sortMeta.push(meta);
    }

    /**
     * Serializes the option from the sort meta items.
     * @param option Property of the sort meta to use.
     * @return All values from the current sort meta list for the given option.
     */
    joinSortMetaOption(option: keyof SortMeta): string {
        let value = '';

        for (let i = 0; i < this.sortMeta.length; i++) {
            value += this.sortMeta[i]![option];

            if (i !== (this.sortMeta.length - 1)) {
                value += ',';
            }
        }

        return value;
    }

    /**
     * Creates the sort order message shown to indicate what the current sort order is.
     * @param ariaLabel Optional label text from an aria attribute.
     * @param sortOrderMessage Sort order message.
     * @return The sort order message to use.
     */
    getSortMessage(ariaLabel: string | undefined, sortOrderMessage: string | undefined): string {
        const headerName = ariaLabel ? ariaLabel.split(':')[0] : '';
        return headerName + ': ' + sortOrderMessage;
    }

    /**
     * In multi-sort mode this will add number indicators to let the user know the current
     * sort order. If only one column is sorted then no indicator is displayed and will
     * only be displayed once more than one column is sorted.
     */
    updateSortPriorityIndicators(): void {
        // remove all indicator numbers first
        this.sortableColumns.find('.p-sortable-column-badge').text('').addClass('p-hidden');

        // add 1,2,3 etc to columns if more than 1 column is sorted
        const sortMeta = this.sortMeta;
        if (sortMeta && sortMeta.length > 1) {
            this.sortableColumns.each((_i, el) => {
                const id = $(el).attr("id");
                for (let i = 0; i < sortMeta.length; i++) {
                    if (sortMeta[i]!.col == id) {
                        $(el).find('.p-sortable-column-badge').text(i + 1).removeClass('p-hidden');
                    }
                }
            });
        }
    }
}
