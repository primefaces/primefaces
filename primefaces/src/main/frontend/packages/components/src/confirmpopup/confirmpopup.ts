/**
 * The configuration for the {@link  ConfirmPopup} component.
 * 
 * You can access this configuration via {@link ConfirmPopup.cfg | cfg}. Please note that this
 * configuration is usually meant to be read-only and should not be modified.
 */
export interface ConfirmPopupCfg extends PrimeFaces.component.DynamicOverlayComponentCfg {
    /**
     * The search expression for the element to which the overlay panel should be
     * appended.
     */
    appendTo: string | null;

    /**
     * When set `true`, clicking outside of the popup hides the overlay.
     */
    dismissable: boolean;

    /**
     * When enabled, confirmPopup becomes a shared for other components that require confirmation.
     */
    global: boolean;

    /**
     * Event on target to hide the popup.
     */
    hideEvent: string;

    /**
     * Event on target to show the popup.
     */
    showEvent: string;
}

/**
 * __PrimeFaces ConfirmPopup Component__
 * 
 * ConfirmPopup displays a confirmation overlay displayed relatively to its target.
 */
export class ConfirmPopup<Cfg extends ConfirmPopupCfg = ConfirmPopupCfg> extends PrimeFaces.component.DynamicOverlayComponent<Cfg> {
    /**
     * The DOM element for the content of the confirm popup.
     */
    content: JQuery = $();

    /**
     * Element that was focused before the dialog was opened.
     */
    focusedElementBeforeDialogOpened: Element | null = null;

    /**
     * Unbind callback for the hide overlay handler.
     */
    hideOverlayHandler?: PrimeFaces.Unbindable;

    /**
     * The DOM element for the message icon.
     */
    icon: JQuery = $();

    /**
     * DOM element of the confirmation message displayed in this confirm popup.
     */
    message: JQuery = $();

    /**
     * DOM element of the No button.
     */
    noButton: JQuery = $();

    /**
     * Unbind callback for the resize handler.
     */
    resizeHandler?: PrimeFaces.Unbindable;

    /**
     * Unbind callback for the scroll handler.
     */
    scrollHandler?: PrimeFaces.Unbindable;

    /**
     * Handler for CSS transitions used by this component.
     */
    transition?: PrimeFaces.CssTransitionHandler | null = null;

    /**
     * DOM element of the Yes button.
     */
    yesButton: JQuery = $();

    override init(cfg: PrimeFaces.component.PartialComponentCfg<Cfg>): void {
        cfg.dismissable = cfg.dismissable !== false;
        if (!cfg.appendTo && cfg.global) {
            cfg.appendTo = '@(body)';
        }

        super.init(cfg);

        this.focusedElementBeforeDialogOpened = null;
        this.content = this.jq.children('.p-confirm-popup-content');
        this.message = this.content.children('.p-confirm-popup-message');
        this.icon = this.content.children('.p-confirm-popup-icon');
        if (this.cfg.global) {
            this.content.data('p-text', this.content.text());
            this.message.data('p-text', this.message.text());
            this.icon.data('p-icon', this.icon.removeClass('p-custom-icon p-confirm-popup-icon').attr('class') ?? "");
            this.yesButton = this.jq.find('.p-confirm-popup-yes');
            this.noButton = this.jq.find('.p-confirm-popup-no');
            this.yesButton.data('p-text', this.yesButton.children('.p-button-text').text());
            this.noButton.data('p-text', this.noButton.children('.p-button-text').text());
            this.yesButton.data('p-icon', this.yesButton.children('.p-button-icon-left, .p-button-icon-right').attr('class') ?? "");
            this.noButton.data('p-icon', this.noButton.children('.p-button-icon-left, .p-button-icon-right').attr('class') ?? "");
        }

        this.transition = PrimeFaces.utils.registerCSSTransition(this.jq, 'p-connected-overlay');

        this.bindEvents();
    }

    /**
     * Sets up all event listeners required by this component.
     */
    protected bindEvents(): void {
        if (this.cfg.global) {
            PrimeFaces.confirmPopup = this;

            this.jq.on('click.p-confirmpopup', '.p-confirm-popup-yes, .p-confirm-popup-no', null, function (e) {
                const el = $(this);

                if (el.hasClass('p-confirm-popup-yes') && PrimeFaces.confirmPopupSource) {
                    const source = PrimeFaces.confirmPopupSource;
                    const id = source.get(0);
                    const js = source.data('pfconfirmcommand');
                    const command = id ? $(id) : $();

                    if (typeof js === 'function') {
                        js.call(id);
                    }
                    else if (typeof js === 'string') {
                        if (PrimeFaces.ajax.Utils.isAjaxRequest(js) || command.is('a')) {
                            // command is ajax=true
                            const originalOnClick = PrimeFaces.utils.getOriginalEventHandler(source, 'click');

                            // Temporarily remove the click handler and execute the new one
                            source.prop('onclick', null).off("click").on("click", function (event) {
                                PrimeFaces.csp.executeEvent(id ?? document.createElement("div"), js, event);
                            }).trigger("click");

                            // Restore the original click handler if it exists
                            if (originalOnClick) {
                                source.off("click").on("click", originalOnClick);
                            }
                        }
                        else if (source.attr('type') === "button") {
                            // #13736: regular button just execute its javascript
                            PrimeFaces.csp.executeEvent(id ?? document.createElement("div"), js, e);
                        }
                        else {
                            // command is ajax=false
                            if (command.prop('onclick')) {
                                command.removeAttr("onclick");
                            }
                            else {
                                command.off("click");
                            }
                            command.removeAttr("data-pfconfirmcommand").trigger("click");
                        }
                    }

                    PrimeFaces.confirmPopup?.hide();
                    PrimeFaces.confirmPopupSource = null;
                }
                else if (el.hasClass('p-confirm-popup-no')) {
                    PrimeFaces.confirmPopup?.hide();
                    PrimeFaces.confirmPopupSource = null;
                }

                e.preventDefault();
            });
        }
    }

    /**
     * Sets up all panel event listeners
     * @param target Selector or DOM element of the target component that triggers this popup.
     */
    private bindPanelEvents(target?: JQuery): void {
        //hide overlay when mousedown is at outside of overlay
        if (this.cfg.dismissable) {
            this.hideOverlayHandler = PrimeFaces.utils.registerHideOverlayHandler(this, 'mousedown.' + this.id + '_hide', this.jq,
                () => PrimeFaces.confirmPopupSource,
                (e, eventTarget) => {
                    if (e && !(this.jq.is(eventTarget) || this.jq.has(eventTarget[0] ?? "").length > 0)) {
                        this.hide();
                    }
                });
        }

        this.resizeHandler = PrimeFaces.utils.registerResizeHandler(this, 'resize.' + this.id + '_hide', this.jq, () => {
            if (PrimeFaces.hideOverlaysOnViewportChange === true) {
                this.hide();
            }
        });

        this.scrollHandler = PrimeFaces.utils.registerConnectedOverlayScrollHandler(this, 'scroll.' + this.id + '_hide', target, () => {
            if (PrimeFaces.hideOverlaysOnViewportChange === true) {
                this.hide();
            }
        });
    }

    /**
     * Unbind all panel event listeners
     */
    private unbindPanelEvents(): void {
        if (this.hideOverlayHandler) {
            this.hideOverlayHandler.unbind();
        }

        if (this.resizeHandler) {
            this.resizeHandler.unbind();
        }

        if (this.scrollHandler) {
            this.scrollHandler.unbind();
        }
    }

    /**
     * Makes the popup visible.
     * @param target Selector or DOM element of the target component that triggers this popup.
     */
    show(target?: string | JQuery | HTMLElement | undefined): void {
        // Remember the focused element before we opened the dialog
        // so we can return focus to it once we close the dialog.
        this.focusedElementBeforeDialogOpened = document.activeElement;

        if (this.transition) {
            const $target = PrimeFaces.utils.toJQuery(target);
            this.transition.show({
                onEnter: () => {
                    PrimeFaces.nextZindex(this.jq);
                    this.align($target);
                },
                onEntered: () => {
                    this.bindPanelEvents($target);
                    this.applyFocus();
                }
            });
        }
    }

    /**
     * Hides the popup.
     * @param callback Callback that is invoked after this popup was closed.
     */
    hide(callback?: () => void): void {
        if (this.transition) {
            this.transition.hide({
                onExit: () => {
                    this.unbindPanelEvents();
                },
                onExited: () => {
                    if (callback) {
                        callback();
                    }
                    this.returnFocus(50);

                    // Remove added classes and reset button labels to their original values
                    if (!PrimeFaces.animationEnabled || !this.isVisible()) {
                        this.restoreButtons();
                    }
                }
            });
        }
        else {
            this.returnFocus();
            this.restoreButtons();
        }
    }

    /**
     * Restore the button text and styling to its original form.
     */
    private restoreButtons(): void {
        var $this = this;
        if ($this.cfg.global) {
            if ($this.content.data('p-text')) {
                $this.content.text($this.content.data('p-text'));
            }
            if ($this.message.data('p-text')) {
                $this.message.text($this.message.data('p-text'));
            }
            if ($this.icon.data('p-icon')) {
                $this.icon.attr('class', 'p-custom-icon p-confirm-popup-icon ' + $this.icon.data('p-icon'));
            }
            $this.yesButton.removeClass($this.yesButton.data('p-class'));
            $this.noButton.removeClass($this.noButton.data('p-class'));
            $this.yesButton.children('.p-button-text').text($this.yesButton.data('p-text'));
            $this.noButton.children('.p-button-text').text($this.noButton.data('p-text'));
            $this.yesButton.children('.p-button-icon-left, .p-button-icon-right').attr('class', $this.yesButton.data('p-icon'));
            $this.noButton.children('.p-button-icon-left, .p-button-icon-right').attr('class', $this.noButton.data('p-icon'));
        }
    }

    /**
     * Aligns the popup so that it is shown at the correct position.
     * @param target Jquery selector that is the target of this popup
     */
    private align(target?: JQuery): void {
        if (target) {
            const $this = this;

            this.jq.removeClass('p-confirm-popup-flipped');

            PrimeFaces.utils.position(this.jq.css({ left: '0px', top: '0px', 'transform-origin': 'center top' }), {
                my: 'left top',
                at: 'left bottom',
                of: target,
                collision: 'flipfit',
                using: function (pos: { top: number; left: number }, directions: PrimeFaces.utils.PositionFeedback) {
                    const targetOffset = target.offset() ?? { top: 0, left:0 };
                    let arrowLeft = 0;

                    if (pos.left < targetOffset.left) {
                        arrowLeft = targetOffset.left - pos.left;
                    }
                    $this.jq.css('--overlayArrowLeft', arrowLeft + 'px');

                    if (pos.top < targetOffset.top) {
                        $this.jq.addClass('p-confirm-popup-flipped');
                    }
                    else {
                        pos.top += parseFloat($this.jq.css('margin-top'));
                    }

                    $(this).css('transform-origin', 'center ' + directions.vertical).css(pos);
                }
            });
        }
    }

    /**
     * Applies focus to the first focusable element of the content in the popup.
     */
    applyFocus(): void {
        this.jq.find(':button:visible:enabled').first().trigger('focus');
    }

    /**
     * Puts focus on the element that opened this dialog.
     * @param delay how long to delay before focusing
     */
    protected returnFocus(delay?: number | undefined): void {
        const el = this.focusedElementBeforeDialogOpened;
        if (el instanceof HTMLElement || el instanceof SVGElement) {
            PrimeFaces.queueTask(() => el.focus({ preventScroll: true }), delay);
        }
    }

    /**
     * Checks whether this popup is opened and visible.
     * @returns `true` if this popup is currently being shown, `false` otherwise.
     */
    isVisible(): boolean {
        return this.jq.is(':visible');
    }

    /**
     * Shows the given message in this confirmation popup.
     * @param msg Message to show.
     */
    showMessage(msg: Partial<PrimeFaces.hook.confirm.ExtendedConfirmMessage>): void {
        const source = typeof msg.source === 'string' ? $(PrimeFaces.escapeClientId(msg.source)) : PrimeFaces.utils.toJQuery(msg.source);

        // Execute any code specified to run before showing the message, returning false cancels showing
        if (msg.beforeShow) {
            const previousSource = PrimeFaces.confirmPopupSource;
            // keep the source available to beforeShow code that reads it
            PrimeFaces.confirmPopupSource = source;
            if (PrimeFaces.csp.evalResult(msg.beforeShow) === false) {
                // restore so a cancelled request cannot retarget an already open popup
                PrimeFaces.confirmPopupSource = previousSource;
                return;
            }
        }
        PrimeFaces.confirmPopupSource = source;

        const beforeShow = () => {
            const iconClass = msg.icon || this.icon.data('p-icon');
            if (iconClass) {
                this.icon.removeClass().addClass('p-custom-icon p-confirm-popup-icon ' + iconClass);
                this.icon.show();
            } else {
                this.icon.hide();
            }

            if (msg.message) {
                if (msg.escape) {
                    this.message.text(msg.message);
                }
                else {
                    this.message.html(msg.message);
                }
            }

            // Set labels, icons, and CSS classes for yes/no buttons
            if (msg.yesButtonLabel) {
                this.yesButton.children('.p-button-text').text(msg.yesButtonLabel);
            }
            if (msg.yesButtonClass) {
                this.yesButton.addClass(msg.yesButtonClass).data('p-class', msg.yesButtonClass);
            }
            if (msg.yesButtonIcon) {
                PrimeFaces.utils.replaceIcon(this.yesButton.children('.p-button-icon-left, .p-button-icon-right'), msg.yesButtonIcon);
            }
            if (msg.noButtonLabel) {
                this.noButton.children('.p-button-text').text(msg.noButtonLabel);
            }
            if (msg.noButtonClass) {
                this.noButton.addClass(msg.noButtonClass).data('p-class', msg.noButtonClass);
            }
            if (msg.noButtonIcon) {
                PrimeFaces.utils.replaceIcon(this.noButton.children('.p-button-icon-left, .p-button-icon-right'), msg.noButtonIcon);
            }
        };

        if (this.isVisible()) {
            this.hide(() => {
                beforeShow.call(this);
                this.show(PrimeFaces.confirmPopupSource ?? undefined);
            });
        }
        else {
            beforeShow.call(this);
            this.show(PrimeFaces.confirmPopupSource);
        }
    }
}
