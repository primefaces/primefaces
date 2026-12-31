/**
 * The configuration for the {@link  Messages} component.
 * 
 * You can access this configuration via {@link Messages.cfg | cfg}. Please note that this
 * configuration is usually meant to be read-only and should not be modified.
 */
export interface MessagesCfg extends PrimeFaces.component.BaseComponentCfg {
    closable: boolean;
    /** `false` to render the messages as HTML. Defaults to `true`. */
    escape?: boolean;
}

/**
 * __PrimeFaces Messages Component__
 * 
 * Messages is a pre-skinned extended version of the standard Jakarta Faces messages component.
 * 
 * @typeParam Cfg Type of the configuration object.
 */
export class Messages<Cfg extends MessagesCfg = MessagesCfg> extends PrimeFaces.component.BaseComponent<Cfg> {
    /**
     * The DOM element for the icon that closes this panel.
     */
    closer: JQuery = $();

    override init(cfg: PrimeFaces.component.PartialComponentCfg<Cfg>): void {
        super.init(cfg);
        this.closer = $('.p-messages-close');
        PrimeFaces.skinCloseAction(this.closer);
    }

    /**
     * Creates the HTML elements for the given faces message, and adds it to the DOM.
     * @param msg A message to translate into an HTML element.
     */
    appendMessage(msg: PrimeFaces.FacesMessage): void {
        const closeLabel = this.getAriaLabel('close');

        let severityContainer =  this.jq.children('div.p-messages-' + msg.severity);
        if (severityContainer.length === 0) {
            /*
             * jQuery's append() returns the container it was called on, not the appended element. Create the
             * severity box separately and use appendTo() so that severityContainer refers to the new box only.
             * Otherwise the message below would be added to the <ul> of every severity box in this component.
             */
            severityContainer = $(
                 '<div class="p-messages-' + msg.severity + '">' +
                    (this.cfg.closable ? '<a href="#" class="p-messages-close" role="button" aria-label="' + closeLabel + '">' +
                        '<span class="p-icon p-icon-close p-messages-close-icon"></span>' +
                    '</a>' : '') +
                    '<span class="p-icon p-icon-' + msg.severity + ' p-messages-' + msg.severity + '-icon"></span>' +
                    '<ul>' +

                    '</ul>' +
                '</div>').appendTo(this.jq);

            // bind via JS instead of an inline onclick, which a Content Security Policy would block
            severityContainer.children('.p-messages-close').on('click', function(e) {
                e.preventDefault();
                $(this).parent().slideUp();
            });
        }

        // the messages of some locales contain entities (e.g. &#39;), so do not escape the ampersand
        const format = (text: string | undefined) => !text ? '' : this.cfg.escape === false ? text : PrimeFaces.escapeHTML(text, true);

        severityContainer.find('ul').append(
            '<li>' +
                '<span class="p-messages-' + msg.severity + '-summary">' + format(msg.summary) + '</span>' +
                '<span class="p-messages-' + msg.severity + '-detail">' + format(msg.detail) + '</span>' +
            '</li>');
    }

    /**
     * Clears all current messages from the DOM.
     */
    clearMessages(): void {
        this.jq.children().remove();
    }
}

/**
 * Registers an implementation for the message render hook that displays
 * messages inside a messages component.
 */
export function registerMessageRenderHookForMessagesComponent(): void {
    PrimeFaces.registerHook("messageRender", {
        clearMessagesForComponent: component => {
            if (component instanceof Messages) {
                component.clearMessages();
            }
        },
        renderMessageForComponent: (component, messages) => {
            if (component instanceof Messages) {
                for (const message of messages) {
                    component.appendMessage(message);
                }
            }
        },
        renderMessagesInContainers: (messages, containers) => {
            let messagesComponents = $();

            for (const container of containers) {
                const $container = $(container);

                if ($container.is('div.p-messages')) {
                    messagesComponents = messagesComponents.add($container);
                }
                else {
                    messagesComponents = messagesComponents.add($container.find('div.p-messages'));
                }
            }

            // filter out by severity
            messagesComponents = messagesComponents.filter((_, el) => {
                if ($(el).is('.p-fileupload-messages')) {
                    return false;
                }
                return $(el).data('severity').indexOf('error') !== -1;
            });

            for (let i = 0; i < messagesComponents.length; i++) {
                const messagesComponent = messagesComponents.eq(i);
                const globalOnly = messagesComponent.data('global');
                const redisplay = messagesComponent.data('redisplay');
                const showSummary = messagesComponent.data('summary');
                const showDetail = messagesComponent.data('detail');
                const messagesInstance = PrimeFaces.getComponentById(messagesComponent.attr('id') ?? "");

                if (!(messagesInstance instanceof Messages)) {
                    continue;
                }

                messagesInstance.clearMessages();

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

                        messagesInstance.appendMessage(msgToRender);
                        msg.rendered = true;
                    }
                }
            }
        },
    });
}
