/**
 * The configuration for the {@link SelectManyCheckbox} component.
 */
export interface SelectManyCheckboxCfg extends PrimeFaces.component.BaseComponentCfg {
    /** Whether a custom layout is used. */
    custom: boolean;
}

/**
 * __PrimeFaces SelectManyCheckbox Component__
 *
 * SelectManyCheckbox is an extended version of the standard SelectManyCheckbox.
 */
export class SelectManyCheckbox<Cfg extends SelectManyCheckboxCfg = SelectManyCheckboxCfg> extends PrimeFaces.component.BaseComponent<Cfg> {
    /** Whether this component was disabled via {@link disable}, `undefined` before. */
    disabled?: boolean;
    /** The enabled inputs. */
    enabledInputs: JQuery<HTMLInputElement> = $();
    /** The checkbox inputs (the clones with a custom layout). */
    inputs: JQuery<HTMLInputElement> = $();
    /** The original checkbox inputs with the value, only with a custom layout. */
    originalInputs?: JQuery<HTMLInputElement>;
    /** The visible checkboxes. */
    outputs: JQuery = $();
    /** The labels of the checkboxes. */
    labels: JQuery = $();

    override init(cfg: PrimeFaces.component.PartialComponentCfg<Cfg>): void {
        super.init(cfg);

        if (this.cfg.custom) {
            const originalInputs = this.jq.find(':checkbox') as JQuery<HTMLInputElement>;
            this.originalInputs = originalInputs;
            this.inputs = $('input:checkbox[name="' + this.id + '"].p-checkbox-clone') as JQuery<HTMLInputElement>;
            this.outputs = this.inputs.parent().next('.p-checkbox-box');
            this.labels = $();

            // labels
            for (let j = 0; j < this.outputs.length; j++) {
                this.labels = this.labels.add('label[for="' + this.outputs.eq(j).parent().find('input').attr('id') + '"]');
            }

            // update checkbox state
            for (let i = 0; i < this.inputs.length; i++) {
                const input = this.inputs.eq(i);
                const itemindex = input.data('itemindex');
                const originalInput = originalInputs.eq(itemindex);

                input.val(originalInput.val() as string);

                if (originalInput.is(':checked')) {
                    const checkbox = input.prop('checked', true).parent().next();
                    this.check(input, checkbox);
                }
            }
        }
        else {
            this.outputs = this.jq.find('.p-checkbox-box:not(.p-state-disabled)');
            this.inputs = this.jq.find(':checkbox:not(:disabled)') as JQuery<HTMLInputElement>;
            this.labels = this.jq.find('label');
        }

        this.enabledInputs = this.inputs.filter(':not(:disabled)');

        this.bindEvents();

        // pfs metadata
        this.inputs.data(PrimeFaces.CLIENT_ID_DATA, this.id);
    }

    private bindEvents(): void {
        const namespace = '.selectManyCheckbox';

        this.outputs.filter(':not(.p-state-disabled)').off(namespace).on('mouseenter' + namespace, (e) => {
            $(e.currentTarget).addClass('p-state-hover');
        })
        .on('mouseleave' + namespace, (e) => {
            $(e.currentTarget).removeClass('p-state-hover');
        })
        .on('click' + namespace, (e) => {
            const checkbox = $(e.currentTarget);
            const input = checkbox.prev().children(':checkbox') as JQuery<HTMLInputElement>;

            this.toggle(input, checkbox, e);
        });

        this.labels.filter(':not(.p-state-disabled)').off(namespace)
        .on('mouseenter' + namespace, (e) => {
            this.findCheckbox($(e.currentTarget))
                .not('.p-state-disabled')
                .addClass('p-state-hover');
        })
        .on('mouseleave' + namespace, (e) => {
            this.findCheckbox($(e.currentTarget))
                .removeClass('p-state-hover');
        })
        .on('click' + namespace, (e) => {
            this.findCheckbox($(e.currentTarget))
                .trigger('click');

            e.preventDefault();
        });

        // delegate focus-blur states
        this.enabledInputs.off(namespace).on('focus' + namespace, (e) => {
            $(e.currentTarget).parent().next().addClass('p-state-focus');
        })
        .on('blur' + namespace, (e) => {
            $(e.currentTarget).parent().next().removeClass('p-state-focus');
        })
        .on('keydown' + namespace, (e) => {
            if (PrimeFaces.utils.isActionKey(e)) {
                const input = $(e.currentTarget);
                const checkbox = input.parent().next();

                this.toggle(input, checkbox, e);
                e.preventDefault();
                e.stopPropagation();
            }
        });
    }

    /**
     * Finds the visible checkbox of the given label.
     * @param label A label of a checkbox.
     * @returns The visible checkbox the label belongs to.
     */
    private findCheckbox(label: JQuery): JQuery {
        const target = $(PrimeFaces.escapeClientId(label.attr('for') ?? ''));

        // checks if target is input or not(custom labels)
        return target.is(':input') ? target.parent().next() : target.children('.p-checkbox-box');
    }

    /**
     * Toggles the given checkbox and calls the click and change listeners.
     * @param input The checkbox input.
     * @param checkbox The visible checkbox.
     * @param event The event that toggles the checkbox.
     */
    private toggle(input: JQuery<HTMLInputElement>, checkbox: JQuery, event: JQuery.TriggeredEvent): void {
        if (input.is(':disabled')) {
            return;
        }

        if (!checkbox.hasClass('p-state-active')) {
            this.check(input, checkbox);
        }
        else {
            this.uncheck(input, checkbox);
        }

        this.fireClickEvent(input, event);
        input.trigger('change');
        input.trigger('focus');
    }

    /**
     * Checks the given checkbox.
     * @param input The checkbox input.
     * @param checkbox The visible checkbox.
     */
    private check(input: JQuery<HTMLInputElement>, checkbox: JQuery): void {
        checkbox.addClass('p-state-active');
        checkbox.children('.p-checkbox-icon').addClass('p-checkbox-checked-icon');
        input.attr('aria-checked', 'true');
        input.prop('checked', true);

        if (this.cfg.custom) {
            const itemindex = input.data('itemindex');
            this.originalInputs?.eq(itemindex).prop('checked', true);
        }
    }

    /**
     * Unchecks the given checkbox.
     * @param input The checkbox input.
     * @param checkbox The visible checkbox.
     */
    private uncheck(input: JQuery<HTMLInputElement>, checkbox: JQuery): void {
        checkbox.removeClass('p-state-active');
        checkbox.children('.p-checkbox-icon').removeClass('p-checkbox-checked-icon');
        input.attr('aria-checked', 'false');
        input.prop('checked', false);

        if (this.cfg.custom) {
            const itemindex = input.data('itemindex');
            this.originalInputs?.eq(itemindex).prop('checked', false);
        }
    }

    /**
     * Enables the checkboxes so that the user can check them.
     */
    override enable(): void {
        PrimeFaces.utils.enableInputComponent(this.jq, this.inputs);
        this.disabled = false;
    }

    /**
     * Disables the checkboxes so that the user cannot check them anymore.
     */
    override disable(): void {
        PrimeFaces.utils.disableInputComponent(this.jq, this.inputs);
        this.disabled = true;
    }

    /**
     * Checks all enabled checkboxes.
     * @param silent `true` to suppress the `change` events.
     */
    checkAll(silent?: boolean): void {
        this.outputs.filter(':not(.p-state-disabled)').each((_i, el) => {
            const checkbox = $(el);
            const input = checkbox.prev().children(':checkbox') as JQuery<HTMLInputElement>;

            if (!input.is(':checked')) {
                this.check(input, checkbox);
                if (!silent) {
                    input.trigger('change');
                }
            }
        });
    }

    /**
     * Unchecks all enabled checkboxes.
     * @param silent `true` to suppress the `change` events.
     */
    uncheckAll(silent?: boolean): void {
        this.outputs.filter(':not(.p-state-disabled)').each((_i, el) => {
            const checkbox = $(el);
            const input = checkbox.prev().children(':checkbox') as JQuery<HTMLInputElement>;

            if (input.is(':checked')) {
                this.uncheck(input, checkbox);
                if (!silent) {
                    input.trigger('change');
                }
            }
        });
    }

    /**
     * Resets the value by unchecking all checkboxes.
     * @param silent `true` to suppress the `change` events.
     */
    resetValue(silent?: boolean): void {
        this.uncheckAll(silent);
    }

    /**
     * Calls the `onclick` of the checkbox input, with this component as `this`.
     * @param input The checkbox input that was clicked.
     * @param event The click event.
     */
    private fireClickEvent(input: JQuery<HTMLInputElement>, event: JQuery.TriggeredEvent): void {
        const userOnClick = input.prop('onclick') as ((this: SelectManyCheckbox<Cfg>, event: JQuery.TriggeredEvent) => void) | null;
        if (userOnClick) {
            userOnClick.call(this, event);
        }
    }
}
