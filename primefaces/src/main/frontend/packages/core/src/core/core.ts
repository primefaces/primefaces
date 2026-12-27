import Cookies from "js-cookie";

import { ajax, type Ajax } from "./core.ajax.js";
import { csp, type Csp } from "./core.csp.js";
import { effects, type Effects } from "./core.effects.js";
import { interactions, type Interactions } from "./core.interactions.js";
import { clientwindow, type ClientWindow } from "./core.clientwindow.js";
import { env, type Environment } from "./core.env.js";
import { expressions, type Expressions } from "./core.expressions.js";
import { resources, type Resources } from "./core.resources.js";
import { utils, type Utils } from "./core.utils.js";

import { BaseComponent, DeferredComponent, DynamicOverlayComponent, type BaseComponentCfg } from "./core.component.js";
import { AjaxExceptionHandler } from "../ajaxexceptionhandler/ajaxexceptionhandler.js";
import { AjaxStatus } from "../ajaxstatus/ajaxstatus.js";
import { Poll } from "../poll/poll.js";

import { validation, type Validation } from "../validation/validation.common.js";
import { validationHighlighter } from "../validation/validation.highlighters.js";

declare global {
    interface Window {
        downloadMonitor?: number | undefined;
    }
}

type HookMap = {[P in keyof PrimeFaces.HookRegistry]: Set<PrimeFaces.HookRegistry[P]>};

const LocaleEnUs: PrimeFaces.Locale = {
    "accept": "Yes",
    "addRule": "Add Rule",
    "am": "AM",
    "apply": "Apply",
    "cancel": "Cancel",
    "choose": "Choose",
    "chooseDate": "Choose Date",
    "chooseMonth": "Choose Month",
    "chooseYear": "Choose Year",
    "clear": "Clear",
    "completed": "Completed",
    "contains": "Contains",
    "custom": "Custom",
    "dateAfter": "Date is after",
    "dateBefore": "Date is before",
    "dateFormat": "mm/dd/yy",
    "dateIs": "Date is",
    "dateIsNot": "Date is not",
    "dayNames": ["Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"],
    "dayNamesMin": ["Su", "Mo", "Tu", "We", "Th", "Fr", "Sa"],
    "dayNamesShort": ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"],
    "emptyFilterMessage": "No results found",
    "emptyMessage": "No available options",
    "emptySearchMessage": "No results found",
    "emptySelectionMessage": "No selected item",
    "endsWith": "Ends with",
    "equals": "Equals",
    "fileSizeTypes": ["B", "KB", "MB", "GB", "TB", "PB", "EB", "ZB", "YB"],
    "filter": "Filter",
    "firstDayOfWeek": 0,
    "gt": "Greater than",
    "gte": "Greater than or equal to",
    "lt": "Less than",
    "lte": "Less than or equal to",
    "matchAll": "Match All",
    "matchAny": "Match Any",
    "medium": "Medium",
    "monthNames": ["January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"],
    "monthNamesShort": ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"],
    "nextDecade": "Next Decade",
    "nextHour": "Next Hour",
    "nextMinute": "Next Minute",
    "nextMonth": "Next Month",
    "nextSecond": "Next Second",
    "nextYear": "Next Year",
    "noFilter": "No Filter",
    "notContains": "Not contains",
    "notEquals": "Not equals",
    "now": "Now",
    "passwordPrompt": "Enter a password",
    "pending": "Pending",
    "pm": "PM",
    "prevDecade": "Previous Decade",
    "prevHour": "Previous Hour",
    "prevMinute": "Previous Minute",
    "prevMonth": "Previous Month",
    "prevSecond": "Previous Second",
    "prevYear": "Previous Year",
    "reject": "No",
    "removeRule": "Remove Rule",
    "searchMessage": "{0} results are available",
    "selectionMessage": "{0} items selected",
    "showMonthAfterYear": false,
    "startsWith": "Starts with",
    "strong": "Strong",
    "today": "Today",
    "upload": "Upload",
    "weak": "Weak",
    "weekHeader": "Wk",
    "weekNumberTitle": "W",
    "isRTL": false,
    "yearSuffix": "",
    "timeOnlyTitle": "Only Time",
    "timeText": "Time",
    "hourText": "Hour",
    "minuteText": "Minute",
    "secondText": "Second",
    "millisecondText": "Millisecond",
    "year": "Year",
    "month": "Month",
    "week": "Week",
    "day": "Day",
    "list": "Agenda",
    "allDayText": "All Day",
    "moreLinkText": "More...",
    "noEventsText": "No Events",
    "unexpectedError": "Unexpected error",
    "aria": {
        "cancelEdit": "Cancel Edit",
        "close": "Close",
        "collapseLabel": "Collapse",
        "collapseRow": "Row Collapsed",
        "editRow": "Edit Row",
        "expandLabel": "Expand",
        "expandRow": "Row Expanded",
        "falseLabel": "False",
        "filterConstraint": "Filter Constraint",
        "filterOperator": "Filter Operator",
        "firstPageLabel": "First Page",
        "gridView": "Grid View",
        "hideFilterMenu": "Hide Filter Menu",
        "jumpToPageDropdownLabel": "Jump to Page Dropdown",
        "jumpToPageInputLabel": "Jump to Page Input",
        "lastPageLabel": "Last Page",
        "listLabel": "Options List",
        "listView": "List View",
        "maximizeLabel": "Maximize",
        "minimizeLabel": "Minimize",
        "moveAllToSource": "Move All to Source",
        "moveAllToTarget": "Move All to Target",
        "moveBottom": "Move Bottom",
        "moveDown": "Move Down",
        "moveToSource": "Move to Source",
        "moveToTarget": "Move to Target",
        "moveTop": "Move Top",
        "moveUp": "Move Up",
        "movedBottom": "Moved to Bottom: {count}",
        "movedDown": "Moved Down: {count}",
        "movedTop": "Moved to Top: {count}",
        "movedToSource": "Moved to Source: {count}",
        "movedToTarget": "Moved to Target: {count}",
        "movedUp": "Moved Up: {count}",
        "navigation": "Navigation",
        "next": "Next",
        "nextPageLabel": "Next Page",
        "nullLabel": "Not Selected",
        "pageLabel": "Page {page}",
        "otpLabel": "Please enter one time password character {0}",
        "passwordHide": "Hide Password",
        "passwordShow": "Show Password",
        "previous": "Previous",
        "prevPageLabel": "Previous Page",
        "rotateLeft": "Rotate Left",
        "rotateRight": "Rotate Right",
        "rowsPerPageLabel": "Rows per page",
        "saveEdit": "Save Edit",
        "scrollTop": "Scroll Top",
        "selectAll": "All items selected",
        "selectColor": "Select Color",
        "selectLabel": "Select",
        "selectRow": "Row Selected",
        "showFilterMenu": "Show Filter Menu",
        "slide": "Slide",
        "slideNumber": "{slideNumber}",
        "star": "1 star",
        "stars": "{star} stars",
        "trueLabel": "True",
        "unselectAll": "All items unselected",
        "unselectLabel": "Unselect",
        "unselectRow": "Row Unselected",
        "zoomImage": "Zoom Image",
        "zoomIn": "Zoom In",
        "zoomOut": "Zoom Out",
        "datatable.sort.ASC": "activate to sort column ascending",
        "datatable.sort.DESC": "activate to sort column descending",
        "datatable.sort.NONE": "activate to remove sorting on column",
        "colorpicker.OPEN": "Open color picker",
        "colorpicker.CLOSE": "Close color picker",
        "colorpicker.CLEAR": "Clear the selected color",
        "colorpicker.MARKER": "Saturation: {s}. Brightness: {v}.",
        "colorpicker.HUESLIDER": "Hue slider",
        "colorpicker.ALPHASLIDER": "Opacity slider",
        "colorpicker.INPUT": "Color value field",
        "colorpicker.FORMAT": "Color format",
        "colorpicker.SWATCH": "Color swatch",
        "colorpicker.INSTRUCTION": "Saturation and brightness selector. Use up, down, left and right arrow keys to select.",
        "spinner.INCREASE": "Increase Value",
        "spinner.DECREASE": "Decrease Value",
        "switch.ON": "On",
        "switch.OFF": "Off",
        "messages.ERROR": "Error",
        "messages.FATAL": "Fatal",
        "messages.INFO": "Information",
        "messages.WARN": "Warning",
        "texteditor.EDITOR": "Rich Text Editor",
        "texteditor.TOOLBAR": "Formatting",
        "texteditor.FONT": "Font",
        "texteditor.SANS_SERIF": "Sans Serif",
        "texteditor.SERIF": "Serif",
        "texteditor.MONOSPACE": "Monospace",
        "texteditor.SIZE": "Size",
        "texteditor.SMALL": "Small",
        "texteditor.NORMAL": "Normal",
        "texteditor.LARGE": "Large",
        "texteditor.HUGE": "Huge",
        "texteditor.HEADING": "Heading",
        "texteditor.HEADING_LEVEL": "Heading {level}",
        "texteditor.BOLD": "Bold",
        "texteditor.ITALIC": "Italic",
        "texteditor.UNDERLINE": "Underline",
        "texteditor.STRIKE": "Strikethrough",
        "texteditor.COLOR": "Text Color",
        "texteditor.BACKGROUND": "Background Color",
        "texteditor.DEFAULT": "Default",
        "texteditor.SUBSCRIPT": "Subscript",
        "texteditor.SUPERSCRIPT": "Superscript",
        "texteditor.BLOCKQUOTE": "Blockquote",
        "texteditor.CODE": "Code",
        "texteditor.CODE_BLOCK": "Code Block",
        "texteditor.ORDERED_LIST": "Numbered List",
        "texteditor.BULLET_LIST": "Bulleted List",
        "texteditor.CHECK_LIST": "Checklist",
        "texteditor.OUTDENT": "Decrease Indent",
        "texteditor.INDENT": "Increase Indent",
        "texteditor.RTL": "Right to Left",
        "texteditor.ALIGN": "Alignment",
        "texteditor.ALIGN_LEFT": "Align Left",
        "texteditor.ALIGN_CENTER": "Align Center",
        "texteditor.ALIGN_RIGHT": "Align Right",
        "texteditor.ALIGN_JUSTIFY": "Justify",
        "texteditor.LINK": "Link",
        "texteditor.IMAGE": "Image",
        "texteditor.VIDEO": "Video",
        "texteditor.FORMULA": "Formula",
        "texteditor.CLEAN": "Clear Formatting",
        "texteditor.URL": "URL"
    },
};

function toArticulateValidationConfiguration(cfg: PrimeFaces.validation.ShorthandConfiguration): PrimeFaces.validation.Configuration {
    for (var option in cfg) {
        if (!cfg.hasOwnProperty(option)) {
            continue;
        }

        // just pass though if no mapping is available
        if (validation.CFG_SHORTCUTS[option]) {
            // @ts-expect-error Can't really make renaming type safe, unless we spell out each key and create a new object
            cfg[validation.CFG_SHORTCUTS[option]] = cfg[option];
            // @ts-expect-error Can't really make renaming type safe, unless we spell out each key and create a new object
            delete cfg[option];
        }
    }

    return cfg as unknown as PrimeFaces.validation.Configuration;
}


/**
 * This is the main global object for accessing the client-side API of PrimeFaces. Broadly speaking, it consists
 * of the following entries:
 *
 * - {@link Ajax | PrimeFaces.ajax} The AJAX module with functionality for sending AJAX requests
 * - {@link ClientWindow | PrimeFaces.clientwindow} The client window module for multiple window support in PrimeFaces applications.
 * - {@link Csp | PrimeFaces.csp} The  CSP module for the HTTP Content-Security-Policy (CSP) policy `script-src` directive.
 * - `PrimeFaces.dialog` The dialog module with functionality related to the dialog framework
 * - {@link Effects | PrimeFaces.effects} The effects module for animating elements with effects such as fade or slide
 * - {@link Environment | PrimeFaces.env} The environment module with information about the current browser
 * - {@link Interactions | PrimeFaces.interactions} The interactions module for drag and drop, sorting and resizing
 * - {@link Expressions | PrimeFaces.expressions} The search expressions module with functionality for working with search expression
 * - {@link Resources | PrimeFaces.resources} The resources module with functionality for creating resource links
 * - {@link Utils | PrimeFaces.utils} The utility module with functionality that does not fit anywhere else
 * - {@link component | PrimeFaces.component} The registry with all available component classes
 * - {@link components | PrimeFaces.components} The registry with all currently instantiated components
 * - Several other utility methods defined directly on the `PrimeFaces` object, such as
 * {@link getComponentById | PrimeFaces.getComponentById}, or {@link escapeHTML | PrimeFaces.escapeHTML}.
 */
export class Core {
    /**
     * A tracker for the current z-index, used for example when creating multiple modal dialogs.
     */
    zindex: number = 1000;

    /**
     * Global flag for enabling or disabling both jQuery and CSS animations.
     */
    animationEnabled: boolean = true;

    /**
     * Flag for detecting whether animation is currently running. Similar to jQuery.active flag and is useful
     * for scripts or automation tests to determine if the animation is currently running.
     */
    animationActive: boolean = false;

    /**
     * Used to store whether a custom focus has been rendered. This avoids having to retain the last focused element
     * after AJAX update.
     */
    customFocus: boolean = false;

    /**
     * PrimeFaces per defaults hides all overlays on scrolling/resizing to avoid positioning problems.
     * This is really hard to overcome in selenium tests and we can disable this behavior with this setting.
     */
    hideOverlaysOnViewportChange: boolean = true;

    /**
     * A map between some HTML entities and their HTML-escaped equivalent.
     */
    entityMap: PrimeFaces.EntityMap = {
        '&': '&amp;',
        '<': '&lt;',
        '>': '&gt;',
        '"': '&quot;',
        "'": '&#39;',
        '/': '&#x2F;',
        '`': '&#x60;',
        '=': '&#x3D;'
    };

    private hooks: Partial<HookMap> = {};

    /**
     * Registry with the client-side implementation of some faces converters. The
     * key is the name of the converter, e.g. `jakarta.faces.Length`, the value is
     * the converter implementation.
     */
    converter: Record<string, PrimeFaces.validation.Converter> = {};

    /**
     * Registry with the client-side implementation of some faces validators.
     * Used for implementing client-side validation for quick feedback. The
     * key is the name of the validator, e.g. `jakarta.faces.LongRange`, the value
     * is the validator implementation.
     */
    validator: PrimeFaces.validation.ValidatorInstanceMap = {
        Highlighter: validationHighlighter,
    };

    /**
     * This object contains the component classes that are currently available. The key is the name of the component,
     * the value the class (constructor) of the component. Please note that components are usually created by the
     * PrimeFaces framework and should not be created manually. `PrimeFaces.widget` is a deprecated alias of this
     * registry, the base classes are also available under their deprecated names `BaseWidget`, `DeferredWidget` and
     * `DynamicOverlayWidget`.
     *
     * There are a few base classes defined by PrimeFaces that you can use when writing the client-side part of your
     * custom component:
     *
     * - {@link BaseComponent | PrimeFaces.component.BaseComponent}: Base class that you should extend if you do not require any
     * advanced functionality.
     * - {@link DeferredComponent | PrimeFaces.component.DeferredComponent}: When your component needs to be initialized on the client
     * in a way that requires the element to be visible, you can use this class as a base. A component may not be visible,
     * for example, when it is inside a dialog or tab. The deferred component provides the method 
     * {@link DeferredComponent.addDeferredRender | addDeferredRender} (to register a listener) and 
     * {@link DeferredComponent.renderDeferred | renderDeferred} (to render the component once it is visible).
     * - {@link DynamicOverlayComponent | PrimeFaces.component.DynamicOverlayComponent}: When your component is an overlay with
     * dynamically loaded content, you can use this base class.
     */
    component: PrimeFaces.ComponentRegistry  = {
        AjaxExceptionHandler,
        AjaxStatus,
        BaseComponent,
        DeferredComponent,
        DynamicOverlayComponent,
        Poll,
        BaseWidget: BaseComponent,
        DeferredWidget: DeferredComponent,
        DynamicOverlayWidget: DynamicOverlayComponent,
    };

    /**
     * A map of all instantiated components that are available on the current page.
     * The key is the name (ref) of the component, the value the instantiated component.
     */
    components: PrimeFaces.ComponentInstanceMap = {};

    /**
     * Alias of {@link component | PrimeFaces.component}, both names point to the same registry.
     * @deprecated Use {@link component | PrimeFaces.component} instead.
     */
    get widget(): PrimeFaces.ComponentRegistry {
        return this.component;
    }

    set widget(registry: PrimeFaces.ComponentRegistry) {
        this.component = registry;
    }

    /**
     * Alias of {@link components | PrimeFaces.components}, both names point to the same map.
     * @deprecated Use {@link components | PrimeFaces.components} instead.
     */
    get widgets(): PrimeFaces.ComponentInstanceMap {
        return this.components;
    }

    set widgets(instances: PrimeFaces.ComponentInstanceMap) {
        this.components = instances;
    }

    /**
     * A list of component names (ref) that were once instantiated, but are now removed from the DOM, such as
     * due to the result of an AJAX update request.
     */
    detachedComponents: string[] = [];

    /**
     * @deprecated Use {@link detachedComponents} instead, both names point to the same list.
     */
    get detachedWidgets(): string[] {
        return this.detachedComponents;
    }

    set detachedWidgets(refs: string[]) {
        this.detachedComponents = refs;
    }

    /**
     * Some components need to compute their dimensions based on their parent element(s). This requires that such
     * components are not rendered until they have become visible. A component may not be visible, for example, when it
     * is inside a tab that is not shown when the page is rendered. PrimeFaces provides a global mechanism for
     * components to render once they are visible. This is done by keeping a list of components that need to be rendered,
     * and checking on every change (AJAX request, tab change etc.) whether any of those have become visible.
     * Components should extend `PrimeFaces.component.DeferredComponent` to make use of this functionality.
     *
     * This is the list of renders for components that are currently waiting to become visible.
     */
    deferredRenders: PrimeFaces.DeferredRender[]= [];

    /**
     * A map with language specific translations. This is a map between the language keys and another map with the i18n
     * keys mapped to the translation.
     */
    locales: PrimeFaces.Locales = {
        en_US: LocaleEnUs,
        en: LocaleEnUs,
    };

    /**
     * Custom logger for logging messages. Defaults to logging to the console
     * when not given.
     */
    logger: PrimeFaces.Logger | undefined;

    /**
     * Settings provided by the server. Uses defaults when the core instance is
     * initialized, should have been changed to the settings from the server
     * before the document is ready.
     */
    settings: PrimeFaces.PFSettings = {
        considerEmptyStringNull: false,
        contextPath: "/",
        cookiesSecure: false,
        locale: "en",
        validateEmptyFields: false,
        viewId: "",
    };

    /**
     * The object with functionality related to sending and receiving AJAX requests that are made by PrimeFaces. Each
     * request receives an XML response, which consists of one or multiple actions that are to be performed. This
     * includes creating new DOM elements, deleting or updating existing elements, or executing some JavaScript.
     */
    readonly ajax: Ajax = ajax;

    /**
     * The object with functionality related to handling the `script-src` directive of the HTTP `Content-Security-Policy`
     * (CSP) policy. This makes use of a nonce (number used once). The server must generate a unique nonce value each
     * time it transmits a policy. 
     */
    readonly csp: Csp = csp;

    /**
     * The object with functionality related to multiple window support in PrimeFaces applications.
     */
    readonly clientwindow: ClientWindow = clientwindow;

    /**
     * The object with functionality related to the browser environment, such as information about the current browser.
     */
    readonly env: Environment = env;

    /**
     * The object with the effects for animating elements, such as `fade`, `slide` or `pulsate`.
     * @since 17.0.0
     */
    readonly effects: Effects = effects;

    /**
     * The object with the interactions for drag and drop, sorting and resizing, such as `draggable` or `sortable`.
     * @since 17.0.0
     */
    readonly interactions: Interactions = interactions;

    /**
     * The object providing the entry point for functions related to search expressions. 
     */
    readonly expressions: Expressions = expressions;

    /**
     * The object with functionality related to handling resources on the server, such as CSS and JavaScript files.
     */
    readonly resources: Resources = resources;

    /**
     * The object with various utility methods needed by PrimeFaces.
     */
    readonly utils: Utils = utils;

    /**
     * __PrimeFaces Client Side Validation Framework__
     * 
     * The object for enabling client side validation of form fields.
     */
    readonly validation: Validation = validation;

    private debounceTimer: number | undefined = undefined;

    private localeSettings: PrimeFaces.Locale | undefined;

    private scrollbarWidth: number | undefined;

    /**
     * Name of the POST parameter that indicates whether the request is an AJAX request.
     */
    readonly PARTIAL_REQUEST_PARAM: string = "jakarta.faces.partial.ajax";

    /**
     * Name of the POST parameter that contains the list of components to be updated.
     */
    readonly PARTIAL_UPDATE_PARAM: string = "jakarta.faces.partial.render";

    /**
     * Name of the POST parameter that contains the list of components to process.
     */
    readonly PARTIAL_PROCESS_PARAM: string = "jakarta.faces.partial.execute";

    /**
     * Name of the POST parameter that indicates which element or component triggered the AJAX request.
     */
    readonly PARTIAL_SOURCE_PARAM: string = "jakarta.faces.source";

    /**
     * Name of the POST parameter that contains the name of the current behavior event.
     */
    readonly BEHAVIOR_EVENT_PARAM: string = "jakarta.faces.behavior.event";

    /**
     * Name of the POST parameter that contains the name of the current partial behavior event.
     */
    readonly PARTIAL_EVENT_PARAM: string = "jakarta.faces.partial.event";

    /**
     * Name of the POST parameter that indicates whether forms should have their values reset.
     */
    readonly RESET_VALUES_PARAM: string = "jakarta.faces.partial.resetValues";

    /**
     * Name of the POST parameter that indicates whether `<p:autoUpdate>` tags should be ignored.
     */
    readonly IGNORE_AUTO_UPDATE_PARAM: string = "primefaces.ignoreautoupdate";

    /**
     * Name of the POST parameter that indicates whether children should be skipped.
     */
    readonly SKIP_CHILDREN_PARAM: string = "primefaces.skipchildren";

    /**
     * Name of the POST parameter that contains the current view state.
     */
    readonly VIEW_STATE: string = "jakarta.faces.ViewState";

    /**
     * Name of the POST parameter with the current client window.
     */
    readonly CLIENT_WINDOW: string = "jakarta.faces.ClientWindow";

    /**
     * Name of the POST parameter that contains the view root.
     */
    readonly VIEW_ROOT: string = "jakarta.faces.ViewRoot";

    /**
     * Name of the POST parameter with the current client ID
     */
    readonly CLIENT_ID_DATA: string = "primefaces.clientid";

    /**
     * Name of the faces resource servlet, eg. `jakarta.faces.resource`.
     */
    readonly RESOURCE_IDENTIFIER: string = 'jakarta.faces.resource';

    /**
     * The current version of PrimeFaces.
     */
    readonly VERSION: string = '${project.version}';


    /**
     * A shortcut for {@link AjaxRequest.handle | PrimeFaces.ajax.Request.handle(cfg, ext)}, with shorter option names. Sends an AJAX request to
     * the server and processes the response. You can use this method if you need more fine-grained control over which
     * components you want to update or process, or if you need to change some other AJAX options.
     * @param cfg Configuration for the AJAX request, with shorthand
     * options. The individual options are documented in {@link PrimeFaces.ajax.Configuration}.
     * @param ext Optional extender with additional options that
     * overwrite the options given in `cfg`.
     * @return A promise that resolves once the AJAX requests is done. Use this
     * to run custom JavaScript logic. When the AJAX request succeeds, the promise is fulfilled. Otherwise, when the
     * AJAX request fails, the promise is rejected. If the promise is rejected, the rejection handler receives an object
     * of type {@link PrimeFaces.ajax.FailedRequestData}.
     */
    ab(
        cfg: PrimeFaces.ajax.ShorthandConfiguration,
        ext?: PrimeFaces.ajax.ConfigurationExtender
    ): PromiseLike<PrimeFaces.ajax.ResponseData> {
        for (var option in cfg) {
            if (!cfg.hasOwnProperty(option)) {
                continue;
            }
    
            // just pass though if no mapping is available
            // @ts-expect-error
            if (ajax.CFG_SHORTCUTS[option]) {
                // @ts-expect-error
                cfg[ajax.CFG_SHORTCUTS[option]] = cfg[option];
                // @ts-expect-error
                delete cfg[option];
            }
        }
    
        return ajax.Request.handle(cfg, ext);
    }

    /**
     * Shortcut for is this CMD on MacOs or CTRL key on other OSes. 
     * @deprecated Use {@link Utils.isMetaKey | PrimeFaces.utils.isMetaKey}
     * @param e The key event that occurred.
     * @return `true` if the key is a meta key, `false` or `undefined` otherwise.
     */
    metaKey(e: JQuery.TriggeredEvent): boolean | undefined {
        return utils.isMetaKey(e);
    }

    /**
     * A shortcut for `PrimeFaces.validation.validate` used by server-side renderers.
     * If the `ajax` attribute is set to `true` (the default is `false`), all inputs configured by the `process` attribute are validated
     * and all messages for the inputs configured by the `update` attribute are rendered.
     * Otherwise, if the `ajax` attribute is set to the `false`, all inputs of the parent form, of the `source` attribute, are processed and updated.
     * @param cfg An configuration.
     * @return `true` if the request would not result in validation errors, or `false` otherwise.
     */
    vb(cfg: PrimeFaces.validation.ShorthandConfiguration): boolean {
        const config = toArticulateValidationConfiguration(cfg);

        const highlight = config.highlight || true;
        const focus = config.focus || true;
        const renderMessages = config.renderMessages || true;
        const validateInvisibleElements = config.validateInvisibleElements || false;
        const logUnrenderedMessages = config.logUnrenderedMessages || renderMessages;

        const $source = utils.toJQuery(config.source);

        const process = validation.Utils.resolveProcess(config, $source);
        const update = validation.Utils.resolveUpdate(config, $source);

        const result = validation.validate($source, process, update, highlight, focus, renderMessages, validateInvisibleElements, logUnrenderedMessages);
        return result.valid;
    }

    /**
     * A shortcut for `PrimeFaces.validation.validateInstant`. This is used by `p:clientValidator`.
     * @param element The ID of an element to validate, or the element itself.
     * @param highlight If the invalid element should be highlighted.
     * @param renderMessages If messages should be rendered.
     * @returns `true` if the element is valid, or `false` otherwise.
     */
    vi(element: string | HTMLElement | JQuery, highlight: boolean, renderMessages: boolean): boolean {
        return validation.validateInstant(element, highlight, renderMessages);
    }
    
    /**
     * Creates an ID to a CSS ID selector that matches elements with that ID. For example:
     * ```
     * PrimeFaces.escapeClientId("form:input"); // => "#form\\:input"
     * PrimeFaces.escapeClientId("form#input"); // => "#form#input"
     * PrimeFaces.escapeClientId("_5e08119c-7a6e-4fad-8061-51208ade4c4f|2"); // => "#_5e08119c-7a6e-4fad-8061-51208ade4c4f\\|2"
     * ```
     *
     * __Please note that this method does not escape all characters that need to be escaped and will not work with arbitrary IDs__
     * @param id ID to convert.
     * @return A CSS ID selector for the given ID.
     */
    escapeClientId(id: string): string {
        // If the id already starts with '#', remove it to avoid double-escaping, but keep escaping all chars.
        const rawId = id.startsWith("#") ? id.substring(1) : id;
        // Escape ':' and '|' for jQuery usage.
        return "#" + rawId.replace(/([:|])/g, "\\$1");
    }

    /**
     * Registers a listener that will be called as soon as the given element was loaded completely. Please note the
     * listener may be called synchronously (immediately) or asynchronously, depending on whether the element is
     * already loaded.
     * @param element Element to wait for
     * @param listener Listener to call once the element is loaded
     */
    onElementLoad(element: JQuery, listener: () => void): void {
        if (element.prop('complete')) {
            listener();
        }
        else {
            element.on('load', listener);
        }
    }

    /**
     * Finds a registered validator by its ID, if such a validator exists.
     * @param id ID of the validator.
     * @returns The validator with the given ID, or `undefined` if no such
     * validator exists.
     */
    getValidatorById(id: string): PrimeFaces.validation.Validator | undefined {
        return id !== "Highlighter" 
            ? this.validator[id as Exclude<keyof PrimeFaces.validation.ValidatorInstanceMap, "Highlighter">] 
            : undefined;
    }

    /**
     * Finds a component in the current page with the given ID.
     * @param id ID of the component to retrieve.
     * @return The component with the given ID, of `null` if no such component was
     * found.
     */
    getComponentById(id: string): BaseComponent | null {
        for (var ref in this.components) {
            var component = this.components[ref];
            if (component && component.id === id) {
                return component;
            }
        }

        return null;
    }

    /**
     * Finds all components in the current page that are of the given type.
     * @typeParam Component Type of the components of interest, e.g. `PrimeFaces.component.DataTable`.
     * @param type The type (constructor) of the components of interest, e.g. `PrimeFaces.component.DataTable`.
     * @return An array of components that are of the requested type. If no suitable components
     * are found on the current page, an empty array will be returned.
     */
    getComponentsByType<Component extends PrimeFaces.AnyNewable>(type: Component): InstanceType<Component>[] {
        return $.map(this.components, (component) => {
            return component instanceof type ? component as InstanceType<Component> : null;
        });
    }

    /**
     * Finds all components in the current page that are of the given type.
     * @typeParam TypeName Type of the components of interest, e.g. `DataTable`.
     * @param type The type (name) of the components of interest, e.g. `DataTable`.
     * @return An array of components that are of the requested type. If no suitable components
     * are found on the current page, an empty array will be returned.
     */
    getComponentsByTypeName<
        TypeName extends keyof PrimeFaces.ComponentRegistry,
    >(type: TypeName): InstanceType<PrimeFaces.ComponentRegistry[TypeName]>[] {
        const componentType = this.getComponentTypeByName(type);
        return componentType !== undefined ? this.getComponentsByType(componentType) : [];
    }

    /**
     * Finds the type of the component with the given name. Returns undefined when
     * no such component was loaded and registered yet.
     * @typeParam TypeName Type name of the component of interest, e.g. `DataTable`.
     * @param type The type name of the component of interest, e.g. `DataTable`.
     * @return The type of the component with the given name. If no suitable components
     * are found on the current page, returns undefined.
     */
    getComponentTypeByName<
        TypeName extends keyof PrimeFaces.ComponentRegistry,
    >(type: TypeName): PrimeFaces.ComponentRegistry[TypeName] | undefined {
        return this.component[type];
    }

    /**
     * Checks if the component class with the given name was loaded and registered,
     * and, if it was, the given component is an instance of that class.
     * 
     * If possible, simply check against `PrimeFaces.component.<name>` if you are
     * certain the component class was loaded already.
     * @param component A component to check.
     * @param typeName The name of a component class to check against, e.g. `DataTable`.
     * @returns If the component is an instance of the given component type. Returns false
     * when the component class was not yet loaded or registered (in which case you
     * could not possibly have an instance of it...)
     */
    isComponentOfTypeName(component: BaseComponent, typeName: string): boolean {
        const type = (this.component as unknown as Record<string, typeof BaseComponent<any>>)[typeName];
        return type !== undefined ? component instanceof type : false;
    }

    /**
     * @deprecated Use {@link getComponentById} instead.
     */
    getWidgetById(id: string): BaseComponent | null {
        return this.getComponentById(id);
    }

    /**
     * @deprecated Use {@link getComponentsByType} instead.
     */
    getWidgetsByType<Component extends PrimeFaces.AnyNewable>(type: Component): InstanceType<Component>[] {
        return this.getComponentsByType(type);
    }

    /**
     * @deprecated Use {@link getComponentsByTypeName} instead.
     */
    getWidgetsByTypeName<
        TypeName extends keyof PrimeFaces.ComponentRegistry,
    >(type: TypeName): InstanceType<PrimeFaces.ComponentRegistry[TypeName]>[] {
        return this.getComponentsByTypeName(type);
    }

    /**
     * @deprecated Use {@link getComponentTypeByName} instead.
     */
    getWidgetTypeByName<
        TypeName extends keyof PrimeFaces.ComponentRegistry,
    >(type: TypeName): PrimeFaces.ComponentRegistry[TypeName] | undefined {
        return this.getComponentTypeByName(type);
    }

    /**
     * @deprecated Use {@link isComponentOfTypeName} instead.
     */
    isWidgetOfTypeName(component: BaseComponent, typeName: string): boolean {
        return this.isComponentOfTypeName(component, typeName);
    }

    /**
     * Resolves the given target as a JQuery instance. The target may be one of the
     * following:
     * 
     * - ID of an element: returns the first element with that ID, or an empty
     *   JQuery instance otherwise.
     * - JQuery instance: returns that instance unchanged.
     * - HTML element: returns that element wrapped in a JQuery instance
     * - Component instance: Returns the main element ({@link BaseComponent.getJQ}) of
     *   the component. 
     *
     * @param target Either an ID, an HTML element or jQuery instance, or a PrimeFaces
     * component.
     * @return The resolved JQuery instance.
     */
    resolveAs$(target: string | HTMLElement | JQuery | BaseComponent): JQuery {
        if (target instanceof BaseComponent) {
            return target.getJQ();
        }
        else if (target instanceof $) {
            return target as JQuery;
        }
        else if (target instanceof HTMLElement) {
            return $(target);
        }
        else if (typeof target === 'string') {
            const element = document.getElementById(target);
            return element !== null ? $(element) : $();
        }

        throw new Error("Unsupported type: " + (typeof target));
    }

    /**
     * Resolves the given target element reference to an element ID. Returns an empty
     * string if the target does not exist or when it does not have an ID. The target
     * may be one of the following:
     * 
     * - ID of an element: uses the first element with that ID
     * - jQuery instance: uses the first element of the jQuery instance
     * - HTML element: uses that element
     * - Component instance: uses the base element ({@link BaseComponent.getJQ}) of the component
     *
     * @param target Either an ID, an HTML element, a jQuery instance, or a
     * PrimeFaces component.
     * @return The ID of the target.
     */
    resolveAsId(target: string | HTMLElement | JQuery | BaseComponent): string {
        if (target instanceof BaseComponent) {
            var componentJq = target.getJQ();
            return componentJq.data(this.CLIENT_ID_DATA) || componentJq.attr('id');
        }
        else if (target instanceof $) {
            const $target = target as JQuery;
            return $target.data(this.CLIENT_ID_DATA)||$target.attr('id');
        }
        else if (target instanceof HTMLElement) {
            return target.id;
        }
        else if (typeof target === 'string') {
            return target;
        }

        throw new Error("Unsupported type: " + (typeof target));
    }

    /**
     * Gets the form by id or the closest form if the id is not a form itself.
     * In AJAX we also have a fallback for the first form in DOM, this should not be used here.
     *
     * @param id ID of the component to get the closest form or if its a form itself
     * @return The form if found, or an empty JQuery instance otherwise.
     */
    getClosestForm(id: string): JQuery {
        var form = $(this.escapeClientId(id));
        if (!form.is('form')) {
            form = form.closest('form');
        }
        if (form.length === 0) {
            this.error('Form element could not be found for id: ' + id);
        }
        return form;
    }

    /**
     * Adds hidden input elements to the given form. For each key-value pair, a new hidden input element is created
     * with the given value and the key used as the name.
     * @param parent The ID of a FORM element.
     * @param params An object with key-value pairs.
     * @return This object for chaining.
     */
    addSubmitParam(parent: string, params: Record<string, string>): this {
        var form = this.getClosestForm(parent);

        for(var key in params) {
            form.append("<input type=\"hidden\" name=\"" + this.escapeHTML(key) + "\" value=\"" + this.escapeHTML(params[key] ?? "") + "\" class=\"p-submit-param\"></input>");
        }

        return this;
    }

    /**
     * Submits the given form, and clears all `p-submit-param`s after that to prevent dom caching issues.
     *
     * If a target is given, it is set on the form temporarily before it is submitted. Afterwards, the original
     * target attribute of the form is restored.
     * @param formId ID of the FORM element.
     * @param target The target attribute to use on the form during the submit process.
     */
    submit(formId: string, target?: string): void {
        var form = this.getClosestForm(formId);
        var prevTarget;

        if (target) {
            prevTarget = form.attr('target');
            form.attr('target', target);
        }

        form.trigger('submit');
        form.children('input.p-submit-param').remove();

        if (target) {
            if (prevTarget !== undefined) {
                form.attr('target', prevTarget);
            } else {
                form.removeAttr('target');
            }
        }
    }

    /**
     * Aborts all pending AJAX requests. This includes both requests that were already sent but did not receive a
     * response yet, as well as requests that are waiting in the queue and have not been sent yet.
     */
    abortXHRs(): void {
        ajax.Queue.abortAll();
    }

    /**
     * Attaches the given behaviors to the element. For each behavior, an event listener is registered on the
     * element. Then, when the event is triggered, the behavior callback is invoked.
     * @param element The element for which to attach the behaviors.
     * @param behaviors An object with an event name
     * as the key and event handlers for that event as the value. Each event handler is called with the given
     * element as the this context and the event that occurred as the first argument.
     */
    attachBehaviors(element: JQuery, behaviors: Record<string, (this: JQuery, event: JQuery.TriggeredEvent) => void>): void {
        $.each(behaviors, (event, fn) => {
            element.on(event, (e) => {
                fn.call(element, e);
            });
        });
    }

    /**
     * Fetches the value of a cookie by its name
     * @param name Name of a cookie
     * @return The value of the given cookie, or `undefined` if no such cookie exists
     */
    getCookie(name: string): string | undefined {
        return Cookies.get(name);
    }

    /**
     * Sets the value of a specified cookie with additional security configurations.
     * If the page is served over HTTPS and cookies are configured to be secure in the settings,
     * the secure flag will be set. The SameSite attribute is set based on the settings or defaults to 'Lax'.
     * @param name The name of the cookie.
     * @param value The value to set for the cookie.
     * @param cfg Configuration for this cookie: when it expires, its
     * paths and domain and whether it is secure cookie.
     */
    setCookie(name: string, value: string | null, cfg: Partial<Cookies.CookieAttributes>): void {
        cfg.secure = location.protocol === 'https:' && this.settings.cookiesSecure;
        cfg.sameSite = this.settings.cookiesSameSite || "Lax";
        // "None" is only allowed when Secure attribute so default to Lax if unsecure
        if (!cfg.secure && cfg.sameSite === "None") {
            cfg.sameSite = "Lax"
        }
        Cookies.set(name, value ?? "", cfg);
    }

    /**
     * Deletes the given cookie.
     * @param name Name of the cookie to delete
     * @param cfg The cookie configuration used to set the cookie.
     */
    deleteCookie(name: string, cfg?: Partial<Cookies.CookieAttributes>): void {
        Cookies.remove(name, cfg);
    }

    /**
     * Checks whether cookies are enabled in the current browser.
     * @return `true` if cookies are enabled and can be used, `false` otherwise.
     */
    cookiesEnabled(): boolean {
        if (navigator.cookieEnabled) {
            return true;
        } else {
            document.cookie = "testcookie";
            return document.cookie.includes("testcookie");
        }
    }

    /**
     * Generates a unique key for using in HTML5 local storage by combining the context, view, id, and key.
     * @param id ID of the component
     * @param key a unique key name such as the component name
     * @param global if global then do not include the view id
     * @return the generated key comprising of context + view + id + key
     */
    createStorageKey(id: string, key: string, global: boolean | undefined): string {
        var sk = this.settings.contextPath.replace(/\//g, '-')
                + (global ? '' : this.settings.viewId.replace(/\//g, '-'))
                + id + '-'
                + key;
        return sk.toLowerCase();
    }

    /**
     * Updates the class of the given INPUT element to indicate whether the element contains data or not. Used for
     * example in floating labels.
     * @param input The text input to modify
     * @param parent The parent element of the input.
     */
    updateFilledState(input: JQuery, parent: JQuery): void {
        var value = input.val();

        if (typeof(value) === 'undefined') {
            return;
        }

        // normal inputs just check for a value
        var isFilled = typeof value === "number" ? false : value.length > 0;

        // #11974: Autocomplete multiple mode must be handled differently
        if(parent.hasClass('p-autocomplete-multiple')) {
            isFilled = parent.find('li.p-autocomplete-token').length > 0;
        }

        if (isFilled) {
            input.addClass('p-state-filled');

            if(parent.is("div, span:not('.p-float-label')")) {
                parent.addClass('p-inputwrapper-filled');
            }
        } else {
            input.removeClass('p-state-filled');
            parent.removeClass('p-inputwrapper-filled');
        }
    }

    /**
     * INPUT elements may have different states, such as `hovering` or `focused`. For each state, there is a
     * corresponding style class that is added to the input when it is in that state, such as `p-state-hover` or
     * `p-state-focus`. These classes are used by CSS rules for styling. This method sets up an input element so
     * that the classes are added correctly (by adding event listeners).
     * @param input INPUT element to skin
     * @return this for chaining
     */
    skinInput(input: JQuery): this {
        let parent = input.parent();

        // #11974: Autocomplete multiple mode must be handled differently
        if(parent.hasClass('p-autocomplete-input-token')) {
            parent = parent.parent().parent();
        }

        const updateFilledStateOnBlur = () => {
            if(parent.hasClass('p-inputwrapper-focus')) {
                parent.removeClass('p-inputwrapper-focus');
            }
            this.updateFilledState(input, parent);
        };

        this.updateFilledState(input, parent);

        input.on("mouseenter", function() {
            $(this).addClass('p-state-hover');
        }).on("mouseleave", function() {
            $(this).removeClass('p-state-hover');
        }).on("focus", function() {
            $(this).addClass('p-state-focus');

            if(parent.is("div, span:not('.p-float-label')")) {
                parent.addClass('p-inputwrapper-focus');
            }
        }).on("blur animationstart", function() {
            //animationstart is to fix autofill issue https://github.com/primefaces/primefaces/issues/12444
            $(this).removeClass('p-state-focus');

            // if the input is a datepicker or a number input, wait a bit before updating the filled state
            if(input.hasClass('hasDatepicker') || input.attr('inputmode') === 'numeric') {
                setTimeout(function() {
                    updateFilledStateOnBlur();
                }, 150);
            }
            else {
                updateFilledStateOnBlur();
            }
        });

        if(input.is('textarea')) {
            input.attr('aria-multiline', "true");
        }
        
        // ARIA for filter type inputs
        if (input.is('[class*="-filter"]')) {
            var ariaLabel = input.attr('aria-label');
            if (!ariaLabel) {
                input.attr('aria-label', this.getLocaleLabel('filter') ?? "");
            }
        }

        return this;
    }

    /**
     * BUTTON elements may have different states, such as `hovering` or `focused`. For each state, there is a
     * corresponding style class that is added to the button when it is in that state, such as `p-state-hover` or
     * `p-state-focus`. These classes are used by CSS rules for styling. This method sets up a button element so
     * that the classes are added correctly (by adding event listeners).
     * @param button BUTTON element to skin
     * @return this for chaining
     */
    skinButton(button: JQuery): this {
        button.on("mouseover", function(){
            var el = $(this);
            if(!button.prop('disabled')) {
                el.addClass('p-state-hover');
            }
        }).on("mouseout", function() {
            $(this).removeClass('p-state-active p-state-hover');
        }).on("mousedown", function() {
            var el = $(this);
            if(!button.prop('disabled')) {
                el.addClass('p-state-active').removeClass('p-state-hover');
            }
        }).on("mouseup", function() {
            $(this).removeClass('p-state-active').addClass('p-state-hover');
        }).on("focus", function() {
            $(this).addClass('p-state-focus');
        }).on("blur", function() {
            $(this).removeClass('p-state-focus p-state-active');
        }).on("keydown", function(e) {
            if(e.code === 'Space' || e.key === 'Enter') {
                $(this).addClass('p-state-active');
            }
        }).on("keyup", function() {
            $(this).removeClass('p-state-active');
        });

        return this;
    }

    /**
     * There are many Close buttons in PF that should get aria-label="close" and role="button".
     * @param element BUTTON or LINK element
     * @return this for chaining
     */
    skinCloseAction(element: JQuery): JQuery {
        if (!element || element.length === 0) return element;
        element.attr('aria-label', this.getAriaLabel('close'));
        element.attr('role', 'button');
        return element;
    }

    /**
     * Applies the inline AJAX status (p-state-loading) to the given component / button.
     * 
     * If the component defines a {@link BaseComponent.disable disable} method, it will
     * be disabled during the AJAX call, if the
     * {@link BaseComponentCfg.disableOnAjax disableOnAjax} property of its
     * configuration is set to `true`.
     * 
     * It it also defines an {@link BaseComponent.enable enable} method, the component
     * will be enabled again once the request finishes.
     *
     * @typeParam Cfg Type of the component configuration.
     * @typeParam Component Type of the component
     * @param component The component.
     * @param button The button DOM element.
     * @param isXhrSource Callback that checks if the component is the source of the current AJAX request.
     */
    bindButtonInlineAjaxStatus<
        Cfg extends BaseComponentCfg,
        Component extends BaseComponent<Cfg>
    >(
        component: Component,
        button: JQuery,
        isXhrSource?: (component: Component, settings: JQuery.AjaxSettings) => boolean
    ): void {
        isXhrSource ??= (component, settings) => ajax.Utils.isXhrSource(component, settings);

        const $this = this;
        component.ajaxCount = 0;
        const namespace = '.' + component.id;
        $(document).off('pfAjaxSend' + namespace + ' pfAjaxComplete' + namespace).on('pfAjaxSend' + namespace, function(_, __, settings) {
            if (isXhrSource.call(this, component, settings)) {
                component.ajaxCount++;
                if (component.ajaxCount > 1) {
                    return;
                }

                button.addClass('p-state-loading');
                component.ajaxStart = Date.now();

                if (component.cfg.disableOnAjax !== false) {
                    component.disable?.();
                }

                const loadIcon = $('<span class="p-icon p-icon-loading p-button-loading-icon p-c"></span>');
                const uiIcon = button.find('.p-button-icon-left, .p-button-icon-right');
                if (uiIcon.length) {
                    var prefix = 'p-button-icon-';
                    loadIcon.addClass(prefix + (uiIcon.attr('class')?.includes(prefix + 'left') ? 'left' : 'right'));
                }
                button.prepend(loadIcon);
            }
        }).on('pfAjaxComplete' + namespace, function(e, xhr, settings, args) {
            if (isXhrSource.call(this, component, settings)) {
                component.ajaxCount--;
                if (component.ajaxCount > 0 || args?.redirect) {
                    return;
                }

                $this.queueTask(
                    () => $this.buttonEndAjaxDisabled(component, button),
                    Math.max(ajax.minLoadAnimation + (component.ajaxStart ?? 0) - Date.now(), 0)
                );
                component.ajaxStart = null;
            }
        });
        component.addDestroyListener(function() {
            $(document).off(namespace);
        });
    }

    /**
     * Ends the AJAX disabled state. If the component defines an
     * {@link BaseComponent.enable enable} method, it will be enabled at the end
     * of the AJAX request, if the
     * {@link BaseComponentCfg.disableOnAjax disableOnAjax} property of its
     * configuration is set to `true`.
     *
     * @typeParam Cfg Type of the component configuration.
     * @typeParam Component Type of the component.
     * @param component the component.
     * @param button The button DOM element.
     */
    buttonEndAjaxDisabled<
        Cfg extends BaseComponentCfg,
        Component extends BaseComponent<Cfg>
    >(component: Component, button: JQuery): void {
        button.removeClass('p-state-loading');

        if (typeof component.enable === 'function'
            && component.cfg.disableOnAjax !== false
            && !component.cfg.disabledAttr) {
            component.enable();
        }

        button.find('.p-button-loading-icon').remove();
    }

    /**
     * SELECT elements may have different states, such as `hovering` or `focused`. For each state, there is a
     * corresponding style class that is added to the select when it is in that state, such as `p-state-hover` or
     * `p-state-focus`. These classes are used by CSS rules for styling. This method sets up a select element so
     * that the classes are added correctly (by adding event listeners).
     * @param select SELECT element to skin
     * @return this for chaining
     */
    skinSelect(select: JQuery): this {
        select.on("mouseover", function() {
            var el = $(this);
            if(!el.hasClass('p-state-focus'))
                el.addClass('p-state-hover');
        }).on("mouseout", function() {
            $(this).removeClass('p-state-hover');
        }).on("focus", function() {
            $(this).addClass('p-state-focus').removeClass('p-state-hover');
        }).on("blur", function() {
            $(this).removeClass('p-state-focus p-state-hover');
        });

        return this;
    }

    /**
     * Logs the given message at the `info` level.
     * @param log Message or error to log
     */
    info(log: unknown): void {
        if(this.logger) {
            this.logger.info(log);
        }
        if (this.isDevelopmentProjectStage() && window.console) {
            console.info(log);
        }
    }

    /**
     * Logs the given message at the `debug` level.
     * @param log Message or error to log
     */
    debug(log: unknown): void {
        if(this.logger) {
            this.logger.debug(log);
        }
        if (this.isDevelopmentProjectStage() && window.console) {
            console.debug(log);
        }
    }

    /**
     * Logs the given message at the `warn` level.
     * @param log Message or error to log
     */
    warn(log: unknown): void {
        if(this.logger) {
            this.logger.warn(log);
        }

        if (this.isDevelopmentProjectStage() && window.console) {
            console.warn(log);
        }
    }

    /**
     * Logs the given message at the `error` level.
     * @param log Message or error to log
     */
    error(log: unknown): void {
        if(this.logger) {
            this.logger.error(log);
        }

        if (this.isDevelopmentProjectStage() && window.console) {
            console.error(log);
        }
    }

    /**
     * Checks whether the current application is running in a development environment or a production environment.
     * @return `true` if this is a development environment, `false` otherwise.
     */
    isDevelopmentProjectStage(): boolean {
        return this.settings.projectStage === 'Development';
    }

    /**
     * Checks whether the current application is running in a production environment.
     * @return `true` if this is a production environment, `false` otherwise.
     */
    isProductionProjectStage(): boolean {
        return this.settings.projectStage === 'Production';
    }

    /**
     * Handles the error case when a component was requested that is not available. Currently just logs an error
     * message.
     * @param ref Name of a component (ref)
     */
    componentNotAvailable(ref: string): void {
        this.error("Component for ref '" + ref + "' not available!");
    }

    /**
     * @deprecated Use {@link componentNotAvailable} instead.
     */
    widgetNotAvailable(ref: string): void {
        this.componentNotAvailable(ref);
    }

    /**
     * Gets the currently loaded PrimeFaces theme CSS link.
     * @return The full URL to the theme CSS
     */
    getThemeLink(): JQuery {
        var themeLink = $('link[href*="' + this.RESOURCE_IDENTIFIER + '/theme.css"]');
        // portlet
        if (themeLink.length === 0) {
            themeLink = $('link[href*="' + this.RESOURCE_IDENTIFIER + '=theme.css"]');
        }
        return themeLink;
    }

    /**
     * Gets the currently loaded PrimeFaces theme.
     * @return The current theme, such as `aura` or `lara`. Empty string when no theme is loaded.
     */
    getTheme(): string {
        return env.getTheme();
    }

    /**
     * Changes the current theme to the given theme (by exchanging CSS files). Requires that the theme was
     * installed and is available.
     * @param newTheme The new theme, e.g. `aura`, `lara`, `nora`, `material`, `metal` or `glass`.
     */
    changeTheme(newTheme: string): void {
        if(newTheme && newTheme !== '') {
            const themeLink = this.getThemeLink();

            const themeURL = themeLink.attr('href') ?? "";
            const plainURL = themeURL.split('&')[0] ?? "";
            const oldTheme = plainURL.split('ln=')[1] ?? "";
            const newThemeURL = themeURL.replace(oldTheme, 'primefaces-' + newTheme);

            themeLink.attr('href', newThemeURL);
        }
    }

    /**
     * Creates a regexp that matches the given text literal, and HTML-escapes that result.
     * @param text The literal text to escape.
     * @return A regexp that matches the given text, escaped to be used as a text-literal within an HTML
     * document.
     */
    escapeRegExp(text: string): string {
        return this.escapeHTML(text.replace(/([.?*+^$[\]\\(){}|-])/g, "\\$1"));
    }

    /**
     * Escapes the given value to be used as the content of an HTML element or attribute.
     * @param value A string to be escaped
     * @param preventDoubleEscaping if true will not include ampersand to prevent double escaping
     * @return The given value, escaped to be used as a text-literal within an HTML document.
     */
    escapeHTML(value: string, preventDoubleEscaping?: boolean | undefined): string {
        var regex = preventDoubleEscaping ? /[<>"'`=/]/g : /[&<>"'`=/]/g;
        return String(value).replace(regex, (s) => {
            return this.entityMap[s] ?? "";
        });
    }

    /**
     * Clears the text selected by the user on the current page.
     */
    clearSelection(): void {
        if(window.getSelection) {
            if(window.getSelection()?.empty) {
                window.getSelection()?.empty();
            } else if(window.getSelection()?.removeAllRanges && (window.getSelection()?.rangeCount ?? 0) > 0 && (window.getSelection()?.getRangeAt(0).getClientRects().length ?? 0) > 0) {
                window.getSelection()?.removeAllRanges();
            }
        }
    }

    /**
     * A shortcut for {@link createComponent}.
     * @typeParam ComponentName Name of the component class, as registered in {@link PrimeFaces.ComponentRegistry}
     * @param componentName Name of the component class, as registered in {@link component | PrimeFaces.component}
     * @param ref Name of the component (ref)
     * @param cfg Configuration for the component
     */
    cw<ComponentName extends keyof PrimeFaces.ComponentRegistry>(
        componentName: ComponentName,
        ref: string,
        cfg: PrimeFaces.component.PartialCreateComponentCfg<PrimeFaces.ComponentCfg<ComponentName>>
    ): void {
        this.createComponent(componentName, ref, cfg);
    }

    /**
     * Gets the URL for a Faces resource.
     * @deprecated Use {@link getFacesResource} instead.
     * @param name Name of the resource
     * @param library Library of the resource
     * @param version Version of the resource
     * @return The URL for accessing the given resource.
     */
    getFacesResource(name: string, library: string, version: string): string {
        return resources.getFacesResource(name, library, version);
    }

    /**
     * Creates a new component of the given type and with the given configuration. Registers that component in the components
     * registry {@link components}. If this method is called in response to an AJAX request and the component
     * exists already, it is refreshed.
     * @typeParam ComponentName Name of the component class, as registered in {@link PrimeFaces.ComponentRegistry}
     * @param componentName Name of the component class, as registered in {@link component | PrimeFaces.component}
     * @param ref Name of the component (ref)
     * @param partialCfg Configuration for the component, without the `ref` property.
     */
    createComponent<ComponentName extends keyof PrimeFaces.ComponentRegistry>(
        componentName: ComponentName,
        ref: string,
        partialCfg: PrimeFaces.component.PartialCreateComponentCfg<PrimeFaces.ComponentCfg<ComponentName>>
    ): void {
        const cfg = Object.assign(partialCfg, { ref, widgetVar: ref });

        const componentType = this.component[componentName] as PrimeFaces.Newable<[], InstanceType<PrimeFaces.ComponentRegistry[ComponentName]>> | undefined;
        if(componentType) {
            const component = this.components[ref];
            // true on an ajax update of an existing component, false on page init
            const refresh = !!component && component.constructor === this.component[componentName];

            // called on page init and on ajax update, so changes to the cfg (e.g. labels) are not lost on an update (#15525)
            if (cfg.preConstruct) {
                if (!cfg.labels) {
                    cfg.labels = { aria: {} };
                }
                if (!cfg.labels.aria) {
                    cfg.labels.aria = {};
                }
                cfg.preConstruct.call(null, cfg, refresh);
            }

            let target: BaseComponent;
            //ajax update
            if (refresh && component) {
                target = component;
                target.refresh(cfg);
            }
            //page init
            else {
                const newComponent = new componentType();
                newComponent.init(cfg);
                this.components[ref] = newComponent;
                target = newComponent;
            }

            if (cfg.postConstruct) {
                cfg.postConstruct.call(target, target, target, refresh);
            }
            if (refresh && cfg.postRefresh) {
                cfg.postRefresh.call(target, target, target);
            }
        }
        // component script not loaded
        else {
            // should be loaded by our dynamic resource handling, log a error
            this.error("Component class '" + componentName + "' not found!");
        }
    }

    /**
     * @deprecated Use {@link createComponent} instead.
     */
    createWidget<ComponentName extends keyof PrimeFaces.ComponentRegistry>(
        componentName: ComponentName,
        ref: string,
        partialCfg: PrimeFaces.component.PartialCreateComponentCfg<PrimeFaces.ComponentCfg<ComponentName>>
    ): void {
        this.createComponent(componentName, ref, partialCfg);
    }
    
    /**
     * Checks whether an items is contained in the given array. The items is compared against the array entries
     * via the `===` operator.
     * @deprecated Use {@link Array.includes}.
     * @param arr An array with items
     * @param item An item to check
     * @return `true` if the given item is in the given array, `false` otherwise.
     */
    inArray(arr: unknown[], item: unknown): boolean {
        return arr.includes(item);
    }

    /**
     * Checks whether a value is of type `number` and is neither `Infinity` nor `NaN`.
     * @param value A value to check
     * @return `true` if the given value is a finite number (neither `NaN` nor +/- `Infinity`),
     * `false` otherwise.
     */
    isNumber(value: unknown): boolean {
        return typeof value === 'number' && isFinite(value);
    }

    /**
     * Attempts to put focus an element:
     *
     * - When `id` is given, puts focus on the element with that `id`
     * - Otherwise, when `context` is given, puts focus on the first focusable element within that context
     * (container)
     * - Otherwise, puts focus on the first focusable element in the page.
     * @param id ID of an element to focus.
     * @param context The ID of a container with an element to focus
     */
    focus(id?: string | null, context?: string): void {
        var selector = ':not(:submit):not(:button):not([readonly]):input:visible:enabled[name]';
        
        // if looking in container like dialog also check for first link
        if (context) {
            var container = $(this.escapeClientId(context));
            if (container.hasClass('p-dialog')) {
                selector += ', a:first';
            }
        }

        setTimeout(() => {
            var focusFirstElement = (elements: JQuery) => {
                if (!elements || elements.length === 0) {
                    return;
                }
                
                // first element could be the dialog close button
                var firstElement = elements.eq(0);
                // loop over elements looking for an input
                var inputs = elements.filter(":input");
                if (inputs.length > 0) {
                    firstElement = inputs.eq(0);
                }
                
                this.focusElement(firstElement);
            };
        
            if(id) {
                var jq = $(this.escapeClientId(id));

                if(jq.is(selector)) {
                    jq.trigger('focus');
                }
                else {
                    focusFirstElement(jq.find(selector))
                }
            }
            else if(context) {
                    focusFirstElement($(this.escapeClientId(context)).find(selector))
            }
            else {
                focusFirstElement($(selector));
            }
        }, 50);

        // remember that a custom focus has been rendered
        // this avoids to retain the last focus after ajax update
        this.customFocus = true;
    }

    /**
     * Puts focus on the given element.
     * @param el Element to focus
     */
    focusElement(el: JQuery): void {
        if(el.is(':radio')) {
            // github issue: #2582
            if(el.hasClass('p-hidden-accessible')) {
                el.parent().trigger('focus');
            }
            else {
                var checkedRadio = $(':radio[name="' + CSS.escape(el.attr('name') ?? "") + '"]').filter(':checked');
                if(checkedRadio.length)
                    checkedRadio.trigger('focus');
                else
                    el.trigger('focus');
            }
        }
        else {
            el.trigger('focus');
        }
    }

    /**
     * As a `<p:fileDownload>` process is implemented as a norma, non-AJAX request, `<p:ajaxStatus>` will not work.
     * Still, PrimeFaces provides a feature to monitor file downloads via this client-side function. This is done
     * by sending a cookie with the HTTP response of the file download request. On the client-side, polling is used
     * to check when the cookie is set.
     *
     * The example below displays a modal dialog when a download begins and hides it when the download is complete:
     *
     * Client-side callbacks:
     *
     * ```javascript
     * function showStatus() {
     *   PF('statusDialog').show();
     * }
     * function hideStatus() {
     *   PF('statusDialog').hide();
     * }
     * ```
     *
     * Server-side XHTML view:
     *
     * ```xml
     * <p:commandButton value="Download" ajax="false" onclick="PrimeFaces.monitorDownload(showStatus, hideStatus)">
     *   <p:fileDownload value="#{fileDownloadController.file}"/>
     * </p:commandButton>
     * ```
     * @param start Callback that is invoked when the download starts.
     * @param complete Callback that is invoked when the download ends.
     * @param monitorKey Name of the cookie for monitoring the download. The cookie name defaults to
     * `primefaces.download` + the current viewId. When a monitor key is given, the name of the cookie will consist of a prefix and the
     * given monitor key.
     */
    monitorDownload(start: () => void, complete: () => void, monitorKey?: string): void {
        if(this.cookiesEnabled()) {
            if(start) {
                start();
            }

            var cookieName = 'primefaces.download' + this.settings.viewId.replace(/\//g, '_');
            cookieName = cookieName.substr(0, cookieName.lastIndexOf("."));
            if (monitorKey && monitorKey !== '') {
                cookieName += '_' + monitorKey;
            }

            var cookiePath = this.settings.contextPath;
            if (!cookiePath || cookiePath === '') {
                cookiePath = '/';
            }

            // Probably no reason to expose this to the global scope, just
            // use a static field or a let-binding variable in this module scope.
            window.downloadMonitor = setInterval(() => {
                var downloadComplete = this.getCookie(cookieName);

                if(downloadComplete === 'true') {
                    if(complete) {
                        complete();
                    }
                    clearInterval(window.downloadMonitor);
                    this.setCookie(cookieName, null, { path: cookiePath });
                }
            }, 1000);
        }
    }

    /**
     * Scrolls to a component with given client id or jQuery element. The scroll animation can be customized with a duration
     * and an optional offset from the top of the target element.
     * @param scrollTarget The ID of an element or jQuery element to scroll to
     * @param duration Duration of the scroll animation in milliseconds or a string like 'slow', 'fast'
     * @param topOffset Additional offset in pixels from the top of the target element
     * @example
     * ```js
     * // Scroll to element with ID 'myElement' over 1 second
     * PrimeFaces.scrollTo('myElement', 1000);
     * 
     * // Scroll to jQuery element with 50px offset from top
     * PrimeFaces.scrollTo($('#myElement'), 'slow', 50);
     * ```
     */
    scrollTo(scrollTarget: string | JQuery, duration: "fast" | "slow" | number = 400, topOffset: number = 0): void {
        var element = typeof scrollTarget === 'string' ? $(this.escapeClientId(scrollTarget)) : scrollTarget;
        var offset = element.offset() ?? { top: 0, left: 0 };
        var scrollBehavior = 'scroll-behavior';
        var target = $('html,body');
        var sbValue = target.css(scrollBehavior);
        target.css(scrollBehavior, 'auto');
        target.animate(
                { scrollTop: offset.top - topOffset, scrollLeft: offset.left },
                duration,
                'easeInCirc',
                function(){ target.css(scrollBehavior, sbValue) }
        );
    }


    /**
     * Aligns container scrollbar to keep item in container viewport, algorithm copied from the jQuery UI menu widget.
     * @param container The container with a scrollbar that contains the item.
     * @param item The item to scroll into view.
     */
    scrollInView(container: JQuery, item: JQuery): void {
        if(item === null || item.length === 0) {
            return;
        }

        const borderTop = parseFloat(container.css('borderTopWidth')) || 0;
        const paddingTop = parseFloat(container.css('paddingTop')) || 0;
        const offset = (item.offset()?.top ?? 0) - (container.offset()?.top ?? 0) - borderTop - paddingTop;
        const scroll = container.scrollTop() ?? 0;
        const elementHeight = container.height() ?? 0;
        const itemHeight = item.outerHeight(true) ?? 0;

        if(offset < 0) {
            container.scrollTop(scroll + offset);
        }
        else if((offset + itemHeight) > elementHeight) {
            container.scrollTop(scroll + offset - elementHeight + itemHeight);
        }
    }

    /**
     * Finds the width of the scrollbar that is used by the current browser, as scrollbar widths are different for
     * across different browsers.
     * @return The width of the scrollbars of the current browser.
     */
    calculateScrollbarWidth(): number {
        if(!this.scrollbarWidth) {
            var $div = $('<div></div>')
                .css({ width: '100px', height: '100px', overflow: 'auto', position: 'absolute', top: '-1000px', left: '-1000px' })
                .prependTo('body').append('<div></div>').find('div')
                .css({ width: '100%', height: '200px' });
            this.scrollbarWidth = 100 - ($div.width() ?? 0);
            $div.parent().remove();
        }

        return this.scrollbarWidth;
    }

    /**
     * A function that is used as the handler function for HTML event tags (`onclick`, `onkeyup` etc.). When a
     * component has got an `onclick` etc attribute, the JavaScript for that attribute is called by this method.
     * @param element Element on which the event occurred.
     * @param event Event that occurred.
     * @param functions A list of callback  functions. If any returns `false`, the
     * default action of the event is prevented.
     */
    bcn(element: HTMLElement, event: Event, functions: ((this: HTMLElement, event: Event) => boolean | undefined)[]): void {
        if(functions) {
            for(const fn of functions) {
                var retVal = fn.call(element, event);
                if(retVal === false) {
                    if(event.preventDefault) {
                        event.preventDefault();
                    }
                    else {
                        event.returnValue = false;
                    }

                    break;
                }
            }
        }
    }

    /**
     * A function that is used as the handler function for AJAX behaviors. When a component has got an AJAX
     * behavior, the JavaScript that implements behavior's client-side logic is called by this method.
     * @param ext Additional options to override the current
     * options.
     * @param event Event that occurred.
     * @param fns A list of callback functions. If any returns `false`, the other callbacks are not invoked.
     */
    bcnu(
        ext: Partial<PrimeFaces.ajax.ConfigurationExtender>, event: Event, 
        fns: ((this: this, ext: Partial<PrimeFaces.ajax.ConfigurationExtender>, event: Event) => boolean | undefined)[]
    ): void {
        if (fns) {
            for (const fn of fns) {
                if (fn.call(this, ext, event) === false) {
                    break;
                }
            }
        }
    }

    /**
     * Converts the provided string to searchable form.
     * 
     * @param string to normalize.
     * @param lowercase flag indicating whether the string should be lower cased.
     * @param normalize flag indicating whether the string should be normalized (accents to be removed
     * from characters).
     * @returns searchable string.
     */
    toSearchable(string: string, lowercase: boolean, normalize: boolean): string {
        if (!string) return '';
        var result = normalize ? string.normalize('NFD').replace(/[\u0300-\u036f]/g, '') : string;
        return lowercase ? result.toLowerCase() : result;
    }

    /**
     * Opens the dialog with the given configuration.
     * @param cfg Configuration of the dialog.
     */
    openDialog(cfg: PrimeFaces.hook.dialog.DialogConfiguration): void {
        for (const dialogHook of this.hooks.dialog ?? []) {
            const handled = dialogHook.openDialog(cfg);
            if (handled) {
                return;
            }
        }
    }

    /**
     * Close the dialog with the given configuration.
     * @param cfg Configuration of the dialog.
     */
    closeDialog(cfg: PrimeFaces.hook.dialog.DialogConfiguration): void {
        for (const dialogHook of this.hooks.dialog ?? []) {
            const handled = dialogHook.closeDialog(cfg);
            if (handled) {
                return;
            }
        }
    }

    /**
     * Shows the given message inside a dialog.
     * @param msg Message to show in a dialog.
     */
    showMessageInDialog(msg: PrimeFaces.hook.messageInDialog.DialogMessageData): void {
        for (const messageInDialogHook of this.hooks.messageInDialog ?? []) {
            const handled = messageInDialogHook.showMessage(msg);
            if (handled) {
                return;
            }
        }
    }

    /**
     * Displays dialog or popup according to the type of confirm component.
     * @param msg Message to show with the confirm dialog or popup.
     */
    confirm(msg: PrimeFaces.hook.confirm.ExtendedConfirmMessage): void {
        for (const confirmHook of this.hooks.confirm ?? []) {
            const handled = confirmHook.handleMessage(msg);
            if (handled) {
                return;
            }
        }
    }

    /**
     * Registers a hook with this PrimeFaces core instance. A hook
     * can extend the core in various ways to provide additional functionality.
     * 
     * Each hook allows multiple implementation to be registered. The semantics
     * depend on the hook, but usually implementations are invoked in the
     * order they were registered.
     * @typeParam HookName Type of the the hook name to register.
     * @param name Name of the hook to register.
     * @param hook Hook implementation to register.
     */
    registerHook<HookName extends keyof PrimeFaces.HookRegistry>(
        name: HookName,
        hook: PrimeFaces.HookRegistry[HookName],
    ): void {
        this.hooks[name] ??= new Set() as HookMap[HookName];
        this.hooks[name].add(hook);
    }

    /**
     * Unregisters a core hook from this PrimeFaces core instance, that was
     * previously registered via {@link registerHook}.
     * 
     * @typeParam HookName Type of the the hook name to register.
     * @param name Name of the hook to unregister.
     * @param hook Hook implementation to register.
     */
    unregisterHook<HookName extends keyof PrimeFaces.HookRegistry>(
        name: HookName,
        hook: PrimeFaces.HookRegistry[HookName],
    ): void {
        this.hooks[name]?.delete(hook);
    }

    /**
     * Removes all implementation for the given hook name that were registered via
     * {@link registerHook}.
     * @typeParam HookName Type of the the hook name to register.
     * @param name Name of the hook to unregister.
     */
    clearHook<HookName extends keyof PrimeFaces.HookRegistry>(name: HookName): void {
        this.hooks[name] = undefined;
    }

    /**
     * Gets all implementation for the given hook that were registered via
     * {@link registerHook}. The returned array is mutable, but mutations
     * will not have any effect. Use {@link registerHook} and
     * {@link unregisterHook} to modify the registered implementations.
     * @typeParam HookName Type of the the hook name to register.
     * @param name Name of the hook to unregister.
     */
    getHook<HookName extends keyof PrimeFaces.HookRegistry>(
        name: HookName,
    ): PrimeFaces.HookRegistry[HookName][] {
        return [...this.hooks[name] ?? []];
    }

    /**
     * Some components need to compute their dimensions based on their parent element(s). This requires that such
     * components are not rendered until they have become visible. A component may not be visible, for example, when it
     * is inside a tab that is not shown when the page is rendered. PrimeFaces provides a global mechanism for
     * components to render once they are visible. This is done by keeping a list of components that need to be rendered,
     * and checking on every change (AJAX request, tab change etc.) whether any of those have become visible.
     * Components should extend `PrimeFaces.component.DeferredComponent` to make use of this functionality.
     *
     * Adds a deferred render to the global list.  If this component has already been added only the last instance
     * will be added to the stack.
     *
     * @param componentId The ID of a deferred component.
     * @param containerId ID of the container that should be visible before the component can be rendered.
     * @param fn Callback that is invoked when the component _may_ possibly have become visible. Should
     * return `true` when the component was rendered, or `false` when the component still needs to be rendered later.
     */
    addDeferredRender(componentId: string | string[], containerId: string, fn: () => boolean | undefined | void): void {
        // remove existing
        this.deferredRenders = this.deferredRenders.filter(deferredRender => {
            return !(deferredRender.componentId === componentId && deferredRender.container === containerId);
        });

        // add new
        this.deferredRenders.push({ componentId, container: containerId, callback: fn });
    }

    /**
     * Some components need to compute their dimensions based on their parent element(s). This requires that such
     * components are not rendered until they have become visible. A component may not be visible, for example, when it
     * is inside a tab that is not shown when the page is rendered. PrimeFaces provides a global mechanism for
     * components to render once they are visible. This is done by keeping a list of components that need to be rendered,
     * and checking on every change (AJAX request, tab change etc.) whether any of those have become visible.
     * Components should extend `PrimeFaces.component.DeferredComponent` to make use of this functionality.
     *
     * Removes a deferred render from the global list.
     *
     * @param componentId The ID of a deferred component.
     */
    removeDeferredRenders(componentId: string | string[]): void {
        this.deferredRenders = this.deferredRenders.filter((deferredRender) => deferredRender.componentId !== componentId);
    }

    /**
     * Some components need to compute their dimensions based on their parent element(s). This requires that such
     * components are not rendered until they have become visible. A component may not be visible, for example, when it
     * is inside a tab that is not shown when the page is rendered. PrimeFaces provides a global mechanism for
     * components to render once they are visible. This is done by keeping a list of components that need to be rendered,
     * and checking on every change (AJAX request, tab change etc.) whether any of those have become visible.
     * Components should extend `PrimeFaces.component.DeferredComponent` to make use of this functionality.
     *
     * Invokes all deferred renders. This is usually called when an action was performed that _may_ have resulted
     * in a container now being visible. This includes actions such as an AJAX request request was made or a tab
     * change.
     *
     * @param containerId ID of the container that _may_ have become visible.
     */
    invokeDeferredRenders(containerId: string | string[]): void {
        var componentsToRemove = [];
        for (const deferredRender of this.deferredRenders) {

            if(deferredRender.container === containerId) {
                var rendered = deferredRender.callback.call(undefined);
                if(rendered) {
                    componentsToRemove.push(deferredRender.componentId);
                }
            }
        }

        for (const component of componentsToRemove) {
            this.removeDeferredRenders(component);
        }
    }

    /**
     * Finds the current locale with the i18n keys and the associated translations. Uses the current language key
     * as specified by {@link PrimeFaces.PFSettings.locale | PrimeFaces.settings.locale}. When no locale was found for
     * the given locale, falls back to the default English locale.
     * @param cfgLocale Optional configuration locale from the component
     * @return The current locale with the key-value pairs.
     */
    getLocaleSettings(cfgLocale?: string): PrimeFaces.Locale {
        let locale: PrimeFaces.Locale | undefined;

        if(cfgLocale) {
            // component locale must not be cached since it can change per component
            locale = this.locales[cfgLocale];
        } else {
            // global settings so return cached value if already loaded
            if(this.localeSettings) {
                return this.localeSettings;
            }
            locale = this.locales[this.settings.locale];
        }

        // try and strip specific language from nl_BE to just nl
        if (!locale) {
            var fullLocaleKey = cfgLocale || this.settings.locale;
            var splitLocaleKey = fullLocaleKey ? fullLocaleKey.split('_')[0] : null;
            if (splitLocaleKey) {
                locale = this.locales[splitLocaleKey];
            }
        }

        // if all else fails default to US English
        if(!locale) {
            locale = this.locales['en_US'];
        }

        // cache default global settings
        if(!cfgLocale) {
            this.localeSettings = locale;
        }

        return locale ?? LocaleEnUs;
    }

    /**
     * Retrieves a localized ARIA label based on the provided key. If the key is not found in the current locale,
     * it falls back to the US English locale. If the key is still not found, it uses a default value or a placeholder
     * indicating the missing key. This method also supports dynamic replacement of placeholders within the label
     * string using the `options` object.
     * 
     * @param key - The key to retrieve the ARIA label for.
     * @param defaultValue - The default value to use if the key is not found.
     * @param options - An object containing placeholder replacements in the format `{placeholderKey: replacementValue}`.
     * @returns string - The localized ARIA label, with placeholders replaced by their corresponding values from `options` if provided.
     */
    getAriaLabel(key: keyof PrimeFaces.LocaleAria, defaultValue?: string, options?: Record<string, string>): string {
        var ariaLocaleSettings = this.getLocaleSettings()['aria'] || {};
        var label = ariaLocaleSettings[key] || this.locales['en_US']?.['aria']?.[key] || defaultValue || "???" + key + "???";
        return replacePlaceholders(label, options);
    }

    /**
     * Attempt to look up the locale key by current locale and fall back to US English if not found.
     * @param {string} key The locale key
     * @return {string} The translation for the given key
     */
    getLocaleLabel<K extends keyof PrimeFaces.Locale>(key: K): PrimeFaces.Locale[K] {
        const locale = this.getLocaleSettings();
        return (locale&&locale[key]) ? locale[key] : this.locales['en_US']?.[key];
    }

    /**
     * Loop over all locales and set the label to the new value in all locales.
     * @param localeKey The locale key
     * @param localeValue The locale value
     */
    setGlobalLocaleValue(localeKey: string, localeValue: string): void {
        // Recursive function to iterate over nested objects
        const iterateLocale = (locale: Record<string, unknown>, lkey: string, lvalue: string) => {
            for (var key in locale) {
                if (typeof locale[key] === 'object') {
                    // If the value is an object, call the function recursively
                    iterateLocale(locale[key] as Record<string, unknown>, lkey, lvalue);
                } 
                // Otherwise, set the new value if found
                else if (key === lkey) {
                    locale[key] = lvalue;
                }
            }
        }

        // iterate over all locales and try and set the key in each locale
        for (var lang in this.locales) {
            const locale = this.locales[lang];
            if (typeof locale === 'object') {
                iterateLocale(locale, localeKey, localeValue)
            }
        }
    }

    /**
     * For jQuery 4.0, they deprecated `$.trim` in favor of `String.trim`. However,
     * that does not handle `null` and `undefined`; and jQuery did handle this case.
     * This function allows a drop in replacement.
     *
     * @deprecated Use {@link String.trim | string?.trim() ?? ""}. TypeScript checks
     * for null and undefined.
     * @param value The string to trim.
     * @return Trimmed value.
     */
    trim(value: string | String | undefined | null): string {
        if (!value) {
            return "";
        }

        if (typeof value === 'string' || value instanceof String) {
            return value.trim();
        }

        // return original value if it was not a string
        return value;
    }

    /**
     * Generate a RFC-4122 compliant UUID to be used as a unique identifier.
     *
     * Uses {@link crypto.randomUUID} if available, otherwise falls back to a custom implementation.
     *
     * See https://www.ietf.org/rfc/rfc4122.txt
     *
     * @return A random UUID.
     */
    uuid(): string {
        if (typeof crypto.randomUUID === 'function') {
            return crypto.randomUUID();
        }
        else {
            return "10000000-1000-4000-8000-100000000000".replace(/[018]/g, c => {
                const d = parseInt(c);
                return (d ^ (crypto.getRandomValues(new Uint8Array(1))[0] ?? 0) & 15 >> d / 4).toString(16);
            });
        }
    }

    /**
     * Increment and return the next `z-index` for CSS as a string. If an element is provided, apply the new
     * `z-index` to it.
     * Note that jQuery will no longer accept numeric values in {@link JQuery.css | $.fn.css} as of version 4.0.
     *
     * @param element If given, applies the new `z-index` to that element.
     * @returns The next `z-index` as a string.
     */
    nextZindex(element?: JQuery): string {
        const zIndex = String(++this.zindex);
        if (element) {
            element.css('z-index', zIndex);
        }
        return zIndex;
    }

    /**
     * Converts a date into an ISO-8601 date without using the browser timezone offset.
     *
     * See https://stackoverflow.com/questions/10830357/javascript-toisostring-ignores-timezone-offset
     *
     * @param {Date} date the date to convert
     * @return {string} ISO-8601 version of the date
     */
    toISOString(date: Date): string {
        return new Date(date.getTime() - (date.getTimezoneOffset() * 60000)).toISOString();
    }

    /**
     * Reset any state variables on update="@all".
     */
    resetState(): void {
        // terminate all AJAX requests, pollers, etc
        utils.killswitch();

        this.zindex = 1000;
        this.detachedComponents = [];
        this.animationActive = false;
        this.customFocus = false;
        this.components = {};            
    }

    /**
     * Queue a microtask if delay is 0 or less and setTimeout if > 0.
     *
     * @param fn The function to call after the delay.
     * @param delay The optional delay in milliseconds.
     * @return The id associated to the timeout or undefined if no timeout used.
     */
    queueTask(fn: () => void, delay?: number): number | undefined {
        return utils.queueTask(fn, delay);
    }

    /**
     * Returns the current PrimeFaces and jQuery version as a string and logs it to the console.
     * @returns The current PrimeFaces and jQuery version as a string.
     */
    version(): string {
        const version = 'PrimeFaces ' + this.VERSION + ' (jQuery ' + jQuery.fn.jquery + ')';
        console.log(version);
        return version;
    }

    /**
     * Creates a debounced version of the provided function that delays invoking the function until after the specified delay.
     * The debounced function will only execute once the delay has elapsed and no additional function calls were made.
     * Each new function call resets the delay timer.
     * 
     * @param fn The function to debounce
     * @param delay The number of milliseconds to delay. Defaults to 400ms. Negative values are coerced to 400ms.
     */
    debounce(fn: () => void, delay: number = 400): void {
        if (delay < 0) {
            delay = 400;
        }

        if (this.debounceTimer) {
            clearTimeout(this.debounceTimer);
        }

        this.debounceTimer = this.queueTask(() => {
            fn();
            this.debounceTimer = undefined;
        }, delay);
    }
}

/**
 * Replaces the `{placeholderKey}` placeholders of a label with the given values and trims the result.
 * @param label The label with placeholders.
 * @param options An object containing placeholder replacements in the format `{placeholderKey: replacementValue}`.
 * @returns The label with its placeholders replaced.
 */
export function replacePlaceholders(label: string, options?: Record<string, string>): string {
    for (const key in options) {
        label = label.replace(`{${key}}`, options[key] ?? "");
    }
    return label.trim();
}

export const core: Core = new Core();

/**
 * Finds and returns a component
 *
 * Note to TypeScript users: You might want to define a method that takes a ref and component constructor, and
 * check whether the component is of the given type. If so, you can return the component and cast it to the desired type:
 * ```ts
 * function getComponent<T extends BaseComponent>(ref: string, componentClass: PrimeFaces.Newable<[], T>): T | undefined {
 *   const component = PrimeFaces.components[ref];
 *   return component instanceof componentClass ? component : undefined;
 * }
 * ```
 * @param ref The name of a component (ref).
 * @return The component instance, or `undefined` if no such component exists currently.
 */
export function PF(ref: string): BaseComponent | undefined {
    const componentInstance = core.components[ref];

    if (!componentInstance) {
        core.componentNotAvailable(ref);
    }

    return componentInstance;
}

// General types
declare global {
    namespace PrimeFaces {
        export type EntityMap = Record<string, string>;

        /**
         * The kind of a theme, either "light" or "dark".
         */
        export type ThemeKind = "light" | "dark";

        /**
         * These string constants represent the current state of the running Faces application in a typical product
         * development lifecycle. The value of this state may be queried at any time after application startup by
         * calling {@link PFSettings.projectStage}.
         * - `Development` - This value indicates the currently running application is right now, at this moment, being
         * developed.
         * - `UnitTest` - This value indicates the currently running application is undergoing unit testing.
         * - `SystemTest` - This value indicates the currently running application is undergoing system testing.
         * - `Production` - This value indicates the currently running application is deployed in production.
         */
        export type ProjectStage = "Development" | "UnitTest" | "SystemTest" | "Production";


        /**
         * Custom logger for logging messages. Set your custom logger via
         * `PrimeFaces.logger = ...`.
         */
        export interface Logger {
            /**
             * Logs a message at the debug level.
             * @param message Message or error to log.
             */
            debug: (message: unknown) => void;
            /**
             * Logs a message at the error level.
             * @param message Message or error to log.
             */
            error: (message: unknown) => void;
            /**
             * Logs a message at the info level.
             * @param log Message or error to log
             */
            info: (message: unknown) => void;
            /**
             * Logs a message at the warn level.
             * @param log Message or error to log
             */
            warn: (message: unknown) => void;
        }


        /**
         * Defines the possible severity levels of a faces message (a message shown to the user).
         *
         * - fatal: Indicates that the message reports a grave error that needs the immediate attention of the reader.
         * - error: Indicates that the message reports an error that occurred, such as invalid user input or database
         * connection failures etc.
         * - warn: Indicates that the message reports a possible issue, but it does not prevent the normal operation of the
         * system.
         * - info: Indicates that the message provides additional information, if the reader is interested.
         */
        export type FacesMessageSeverity = "fatal" | "error" | "warn" | "info";

        /**
         * A 'FacesMessage' with a short summary message and a more detailed message, as well as a severity level that
         * indicates the type of this message. Used by the client-side validation framework and some components such as the
         * growl component.
         */
        export interface BaseFacesMessage {
            /**
             * A short summary of the message.
             */
            summary: string;
            /**
             * In-depth details of the message.
             */
            detail: string;
            /**
             * The severity of this message, i.e. whether it is an information message, a warning message, or an error
             * message.
             */
            severity?: FacesMessageSeverity;
            /**
             * If the message was successfully rendered by a message/growl component.
             */
            rendered?: boolean;
        }

        /**
         * A 'FacesMessage' with a short summary message and a more detailed message, as well as a severity level that
         * indicates the type of this message. Used by the client-side validation framework and some components such as the
         * growl component.
         * 
         * Similar to {@link BaseFacesMessage}, but `severity` and `rendered` are guaranteed to be present.
         */
        export interface FacesMessage extends BaseFacesMessage {
            /**
             * The severity of this message, i.e. whether it is an information message, a warning message, or an error
             * message.
             */
            severity: FacesMessageSeverity;
            /**
             * If the message was successfully rendered by a message/growl component.
             */
            rendered: boolean;
        }

        /**
         * Represents a deferred render added for a deferred component.
         * Some components need to compute their dimensions based on their parent element(s). This requires that such components
         * are not rendered until they have become visible. A component may not be visible, for example, when it is inside a
         * tab that is not shown when the page is rendered. PrimeFaces provides a global mechanism for components to render
         * once they are visible. This is done by keeping a list of components that need to be rendered, and checking on every
         * change (AJAX request, tab change etc.) whether any of those have become visible. Components should extend
         * `PrimeFaces.component.DeferredComponent` to make use of this functionality.
         */
        export interface DeferredRender {
            /**
             * Callback that is invoked when the component _may_ possibly have become visible.
             * Checks whether the component can be rendered and if so, renders it.
             * @return `true` when the component was rendered, or `false` when the component still
             * needs to be rendered later.
             */
            callback(): boolean | undefined | void;
            /**
             * ID of the container that should be visible before the component can be rendered.
             */
            container: string | string[];
            /**
             * The ID of a deferred component.
             */
            componentId: string | string[];
        }

        export interface PFSettings {
            /**
             * `true` if the empty string and `null` should be treated the same way, or
             * `false` otherwise.
             */
            considerEmptyStringNull: boolean;

            /**
             * The current servlet context path.
             */
            contextPath: string;

            /**
             * If cookies are secured (allowed only via HTTPS).
             */
            cookiesSecure: boolean;

            /**
             * The `same-site` attribute for cookies.
             */
            cookiesSameSite?: "strict" | "Strict" | "lax" | "Lax" | "none" | "None" | undefined;

            /**
             * If AJAX post params are evaluated early.
             */
            earlyPostParamEvaluation?: boolean;

            /**
             * Contains the error pages that may be shown when an error occurs.
             *
             * The key is the name of the error page, e.g. `java.lang.Throwable`, the
             * value the URL of the error page.
             */
            errorPages?: Record<string, string>;

            /**
            * The current locale, such as `en`,`en_US`, or `ja`.
            */
            locale: string;

            /**
             * If AJAX partial-submit is enabled.
             */
            partialSubmit?: boolean;

            /**
             * The Faces project stage.
             */
            projectStage?: ProjectStage;

            /**
             * `true` if empty (input etc.) fields should be validated, or `false` otherwise.
             */
            validateEmptyFields: boolean;

            /**
             * The Faces ID of the current view.
             */
            viewId: string;
        }
    }
}

// Features for the core
declare global {
    namespace PrimeFaces {
        /**
         * Registry for hooks. Hooks are a way for external code to interact
         * with and adjust core functions. The core provides entry points
         * external code can hook into. 
         *  
         * Includes hooks such as showing confirmation messages in dialogs.
         * The PrimeFaces core does not know about dialogs, but additional
         * scripts may add such functionality.
         */
        export interface HookRegistry { }
    }

    namespace PrimeFaces.hook {
        /**
         * The confirm hook. Lets external scripts subscribe to emitted
         * confirmation messages. Implementations usually make use of this
         * feature to show confirmation messages, such as in a confirm popup
         * or a confirm dialog.
         */
        export interface Confirm {
            /**
             * Handles an emitted confirmation message, such as by showing it
             * to the user.
             * @param message Message to handle.
             * @returns Whether the message was handled. If true, subsequent
             * registered implementations will not be called anymore.
             */
            handleMessage: (message: confirm.ExtendedConfirmMessage) => boolean;
        }

        /**
         * The dialog hook. Lets external scripts react to requests for
         * opening and closing a dialog. The default implementation is provided
         * by PrimeFace's dialog framework.
         */
        export interface Dialog {
            /**
             * Opens a dialog with the given configuration.
             * @param cfg Dialog configuration to use.
             * @returns Whether the request was handled. If true, subsequent
             * registered implementations will not be called anymore.
             */
            openDialog: (cfg: dialog.DialogConfiguration) => boolean;
            /**
             * Closes a dialog with the given configuration.
             * @param cfg Dialog configuration to use.
             * @returns Whether the request was handled. If true, subsequent
             * registered implementations will not be called anymore.
             */
            closeDialog: (cfg: dialog.DialogConfiguration) => boolean;
        }

        /**
         * The kill switch hook. Lets external scripts react to a kill signal
         * and stop ongoing operations, such as AJAX requests, polling operations
         * etc.
         */
        export interface KillSwitch {
            /**
             * Kills all ongoing actions. Implementations might stop running
             * polling operations, idle monitor listeners, etc.
             * 
             * Errors are caught, logged, and ignored otherwise.
             */
            kill: () => void;
        }

        /**
         * The message render hook. Lets external code hook into how and where
         * messages are rendered.
         * 
         * Default implementations are provided for rendering messages into the
         * message, messages and growl components.
         */
        export interface MessageRender {
            /**
             * Clears the messages of the given message, messages or growl component.
             */
            clearMessagesForComponent?: (component: BaseComponent) => void;

            /**
             * Renders the given messages into the given message, messages or growl component.
             */
            renderMessageForComponent?: (component: BaseComponent, messages: PrimeFaces.FacesMessage[]) => void;

            /**
             * @deprecated Implement {@link clearMessagesForComponent} instead, this one is only called when that is missing.
             */
            clearMessagesForWidget?: (component: BaseComponent) => void;

            /**
             * @deprecated Implement {@link renderMessageForComponent} instead, this one is only called when that is missing.
             */
            renderMessageForWidget?: (component: BaseComponent, messages: PrimeFaces.FacesMessage[]) => void;

            /**
             * Renders all given messages in the given containers.
             * @param messages The messages to render.
             * @param containers The container for the messages. Note that this JQuery
             * instance may contain multiple elements -- you should iterate over them. 
             */
            renderMessagesInContainers: (messages: Record<string, PrimeFaces.FacesMessage[]>, containers: JQuery) => void;
        }

        /**
         * The message-in-dialog hook that lets external scripts subscribe
         * to requests to the core for showing messages within a dialog.
         */
        export interface MessageInDialog {
            /**
             * Shows the given message in a dialog.
             * @param message Message to show.
             * @returns Whether the message was handled. If true, subsequent
             * registered implementations will not be called anymore.
             */
            showMessage: (message: PrimeFaces.hook.messageInDialog.DialogMessageData) => boolean;
        }
    }

    namespace PrimeFaces.hook.confirm {
        /**
         * Interface for a confirmation message to show, such as in a confirm
         * popup or a confirm dialog. Used by the {@link ConfirmCoreFeature}.
         */
        export interface ConfirmMessage {
            /**
             * Optional code that is run before the message is shown. Must be valid JavaScript code.
             * It is evaluated via {@link PrimeFaces.csp.eval}.
             */
            beforeShow?: string;

            /**
             * If `true`, the message is escaped for HTML. If `false`, the message is
             * interpreted as an HTML string.
             */
            escape?: boolean;

            /**
             * Header of the dialog message.
             */
            header: string;

            /**
             * Optional icon that is shown to the left of the confirm dialog. When not given, defaults to
             * the severity icon of the confirm dialog. Must be a style class of some icon font.
             */
            icon?: string;

            /**
             * Main content of the dialog message.
             */
            message: string;

            /**
             * The CSS class for the yes (deny) button.
             */
            noButtonClass?: string;

            /**
             * The icon for the no (deny) button, a CSS class to add.
             */
            noButtonIcon?: string;

            /**
             * The label for the no (deny) button.
             */
            noButtonLabel?: string;

            /**
             * Optional type of the message that specified its intended use,
             * e.g. `popup`.
             */
            type?: string;

            /**
             * The CSS class for the yes (confirm) button.
             */
            yesButtonClass?: string;

            /**
             * The icon for the yes (confirm) button, a CSS class to add.
             */
            yesButtonIcon?: string;

            /**
             * The label for the yes (confirm) button.
             */
            yesButtonLabel?: string;
        }

        /**
         * An extended {@link ConfirmMessage} with an additional `source` attribute
         * for specifying the source component or form.
         */
        export interface ExtendedConfirmMessage extends ConfirmMessage {
            /**
             * The source component (command button, AJAX callback etc) that triggered the confirmation.
             * When a string, it is interpreted as the client ID of the component. Otherwise, it must be
             * the main DOM element of the source component.
             */
            source: string | HTMLElement | JQuery;
        }
    }

    namespace PrimeFaces.hook.dialog {
        /**
         * Interface with the options shared by the open / close methods of the
         * `PrimeFaces.dialog.DialogHandler` and the configuration of the
         * `PrimeFaces.component.Dialog` component. 
         */
        export interface SharedDialogOptions {
            /**
             * Whether the dialog can be closed by the user.
             */
            closable: boolean;

            /**
             * Whether the dialog is closed when the user presses the escape button.
             */
            closeOnEscape: boolean;

            /**
             * Whether the dialog is closed when the user clicks on the modal background mask.
             */
            dismissibleMask: boolean;

            /**
             * Whether the dialog is draggable.
             */
            draggable: boolean;

            /**
             * Dialog size might exceed the viewport if the content is taller than viewport in terms
             * of height or wider in terms of width. When this is set to `true`, automatically adjust
             * the height and width to fit the dialog within the viewport.
             */
            fitViewport: boolean;

            /**
             * Used by the dialog framework when showing dialogs in iframes. The IFrame to use.
             */
            iframe: JQuery<HTMLIFrameElement>;

            /**
             * One or more CSS classes for the iframe within the dialog.
             */
            iframeClass: string;

            /**
             * @deprecated use `iframeClass`
             */
            iframeStyleClass: string;

            /**
             * The title of the iframe with the dialog.
             */
            iframeTitle: string;

            /**
             * The height of the dialog in pixels. Can also be a CSS string such as "auto".
             */
            height: number | string;

            /**
             * Whether the dialog is maximizable.
             */
            maximizable: boolean;

            /**
             * Whether the dialog is minimizable.
             */
            minimizable: boolean;

            /**
             * Whether the dialog is modal and blocks the main content and other dialogs.
             */
            modal: boolean;

            /**
             * Defines where the dialog should be displayed
             */
            position: string;

            /**
             * Whether the dialog can be resized by the user.
             */
            resizable: boolean;

            /**
             * Use ResizeObserver to automatically adjust dialog-height after e.g. AJAX-updates. Resizable must be set to false
             * to use this option. (Known limitation: Dialog does not automatically resize yet when resizing the browser
             * window.)
             */
            resizeObserver: boolean;

            /**
             * Can be used together with resizeObserver = true. Centers the dialog again after it was resized to ensure the
             * whole dialog is visible onscreen.
             */
            resizeObserverCenter: boolean;

            /**
             * Whether the dialog is responsive. In responsive mode, the dialog adjusts itself based
             * on the screen width.
             */
            responsive: boolean;

            /**
             * One or more CSS classes for the dialog.
             */
            styleClass: string;

            /**
             * The width of the dialog in pixels. Can also be a CSS string such as "auto".
             */
            width: number | string;
        }

        /**
         * Interface of the configuration object for a dialog of the
         * dialog framework. Used by `PrimeFaces.dialog.DialogHandlerCfg`.
         */
        export interface DialogOptions extends SharedDialogOptions {
            /**
             * `true` to prevent the body from being scrolled, `false` otherwise.
             */
            blockScroll: boolean;

            /**
             * Height of the iframe in pixels.
             */
            contentHeight: number;

            /**
             * Width of the iframe in pixels.
             */
            contentWidth: number;

            /**
             * ID of the header element of the dialog.
             */
            headerElement: string;

            /**
             * Client-side callback to invoke when the dialog is
             * closed. Must be a valid JavaScript expression or statement. The
             * this context will point to the DialogHandler instance.
             */
            onHide: string;

            /**
             * Client-side callback to invoke when the dialog is
             * opened. Must be a valid JavaScript expression or statement. The
             * this context will point to the DialogHandler instance.
             */
            onShow: string;

            /**
             * Name of the client side component of the dialog (`ref`).
             */
            ref: string;

            /**
             * @deprecated Use {@link ref} instead.
             */
            widgetVar: string;
        }

        /**
         * Interface of the configuration object for a dialog of the dialog framework.
         * Used by `PrimeFaces.dialog.DialogHandler.openDialog`.
         */
        export interface DialogConfiguration {
            /**
             * The options for the dialog.
             */
            options: Partial<DialogOptions>;

            /**
             * PrimeFaces dialog client ID.
             */
            pfdlgcid: string;

            /**
             * ID of the dialog.
             */
            sourceComponentId: string;

            /**
             * Name (ref) of the component that requested the dialog to open.
             */
            sourceRef: string;

            /**
             * Source URL for the IFRAME element with the dialog.
             */
            url: string;
        }
    }

    namespace PrimeFaces.hook.messageInDialog {
        /**
         * Interface for a message received from the server that is to be shown
         * in a dialog, via the dialog framework.
         */
        export interface DialogMessageData {
            /**
             * If `true`, the message is escaped for HTML. If `false`, the message is
             * interpreted as an HTML string.
             */
            escape: boolean;

            /**
             * A short summary of the message.
             */
            summary: string;

            /**
             * In-depth details of the message.
             */
            detail: string;

            /**
             * The severity of this message, i.e. whether it is an information message, a warning message, or an error
             * message.
             * 
             * This is the stringified representation of a FacesMessage's severity, with
             * the severity level's name and its ordinal value, i.e.:
             * - `INFO 0`
             * - `WARN 1`
             * - `ERROR 2`
             * - `FATAL 3` 
             */
            severity: string;
        }
    }
}

// Hook registry
declare global {
    namespace PrimeFaces {
        export interface HookRegistry {
            /**
             * The confirm feature that lets external scripts subscribe to emitted
             * confirmation messages. Implementations usually make use of this
             * feature to show the confirmation message to the user.
             * 
             * The default implementation is provided by either the ConfirmDialog
             * component or PrimeFaces's dialog framework.
             */
            confirm: hook.Confirm;

            /**
             * The dialog feature. Lets external scripts react to requests for
             * opening and closing a dialog.
             * 
             * The default implementation is provided by PrimeFace's dialog framework.
             */
            dialog: hook.Dialog;

            /**
             * The kill switch features. Lets external scripts react to a kill signal
             * and stop ongoing operations, such as AJAX requests, polling operations
             * etc.
             */
            killSwitch: hook.KillSwitch;

            /**
             * The message render hook. Lets external code hook into how and where
             * messages are rendered.
             * 
             * Default implementations are provided for rendering messages into the
             * message, messages and growl components.
             */
            messageRender: hook.MessageRender;

            /**
             * The message-in-dialog feature that lets external scripts subscribe
             * to requests to the core for showing messages within a dialog.
             * 
             * The default implementation is provided by PrimeFaces's dialog framework.
             */
            messageInDialog: hook.MessageInDialog;
        }
    }
}

// Locale types
declare global {
    namespace PrimeFaces {
        export interface LocaleAria {
            "cancelEdit"?: string;
            "close"?: string;
            "collapseLabel"?: string;
            "collapseRow"?: string;
            "editRow"?: string;
            "expandLabel"?: string;
            "expandRow"?: string;
            "falseLabel"?: string;
            "filterConstraint"?: string;
            "filterOperator"?: string;
            "firstPageLabel"?: string;
            "gridView"?: string;
            "hideFilterMenu"?: string;
            "jumpToPageDropdownLabel"?: string;
            "jumpToPageInputLabel"?: string;
            "lastPageLabel"?: string;
            "listLabel"?: string;
            "listView"?: string;
            "maximizeLabel"?: string;
            "minimizeLabel"?: string;
            "moveAllToSource"?: string;
            "moveAllToTarget"?: string;
            "moveBottom"?: string;
            "moveDown"?: string;
            "moveToSource"?: string;
            "moveToTarget"?: string;
            "moveTop"?: string;
            "moveUp"?: string;
            "movedBottom"?: string;
            "movedDown"?: string;
            "movedTop"?: string;
            "movedToSource"?: string;
            "movedToTarget"?: string;
            "movedUp"?: string;
            "navigation"?: string;
            "next"?: string;
            "nextPageLabel"?: string;
            "nullLabel"?: string;
            "pageLabel"?: string;
            "otpLabel"?: string;
            "passwordHide"?: string;
            "passwordShow"?: string;
            "previous"?: string;
            "prevPageLabel"?: string;
            "rotateLeft"?: string;
            "rotateRight"?: string;
            "rowsPerPageLabel"?: string;
            "saveEdit"?: string;
            "scrollTop"?: string;
            "selectColor"?: string;
            "selectAll"?: string;
            "selectLabel"?: string;
            "selectRow"?: string;
            "showFilterMenu"?: string;
            "slide"?: string;
            "slideNumber"?: string;
            "star"?: string;
            "stars"?: string;
            "trueLabel"?: string;
            "unselectAll"?: string;
            "unselectLabel"?: string;
            "unselectRow"?: string;
            "zoomImage"?: string;
            "zoomIn"?: string;
            "zoomOut"?: string;
            "datatable.sort.ASC"?: string;
            "datatable.sort.DESC"?: string;
            "datatable.sort.NONE"?: string;
            "colorpicker.OPEN"?: string;
            "colorpicker.CLOSE"?: string;
            "colorpicker.CLEAR"?: string;
            "colorpicker.MARKER"?: string;
            "colorpicker.HUESLIDER"?: string;
            "colorpicker.ALPHASLIDER"?: string;
            "colorpicker.INPUT"?: string;
            "colorpicker.FORMAT"?: string;
            "colorpicker.SWATCH"?: string;
            "colorpicker.INSTRUCTION"?: string;
            "spinner.INCREASE"?: string;
            "spinner.DECREASE"?: string;
            "switch.ON"?: string;
            "switch.OFF"?: string;
            "messages.ERROR"?: string;
            "messages.FATAL"?: string;
            "messages.INFO"?: string;
            "messages.WARN"?: string;
            "texteditor.EDITOR"?: string;
            "texteditor.TOOLBAR"?: string;
            "texteditor.FONT"?: string;
            "texteditor.SANS_SERIF"?: string;
            "texteditor.SERIF"?: string;
            "texteditor.MONOSPACE"?: string;
            "texteditor.SIZE"?: string;
            "texteditor.SMALL"?: string;
            "texteditor.NORMAL"?: string;
            "texteditor.LARGE"?: string;
            "texteditor.HUGE"?: string;
            "texteditor.HEADING"?: string;
            "texteditor.HEADING_LEVEL"?: string;
            "texteditor.BOLD"?: string;
            "texteditor.ITALIC"?: string;
            "texteditor.UNDERLINE"?: string;
            "texteditor.STRIKE"?: string;
            "texteditor.COLOR"?: string;
            "texteditor.BACKGROUND"?: string;
            "texteditor.DEFAULT"?: string;
            "texteditor.SUBSCRIPT"?: string;
            "texteditor.SUPERSCRIPT"?: string;
            "texteditor.BLOCKQUOTE"?: string;
            "texteditor.CODE"?: string;
            "texteditor.CODE_BLOCK"?: string;
            "texteditor.ORDERED_LIST"?: string;
            "texteditor.BULLET_LIST"?: string;
            "texteditor.CHECK_LIST"?: string;
            "texteditor.OUTDENT"?: string;
            "texteditor.INDENT"?: string;
            "texteditor.RTL"?: string;
            "texteditor.ALIGN"?: string;
            "texteditor.ALIGN_LEFT"?: string;
            "texteditor.ALIGN_CENTER"?: string;
            "texteditor.ALIGN_RIGHT"?: string;
            "texteditor.ALIGN_JUSTIFY"?: string;
            "texteditor.LINK"?: string;
            "texteditor.IMAGE"?: string;
            "texteditor.VIDEO"?: string;
            "texteditor.FORMULA"?: string;
            "texteditor.CLEAN"?: string;
            "texteditor.URL"?: string;
        }

        /**
         * An object with all localized strings required on the client side.
         */
        export interface Locale {
            accept?: string;
            addRule?: string;
            am?: string;
            apply?: string;
            cancel?: string;
            choose?: string;
            chooseDate?: string;
            chooseMonth?: string;
            chooseYear?: string;
            clear?: string;
            completed?: string;
            contains?: string;
            custom?: string;
            dateAfter?: string;
            dateBefore?: string;
            dateFormat?: string;
            dateIs?: string;
            dateIsNot?: string;
            dayNames?: [
                string,
                string,
                string,
                string,
                string,
                string,
                string
            ];
            dayNamesMin?: [
                string,
                string,
                string,
                string,
                string,
                string,
                string
            ];
            dayNamesShort?: [
                string,
                string,
                string,
                string,
                string,
                string,
                string
            ];
            decimalSeparator?: string;
            emptyFilterMessage?: string;
            emptyMessage?: string;
            emptySearchMessage?: string;
            emptySelectionMessage?: string;
            endsWith?: string;
            equals?: string;
            fileSizeTypes: ["B", "KB", "MB", "GB", "TB", "PB", "EB", "ZB", "YB"],
            filter?: string;
            firstDayOfWeek: number,
            groupingSeparator?: string;
            gt?: string;
            gte?: string;
            lt?: string;
            lte?: string;
            matchAll?: string;
            matchAny?: string;
            medium?: string;
            monthNames: [
                string,
                string,
                string,
                string,
                string,
                string,
                string,
                string,
                string,
                string,
                string,
                string
            ];
            monthNamesShort: [
                string,
                string,
                string,
                string,
                string,
                string,
                string,
                string,
                string,
                string,
                string,
                string
            ];
            nextDecade?: string;
            nextHour?: string;
            nextMinute?: string;
            nextMonth?: string;
            nextSecond?: string;
            nextYear?: string;
            noFilter?: string;
            notContains?: string;
            notEquals?: string;
            now?: string;
            passwordPrompt?: string;
            pending?: string;
            pm?: string;
            prevDecade?: string;
            prevHour?: string;
            prevMinute?: string;
            prevMonth?: string;
            prevSecond?: string;
            prevYear?: string;
            reject?: string;
            removeRule?: string;
            searchMessage?: string;
            selectionMessage?: string;
            showMonthAfterYear: boolean;
            startsWith?: string;
            strong?: string;
            today?: string;
            upload?: string;
            weak?: string;
            weekHeader?: string;
            weekNumberTitle?: string;
            isRTL: boolean,
            yearSuffix: string;
            timeOnlyTitle?: string;
            timeText?: string;
            hourText?: string;
            minuteText?: string;
            secondText?: string;
            millisecondText?: string;
            year?: string;
            month?: string;
            week?: string;
            day?: string;
            list?: string;
            allDayText?: string;
            moreLinkText?: string;
            noEventsText?: string;
            aria: LocaleAria;

            unexpectedError: string;

            /**
             * Messages for client-side validation.
             */
            messages?: Record<string, string>;

            // legacy
            closeText?: string;
            prevText?: string;
            nextText?: string;
            firstDay?: number;
            currentText?: string;
            ampm?: boolean;

            // generic
            [i18nKey: string]: unknown;
        }

        /**
         * Map from the name of a locale to the localized values for that value.
         */
        export type Locales = Record<string, Locale>;
    }
}
