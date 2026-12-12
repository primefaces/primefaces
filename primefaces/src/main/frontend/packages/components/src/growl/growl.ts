/**
 * The configuration for the {@link  Growl} component.
 * 
 * You can access this configuration via {@link Growl.cfg | cfg}. Please note that this
 * configuration is usually meant to be read-only and should not be modified.
 */
export interface GrowlCfg extends PrimeFaces.component.BaseComponentCfg {
    /**
     * `true` to treat the message's summary and details as plain text, `false` to treat them as
     * an HTML string.
     */
    escape: boolean;

    /**
     * Defines if previous messages should be kept on a new message is shown.
     */
    keepAlive: boolean;

    /**
     * Duration in milliseconds to display non-sticky messages.
     */
    life: number;

    /**
     * List of messages that are shown initially when the component is loaded or
     * refreshed.
     */
    msgs: PrimeFaces.FacesMessage[];

    /**
     * Specifies if the message should stay instead of hidden automatically.
     */
    sticky: boolean;
}

/**
 * __PrimeFaces Growl Component__
 *
 * Growl is based on the Mac’s growl notification component and used to display FacesMessages in an overlay.
 *
 * @typeParam Cfg Type of the configuration object.
 */
export class Growl<Cfg extends GrowlCfg = GrowlCfg> extends PrimeFaces.component.BaseComponent<Cfg> {

    override init(cfg: PrimeFaces.component.PartialComponentCfg<Cfg>): void {
        super.init(cfg);

        //create container
        var styleClass = "p-growl p-component";
        styleClass = this.cfg.sticky ? styleClass + " p-growl-sticky" : styleClass;
        this.jq = $('<div id="' + this.id + '_container" class="' + styleClass + '" aria-live="polite"></div>');
        this.jq.appendTo($(document.body));

        //render messages
        this.show(this.cfg.msgs ?? []);
    }

    override refresh(cfg: PrimeFaces.component.PartialComponentCfg<Cfg>): void {
        this.cfg = cfg;
        this.show(cfg.msgs ?? []);

        this.removeScriptElement(this.id);
    }

    /**
     * Appends a message to the current displayed messages.
     *
     * @param msg A message to translate into an HTML element.
     */
    add(msg: PrimeFaces.FacesMessage): void {
        this.renderMessage(msg);
    }

    /**
     * Appends all messages to the current displayed messages.
     *
     * @param msgs The messages to translate into HTML elements.
     */
    addAll(msgs: readonly PrimeFaces.FacesMessage[]): void {
        for (const msg of msgs ?? []) {
            this.renderMessage(msg);
        }
    }

    /**
     * Displays the given messages in the growl window represented by this growl component.
     *
     * @param msgs Messages to display in this growl
     */
    show(msgs: PrimeFaces.FacesMessage[]): void {
        PrimeFaces.nextZindex(this.jq);

        if (!this.cfg.keepAlive) {
            //clear previous messages
            this.removeAll();
        }

        for (const msg of msgs ?? []) {
            this.renderMessage(msg);
        }
    }

    /**
     * Removes all growl messages that are currently displayed.
     */
    removeAll(): void {
        this.jq.children('div.p-growl-item-container').remove();
    }

    /**
     * Creates the HTML elements for the given faces message, and adds it to the DOM.
     * @param msg A message to translate into an HTML element.
     */
    renderMessage(msg: PrimeFaces.FacesMessage): void {
        let markup = '<div class="p-growl-item-container p-state-highlight p-hidden p-growl-' + msg.severity + '">';
        markup += '<div role="alert" class="p-growl-item">';
        markup += '<div class="p-growl-icon-close p-icon p-close-icon p-growl-close-icon" style="display:none"></div>';
        markup += '<span class="p-growl-image p-growl-image-' + msg.severity + ' p-icon p-' + msg.severity + '-icon p-growl-' + msg.severity + '-icon"></span>';
        // GitHub #5153 for screen readers
        markup += '<span class="p-growl-severity p-hidden-accessible">' + this.getAriaLabel(`messages.${PrimeFaces.utils.toRootUpperCase(msg.severity)}`) + '</span>';
        markup += '<div class="p-growl-message">';
        markup += '<span class="p-growl-title"></span>';
        markup += '<p></p>';
        markup += '</div><div style="clear: both;"></div></div></div>';

        const message = $(markup);
        const summaryEL = message.find('span.p-growl-title');
        const detailEL = summaryEL.next();

        if (this.cfg.escape) {
            summaryEL.text(msg.summary);
            detailEL.text(msg.detail);
        }
        else {
            summaryEL.html(msg.summary);
            detailEL.html(msg.detail);
        }

        this.bindEvents(message);

        message.appendTo(this.jq).fadeIn();
    }

    /**
     * Sets up all event listeners for the given message, such as for closing the message when the close icon clicked.
     * @param message The message for which to set up the event listeners
     */
    private bindEvents(message: JQuery): void {
        var $this = this,
            sticky = this.cfg.sticky;

        message.on("mouseover", function() {
            var msg = $(this);

            //visuals
            if (!msg.is(':animated')) {
                msg.find('div.p-growl-icon-close:first').show();
            }

            // clear hide timeout on mouseover
            if (!sticky) {
                clearTimeout(msg.data('timeout'));
            }
        })
            .on("mouseout", function() {
                //visuals
                $(this).find('div.p-growl-icon-close:first').hide();

                // setup hide timeout again after mouseout
                if (!sticky) {
                    $this.setRemovalTimeout(message);
                }
            });

        //remove message on click of close icon
        const closeIcon = message.find('div.p-growl-icon-close');
        PrimeFaces.skinCloseAction(closeIcon);
        closeIcon.on("click", function() {
            $this.removeMessage(message);

            //clear timeout if removed manually
            if (!sticky) {
                clearTimeout(message.data('timeout'));
            }
        });

        //hide the message after given time if not sticky
        if (!sticky) {
            this.setRemovalTimeout(message);
        }
    }

    /**
     * Removes the given message from the screen, if it is currently displayed.
     * @param message The message to remove, an HTML element with the class `p-growl-item-container`.
     */
    removeMessage(message: JQuery): void {
        message.fadeTo(400, 0, function() {
            message.slideUp(400, 'easeInOutCirc', function() {
                message.remove();
            });
        });
    }

    /**
     * Starts a timeout that removes the given message after a certain delay (as defined by this component's
     * configuration).
     * @param message The message to remove, an HTML element with the class `p-growl-item-container`.
     */
    private setRemovalTimeout(message: JQuery): void {
        const timeout = PrimeFaces.queueTask(() => this.removeMessage(message), this.cfg.life);
        message.data('timeout', timeout ?? "");
    }
}

/**
 * Registers an implementation for the message render hook that displays
 * messages inside a growl component.
 */
export function registerMessageRenderHookForGrowlComponent(): void {
    PrimeFaces.registerHook("messageRender", {
        clearMessagesForComponent: component => {
            if (component instanceof Growl) {
                component.removeAll();
            }
        },
        renderMessageForComponent: (component, messages) => {
            if (component instanceof Growl) {
                for (const message of messages) {
                    component.renderMessage(message);
                }
            }
        },
        renderMessagesInContainers: (messages, containers) => {
            let growlComponents = $();

            for (const container of containers) {
                const $container = $(container);
                if ($container.is('.p-growl-pl')) {
                    growlComponents = growlComponents.add($container);
                }
                else {
                    growlComponents = growlComponents.add($container.find('.p-growl-pl'));
                }
            }

            // filter out by severity
            growlComponents = growlComponents.filter((_, el) => {
                return $(el).data('severity').indexOf('error') !== -1;
            });

            for (let i = 0; i < growlComponents.length; i++) {
                const growlComponent = growlComponents.eq(i);
                const redisplay = growlComponent.data('redisplay');
                const globalOnly = growlComponent.data('global');
                const showSummary = growlComponent.data('summary');
                const showDetail = growlComponent.data('detail');
                const growlInstance = PrimeFaces.getComponentById(growlComponent.attr('id') ?? "");

                if (!(growlInstance instanceof Growl)) {
                    continue;
                }

                if (!growlInstance.cfg.keepAlive) {
                    growlInstance.removeAll();
                }

                for (const clientId in messages) {
                    for (const msg of messages[clientId] ?? []) {
                        if (globalOnly || (msg.rendered && !redisplay)) {
                            continue;
                        }

                        const msgToRender = { ...msg };
                        if (!showSummary) {
                            msgToRender.summary = '';
                        }
                        if (!showDetail) {
                            msgToRender.detail = '';
                        }

                        growlInstance.renderMessage(msgToRender);
                        msg.rendered = true;
                    }
                }
            }
        },
    });
}
