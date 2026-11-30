import { Interaction, type InteractionOptions } from "./interaction.js";

/** A swipe callback, called with the element as `this` and the `pointerup` event. */
export type SwipeCallback = ((this: HTMLElement, event: JQuery.TriggeredEvent) => void) | null | undefined;

/** The options of a swipe. */
export interface SwipeOptions extends InteractionOptions {
    /** Minimum distance in pixels of a swipe. */
    threshold: number;
    /** Minimum duration in milliseconds of a long tap. */
    longTapThreshold: number;
    /** Selector of the elements on which no swipe starts. */
    excludedElements: string;
    /** Called on a swipe to the left. */
    swipeLeft: SwipeCallback;
    /** Called on a swipe to the right. */
    swipeRight: SwipeCallback;
    /** Called on a swipe up. */
    swipeUp: SwipeCallback;
    /** Called on a swipe down. */
    swipeDown: SwipeCallback;
    /** Called when the pointer is released after being held without moving. */
    longTap: SwipeCallback;
}

const DEFAULTS: SwipeOptions = {
    disabled: false,
    threshold: 75,
    longTapThreshold: 500,
    excludedElements: '.noSwipe',
    swipeLeft: null,
    swipeRight: null,
    swipeUp: null,
    swipeDown: null,
    longTap: null
};

/** Maximum movement in pixels of a long tap. */
const TAP_DISTANCE = 10;

/** Classes setting `touch-action` on the element and its descendants, see base/interactions.css. */
const TOUCH_CLASSES = ['p-swipe-x', 'p-swipe-y', 'p-swipe-xy'];

/**
 * Swipe and long tap gestures of touch and pen pointers, replacing the jQuery TouchSwipe plugin. Sets `touch-action`
 * on the element and its descendants (e.g. the scrollable wrapper of a DataTable, which would otherwise take the pan),
 * so the browser keeps scrolling only in the directions without a swipe callback.
 */
export class Swipe extends Interaction<SwipeOptions> {
    private start: { x: number; y: number; time: number; id: number } | null = null;

    constructor(element: HTMLElement, options?: Partial<SwipeOptions>) {
        super(element, 'swipe', 'swipe', DEFAULTS, options);
        this.updateTouchAction();

        this.element.on('pointerdown' + this.namespace, (e) => this.onDown(e))
            .on('pointerup' + this.namespace, (e) => this.onUp(e))
            .on('pointercancel' + this.namespace, () => this.start = null);
    }

    override destroy(): void {
        super.destroy();
        this.element.removeClass(TOUCH_CLASSES);
    }

    protected override setOption(key: string, value: unknown): void {
        super.setOption(key, value);
        this.updateTouchAction();
    }

    private onDown(e: JQuery.TriggeredEvent): void {
        const event = e.originalEvent as PointerEvent | undefined;
        if (!event || !event.isPrimary || event.pointerType === 'mouse' || this.options.disabled
                || $(event.target as Element).closest(this.options.excludedElements, this.element[0]!).length) {
            this.start = null;
            return;
        }
        this.start = { x: event.clientX, y: event.clientY, time: Date.now(), id: event.pointerId };
    }

    private onUp(e: JQuery.TriggeredEvent): void {
        const event = e.originalEvent as PointerEvent | undefined;
        const start = this.start;
        this.start = null;
        if (!event || !start || event.pointerId !== start.id || this.options.disabled) {
            return;
        }

        const dx = event.clientX - start.x;
        const dy = event.clientY - start.y;
        const { threshold } = this.options;
        let callback: SwipeCallback;
        if (Math.abs(dx) >= Math.abs(dy) && Math.abs(dx) >= threshold) {
            callback = dx < 0 ? this.options.swipeLeft : this.options.swipeRight;
        }
        else if (Math.abs(dy) > Math.abs(dx) && Math.abs(dy) >= threshold) {
            callback = dy < 0 ? this.options.swipeUp : this.options.swipeDown;
        }
        else if (Math.hypot(dx, dy) < TAP_DISTANCE && Date.now() - start.time >= this.options.longTapThreshold && this.options.longTap) {
            callback = this.options.longTap;
            suppressNextClick();
        }

        if (typeof callback === 'function') {
            callback.call(this.element[0]!, e);
        }
    }

    /** Lets the browser scroll in the directions without a swipe callback. */
    private updateTouchAction(): void {
        const o = this.options;
        const horizontal = !!(o.swipeLeft || o.swipeRight);
        const vertical = !!(o.swipeUp || o.swipeDown);
        const value = o.disabled || (!horizontal && !vertical) ? null
            : horizontal && vertical ? 'p-swipe-xy'
            : horizontal ? 'p-swipe-x' : 'p-swipe-y';
        this.element.removeClass(TOUCH_CLASSES);
        if (value) {
            this.element.addClass(value);
        }
    }
}

/** Swallows the click the browser may send after a long tap, so it does not e.g. select a row or close the menu. */
function suppressNextClick(): void {
    const swallow = (e: Event): void => {
        e.preventDefault();
        e.stopPropagation();
    };
    document.addEventListener('click', swallow, { capture: true, once: true });
    setTimeout(() => document.removeEventListener('click', swallow, { capture: true }), 400);
}
