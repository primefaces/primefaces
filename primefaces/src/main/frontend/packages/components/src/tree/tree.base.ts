/**
 * Drag mode for a tree component. Defines the parent-child relationship when a node is dragged.
 */
export type DragMode = "self" | "parent" | "ancestor";

/**
 * Mode for filtering a tree component.
 */
export type FilterMode = "lenient" | "strict";

/**
 * How the nodes of a tree are selected. When set to `single`, only at most one node can be selected by
 * clicking on it. When set to `multiple`, more than one node may be selected by clicking on each node. When set
 * to `checkbox`, each node receives a checkbox next to it that may be used for selection.
 */
export type SelectionMode = "single" | "multiple" | "checkbox";

/**
 * A set of icons to be used for a certain node type.
 */
export interface NodeIconSet {
    /** Icon to be used when the node is expanded. */
    expandedIcon: string;
    /** Icon to be used when the node is collapsed. */
    collapsedIcon: string;
}

/**
 * The configuration for the {@link BaseTree} component.
 */
export interface BaseTreeCfg extends PrimeFaces.component.BaseComponentCfg {
    /** `true` is the tree is animated, or `false` otherwise. */
    animate: boolean;
    /**
     * `true` if the content of dynamically loaded nodes is cached for the next time the node is expanded, or `false`
     * to always fetch the content from the server.
     */
    cache: boolean;
    /** `true` if the node paths are built from the keys of the nodes, or `false` if they are built from their positions. */
    nodeKeys: boolean;
    /** Optional scope for the dragging and dropping, of the draggables and droppables. */
    dragdropScope: string;
    /** `true` if nodes are draggable, or `false` otherwise. */
    draggable: boolean;
    /** Defines parent-child relationship when a node is dragged. */
    dragMode: DragMode;
    /** When enabled, the copy of the selected nodes can be dropped from a tree to another tree using Shift key. */
    dropCopyNode: boolean;
    /** `true` if nodes are droppable, or `false` otherwise. */
    droppable: boolean;
    /** `true` if the content of nodes is loaded dynamically as needed, or `false` otherwise. */
    dynamic: boolean;
    /** Event for the context menu. */
    event: string;
    /** `true` if filtering is enabled, `false` otherwise. */
    filter: boolean;
    /** Mode for filtering. */
    filterMode: FilterMode;
    /** `true` if selected nodes are highlighted, or `false` otherwise. */
    highlight: boolean;
    /** A map between the type of a node and the icons for that node. */
    iconStates: Record<string, NodeIconSet>;
    /** When enabled, the selected multiple nodes can be dragged from a tree to another tree. */
    multipleDrag: boolean;
    /** Node type of nodes for which the context menu is available. */
    nodeType: string;
    /**
     * Callback that is invoked when a node is clicked, with the tree as `this`. If it returns `false`, the click on
     * the node is ignored.
     * @param node The tree node that was clicked.
     * @param event The mouse click (or key) event that occurred.
     * @returns `false` to ignore the click, anything else to allow the node to be selected.
     */
    onNodeClick: (this: BaseTree, node: JQuery, event: JQuery.TriggeredEvent) => boolean | void;
    /** Whether toggling a node checkbox is propagated downwards. */
    propagateDown: boolean;
    /** Whether toggling a node checkbox is propagated upwards. */
    propagateUp: boolean;
    /** How the node of this tree can be selected, if selection is enabled at all. */
    selectionMode: SelectionMode;
}

/**
 * The drag & drop methods called by {@link BaseTree.expandNode} for dynamically loaded nodes. They are only
 * implemented by the {@link VerticalTree}.
 */
export interface BaseTree<Cfg extends BaseTreeCfg = BaseTreeCfg> {
    /**
     * Sets up the draggable for the given elements, implemented by the vertical tree.
     * @param elements A list of draggable nodes to set up.
     */
    makeDraggable?(elements: JQuery): void;

    /**
     * Sets up the drop points for the given elements, implemented by the vertical tree.
     * @param elements A list of drop points to set up.
     */
    makeDropPoints?(elements: JQuery): void;

    /**
     * Sets up the droppables for the droppable nodes, implemented by the vertical tree.
     * @param elements List of elements to make droppable.
     */
    makeDropNodes?(elements: JQuery): void;
}

/**
 * __PrimeFaces Base Tree Component__
 *
 * A tree is used for displaying hierarchical data and creating a site navigation.
 */
export class BaseTree<Cfg extends BaseTreeCfg = BaseTreeCfg> extends PrimeFaces.component.BaseComponent<Cfg> {
    /** When multiple nodes are selected, the selected node on which the user clicked most recently. */
    cursorNode?: JQuery;
    /** DOM element of the node which is currently focused, if any. */
    focusedNode: JQuery | null = null;
    /** Target of the context menu, when a context menu is used. */
    jqTargetId?: string;
    /** List of nodes which are currently selected. Each item is the node path of a selected node. */
    selections: string[] = [];
    /** DOM element of the hidden form element that holds the list of selected nodes. */
    selectionHolder: JQuery = $();

    override init(cfg: PrimeFaces.component.PartialComponentCfg<Cfg>): void {
        super.init(cfg);
        this.cfg.highlight = (this.cfg.highlight === false) ? false : true;
        this.focusedNode = null;

        if (!this.cfg.disabled) {
            if (this.cfg.selectionMode) {
                this.initSelection();
            }

            this.bindEvents();

            this.jq.attr('data-p-ref', cfg.ref);
        }
    }

    /**
     * Called when this tree is initialized. Performs any setup required for enabling the selection of node.
     */
    initSelection(): void {
        this.selectionHolder = $(this.jqId + '_selection');
        const selectionsValue = this.selectionHolder.val() as string;
        this.selections = selectionsValue === '' ? [] : selectionsValue.split(',');

        if (this.cursorNode) {
            this.cursorNode = this.jq.find('.p-treenode[data-nodepath="' + CSS.escape(this.getNodePath(this.cursorNode)) + '"]');
        }

        if (this.isCheckboxSelection() && this.cfg.propagateUp) {
            this.preselectCheckbox();
        }
    }

    override bindContextMenu(
        menuComponent: PrimeFaces.component.ContextMenuLikeComponent,
        targetComponent: this,
        targetId: string,
        cfg: PrimeFaces.component.PartialComponentCfg<PrimeFaces.component.ContextMenuLikeComponentCfg>
    ): void {
        const nodeContentSelector = targetId + ' .p-tree-selectable',
            containerEvent = cfg.event + '.tree' + this.id;
        let nodeEvent = cfg.nodeType ? cfg.event + '.treenode.' + cfg.nodeType : cfg.event + '.treenode';
        nodeEvent = nodeEvent + this.id;

        $(document).off(nodeEvent, nodeContentSelector).on(nodeEvent, nodeContentSelector, null, (e) => {
            const nodeContent = $(e.currentTarget);

            if ($(e.target).is(':not(.p-tree-toggler)') && (cfg.nodeType === undefined || nodeContent.parent().data('nodetype') === cfg.nodeType)) {
                const isContextMenuDelayed = targetComponent.nodeRightClick(e, nodeContent, () => {
                    menuComponent.show(e);
                });

                if (isContextMenuDelayed) {
                    e.preventDefault();
                    e.stopPropagation();
                }
            }
        });

        $(document).off(containerEvent, targetId).on(containerEvent, targetId, null, (e) => {
            if (e.target.id == targetComponent.id && targetComponent.isEmpty()) {
                menuComponent.show(e);
            }
        });
        this.addDestroyListener(() => {
            $(document).off(nodeEvent + ' ' + containerEvent);
        });
    }

    /**
     * Expands the given node, as if the user had clicked on the `+` icon of the node. The children of the node will now
     * be visible.
     * @param node Node to expand.
     */
    expandNode(node: JQuery): void {
        // without dynamic, only the children of a lazy node are missing
        if (this.cfg.dynamic || (node.is('[data-unloaded]') && this.getNodeChildrenContainer(node).children().length === 0)) {
            if (this.cfg.cache && this.getNodeChildrenContainer(node).children().length > 0) {
                this.showNodeChildren(node);

                return;
            }

            if (node.data('processing')) {
                PrimeFaces.debug('Node is already being expanded, ignoring expand event.');
                return;
            }

            node.data('processing', true);

            const options: PrimeFaces.ajax.Configuration = {
                source: this.getId(),
                process: this.getId(),
                update: this.getId(),
                formId: this.getParentFormId(),
                params: [
                    { name: this.id + '_expandNode', value: this.getNodePath(node) }
                ],
                onsuccess: (responseXML, status, xhr) => {
                    PrimeFaces.ajax.Response.handle(responseXML, status, xhr, {
                        component: this,
                        handle: (content) => {
                            const nodeChildrenContainer = this.getNodeChildrenContainer(node);
                            nodeChildrenContainer.append(content);

                            this.showNodeChildren(node);

                            if (this.cfg.draggable) {
                                this.makeDraggable!(nodeChildrenContainer.find('.p-treenode-content'));
                            }

                            if (this.cfg.droppable) {
                                this.makeDropPoints!(nodeChildrenContainer.find('li.p-tree-droppoint'));
                                this.makeDropNodes!(nodeChildrenContainer.find('div.p-treenode-droppable'));
                            }
                        }
                    });

                    return true;
                },
                oncomplete: (_xhr, _status, args) => {
                    node.removeData('processing');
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
        else {
            this.showNodeChildren(node);
            this.fireExpandEvent(node);
        }
    }

    /**
     * Called when a node was expanded. Fire the appropriate event.
     * @param node The node for which to fire the event.
     */
    fireExpandEvent(node: JQuery): void {
        if (this.hasBehavior('expand')) {
            const ext = {
                params: [
                    { name: this.id + '_expandNode', value: this.getNodePath(node) }
                ]
            };

            this.callBehavior('expand', ext);
        }
    }

    /**
     * Called when a node was collapsed. Fire the appropriate event.
     * @param node The node for which to fire the event.
     */
    fireCollapseEvent(node: JQuery): void {
        if (this.hasBehavior('collapse')) {
            const ext = {
                params: [
                    { name: this.id + '_collapseNode', value: this.getNodePath(node) }
                ]
            };

            this.callBehavior('collapse', ext);
        }
    }

    /**
     * Finds the DOM element for the container which contains the child nodes of the given node.
     * @param node A node for which to get the children container.
     * @return The container with the children of the given node.
     */
    getNodeChildrenContainer(node: JQuery): JQuery {
        throw "Unsupported Operation";
    }

    /**
     * Makes the children of the given node visible. Called when a node is expanded.
     * @param node Node with children to display.
     */
    showNodeChildren(node: JQuery): void {
        throw "Unsupported Operation";
    }

    /**
     * Saves the list of currently selected nodes in a hidden form element.
     */
    writeSelections(): void {
        this.selectionHolder.val(this.selections.join(','));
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
     * Called when a node was selected. Fire the appropriate event.
     * @param node The node for which to fire the event.
     */
    fireNodeSelectEvent(node: JQuery): void {
        if (this.isCheckboxSelection() && this.cfg.dynamic) {
            const options: PrimeFaces.ajax.Configuration = {
                source: this.getId(),
                process: this.getId()
            };

            options.params = [
                { name: this.id + '_instantSelection', value: this.getNodePath(node) }
            ];

            options.oncomplete = (_xhr, _status, args) => {
                this.addDescendantsToSelection(args);
            };

            if (this.hasBehavior('select')) {
                this.callBehavior('select', options);
            }
            else {
                PrimeFaces.ajax.Request.handle(options);
            }
        }
        else {
            if (this.hasBehavior('select')) {
                const ext = {
                    params: [
                        { name: this.id + '_instantSelection', value: this.getNodePath(node) }
                    ]
                };

                this.callBehavior('select', ext);
            }
        }
    }

    /**
     * Called when a node was unselected. Fire the appropriate event.
     * @param node The node for which to fire the event.
     */
    fireNodeUnselectEvent(node: JQuery): void {
        if (this.hasBehavior('unselect')) {
            const ext = {
                params: [
                    { name: this.id + '_instantUnselection', value: this.getNodePath(node) }
                ]
            };

            this.callBehavior('unselect', ext);
        }
    }

    /**
     * Called when a right click was performed on a node. Fire the appropriate event.
     * @param node The node for which to fire the event.
     * @param fnShowMenu Callback that is invoked once the context menu is shown.
     */
    fireContextMenuEvent(node: JQuery, fnShowMenu: () => void): void {
        if (this.hasBehavior('contextMenu')) {
            const ext: Partial<PrimeFaces.ajax.ConfigurationExtender> = {
                params: [
                    { name: this.id + '_contextMenuNode', value: this.getNodePath(node) }
                ],
                oncomplete: () => {
                    fnShowMenu();
                }
            };

            this.callBehavior('contextMenu', ext);
        } else {
            fnShowMenu();
        }
    }

    /**
     * Finds the node path (unique ID) of the given node.
     * @param node A node for which to find the node path.
     * @return The node path of the given node.
     */
    getNodePath(node: JQuery): string {
        return node.attr('data-nodepath') as string;
    }

    /**
     * Checks whether the given node is currently selected, irrespective of the current selection mode.
     * @param node A node to check.
     * @return `true` if the given node is selected, or `false` otherwise.
     */
    isNodeSelected(node: JQuery): boolean {
        return $.inArray(this.getNodePath(node), this.selections) != -1;
    }

    /**
     * Checks whether the selection mode of this tree is set to `single`.
     * @return `true` if the current selection mode is `single`, or `false` otherwise.
     */
    isSingleSelection(): boolean {
        return this.cfg.selectionMode == 'single';
    }

    /**
     * Checks whether the selection mode of this tree is set to `multiple`.
     * @return `true` if the current selection mode is `multiple`, or `false` otherwise.
     */
    isMultipleSelection(): boolean {
        return this.cfg.selectionMode == 'multiple';
    }

    /**
     * Checks whether the selection mode of this tree is set to `checkbox`.
     * @return `true` if the current selection mode is `checkbox`, or `false` otherwise.
     */
    isCheckboxSelection(): boolean {
        return this.cfg.selectionMode == 'checkbox';
    }

    /**
     * Adds the given node to the list of selected nodes.
     * @param nodePath Node path of the node to add to the selected nodes.
     */
    addToSelection(nodePath: string): void {
        if (!PrimeFaces.inArray(this.selections, nodePath)) {
            this.selections.push(nodePath);
        }
    }

    /**
     * Removes the given node from the list of currently selected nodes.
     * @param nodePath Node path of a node to to remove from the current selection.
     */
    removeFromSelection(nodePath: string): void {
        this.selections = $.grep(this.selections, (r) => {
            return r !== nodePath;
        });
    }

    /**
     * Removes all chilren of the given node from the list of currently selected nodes.
     * @param nodePath Node path of a node to process.
     * @param keptNodePaths Node paths of non-selectable descendants which, together with their own descendants, keep
     * their selection state.
     */
    removeDescendantsFromSelection(nodePath: string, keptNodePaths?: string[]): void {
        keptNodePaths = keptNodePaths || [];
        const newSelections: string[] = [];
        for (let i = 0; i < this.selections.length; i++) {
            const selection = this.selections[i]!;
            let kept = selection.indexOf(nodePath + '_') !== 0;

            for (let j = 0; !kept && j < keptNodePaths.length; j++) {
                kept = selection === keptNodePaths[j] || selection.indexOf(keptNodePaths[j] + '_') === 0;
            }

            if (kept)
                newSelections.push(selection);
        }
        this.selections = newSelections;
    }

    /**
     * Checks whether the given node can be selected, i.e. whether its `TreeNode` is selectable.
     * @param node A node to check.
     * @return `true` if the node is selectable, `false` otherwise.
     */
    isSelectableNode(node: JQuery): boolean {
        return node.children('.p-treenode-content').hasClass('p-tree-selectable');
    }

    /**
     * Toggles the checkbox of the given child nodes and their descendants when the selection propagates down. A
     * non-selectable node and its whole subtree are left untouched, just like
     * `TreeSelection#select` does on the server side, see #14798.
     * @param children Child nodes to toggle.
     * @param checked `true` if the parent node was checked before it was toggled, `false` otherwise.
     * @param skippedNodePaths Collects the node paths of the skipped non-selectable nodes.
     */
    propagateCheckboxDown(children: JQuery, checked: boolean, skippedNodePaths: string[]): void {
        children.each((_i, el) => {
            const child = $(el);
            if (!this.isSelectableNode(child)) {
                skippedNodePaths.push(this.getNodePath(child));
                return;
            }

            const checkbox = child.find('> .p-treenode-content > .p-checkbox');
            if (checkbox.length) {
                this.toggleCheckboxState(checkbox, checked);
            }
            this.propagateCheckboxDown(this.getChildNodes(child), checked, skippedNodePaths);
        });
    }

    /**
     * Finds the rendered child nodes of the given node.
     * @param node A node for which to find the children.
     * @return The child nodes of the given node.
     */
    getChildNodes(node: JQuery): JQuery {
        throw "Unsupported Operation";
    }

    /**
     * Invoked in response to a normal click on a node.
     * @param event Event of the click.
     * @param nodeContent Content of the clicked node.
     */
    nodeClick(event: JQuery.TriggeredEvent, nodeContent: JQuery): void {
        if ($(event.target).is(':not(.p-tree-toggler)')) {
            const node = nodeContent.parent(),
                selectable = nodeContent.hasClass('p-tree-selectable');

            if (this.cfg.onNodeClick) {
                const retVal = this.cfg.onNodeClick.call(this, node, event);
                if (retVal === false) {
                    return;
                }
            }

            if (selectable && this.cfg.selectionMode) {
                const selected = this.isNodeSelected(node),
                    metaKey = event.metaKey || event.ctrlKey,
                    shiftKey = event.shiftKey;

                if (this.isCheckboxSelection()) {
                    this.toggleCheckboxNode(node);
                }
                else {
                    if (selected && (metaKey)) {
                        this.unselectNode(node);
                    }
                    else {
                        if (this.isSingleSelection() || (this.isMultipleSelection() && !metaKey)) {
                            this.unselectAllNodes();
                        }

                        if (this.isMultipleSelection() && shiftKey && this.cursorNode && (this.cursorNode.parent().is(node.parent()))) {
                            const parentList = node.parent(),
                                treenodes = parentList.children('li.p-treenode'),
                                currentNodeIndex = treenodes.index(node),
                                cursorNodeIndex = treenodes.index(this.cursorNode),
                                startIndex = (currentNodeIndex > cursorNodeIndex) ? cursorNodeIndex : currentNodeIndex,
                                endIndex = (currentNodeIndex > cursorNodeIndex) ? (currentNodeIndex + 1) : (cursorNodeIndex + 1);

                            for (let i = startIndex; i < endIndex; i++) {
                                const treenode = treenodes.eq(i);
                                if (treenode.is(':visible')) {
                                    if (i === (endIndex - 1))
                                        this.selectNode(treenode);
                                    else
                                        this.selectNode(treenode, true);
                                }
                            }
                        }
                        else {
                            this.selectNode(node);
                            this.cursorNode = node;
                        }
                    }
                }

                if ($(event.target).is(':not(:input:enabled)')) {
                    PrimeFaces.clearSelection();
                    this.focusNode(node);
                }
            }
        }
    }

    /**
     * Invoked in response to a right click on a node.
     * @param event Event of the right click.
     * @param nodeContent Content of the clicked node.
     * @param fnShowMenu Callback that is invoked when the context menu is shown.
     * @return `true` if the context menu was opened, or `false` otherwise.
     */
    nodeRightClick(event: JQuery.TriggeredEvent, nodeContent: JQuery, fnShowMenu: () => void): boolean {
        PrimeFaces.clearSelection();

        if ($(event.target).is(':not(.p-tree-toggler)')) {
            const node = nodeContent.parent(),
                selectable = nodeContent.hasClass('p-tree-selectable');

            if (selectable && this.cfg.selectionMode) {
                const selected = this.isNodeSelected(node);
                if (!selected) {
                    if (this.isCheckboxSelection()) {
                        this.toggleCheckboxNode(node);
                    }
                    else {
                        this.unselectAllNodes();
                        this.selectNode(node, true);
                        this.cursorNode = node;
                    }
                }

                this.fireContextMenuEvent(node, fnShowMenu);
                return true;
            }
        }
        return false;
    }

    /**
     * A sub class may perform any setup related to registering event handlers in this method, such as listening to
     * mouse clicks or keyboard presses.
     */
    bindEvents(): void {
        throw "Unsupported Operation";
    }

    /**
     * This method must select the given node. When `silent` is set to `true`, no events should be triggered in response
     * to this action.
     * @param node A node of this tree to select.
     * @param silent `true` if no events should be triggered, or `false` otherwise.
     */
    selectNode(node: JQuery, silent?: boolean): void {
        throw "Unsupported Operation";
    }

    /**
     * This method must unselect the given node. When `silent` is set to `true`, no events should be triggered in
     * response to this action.
     * @param node A node of this tree to unselect.
     * @param silent `true` if no events should be triggered, or `false` otherwise.
     */
    unselectNode(node: JQuery, silent?: boolean): void {
        throw "Unsupported Operation";
    }

    /**
     * This method must unselect all nodes of this tree that are selected.
     */
    unselectAllNodes(): void {
        throw "Unsupported Operation";
    }

    /**
     * Called once during component initialization if this tree has got nodes with selectable checkboxes.
     */
    preselectCheckbox(): void {
        throw "Unsupported Operation";
    }

    /**
     * Called when the nodes of this tree are selected via checkboxes. Must select the checkbox of the given node.
     * @param node Node with a checkbox to toggle.
     */
    toggleCheckboxNode(node: JQuery): void {
        throw "Unsupported Operation";
    }

    /**
     * Checks whether this tree is empty, that is, whether it contains any nodes.
     * @return `true` if this tree has got no nodes, or `false` otherwise.
     */
    isEmpty(): boolean {
        throw "Unsupported Operation";
    }

    /**
     * When this tree has got selectable nodes with checkboxes, checks or unchecks the given checkbox.
     * @param checkbox A checkbox of a node to check or uncheck.
     * @param checked `true` to check the given node, `false` to uncheck it.
     */
    toggleCheckboxState(checkbox: JQuery, checked: boolean): void {
        if (checked)
            this.uncheck(checkbox);
        else
            this.check(checkbox);
    }

    /**
     * When this tree has got selectable nodes with checkboxes, partially selects the given checkbox. Does nothing
     * otherwise.
     * @param checkbox Checkbox of a node to check partially.
     */
    partialCheck(checkbox: JQuery): void {
        const box = checkbox.children('.p-checkbox-box'),
            icon = box.children('.p-checkbox-icon'),
            treeNode = checkbox.closest('.p-treenode'),
            nodePath = this.getNodePath(treeNode);

        box.removeClass('p-state-active');
        treeNode.find('> .p-treenode-content').removeClass('p-state-highlight')
            .find('> .p-treenode-label').removeClass('p-state-highlight');
        icon.removeClass('p-checkbox-checked-icon').addClass('p-checkbox-indeterminate-icon');
        treeNode.removeClass('p-treenode-selected p-treenode-unselected').addClass('p-treenode-hasselected').attr('aria-checked', 'false').attr('aria-selected', 'false');

        this.removeFromSelection(nodePath);
    }

    /**
     * When this tree has got selectable nodes with checkboxes, selects the given checkbox. Does nothing otherwise.
     * @param checkbox Checkbox of a node to check.
     */
    check(checkbox: JQuery): void {
        const box = checkbox.children('.p-checkbox-box'),
            icon = box.children('.p-checkbox-icon'),
            treeNode = checkbox.closest('.p-treenode'),
            nodePath = this.getNodePath(treeNode);

        box.addClass('p-state-active');
        icon.removeClass('p-checkbox-indeterminate-icon').addClass('p-checkbox-checked-icon');
        treeNode.removeClass('p-treenode-hasselected p-treenode-unselected').addClass('p-treenode-selected').attr('aria-checked', 'true').attr('aria-selected', 'true');

        this.addToSelection(nodePath);
    }

    /**
     * When this tree has got selectable nodes with checkboxes, unselects the given checkbox. Does nothing otherwise.
     * @param checkbox Checkbox of a node to uncheck.
     */
    uncheck(checkbox: JQuery): void {
        const box = checkbox.children('.p-checkbox-box'),
            icon = box.children('.p-checkbox-icon'),
            treeNode = checkbox.closest('.p-treenode'),
            nodePath = this.getNodePath(treeNode);

        box.removeClass('p-state-active');
        icon.removeClass('p-checkbox-indeterminate-icon p-checkbox-checked-icon');
        treeNode.removeClass('p-treenode-hasselected p-treenode-selected').addClass('p-treenode-unselected').attr('aria-checked', 'false').attr('aria-selected', 'false');

        this.removeFromSelection(nodePath);
    }

    /**
     * Checks whether the given node is currently expanded, that is, whether its children are visible.
     * @param node Node to check.
     * @return `true` if the node is expanded, or `false` otherwise.
     */
    isExpanded(node: JQuery): boolean {
        return this.getNodeChildrenContainer(node).is(':visible');
    }

    /**
     * Puts focus on the given node.
     * @param node A node on which to put focus.
     */
    focusNode(node: JQuery): void {
        throw "Unsupported Operation";
    }

}
