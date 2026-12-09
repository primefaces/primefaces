import { core } from "./core.js";
import { ajax } from "./core.ajax.js";
import { env } from "./core.env.js";
import { expressions } from "./core.expressions.js";
import { position } from "./core.position.js";
import type { BaseComponent, DynamicOverlayComponent } from "./core.component.js";
import { scrollParent as closestScrollParent } from "../interaction/interaction.js";

/** Running requests per component or loading part (element), see `Utils.trackLoading`. */
const loadingCounts = new WeakMap<object, number>();

/**
 * The class with various utilities needed by PrimeFaces.
 */
export class Utils {
    /** Original source positions of relocated overlay components, retained across direct AJAX updates. */
    private overlayPlaceholders = new WeakMap<BaseComponent, JQuery>();

    /**
     * Removes the source marker of a relocated overlay component without removing the overlay itself (its `remove`
     * handler).
     * @param component The relocated overlay component.
     */
    removeOverlayPlaceholder(component: BaseComponent): void {
        const placeholder = this.overlayPlaceholders.get(component);
        placeholder?.off('remove.pfOverlay');
        placeholder?.[0]?.remove();
        this.overlayPlaceholders.delete(component);
    }

    /**
     * TextEncoder instance used for string encoding operations.
     * 
     * Initialized as `null` and typically set to a {@Link TextEncoder} instance
     * when needed.
     */
    private TEXT_ENCODER: TextEncoder | null = null;

    /**
     * Finds the element to which the overlay panel should be appended. If none is specified explicitly, append the
     * panel to the body.
     * @param component A component that has a panel to be appended.
     * @param target The DOM element that is the target of this overlay
     * @param overlay The DOM element for the overlay.
     * @return The search expression for the element to which the overlay panel should be appended.
     */
    resolveAppendTo(component: DynamicOverlayComponent, target: JQuery, overlay: JQuery): string | null | undefined {
        if (component && target && target[0]) {
            var dialog = target[0].closest('.p-dialog');

            if (dialog && overlay && overlay.length) {
                var $dialog = $(dialog);

                //set position as fixed to scroll with dialog
                if ($dialog.css('position') === 'fixed') {
                    overlay.css('position', 'fixed');
                }

                //append to body if not already appended by user choice
                if(!component.cfg.appendTo) {
                    component.cfg.appendTo = "@(body)";
                    return component.cfg.appendTo;
                }
            }

            return component.cfg.appendTo;
        }

        return null;
    }

    /**
     * Finds the container element to which an overlay component should be appended. This is either the element
     * specified by the component configurations's `appendTo` attribute, or the document BODY element otherwise.
     * @typeParam Cfg Type of the component configuration.
     * @typeParam Component Type of the component.
     * @param component A component to be displayed as an overlay.
     * @return The container DOM element to which the overlay is to be appended.
     */
    resolveDynamicOverlayContainer<
        Cfg extends PrimeFaces.component.DynamicOverlayFeatureComponentCfg,
        Component extends PrimeFaces.component.DynamicOverlayFeatureComponent<Cfg>
    >(component: Component): JQuery {
        return component.cfg.appendTo
            ? expressions.SearchExpressionFacade.resolveComponentsAsSelector(component.jq, component.cfg.appendTo)
            : $(document.body);
    }

    /**
     * Rounds a number towards 0, e.g. `-3.9` => `-3` and `3.9` => `3`.
     * @param value Ro
     */
    roundTowardsZero(value: number): number {
        return parseInt(String(value), 10);
    }

    /**
     * Cleanup the `detached` overlay.
     *
     * If you update a component, the overlay is rendered as specified in the component tree (XHTML view), but moved
     * to a different container via JavaScript.
     *
     * This means that after an AJAX update, we now have 2 overlays with the same id:
     *
     * 1. The newly rendered overlay, as a child of the element specified by the component tree (XHTML view)
     * 1. The old, detached overlay, as a child of the element specified by `appendTo` attribute
     *
     * We now need to remove the detached overlay. This is done by this function.
     * @typeParam Cfg Type of the component configuration.
     * @typeParam Component Type of the component.
     * @param component The (old) overlay component instance.
     * @param overlay The DOM element for the overlay.
     * @param overlayId ID of the overlay, usually the component ID.
     * @param appendTo The container to which the overlay is appended.
     */
    cleanupDynamicOverlay<
        Cfg extends PrimeFaces.component.DynamicOverlayFeatureComponentCfg,
        Component extends PrimeFaces.component.DynamicOverlayFeatureComponent<Cfg>
    >(component: Component, overlay: JQuery, overlayId: string, appendTo: JQuery): void {
        if (component.cfg.appendTo) {
            var overlays = $("[id='" + overlayId + "']");
            if (overlays.length > 1) {
                appendTo.children("[id='" + overlayId + "']").remove();
            }
        }
    }

    /**
     * Removes the overlay from the overlay container as specified by the `appendTo` attribute.
     * @typeParam Cfg Type of the component configuration.
     * @typeParam Component Type of the component.
     * @param component The overlay component instance.
     * @param overlay The (new) DOM element of the overlay. These will not be
     * removed. Pass null to remove all overlays with the matching ID.
     * @param overlayId ID of the the overlay, usually the component ID.
     * @param appendTo The container to which the overlay is appended.
     */
    removeDynamicOverlay<
        Cfg extends PrimeFaces.component.DynamicOverlayFeatureComponentCfg,
        Component extends PrimeFaces.component.DynamicOverlayFeatureComponent<Cfg>
    >(component: Component, overlay: JQuery | null, overlayId: string, appendTo: JQuery): void {
        appendTo.children("[id='" +  overlayId + "']").not(overlay ?? (() => false)).remove();
    }

    /**
     * An overlay component is moved in the DOM to the position as specified by the `appendTo` attribute. This function
     * moves the component to its position in the DOM and removes old elements from previous AJAX updates.
     * @typeParam Cfg Type of the component configuration.
     * @typeParam Component Type of the component.
     * @param component The overlay component instance.
     * @param overlay The DOM element for the overlay.
     * @param overlayId ID of the overlay, usually the component ID.
     * @param appendTo The container to which the overlay is appended.
     */
    appendDynamicOverlay<
        Cfg extends PrimeFaces.component.DynamicOverlayFeatureComponentCfg,
        Component extends PrimeFaces.component.DynamicOverlayFeatureComponent<Cfg>
    >(component: Component, overlay: JQuery, overlayId: string, appendTo: JQuery): void {
        var elementParent = overlay.parent();

        // skip when the parent currently is already the same
        // this likely happens when the dialog is updated directly instead of a container
        // as our ajax update mechanism just updates by id
        if (!elementParent.is(appendTo)
                && !appendTo.is(overlay)) {

            this.removeDynamicOverlay(component, overlay, overlayId, appendTo);
            this.removeOverlayPlaceholder(component);
            // only the component element itself leaves its source container, a panel (e.g. of p:selectOneMenu) is
            // removed when its component is destroyed
            if (overlay.is(component.jq)) {
                this.overlayPlaceholders.set(component, $('<span hidden class="p-overlay-placeholder"></span>').insertBefore(overlay));
            }

            overlay.appendTo(appendTo);
        }
    }

    /**
     * Creates a new (empty) container for a modal overlay. A modal overlay is an overlay that blocks the content
     * below it. To remove the modal overlay, use {@link removeModal}.
     * @param component An overlay component instance.
     * @param overlay The modal overlay element should be a DIV.
     * @param tabbablesCallback A supplier function that return a list of tabbable elements. A
     * tabbable element is an element to which the user can navigate to via the tab key.
     * @return The DOM element for the newly added modal overlay container.
     */
    addModal(component: BaseComponent, overlay: JQuery, tabbablesCallback: () => JQuery): JQuery {
        const id = component.getId();
        const zIndex = parseInt(overlay.css('z-index')) - 1;

        const role = core.isComponentOfTypeName(component, "ConfirmDialog") ? 'alertdialog' : 'dialog';
        overlay.attr({
            'role': role,
            'aria-hidden': false,
            'aria-modal': true,
            'aria-live': 'polite',
        });

        this.preventTabbing(component, id, zIndex, tabbablesCallback);

        if (component.cfg.blockScroll) {
            this.preventScrolling();
        }

        var modalId = id + '_modal';
        var modalOverlay = $('<div id="' + modalId + '" class="p-component-overlay p-dialog-mask"></div>');
        modalOverlay.appendTo($(document.body));
        modalOverlay.css('z-index' , String(zIndex));

        return modalOverlay;
    }

    /**
     * Given a modal overlay, prevents navigating via the tab key to elements outside of that modal overlay. Use
     * {@link enableTabbing} to restore the original behavior.
     * @param component An overlay component instance.
     * @param id ID of a modal overlay component.
     * @param zIndex The z-index of the modal overlay.
     * @param tabbablesCallback A supplier function that return a list of tabbable elements. A
     * tabbable element is an element to which the user can navigate to via the tab key.
     */
    preventTabbing(component: BaseComponent | undefined, id: string, zIndex: number, tabbablesCallback: () => JQuery): void {
        //Disable tabbing out of modal and stop events from targets outside of the overlay element
        var $documentInIframe = component && component.cfg && component.cfg.iframe ? component.cfg.iframe.get(0)?.contentWindow?.document : undefined;
        var $document = $($documentInIframe ? [document, $documentInIframe] : document);
        $document.on('focus.' + id + ' mousedown.' + id + ' mouseup.' + id, (event) => {
            var target = $(event.target);
            if (!target.is(document.body) && (!$documentInIframe && target.zIndex() < zIndex && target.parent().zIndex() < zIndex)) {
                event.preventDefault();
            }
        });
        $document.on('keydown.' + id, (event) => {
            var target = $(event.target);
            if (event.key === 'Tab') {
                var tabbables = tabbablesCallback();
                if (tabbables.length) {
                    var first = tabbables.filter(':first'),
                    last = tabbables.filter(':last'),
                    focusingRadioItem = null;

                    if(first.is(':radio')) {
                        focusingRadioItem = tabbables.filter('[name="' + CSS.escape(first.attr('name') ?? "") + '"]').filter(':checked');
                        if(focusingRadioItem.length > 0) {
                            first = focusingRadioItem;
                        }
                    }

                    if(last.is(':radio')) {
                        focusingRadioItem = tabbables.filter('[name="' + CSS.escape(last.attr('name') ?? "") + '"]').filter(':checked');
                        if(focusingRadioItem.length > 0) {
                            last = focusingRadioItem;
                        }
                    }

                    const focusElement = (element: JQuery) => {
                        element.focus(1);
                        event.preventDefault();
                    };

                    if (target.is(document.body) || ($(event.target).is(last) || (event.target instanceof Element && last.has(event.target).length > 0)) && !event.shiftKey) {
                        focusElement(first);
                    } else if (($(event.target).is(first) || (event.target instanceof Element && first.has(event.target).length > 0)) && event.shiftKey) {
                        focusElement(last);
                    }
                }
            }
            else if (event.ctrlKey) { 
                // #8965 allow cut, copy, paste
                return;
            }
            else if (!target.is(document.body) && (!$documentInIframe && target.zIndex() < zIndex && target.parent().zIndex() < zIndex)) {
                event.preventDefault();
            }
        });
    }

    /**
     * Given a modal overlay component, removes the modal overlay element from the DOM. This reverts the changes as
     * made by {@link addModal}.
     * @param component A modal overlay component instance.
     * @param overlay The modal overlay element should be a DIV.
     */
    removeModal(component: BaseComponent, overlay?: JQuery | null): void {
        const id = component.getId();
        const modalId = id + '_modal';

        if (overlay) {
            overlay.attr({
                'aria-hidden': true
                ,'aria-modal': false
                ,'aria-live': 'off'
            });
        }

        // if the id contains a ':'
        $(core.escapeClientId(modalId)).remove();

        // if the id does NOT contain a ':'
        $(document.body).children("[id='" + modalId + "']").remove();

        if (component.cfg.blockScroll) {
            this.enableScrolling();
        }

        this.enableTabbing(component, id);
    }

    /**
     * Enables navigating to an element via the tab key outside an overlay component. Usually called when a modal
     * overlay is removed. This reverts the changes as made by {@link preventTabbing}.
     * @param component A modal overlay component instance.
     * @param id ID of a modal overlay, usually the component ID.
     */
    enableTabbing(component: BaseComponent | undefined, id: string): void {
        var $documentInIframe = component && component.cfg && component.cfg.iframe ? component.cfg.iframe.get(0)?.contentWindow?.document : undefined;
        var $document = $($documentInIframe ? [document, $documentInIframe] : document);

        $document.off('focus.' + id + ' mousedown.' + id + ' mouseup.' + id + ' keydown.' + id);
    }

    /**
     * Checks if a modal with the given ID is currently displayed.
     * @param id The base ID of a modal overlay, usually the component ID.
     * @return Whether the modal with the given ID is displayed.
     */
    isModalActive(id: string): boolean {
        var modalId = id + '_modal';

        return $(core.escapeClientId(modalId)).length === 1
            || $(document.body).children("[id='" + modalId + "']").length === 1;
    }

    /**
     * Is this scrollable parent a type that should be bound to the window element.
     *
     * @param jq An element to check if should be bound to window scroll. 
     * @return true this this JQ should be bound to the window scroll event
     */
    isScrollParentWindow(jq: JQuery | undefined | null): boolean {
        // nodeType 9 is for document element;
        return jq !== undefined && jq !== null && (jq.is('body') || jq.is('html') || jq[0]?.nodeType === 9);
    }

    /**
     * Registers a callback on the document that is invoked when the user clicks on an element outside the overlay
     * component.
     *
     * @param component An overlay component instance.
     * @param hideNamespace A click event with a namespace to listen to, such as `mousedown.componentId`.
     * @param overlay The DOM element for the overlay.
     * @param resolveIgnoredElementsCallback The callback which
     * resolves the elements to ignore when the user clicks outside the overlay. The `hideCallback` is not invoked
     * when the user clicks on one those elements.
     * @param hideCallback A callback that is invoked when the user clicks on an element outside the overlay component.
     * @returns Object that can be used to remove the registered handler.
     */
    registerHideOverlayHandler(
        component: BaseComponent,
        hideNamespace: string,
        overlay: JQuery,
        resolveIgnoredElementsCallback: PrimeFaces.OverlayResolveIgnoredElementCallback | undefined | null,
        hideCallback: PrimeFaces.OverlayHideCallback
    ): PrimeFaces.Unbindable {

        const unbindHideHandler = () => {
            $(document).off(hideNamespace);
        };

        component.addDestroyListener(unbindHideHandler);
        component.addRefreshListener(unbindHideHandler);

        $(document).off(hideNamespace).on(hideNamespace, (e) => {
            if (overlay.is(':hidden') || overlay.css('visibility') === 'hidden') {
                return;
            }

            var $eventTarget: JQuery<any> = $(e.target);

            // do nothing when the element should be ignored
            if (resolveIgnoredElementsCallback) {
                const elementsToIgnore: JQuery<any> | null | undefined = resolveIgnoredElementsCallback(e);
                if (elementsToIgnore) {
                    if (elementsToIgnore.is($eventTarget) || 
                        // @ts-expect-error @types/jquery is wrong, "has" accepts a JQuery instance
                        elementsToIgnore.has($eventTarget)
                        .length > 0) {
                        return;
                    }
                }
            }

            hideCallback(e, $eventTarget);
        });

        return {
            unbind: unbindHideHandler
        };
    }

    /**
     * Registers a callback that is invoked when the window is resized.
     * @param component A component instance for which to register a resize handler.
     * @param resizeNamespace A resize event with a namespace to listen to, such as `resize.componentId`.
     * @param element An element that prevents the callback from being invoked when it is not
     * visible, usually a child element of the component.
     * @param resizeCallback A callback that is invoked when the window is resized.
     * @param params Optional CSS selector. If given, the callback is invoked only when the resize event
     * is triggered on an element the given selector.
     * @returns Object that can be used to remove the registered handler.
     */
    registerResizeHandler(
        component: BaseComponent,
        resizeNamespace: string,
        element: JQuery | undefined | null,
        resizeCallback: PrimeFaces.ResizeCallback,
        params?: string
    ): PrimeFaces.Unbindable {

        const unbindResizeHandler = () => {
            $(window).off(resizeNamespace);
        };

        // #12172 - return early if mobile browser
        if (env.mobile) {
            return { unbind: unbindResizeHandler };
        }

        component.addDestroyListener(unbindResizeHandler);
        component.addRefreshListener(unbindResizeHandler);

        $(window).off(resizeNamespace).on(resizeNamespace, params || null, (e) => {
            if (element && (element.is(":hidden") || element.css('visibility') === 'hidden')) {
                return;
            }

            resizeCallback(e);
        });

        return { unbind: unbindResizeHandler };
    }

    /**
     * Calls the callback when the width of the element changes, e.g. when a sidebar collapses, a splitter moves or the
     * window is resized; not while the element is hidden. Removed when the component is destroyed or refreshed.
     * @param component The component the handler belongs to.
     * @param element The element to observe, usually the container whose width the component depends on.
     * @param callback Called after the width changed, at most once per animation frame.
     * @returns Object that can be used to remove the handler.
     */
    registerWidthChangeHandler(component: BaseComponent, element: JQuery | undefined | null, callback: () => void): PrimeFaces.Unbindable {
        const el = element?.[0];
        if (!el) {
            return { unbind: () => {} };
        }

        let width = el.getBoundingClientRect().width;
        let frame: number | undefined;
        const observer = new ResizeObserver(() => {
            const newWidth = el.getBoundingClientRect().width;
            // the first notification and hidden elements report the width they had or 0
            if (newWidth === width || newWidth === 0) {
                return;
            }
            width = newWidth;
            window.cancelAnimationFrame(frame ?? 0);
            frame = window.requestAnimationFrame(callback);
        });
        observer.observe(el);

        const unbind = () => {
            window.cancelAnimationFrame(frame ?? 0);
            observer.disconnect();
        };
        component.addDestroyListener(unbind);
        component.addRefreshListener(unbind);
        return { unbind };
    }

    /**
     * Marks the component, or a part of it, as loading (`p-state-loading`, `aria-busy`) while the request of the given
     * options runs, e.g. paging or expanding a row; the CSS of the component shows the indicator. It starts with
     * `onstart` (a request that is cancelled or still queued does not count) and ends with `oncomplete`, after the last
     * of overlapping requests. Call it on the final options, right before passing them to
     * `PrimeFaces.ajax.Request.handle` or `callBehavior`.
     * @param component The component that loads.
     * @param options The AJAX options or behavior extender, its `onstart` and `oncomplete` are wrapped.
     * @param target The loading part, e.g. a row; the component itself by default.
     * @param busy Whether to set `aria-busy`: not on an input the user types in, screen readers may hold back its output.
     * @returns The given options.
     */
    trackLoading<T extends Pick<PrimeFaces.ajax.Configuration, 'onstart' | 'oncomplete'>>(
        component: BaseComponent, options: T, target?: JQuery, busy = true): T {
        const { onstart, oncomplete } = options;
        // the component is resolved late: a full update may have replaced its element while another request was running
        const key: object = target?.[0] ?? component;
        const element = (): JQuery => target ?? component.jq;
        let started = false;

        options.onstart = function(cfg) {
            if (onstart?.call(this, cfg) === false) {
                return false;
            }
            started = true;
            loadingCounts.set(key, (loadingCounts.get(key) ?? 0) + 1);
            element().addClass('p-state-loading').attr('aria-busy', busy ? 'true' : null);
            return true;
        };

        options.oncomplete = function(...args) {
            try {
                oncomplete?.apply(this, args);
            }
            finally {
                if (started) {
                    started = false;
                    const count = (loadingCounts.get(key) ?? 1) - 1;
                    loadingCounts.set(key, count);
                    if (count === 0) {
                        element().removeClass('p-state-loading').attr('aria-busy', null);
                    }
                }
            }
        };

        return options;
    }

    /**
     * Registers a MutationObserver and ResizeObserver to watch for DOM changes
     * that may affect element's position and dimensions.
     * @param component The component instance to register the observer for
     * @param element The element to observe for changes
     * @param mutationCallback Callback function to execute when relevant
     * mutations occur.
     * @return Object containing bind and unbind functions for the observer
     */
    registerMutationObserver(
        component: BaseComponent,
        element: JQuery | HTMLElement,
        mutationCallback: PrimeFaces.MutationCallback,
    ): PrimeFaces.Controllable {
        const domElement = this.isJQuery(element) ? element.get(0) : element;

        if (domElement === undefined) {
            return { bind:() => {}, unbind: () => {} };
        }

        const resizeObserver = new ResizeObserver(entries => {
            const entry = entries[0];
            const $entry = entry ? $(entry.target) : $();
            if ($entry && ($entry.is(":hidden") || $entry.css('visibility') === 'hidden')) {
                return;
            }
            mutationCallback();
        });

        let rafId: number | undefined;

        const mutationObserver = new MutationObserver(mutations => {
            // Check if mutation involves DOM position changes
            const shouldCallback = mutations.some(mutation => {
                const {type, target, attributeName} = mutation;
                return (type === "childList" && target instanceof Element && target.id === domElement.id) ||
                       (type === "attributes" && target instanceof Element && attributeName === "style" && target.id === domElement.id) ||
                       (type === "attributes" && attributeName === "class");
            });

            if (shouldCallback) {
                // Debounce multiple mutations using requestAnimationFrame
                if (rafId) {
                    window.cancelAnimationFrame(rafId);
                }
                rafId = window.requestAnimationFrame(() => {
                    mutationCallback();
                });
            }
        });

        // Cleanup function to disconnect both observers
        const unbindMutationObserver = () => {
            resizeObserver.unobserve(domElement);
            mutationObserver.disconnect();
        };


        // Add cleanup handlers to component lifecycle
        component.addDestroyListener(unbindMutationObserver);
        component.addRefreshListener(unbindMutationObserver);

        // Start observing DOM mutations
        const bindMutationObserver = () => {
            mutationObserver.observe(document.body, {
                childList: true,
                subtree: true,
                attributes: true
            });

            // Start observing the element for resizing
            resizeObserver.observe(domElement);
        };

        bindMutationObserver();

        return {
            bind: bindMutationObserver,
            unbind: unbindMutationObserver
        };
    }

    /**
     * Sets up an overlay component. Appends the overlay component to the element as specified by the `appendTo`
     * attribute. Also makes sure the overlay component is handled properly during AJAX updates.
     * @typeParam Cfg Type of the component configuration.
     * @typeParam Component Type of the component.
     * @param component An overlay component instance.
     * @param overlay The DOM element for the overlay.
     * @param overlayId The ID of the overlay, usually the component ID.
     * @return The overlay that was passed to this function.
     */
    registerDynamicOverlay<
        Cfg extends PrimeFaces.component.DynamicOverlayFeatureComponentCfg,
        Component extends PrimeFaces.component.DynamicOverlayFeatureComponent<Cfg>
    >(component: Component, overlay: JQuery, overlayId: string): JQuery {

        if (component.cfg.appendTo) {
            var appendTo = this.resolveDynamicOverlayContainer(component);
            this.appendDynamicOverlay(component, overlay, overlayId, appendTo);

            // A direct update reuses the source marker but must track the new DOM element.
            // A container update creates a new marker, even if the old container is still connected.
            const placeholder = this.overlayPlaceholders.get(component);
            placeholder?.off('remove.pfOverlay').on('remove.pfOverlay', () => overlay.remove());

            component.addDestroyListener(() => {
                var appendTo = this.resolveDynamicOverlayContainer(component);
                // pass null as overlay - as every! overlay with this overlayId can be removed on destroying the whole component
                this.removeOverlayPlaceholder(component);
                this.removeDynamicOverlay(component, null, overlayId, appendTo);
            });

            component.addRefreshListener(() => {
                var appendTo = this.resolveDynamicOverlayContainer(component);
                this.cleanupDynamicOverlay(component, overlay, overlayId, appendTo);
            });
        }
        else {
            this.removeOverlayPlaceholder(component);
        }

        return overlay;
    }

    /**
     * Registers a callback that is invoked when a scroll event is triggered on the DOM element for the component.
     * @param component A component instance for which to register a scroll handler.
     * @param scrollNamespace A scroll event with a namespace, such as `scroll.componentId`.
     * @param scrollCallback A callback that is invoked when a scroll event
     * occurs on the component.
     * @return unbind callback handler
     */
    registerScrollHandler(
        component: BaseComponent,
        scrollNamespace: string,
        scrollCallback: PrimeFaces.ScrollCallback,
    ): PrimeFaces.Unbindable {
        let scrollParent: JQuery<any> | null = this.getScrollParent(component.getJQ());

        if (!scrollParent || this.isScrollParentWindow(scrollParent)) {
            scrollParent = $(window);
        }

        // To avoid holding the $(window) variable explicitly, you can directly bind and unbind 
        // the scroll event on the window within the function itself.
        var scrollHandler = (e: JQuery.TriggeredEvent) => {
            scrollCallback(e);
        };

        scrollParent.off(scrollNamespace).on(scrollNamespace, scrollHandler);

        component.addDestroyListener(() => {
            scrollParent.off(scrollNamespace, scrollHandler);
        });
        component.addRefreshListener(() => {
            scrollParent.off(scrollNamespace, scrollHandler);
        });

        return {
            unbind: () => {
                scrollParent.off(scrollNamespace, scrollHandler);
            }
        };
    }

    /**
     * Registers a callback that is invoked when a scroll event is triggered on The DOM element for the component that
     * has a connected overlay.
     * @param component A component instance for which to register a scroll handler.
     * @param scrollNamespace A scroll event with a namespace, such as `scroll.componentId`.
     * @param element A DOM element used to find scrollable parents.
     * @param scrollCallback A callback that is invoked when a scroll event occurs on the component.
     * @return Unbind function to remove the registered handler.
     */
    registerConnectedOverlayScrollHandler(
        component: BaseComponent,
        scrollNamespace: string,
        element: JQuery | undefined,
        scrollCallback: PrimeFaces.ScrollCallback
    ): PrimeFaces.Unbindable {
        const scrollableParents = this.getScrollableParents((element ?? component.getJQ()).get(0));

        const scrollHandler = (e: JQuery.TriggeredEvent) => {
            scrollCallback(e);
        };

        const unbindScrollHandler = () => {
            for (const scrollParent of scrollableParents) {
                $(scrollParent).off(scrollNamespace, scrollHandler);
            }
        };

        component.addDestroyListener(unbindScrollHandler);
        component.addRefreshListener(unbindScrollHandler);

        for (const scrollParent of scrollableParents) {
            $(scrollParent).off(scrollNamespace, scrollHandler).on(scrollNamespace, scrollHandler);
        }

        return {
            unbind: unbindScrollHandler
        };
    }

    /**
     * Finds the closest scrollable parent of an element, as the former jQuery UI `$.fn.scrollParent`.
     * @param jq The element whose scroll parent to find.
     * @returns The closest scrollable parent, or the document if there is none or the element is fixed. `null` when
     * no element is given.
     * @since 17.0.0
     */
    getScrollParent(jq: JQuery | undefined | null): JQuery<any> | null {
        if (!jq || !jq.length) {
            return null;
        }
        const parent = closestScrollParent(jq);
        return parent ? $(parent) : $(jq[0]!.ownerDocument || document);
    }

    /**
     * Finds the original handler of a DOM event of an element, so a component can take it over, e.g. the `onchange`
     * handler of an input. Without CSP this is the inline `on<event>` property, with CSP it is the first jQuery
     * handler, which was registered by `PrimeFaces.csp.register`. Removing the handler is up to the caller.
     * @param jq The element whose handler to find.
     * @param event The name of the event, e.g. `change` or `click`.
     * @param ignoreNamespace Optional namespace of handlers to skip, e.g. the ones bound by the component itself.
     * @returns The original handler, or `null` if there is none.
     * @since 17.0.0
     */
    getOriginalEventHandler(jq: JQuery | undefined | null, event: string, ignoreNamespace?: string): ((this: HTMLElement, e: JQuery.TriggeredEvent) => unknown) | null {
        const element = jq?.[0];
        if (!jq || !element) {
            return null;
        }

        const inlineHandler: unknown = jq.prop('on' + event);
        if (typeof inlineHandler === 'function') {
            return inlineHandler as (this: HTMLElement, e: JQuery.TriggeredEvent) => unknown;
        }

        type HandleObject = { namespace: string, handler: (this: HTMLElement, e: JQuery.TriggeredEvent) => unknown };
        const events = ($ as unknown as { _data(element: Element, key: string): Record<string, HandleObject[]> | undefined })
            ._data(element, 'events');
        const handleObject = events?.[event]?.find((h) => !ignoreNamespace || h.namespace !== ignoreNamespace);
        return handleObject?.handler ?? null;
    }

    /**
     * Positions an element relative to another element, a mouse event or the window, as the former jQuery UI
     * `$.fn.position(options)`.
     *
     * ```js
     * PrimeFaces.utils.position($('#panel'), { my: 'left top', at: 'left bottom', of: $('#button'), collision: 'flipfit' });
     * ```
     * @param element The elements to position.
     * @param options The options for positioning, e.g. `my`, `at` and `of`.
     * @returns The given elements, for chaining.
     * @since 17.0.0
     */
    position<T extends JQuery<any>>(element: T, options: PrimeFaces.utils.PositionOptions | null | undefined): T {
        return position(element, options);
    }

    /**
     * Finds scrollable parents (not the document).
     * @param element An element used to find its scrollable parents.
     * @returns The list of scrollable parents.
     */
    getScrollableParents(element: Element | undefined): (Window | Element)[] {
        const scrollableParents: (Window | Element)[] = [];
        const getParents = (element: ParentNode, parents: ParentNode[]): ParentNode[] => {
            return element.parentNode == null ? parents : getParents(element.parentNode, parents.concat([element.parentNode]));
        };

        const addScrollableParent = (node: HTMLElement): void => {
            if (this.isScrollParentWindow($(node))) {
                scrollableParents.push(window);
            } else {
                scrollableParents.push(node);
            }
        };

        if (element) {
            const parents = getParents(element, []);
            const overflowRegex = /(auto|scroll)/;
            const overflowCheck = (node: Element) => {
                const styleDeclaration = window.getComputedStyle(node, null);
                return overflowRegex.test(styleDeclaration.getPropertyValue('overflow')) || overflowRegex.test(styleDeclaration.getPropertyValue('overflowX')) || overflowRegex.test(styleDeclaration.getPropertyValue('overflowY'));
            };

            for (const parent of parents) {
                const scrollSelectors = parent instanceof HTMLElement && parent.dataset['scrollselectors'];
                if (scrollSelectors) {
                    const selectors = scrollSelectors.split(',');
                    for (const selector of selectors) {
                        const el = parent.querySelector(selector);
                        if (el instanceof HTMLElement && overflowCheck(el)) {
                            addScrollableParent(el);
                        }
                    }
                }

                if (parent instanceof HTMLElement && overflowCheck(parent)) {
                    addScrollableParent(parent);
                }
            }
        }

        // if no parents make it the window
        if (scrollableParents.length === 0) {
            scrollableParents.push(window);
        }

        return scrollableParents;
    }

    /**
     * Removes a scroll handler as registered by {@link registerScrollHandler}.
     * @param component A component instance for which a scroll handler was registered.
     * @param scrollNamespace A scroll event with a namespace, such as `scroll.componentId`.
     */
    unbindScrollHandler(component: BaseComponent, scrollNamespace: string): void {
        var scrollParent = this.getScrollParent(component.getJQ());
        if (!scrollParent || this.isScrollParentWindow(scrollParent)) {
            $(window).off(scrollNamespace); // Unbind directly from window
        } else {
            scrollParent.off(scrollNamespace);
        }
    }

    /**
     * Prevents the user from scrolling the document BODY element. You can enable scrolling again via
     * {@link enableScrolling}.
     */
    preventScrolling(): void {
        $(document.body).addClass('p-overflow-hidden');
    }

    /**
     * Enables scrolling again if previously disabled via {@link preventScrolling}.
     */
    enableScrolling(): void {
        $(document.body).removeClass('p-overflow-hidden');
    }

    /**
     * Calculates an element offset relative to the current scroll position of the window.
     * @param element An element for which to calculate the scroll position.
     * @return The offset of the given element, relative to the current scroll position of the
     * window.
     */
    calculateRelativeOffset(element: JQuery): JQuery.Coordinates {
        const result: JQuery.Coordinates = {
            left : 0,
            top : 0,
        };
        const offset = element.offset() ?? { left: 0, top: 0 };
        const scrollTop = $(window).scrollTop() ?? 0;
        const scrollLeft = $(window).scrollLeft() ?? 0;
        result.top = offset.top - scrollTop;
        result.left = offset.left - scrollLeft;
        return result;
    }

    /**
     * Blocks the enter key for an event like `keyup` or `keydown`. Useful in filter input events in many
     * components.
     * @param e The key event that occurred.
     * @returns `true` if ENTER key was blocked, false if not.
     */
    blockEnterKey(e: JQuery.TriggeredEvent): boolean {
        if(e.key === 'Enter') {
            e.preventDefault();
            e.stopPropagation();
            return true;
        }
        return false;
    }

    /**
     * Checks if the ENTER key should be allowed for the given event target. This is useful for determining
     * whether to block or allow ENTER key events based on the type of element that received the event.
     * @param e The key event that occurred.
     * @returns `true` if ENTER key should be allowed for the target element, `false` otherwise.
     */
    isEnterKeyBlocked(e: JQuery.TriggeredEvent): boolean {
        // #7028/#13927 Do not proceed if target is a textarea, button, link, or TextEditor
        const eventTarget = $(e.target);
        if (eventTarget.is('textarea,button,input[type="submit"],a,.ql-editor')) {
            return true;
        }
        return false;
    }
    
    /**
     * Gets the selected text of a text input or textarea, formerly `$.fn.getSelection` of the rangyinputs plugin.
     *
     * ```js
     * const selection = PrimeFaces.utils.getTextSelection($('#text'));
     * if (selection) {
     *     console.log(selection.start, selection.end, selection.text);
     * }
     * ```
     * @param element The input or textarea, the first one of a jQuery instance.
     * @returns The start and end of the selection (equal when only the caret is placed), its length and text, or
     * `null` if there is no element or it doesn't support a text selection (e.g. `type="number"` or a checkbox).
     * @since 17.0.0
     */
    getTextSelection(element: JQuery<any> | Element | null | undefined): PrimeFaces.utils.TextSelection | null {
        const el = this.toTextField(element);
        if (!el || el.selectionStart === null || el.selectionEnd === null) {
            return null;
        }
        const start = el.selectionStart;
        const end = el.selectionEnd;
        return { start, end, length: end - start, text: el.value.substring(start, end) };
    }

    /**
     * Selects the given range of the text of a text input or textarea, formerly `$.fn.setSelection` of the
     * rangyinputs plugin. Does nothing if the element doesn't support a text selection.
     * @param element The input or textarea, the first one of a jQuery instance.
     * @param start The index of the first selected character.
     * @param end The index after the last selected character, `start` (only places the caret) by default.
     * @since 17.0.0
     */
    setTextSelection(element: JQuery<any> | Element | null | undefined, start: number, end: number = start): void {
        const el = this.toTextField(element);
        if (el && el.selectionStart !== null) {
            el.setSelectionRange(start, end);
        }
    }

    /**
     * Replaces the selected text of a text input or textarea and places the caret after the inserted text, formerly
     * `$.fn.replaceSelectedText` of the rangyinputs plugin. Does nothing if the element doesn't support a text
     * selection.
     * @param element The input or textarea, the first one of a jQuery instance.
     * @param text The text to insert in place of the selection.
     * @since 17.0.0
     */
    replaceTextSelection(element: JQuery<any> | Element | null | undefined, text: string): void {
        const el = this.toTextField(element);
        if (el && el.selectionStart !== null) {
            el.setRangeText(text, el.selectionStart, el.selectionEnd ?? el.selectionStart, 'end');
        }
    }

    /**
     * Gets the text input or textarea of the given element.
     * @param element An element, the first one of a jQuery instance.
     * @returns The input or textarea, `null` if the element is neither of both.
     */
    private toTextField(element: JQuery<any> | Element | null | undefined): HTMLInputElement | HTMLTextAreaElement | null {
        const el = element instanceof Element ? element : element?.[0];
        return el instanceof HTMLInputElement || el instanceof HTMLTextAreaElement ? el : null;
    }

    /**
     * Is this CMD on MacOs or CTRL key on other OSes. 
     * @param e The key event that occurred.
     * @return `true` if the key is a meta key, `false` or `undefined` otherwise.
     */
    isMetaKey(e: JQuery.TriggeredEvent): boolean | undefined {
        if (e.originalEvent instanceof KeyboardEvent || e.originalEvent instanceof MouseEvent || (window.TouchEvent && e.originalEvent instanceof TouchEvent)) {
            // original event returns the metaKey value at the time the event was generated
            return env.browser.mac ? e.originalEvent.metaKey : e.originalEvent.ctrlKey;
        }
        else {
            // jQuery returns the real time value of the meta key
            return env.browser.mac ? e.metaKey : e.ctrlKey;
        }
    }

    /**
     * Is this SPACE or ENTER key. Used throughout codebase to trigger and action.
     * @param e The key event that occurred.
     * @returns `true` if the key is an action key, or `false` otherwise.
     */
    isActionKey(e: JQuery.KeyboardEventBase | JQuery.TriggeredEvent): boolean {
        return ("code" in e && e.code === 'Space') || e.key === 'Enter';
    }

    /**
     * Checks if the key pressed is a printable key like 'a' or '4' etc.
     * @param e The key event that occurred.
     * @returns `true` if the key is a printable key, or a falsy value otherwise.
     */
    isPrintableKey(e: JQuery.TriggeredEvent | undefined | null): string | boolean | null | undefined {
        return e && e.key && (e.key.length === 1 || e.key === 'Unidentified');
    }
    
    /**
     * Checks if the key pressed is cut, copy, or paste.
     * @param e The key event that occurred.
     * @return {boolean} `true` if the key is cut/copy/paste, or `false` otherwise.
     */
    isClipboardKey(e: JQuery.TriggeredEvent): boolean | undefined {
        switch (e.key) {
            case 'a':
            case 'A':
            case 'c':
            case 'C':
            case 'x':
            case 'X':
            case 'v':
            case 'V':
                return this.isMetaKey(e);
            default:
                return false;
        }
    }

    /**
     * Ignores unprintable keys on filter input text box. Useful in filter input events in many components.
     * @param e The key event that occurred.
     * @return {boolean} `true` if the one of the keys to ignore was pressed, or `false` otherwise.
     */
    ignoreFilterKey(e: JQuery.KeyboardEventBase | JQuery.TriggeredEvent): boolean {
        // cut copy paste allows filter to trigger
        if (this.isClipboardKey(e)) {
            return false;
        }
        // backspace,enter,delete trigger a filter as well as printable key like 'a'
        switch ("code" in e ? e.code : e.key) {
            case 'Backspace':
            case 'Enter':
            case 'NumpadEnter':
            case 'Delete':
                return false;
            default:
                return !this.isPrintableKey(e);
        }
    }

    /**
     * Exclude elements such as buttons, links, inputs from being touch swiped.  Users can always add
     * `class="noSwipe"` to any element to exclude it as well.
     * @return {string} A CSS selector for the elements to be excluded from being touch swiped.
     */
    excludedSwipeElements() {
        return ":button:enabled, :input:enabled, a, [role='combobox'], .noSwipe";
    }

    /**
     * Helper to open a new URL and if CTRL is held down open in new browser tab.
     *
     * @param event The click event that occurred.
     * @param link The URL anchor link that was clicked.
     */
    openLink(event: JQuery.TriggeredEvent, link: JQuery): void {
        var href = link.attr('href');
        var win;
        if(href && href !== '#') {
            if (event.ctrlKey) {
                win = window.open(href, '_blank');
            } else {
                var target = link.attr('target') || '_self';
                win = window.open(href, target);
            }
            if (win) {
                win.focus();
            }
        }
        event.preventDefault();
    }

    /**
     * Enables a component for editing and sets it style as enabled.
     *
     * @param jq a required jQuery element to enable
     * @param input an optional jQuery input to enable (will use jq if null)
     */
    enableInputComponent(jq: JQuery, input?: JQuery | undefined | null): void {
        if(!input) {
            input = jq;
        }
        if (input.is(':disabled')) {
            input.prop('disabled', false);
        }
        jq.removeClass('p-state-disabled');
    }

    /**
     * Disables a component from editing and sets it style as disabled.
     *
     * @param jq a required jQuery element to disable
     * @param input an optional jQuery input to disable (will use jq if null)
     */
    disableInputComponent(jq: JQuery, input: JQuery | undefined | null): void {
        if(!input) {
            input = jq;
        }
        if (!input.is(':disabled')) {
            input.prop('disabled', true);
        }
        jq.addClass('p-state-disabled');
    }

    /**
     * @deprecated Use {@link enableInputComponent} instead.
     */
    enableInputWidget(jq: JQuery, input?: JQuery | undefined | null): void {
        utils.enableInputComponent(jq, input);
    }

    /**
     * @deprecated Use {@link disableInputComponent} instead.
     */
    disableInputWidget(jq: JQuery, input: JQuery | undefined | null): void {
        utils.disableInputComponent(jq, input);
    }

    /**
     * Enables a button.
     *
     * @param jq a required jQuery element to enable
     */
    enableButton(jq: JQuery): void {
        if (jq) {
            jq.removeClass('p-state-disabled')
              .prop( "disabled", false)
              .removeAttr('aria-disabled');
        }
    }

    /**
     * Disables a button from being clicked.
     *
     * @param jq a required jQuery button to disable
     */
    disableButton(jq: JQuery): void {
        if (jq) {
            jq.removeClass('p-state-hover p-state-focus p-state-active')
              .addClass('p-state-disabled')
              .attr('disabled', 'disabled')
              .attr('aria-disabled', 'true');
        }
    }

    /**
     * Enables CSS and jQuery animation.
     */
    enableAnimations(): void {
        $.fx.off = false;
        core.animationEnabled = true;
        document.documentElement.removeAttribute('data-p-animations');
    }

    /**
     * Disables CSS and jQuery animation. The theme shows entering content (messages, data view items, file upload
     * rows) without fading it in (`data-p-animations="off"` on the html element).
     */
    disableAnimations(): void {
        $.fx.off = true;
        core.animationEnabled = false;
        document.documentElement.setAttribute('data-p-animations', 'off');
    }

    /**
     * CSS Transition method for overlay panels such as SelectOneMenu/SelectCheckboxMenu/Datepicker's panel etc.
     * Register one handler per element: a show of one handler does not complete a running hide of another handler on
     * the same element.
     * @param element An element for which to execute the transition.
     * @param className Class name used for transition phases.
     * @return Two handlers named `show` and `hide` that should be invoked
     * when the element gets shown and hidden. If the given element or className property is `undefined` or `null`,
     * this function returns `null`.
     */
    registerCSSTransition(element: JQuery | undefined | null, className: string | undefined | null): PrimeFaces.CssTransitionHandler | null {
        if (element && className != null) {
            const classNameStates = {
               'enter': className + '-enter',
               'enterActive': className + '-enter-active',
               'enterDone': className + '-enter-done',
               'exit': className + '-exit',
               'exitActive': className + '-exit-active',
               'exitDone': className + '-exit-done'
            };
            const callTransitionEvent = <K extends keyof PrimeFaces.CssTransitionCallback>(
                callbacks: PrimeFaces.CssTransitionCallback | null | undefined,
                key: K,
                param: ThisParameterType<Exclude<PrimeFaces.CssTransitionCallback[K], undefined>>
            ) => {
                callbacks?.[key]?.call(param as any);
            };

            // the opposite phase completes a pending one first, so that every onEnter gets its onEntered and every onExit its onExited
            let completePendingShow: (() => void) | null = null;
            let completePendingHide: (() => void) | null = null;
            let joinedHideCallbacks: PrimeFaces.CssTransitionCallback[] = [];

            return {
                show: (callbacks) => {
                    completePendingHide?.();
                    //clear exit state classes
                    element.removeClass([classNameStates.exit, classNameStates.exitActive, classNameStates.exitDone]);

                    if (element.is(':hidden')) {
                        if (core.animationEnabled) {
                            core.animationActive = true;
                            element.css('display', 'block').addClass(classNameStates.enter);
                            callTransitionEvent(callbacks, 'onEnter', window);

                            const completeShow = (param: JQuery.TriggeredEvent | Window) => {
                                element.off('.css-transition-show');
                                element.removeClass([classNameStates.enterActive, classNameStates.enter]).addClass(classNameStates.enterDone);
                                core.animationActive = false;
                                callTransitionEvent(callbacks, 'onEntered', param);
                            };
                            const completeThisShow = () => {
                                if (element.hasClass(classNameStates.enter)) {
                                    completeShow(window);
                                }
                            };
                            const isCurrentShow = () => completePendingShow === completeThisShow && element.hasClass(classNameStates.enter);
                            completePendingShow = completeThisShow;

                            requestAnimationFrame(() => {
                                if (!isCurrentShow()) {
                                    return;
                                }

                                core.queueTask(() => {
                                    if (isCurrentShow()) {
                                        element.addClass(classNameStates.enterActive);
                                    }
                                }, 1);

                                element.one('transitionrun.css-transition-show', (event) => {
                                    callTransitionEvent(callbacks, 'onEntering', event);
                                });
                                // a show right after a hide cancels the exit transition, so transitioncancel completes the show too
                                element.on('transitioncancel.css-transition-show transitionend.css-transition-show', (event) => {
                                    if (event.target === element[0]) {
                                        completeShow(event);
                                    }
                                });
                            });
                        }
                        else {
                            // animation globally disabled still call downstream callbacks
                            element.css('display', 'block');
                            callTransitionEvent(callbacks, 'onEnter', window);
                            callTransitionEvent(callbacks, 'onEntering', window);
                            callTransitionEvent(callbacks, 'onEntered', window);
                        }
                    }
                },
                hide: (callbacks) => {
                    if (completePendingHide && element.hasClass(classNameStates.exit)) {
                        callTransitionEvent(callbacks, 'onExit', window);
                        if (callbacks) {
                            joinedHideCallbacks.push(callbacks);
                        }
                        return;
                    }

                    completePendingShow?.();
                    //clear enter state classes
                    element.removeClass([classNameStates.enter, classNameStates.enterActive, classNameStates.enterDone]);

                    if (element.is(':visible')) {
                        if (core.animationEnabled) {
                            core.animationActive = true;
                            element.addClass(classNameStates.exit);
                            callTransitionEvent(callbacks, 'onExit', window);

                            const completeHide = (param: JQuery.TriggeredEvent | Window) => {
                                element.off('.css-transition-hide');
                                element.css('display', 'none')
                                    .removeClass([classNameStates.exitActive, classNameStates.exit])
                                    .addClass(classNameStates.exitDone);
                                completePendingHide = null;
                                core.animationActive = false;
                                const joinedHides = joinedHideCallbacks;
                                joinedHideCallbacks = [];
                                callTransitionEvent(callbacks, 'onExited', param);
                                for (const joinedHide of joinedHides) {
                                    callTransitionEvent(joinedHide, 'onExited', param);
                                }
                            };

                            const completeThisHide = () => {
                                if (element.hasClass(classNameStates.exit)) {
                                    completeHide(window);
                                }
                            };
                            const isCurrentHide = () => completePendingHide === completeThisHide && element.hasClass(classNameStates.exit);
                            completePendingHide = completeThisHide;

                            core.queueTask(() => {
                                if (isCurrentHide()) {
                                    element.addClass(classNameStates.exitActive);
                                }
                            });

                            element.one('transitionrun.css-transition-hide', (event) => {
                                callTransitionEvent(callbacks, 'onExiting', event);
                            });
                            // a hide during the enter transition cancels that transition, so transitioncancel completes the hide too
                            element.on('transitioncancel.css-transition-hide transitionend.css-transition-hide', (event) => {
                                if (event.target === element[0]) {
                                    completeHide(event);
                                }
                            });
                        }
                        else {
                            // animation globally disabled still call downstream callbacks
                            callTransitionEvent(callbacks, 'onExit', window);
                            callTransitionEvent(callbacks, 'onExiting', window);
                            callTransitionEvent(callbacks, 'onExited', window);
                            element.css('display', 'none');
                        }
                    }
                }
            };
        }

        return null;
    }

    /**
     * Count the bytes of the given text. Handles ASCII, UTF-8, and emojis.
     * @param text Text to count bytes from.
     * @return The byte count
     */
    countBytes(text: string): number {
        // lazy load TextEncoder so its only created once
        if (!this.TEXT_ENCODER) {
            this.TEXT_ENCODER = new TextEncoder();
        }
        return this.TEXT_ENCODER.encode(text).length;
    }

    /**
     * Converts a string to its uppercase form, using the root locale.
     * @typeParam S Type of the string to convert.
     * @param value String to convert.
     * @returns The string in its upper case form.
     */
    toRootUpperCase<S extends string>(value: S): Uppercase<S> {
        return value.toUpperCase() as Uppercase<S>;
    }

    /**
     * Converts a string to its lowercase form, using the root locale.
     * @typeParam S Type of the string to convert.
     * @param value String to convert.
     * @returns The string in its upper case form.
     */
    toRootLowerCase<S extends string>(value: S): Lowercase<S> {
        return value.toLowerCase() as Lowercase<S>;
    }

    /**
     * Formats the allowTypes regex pattern in a more human-friendly format.
     * @param allowTypes The allowTypes regex pattern to format
     * @return The allowTypes formatted in a more human-friendly format.
     */
    formatAllowTypes(allowTypes: string): string {
        if (!allowTypes) {
            return allowTypes;
        }

        // not a correct regex pattern
        if (!allowTypes.startsWith('/')) {
            return allowTypes;
        }

        // formats like /(\.|\/)(gif|jpeg|jpg|png)$/
        let match = allowTypes.match(/\/\(\\\.\|\\\/\)\(?(.*?)\)?\$?\//);
        if (match) {
            return '.' + match[1]?.replace(/\|/g, ', .');
        }

        // formats like .*\.(xls|xlsx|csv|txt)
        match = allowTypes.match(/\/\.\*\\\.\(?(.*?)\)?\$?\//);
        if (match) {
            return '.' + match[1]?.replace(/\|/g, ', .');
        }

        // others return unchanged
        return allowTypes;
    }

    /**
     * Formats the given data size in a more human-friendly format, e.g., `1.5 MB` etc.
     * @param bytes File size in bytes to format
     * @return The given file size, formatted in a more human-friendly format.
     */
    formatBytes(bytes: number): string {
        if (bytes === undefined) {
            return '';
        }

        if (bytes === 0) {
            return 'N/A';
        }

        const sizes = core.getLocaleLabel('fileSizeTypes');
        const i = this.roundTowardsZero(Math.floor(Math.log(bytes) / Math.log(1024)));
        if (i === 0) {
            return bytes + ' ' + sizes[i];
        }
        else {
            return (bytes / Math.pow(1024, i)).toFixed(1) + ' ' + sizes[i];
        }
    }

    /**
     * This method concatenates the classes into a string and returns it. Numbers
     * are converted to strings. If an object is given, adds the keys mapped to
     * `true` to the list of style classes.
     * @returns The concatenated style classes.
     */
    styleClass(...args: (number | string | (number | string | null | undefined)[] | Record<string, boolean>)[]): string {
        let classes: string[] = [];

        for (const className of args) {

            if (!className) continue;

            if (typeof className === 'string' || typeof className === 'number') {
                classes.push(String(className));
            }
            else if (typeof className === 'object') {
                const _classes = Array.isArray(className) ? className : Object.keys(className).map((key) => className[key] ? key : null);

                classes = _classes.length ? classes.concat(_classes.filter((c) => !!c).map(c => String(c))) : classes;
            }
        }

        return classes.join(' ');
    }

    /**
     * When configuring numeric value like 'showDelay' and the user wants '0' we can't treat 0 as falsy 
     * so we make the value 0.  Otherwise falsy returns the default value.
     *
     * @param value The original value
     * @param defaultValue The required default value if value is not set
     * @return The calculated value
     */
    defaultNumeric(value: number | undefined, defaultValue: number): number {
        if (value === 0) {
            return 0;
        }
        return value || defaultValue;
    }

    /**
     * Is this component wrapped in a float label?
     *
     * @param jq An element to check if wrapped in float label. 
     * @returns `true` this this JQ has a float label parent
     */
    hasFloatLabel(jq: JQuery | undefined | null): boolean {
        if (!jq || !jq.parent()) {
            return false;
        }
        return jq.parent().hasClass('p-float-label');
    }

    /**
     * Handles floating label CSS if wrapped in a floating label.
     * @param element the to add the CSS classes to
     * @param inputs the input(s) to check if filled
     * @param hasFloatLabel true if this is wrapped in a floating label
     * @returns `undefined` if any parameter is missing, `false`, if the float label was not updated, `undefined` if it was. 
     */
    updateFloatLabel(element: JQuery | undefined, inputs: JQuery | undefined, hasFloatLabel: boolean | undefined): boolean | undefined {
        if (!element || !inputs || !hasFloatLabel) {
            return;
        }

        var isEmpty = true;
        var value = null;
        for (const _input of inputs) {
            var input = $(_input);
            if (input.is('select')) {
                if (input.attr('multiple')) {
                    isEmpty = input.find('option:selected').length === 0;
                }
                else {
                    value = input.find('option:selected').attr('value');
                    isEmpty = value === null || value === '';
                }
            }
            else {
                value = input.val();
                isEmpty = value === null || value === '';
            }

            if (!isEmpty) {
                break;
            }
        }

        if (isEmpty) {
            element.removeClass('p-inputwrapper-filled');
        }
        else {
            element.addClass('p-inputwrapper-filled');
        }

        return undefined;
    }

    /**
     * Decode escaped XML into regular string.
     *
     * @param input The input to check if filled.
     * @return Either the original string or escaped XML.
     */
    decodeXml(input: string | undefined): string | undefined | null {
        if (/&amp;|&quot;|&#39;|'&lt;|&gt;/.test(input ?? "")) {
            var doc = new DOMParser().parseFromString(input ?? "", "text/html");
            return doc.documentElement.textContent;
        }
        return input;
    }
    
    /**
     * Queue a microtask if delay is 0 or less and `setTimeout` if `> 0`.
     *
     * @param fn The function to call after the delay
     * @param delay The optional delay in milliseconds
     * @return The id associated to the timeout or undefined if no timeout used.
     */
    queueTask(fn: () => void, delay?: number | undefined): number | undefined {
        // if delay is 0 use microtask
        if (!delay || delay <= 0) {
            // queueMicrotask adds the function (task) into a queue and each function is executed one by one (FIFO)
            // after the current task has completed its work and when there is no other code waiting to be run 
            // before control of the execution context is returned to the browser's event loop.
            window.queueMicrotask(fn);
            return undefined;
        }
        // In the case of setTimeout, each task is executed from the event queue, after control is given to the event loop.
        return window.setTimeout(fn, delay);
    }

    /**
     * Killswitch that kills all AJAX requests, running Pollers and IdleMonitors.
     * @see {@link https://github.com/primefaces/primefaces/issues/10299 | GitHub Issue 10299}
     */
    killswitch(): void {
        core.warn("Abort all AJAX requests!");
        ajax.Queue.abortAll();

        // stop all pollers and idle monitors, etc.
        for (const killSwitchHook of core.getHook("killSwitch")) {
            try {
                killSwitchHook.kill();            
            } catch (e) {
                core.error(e);
            }
        }
    }

    /**
     * Retrieves the subsequent z-index for a sticky element. Typically, a sticky element requires a 
     * z-index higher than the current one, but certain scenarios arise, such as when an overlay mask 
     * is present or when there are multiple sticky elements on the page, necessitating a z-index 
     * one lower than the highest among them.
     *
     * @return The next `z-index` as a string.
     * @see {@link https://github.com/primefaces/primefaces/issues/10299 | GitHub Issue 10299}
     * @see {@link https://github.com/primefaces/primefaces/issues/9259 | GitHub Issue 9259}
     */
    nextStickyZindex(): number {
        // Get the z-index of the highest visible sticky, or use PrimeFaces.nextZindex() + 1 if none found
        var highestStickyZIndex = this.roundTowardsZero($('.p-sticky:visible').last().zIndex()) || parseInt(core.nextZindex()) + 1;

        // GitHub #9295 Adjust z-index based on overlays
        var overlays = $('.p-component-overlay:visible');
        if (overlays.length) {
            for (const overlay of overlays) {
                var overlayZIndex = this.roundTowardsZero($(overlay).zIndex()) - 1;
                highestStickyZIndex = Math.min(overlayZIndex, highestStickyZIndex);
            }
        } else {
            // #12151 Adjust z-index for sticky elements when an overlay mask is not present
            core.zindex = highestStickyZIndex - 1;
        }

        // Decrease zIndex by 1 and return
        return highestStickyZIndex - 1;
    }
    
    /**
     * Deletes all events, 'on' attributes, data, and the element itself in a recursive manner, 
     * ensuring that the garbage collector does not retain any references to this element or its children.
     *
     * @param jq jQuery object to cleanse
     * @param clearData flag to clear data off elements (default to true)
     * @param removeElement flag to remove the element from DOM (default to true)
     * @see {@link https://github.com/primefaces/primefaces/issues/11696 | GitHub Issue 11696}
     * @see {@link https://github.com/primefaces/primefaces/issues/11702 | GitHub Issue 11702}
     */
    cleanseDomElement(jq: JQuery | undefined, clearData: boolean = true, removeElement: boolean = true): void {
        if (!jq || !jq.length) {
            return;
        }

        //Skip cleanse of select and svg tags, it can impact performance if a lot of tags are present. They don't have PF listeners attached, so cleanse it's unnecesary.
        if (!jq.is("select, svg, svg *")) {
            // Recursively remove events from children elements
            for (const child of jq.children()) {
                this.cleanseDomElement($(child), clearData, removeElement);
            }
        }
        // Remove inline event attributes
        const attributes = jq[0]?.attributes ?? [];
        for (const attribute of attributes) {
            const attributeName = attribute.name;
            if (attributeName.startsWith("on")) {
                jq.removeAttr(attributeName);
            }
        }

        // Trigger onRemove events for component.destroy and remove the element from the DOM
        // IMPORTANT: This must occur before jq.off() to ensure the on("remove") events remain registered.
        if (removeElement) {
            jq.triggerHandler("remove");
            jq.get(0)?.remove()
        }

        // Remove event listeners
        jq.off();

        // Clear data
        if (clearData) {
            jq.removeData();
        }
    }
    
    /**
     * Replaces a specific CSS icon class on an element and appends a new icon class.
     * If the target class is found, all classes after it are removed and the new class is added.
     *
     * @param jq - The jQuery element to modify.
     * @param addIcon - The new CSS icon class to add.
     */
    replaceIcon(jq: JQuery | undefined, addIcon: string): void {
        if (!jq || !jq.length) {
            return;
        }
        // Get the value of the 'class' attribute and split it into an array
        const classes = jq.attr('class')?.split(' ') ?? [];

        // Find the index of the target class
        const targetIndex = classes.indexOf('p-c');

        // If the target class is found, remove all classes after it and add the new class
        if (targetIndex !== -1) {
            // Create the new class string by keeping classes up to and including the target class, then adding the new class
            const newClasses = classes.slice(0, targetIndex + 1).join(' ') + ' ' + addIcon;

            // Set the new class string on the element and store the new class in the 'p-icon' data attribute
            jq.attr('class', newClasses).data('p-icon', addIcon);
        }
    }

    /**
     * Checks if the given value is a JQuery instance (usually DOM elements
     * in a JQuery wrapper).
     * 
     * Note to TypeScript users: This is a type predicate that can be useful
     * for narrowing, since `instanceof $` does not work as `$` is not a proper
     * class.
     * @param value Value to check.
     * @returns `true` if the value is a JQuery instance, `false` otherwise.
     */
    isJQuery(value: unknown): value is JQuery {
        return value instanceof $;
    }

    /**
     * Wraps the given element in a JQuery instance, if not already such an
     * instance. If a string is given, interprets it as a CSS selector and
     * returns a JQuery instance with all element in the page matching that
     * selector. 
     * @param value Value to wrap. 
     * @returns The value wrapped in a JQuery instance.
     */
    toJQuery(value: string | HTMLElement | JQuery | undefined | null): JQuery {
        if (value === undefined || value === null) {
            return $();
        }
        if (this.isJQuery(value)) {
            return value;
        }
        return typeof value === "string" ? $(value) : $(value);
    }

    /**
     * Checks if an element is currently visible within the browser viewport, with an optional offset.
     * @param element The element to check visibility for. Can be either a DOM element or jQuery object.
     * @param offset Optional offset in pixels to expand/contract the viewport boundaries.
     * @returns boolean True if the element is visible within the viewport, false otherwise.
     */
    isVisibleInViewport(element: string | HTMLElement | JQuery, offset: number = 0): boolean {
        if (!element) {
            return false;
        }
        
        var $element = this.toJQuery(element);
        var elementTop = $element.offset()?.top ?? 0;
        var elementBottom = elementTop + ($element.outerHeight() ?? 0);
    
        var $window = $(window);
        var viewportTop = ($window.scrollTop() ?? 0) - offset;
        var viewportBottom = viewportTop + ($window.height() ?? 0) + offset;
    
        return elementBottom > viewportTop && elementTop < viewportBottom;
    }
}

/**
 * The object with various utilities needed by PrimeFaces.
 */
export const utils: Utils = new Utils();

export function globalUtilsSetup(): void {
    // set animation state globally
    if (env.prefersReducedMotion) {
        utils.disableAnimations();
        core.warn("Animations are disabled because OS has requested prefers-reduced-motion: reduce")
    }
}

declare global {
    namespace PrimeFaces.utils {
        /**
         * The selected text of a text input or textarea, see {@link Utils.getTextSelection}.
         * @since 17.0.0
         */
        export interface TextSelection {
            /** The index of the first selected character, or of the caret if nothing is selected. */
            start: number;
            /** The index after the last selected character, equal to `start` if nothing is selected. */
            end: number;
            /** The number of selected characters. */
            length: number;
            /** The selected text. */
            text: string;
        }
    }
}

// Overlay, resize and CSS transition callbacks
declare global {
    namespace PrimeFaces {
        /**
         * A callback that is invoked when the user clicks on an element outside
         * an overlay component.
         */
        export type OverlayHideCallback =
            /**
             * @param event The event that caused the overlay to be hidden.
             * @param eventTarget The target of the event, wrapped in a JQuery instance.
             */
            (event: JQuery.TriggeredEvent, eventTarget: JQuery) => void;

        /**
         * Used when registering overlay {@link OverlayHideCallback}.
         * 
         * The callback which resolves the elements to ignore when the user
         * clicks outside the overlay. The {@link OverlayHideCallback} is not
         * invoked when the user clicks on one those elements.
         */
        export type OverlayResolveIgnoredElementCallback =
            /**
             * @param event The event that occurred, with the element that was clicked.
             * @returns An optional set of elements to ignore.
             */
            (event: JQuery.TriggeredEvent) => JQuery | null | undefined;

        /**
         * Callback invoked when an element or the window was resized.
         */
        export type ResizeCallback =
            /**
             * @param event The resize event that occurred.
             */
            (event: JQuery.TriggeredEvent) => void;

        /**
         * Callback invoked when a scroll event occurred.
         */
        export type ScrollCallback =
            /**
             * @param event The scroll event that occurred.
             */
            (event: JQuery.TriggeredEvent) => void;

        /**
         * Callback invoked when changes occur that may affect an element's
         * position or dimensions, such as a resize or DOM mutation event.
         */
        export type MutationCallback = () => void;


        /**
         * CSS transition callbacks that can be passed to the methods in {@link CssTransitionHandler}.
         * @since 10.0.0
         */
        export interface CssTransitionCallback {
            /**
             * Called when the entering process is about to start.
             */
            onEnter?: (this: Window) => void;
            /**
             * Called during the entering process.
             * @this The event that occurred. When animations are globally disabled, this callback may still be called, but
             * no event is passed and the this context is the Window.
             */
            onEntering?: (this: JQuery.TriggeredEvent | Window) => void;
            /**
             * Called when the entering process has finished.
             * @this The event that occurred. When animations are globally disabled, this callback may still be called, but
             * no event is passed and the this context is the Window.
             */
            onEntered?: (this: JQuery.TriggeredEvent | Window) => void;
            /**
             * Called when the exiting process is about to start.
             */
            onExit?: (this: Window) => void;
            /**
             * Called during the exiting process.
             * @this The event that occurred. When animations are globally disabled, this callback may still be called, but
             * no event is passed and the this context is the Window.
             */
            onExiting?: (this: JQuery.TriggeredEvent | Window) => void;
            /**
             * Called when the exiting process has finished.
             * @this The event that occurred. When animations are globally disabled, this callback may still be called, but
             * no event is passed and the this context is the Window.
             */
            onExited?: (this: JQuery.TriggeredEvent | Window) => void;
        }

        /**
         * Methods for a CSS transition that are returned by {@link PrimeFaces.utils.registerCSSTransition}.
         * @since 10.0.0
         */
        export interface CssTransitionHandler {
            /**
             * Should be called when an element gets shown. A hide which is still running is completed first, including
             * the `onExited` callbacks of all hide calls which joined it.
             * @param callbacks Optional callbacks that will be invoked at the appropriate time.
             */
            show(callbacks?: CssTransitionCallback): void;
            /**
             * Should be called when an element gets hidden. A show which is still running is completed first, including
             * its `onEntered` callback. A call while a hide of this handler is still running joins that hide: its `onExit` is
             * invoked at once, its `onExiting` is not invoked, and its `onExited` is invoked when that hide completes, after
             * the `onExited` of the hide it joined, in call order.
             * @param callbacks Optional callbacks that will be invoked at the appropriate time.
             */
            hide(callbacks?: CssTransitionCallback): void;
        }
    }
}
