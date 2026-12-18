/**
 * Theme configurator (composite component pc:themeConfigurator): preset, color scheme, density, input style, direction,
 * primary color and the main tokens, changed live. Color scheme, density, input style and tokens are stored and applied
 * by theme.js (primefaces.THEME_CONFIGURATOR, before the first paint), so this script may run late. Preset and
 * direction are rendered by the server: stored as cookies, then the page is reloaded.
 *
 * The settings are PrimeFaces inputs, shown and listened to with their client API: the p:selectOneButton of a setting
 * (data-tc-setting), the p:slider of a token field (data-tc-token), the p:selectOneMenu of the font (data-tc-font) and the
 * p:colorPicker of the primary color (data-tc-color). The other buttons are actions (data-tc-<action>), handled by event
 * delegation. Works for every configurator of the page, also after an AJAX update. Dispatches p-theme-change on the
 * document after each change.
 */

type ThemeSettings = ReturnType<Window["PrimeFacesTheme"]["load"]>;

/** A setting of a p:selectOneButton: the value it shows and how the value the user chose is applied. */
interface Setting {
    value(): string;
    apply(value: string): void;
}

/** An action of a button: data-tc-<action>="<value>". */
type Action = (value: string, button: HTMLElement, configurator: HTMLElement) => void;

const ROOT = ".p-themeconfigurator";
const SURFACE = ["50", "100", "200", "300", "400", "500", "600", "700", "800", "900", "950"];
const RADIUS = ["sm", "md", "lg", "xl"];

// the token values of the settings (the values of "theme" are the preset's own)
const SHAPES: Record<string, string> = { pill: "999px", square: "0" };
const RIPPLE: Record<string, string> = { on: "0.12", off: "0" };
const POPOVER_SHADOW = "0 12px 32px -8px rgb(0 0 0 / 0.28), 0 4px 10px -4px rgb(0 0 0 / 0.18)";
const DEEP_SHADOWS: Record<string, string> = {
    "--p-overlay-select-shadow": POPOVER_SHADOW,
    "--p-overlay-popover-shadow": POPOVER_SHADOW,
    "--p-overlay-navigation-shadow": POPOVER_SHADOW,
    "--p-overlay-modal-shadow": "0 32px 64px -12px rgb(0 0 0 / 0.4), 0 12px 24px -8px rgb(0 0 0 / 0.25)",
    "--p-card-shadow": "0 8px 24px -6px rgb(0 0 0 / 0.18), 0 2px 6px rgb(0 0 0 / 0.1)",
    "--p-button-raised-shadow": "0 6px 16px -4px rgb(0 0 0 / 0.35)",
};
const MOTION_TOKENS = ["--p-transition-duration", "--p-form-field-transition-duration", "--p-mask-transition-duration"];
const MOTION: Record<string, Record<string, string>> = {
    slow: { "--p-transition-duration": "0.6s", "--p-form-field-transition-duration": "0.6s", "--p-mask-transition-duration": "0.8s" },
    off: { "--p-transition-duration": "0s", "--p-form-field-transition-duration": "0s", "--p-mask-transition-duration": "0s" },
};
const FONT = "--p-typography-font-family";
const PRIMARY = "--p-primary-base";
// the tokens the configurator shows besides the token fields of the markup
const EXTRA = ["--p-button-border-radius", "--p-ripple-opacity", FONT]
    .concat(Object.keys(DEEP_SHADOWS), MOTION_TOKENS, SURFACE.map(s => `--p-surface-${s}`));

const root = document.documentElement;
let settings: ThemeSettings = {};
let tokens: Record<string, string> = {};
// the theme values of the tokens the configurator shows, without its overrides
const defaults: Record<string, string> = {};
// the configurators already refreshed, an AJAX update only refreshes new ones
const refreshed = new WeakSet<HTMLElement>();
// the PrimeFaces inputs the configurator listens to (new instances after an AJAX update)
const bound = new WeakSet<object>();
// the color the configurator shows in the p:colorPicker, which reports it as input like a color of the user
let shownColor = "";
let frame = 0;
// the running cross-fade of a change
let transition: ViewTransition | null = null;

const SETTINGS: Record<string, Setting> = {
    scheme: {
        value: () => settings.scheme ?? "system",
        apply: value => {
            settings.scheme = value === "light" || value === "dark" ? value : undefined;
            withTransition(change);
        }
    },
    input: {
        value: () => root.classList.contains("p-input-filled") ? "filled" : "outlined",
        // explicit, also "outlined": the page itself may set p-input-filled
        apply: value => {
            settings.input = value === "outlined" || value === "filled" ? value : undefined;
            change();
        }
    },
    density: {
        value: () => root.getAttribute("data-p-density") ?? "normal",
        // explicit, also "normal": the page itself may set another density
        apply: value => {
            settings.density = value === "normal" || value === "compact" || value === "comfortable" ? value : undefined;
            change();
        }
    },
    dir: {
        value: () => root.getAttribute("dir") === "rtl" ? "rtl" : "ltr",
        apply: value => reloadWith("primefaces.dir", value)
    },
    shape: {
        value: () => Object.keys(SHAPES).find(shape => SHAPES[shape] === tokens["--p-button-border-radius"]) ?? "theme",
        apply: value => {
            setToken("--p-button-border-radius", SHAPES[value]);
            change();
        }
    },
    shadow: {
        value: () => {
            const shadow = tokens["--p-card-shadow"];
            return shadow === "none" ? "none" : shadow ? "deep" : "theme";
        },
        apply: value => {
            Object.keys(DEEP_SHADOWS).forEach(name => setToken(name, value === "none" ? "none" : value === "deep" ? DEEP_SHADOWS[name] : null));
            change();
        }
    },
    motion: {
        value: () => Object.keys(MOTION).find(motion => MOTION[motion]?.["--p-transition-duration"] === tokens["--p-transition-duration"]) ?? "normal",
        apply: value => {
            MOTION_TOKENS.forEach(name => setToken(name, MOTION[value]?.[name]));
            applyMotion();
            change();
        }
    },
    ripple: {
        value: () => Object.keys(RIPPLE).find(ripple => RIPPLE[ripple] === tokens["--p-ripple-opacity"]) ?? "theme",
        apply: value => {
            setToken("--p-ripple-opacity", RIPPLE[value]);
            change();
        }
    },
};

const ACTIONS: Record<string, Action> = {
    preset: value => reloadWith("primefaces.theme", value),
    primary: value => {
        setToken(PRIMARY, value);
        change();
    },
    surface: value => {
        SURFACE.forEach(s => setToken(`--p-surface-${s}`, value ? `var(--p-${value}-${s})` : null));
        change();
    },
    radius: value => {
        const values = value === "theme" ? [] : value.split(",");
        RADIUS.forEach((size, i) => setToken(`--p-border-radius-${size}`, values[i] ? `${values[i]}px` : null));
        change();
    },
    reset: () => reset(),
    toggle: (_value, _button, configurator) => toggle(configurator),
    close: (_value, _button, configurator) => toggle(configurator, false),
    copy: (_value, button) => copy(button),
};
const ACTION_SELECTOR = Object.keys(ACTIONS).map(action => `[data-tc-${action}]`).join(",");

export function setup(): void {
    if (!window.PrimeFacesTheme) {
        console.warn("pc:themeConfigurator needs the context parameter primefaces.THEME_CONFIGURATOR=true");
        return;
    }
    settings = window.PrimeFacesTheme.load();
    tokens = settings.tokens = settings.tokens ?? {};

    document.addEventListener("click", onClick);
    document.addEventListener("pointerdown", onPointerDown);
    document.addEventListener("keydown", onKeyDown);
    // a configurator updated by AJAX shows the current values again, other updates need no refresh
    window.$(document).on("pfAjaxComplete", () => {
        if (Array.from(document.querySelectorAll<HTMLElement>(ROOT)).some(c => !refreshed.has(c))) {
            refresh();
        }
    });

    applyMotion();
    refresh();
    restoreScroll();
}

// ---- settings and tokens

function save(): void {
    window.PrimeFacesTheme.save(settings);
}

function setToken(name: string, value: string | null | undefined): void {
    if (value) {
        tokens[name] = value;
    }
    else {
        delete tokens[name];
    }
}

// "Animations: off" also switches off the jQuery effects
function applyMotion(): void {
    window.$.fx.off = tokens["--p-transition-duration"] === "0s";
}

function change(): void {
    save();
    refresh();
}

// a continuous change (slider, color picker): applied at once, the configurator refreshed at most once per frame
function changeLater(): void {
    save();
    if (!frame) {
        frame = requestAnimationFrame(() => {
            frame = 0;
            refresh();
        });
    }
}

function reset(): void {
    Object.keys(tokens).forEach(name => delete tokens[name]);
    settings.density = undefined;
    settings.input = undefined;
    settings.scheme = undefined;
    applyMotion();
    withTransition(change);
}

// stores the preset or the direction for the server and reloads the page, keeps the scroll position
function reloadWith(cookie: string, value: string): void {
    PrimeFaces.setCookie(cookie, value, { path: PrimeFaces.settings.contextPath || "/", expires: 365 });
    try {
        sessionStorage.setItem("primefaces.theme.scroll", String(window.scrollY));
    }
    catch (e) {
        // no scroll position
    }
    window.location.reload();
}

function restoreScroll(): void {
    let scroll: string | null = null;
    try {
        scroll = sessionStorage.getItem("primefaces.theme.scroll");
        sessionStorage.removeItem("primefaces.theme.scroll");
    }
    catch (e) {
        // no scroll position
    }
    if (scroll !== null) {
        const top = parseInt(scroll, 10);
        if (document.readyState === "complete") {
            window.scrollTo(0, top);
        }
        else {
            window.addEventListener("load", () => window.scrollTo(0, top));
        }
    }
}

// a cross-fade of the whole page; it catches the pointer, see onPointerDown and onClick
function withTransition(apply: () => void): void {
    const reduced = window.matchMedia?.("(prefers-reduced-motion: reduce)").matches;
    if (document.startViewTransition && !reduced) {
        const current = transition = document.startViewTransition(apply);
        const done = (): void => {
            if (transition === current) {
                transition = null;
            }
        };
        // skipped (e.g. by the next click): the change is applied anyway
        current.ready.catch(() => undefined);
        current.finished.then(done, done);
    }
    else {
        apply();
    }
}

// ---- actions and the overlay

function onClick(event: MouseEvent): void {
    // a click that started during a cross-fade hit <html>: the element below in a configurator gets it
    if (event.target === root) {
        const below = document.elementFromPoint(event.clientX, event.clientY);
        if (below instanceof HTMLElement && below !== root && below.closest(ROOT)) {
            below.click();
        }
        return;
    }
    const button = event.target instanceof Element ? event.target.closest<HTMLElement>(ACTION_SELECTOR) : null;
    const configurator = button?.closest<HTMLElement>(ROOT) ?? (button?.hasAttribute("data-tc-toggle") ? external(button) : null);
    const action = button && Object.keys(ACTIONS).find(a => button.hasAttribute(`data-tc-${a}`));
    if (button && configurator && action) {
        ACTIONS[action]?.(button.getAttribute(`data-tc-${action}`) ?? "", button, configurator);
    }
}

// a button outside of the configurator opens it with data-tc-toggle="<client id>", or the first overlay without an id
function external(button: HTMLElement): HTMLElement | null {
    const id = button.getAttribute("data-tc-toggle");
    const configurator = id ? document.getElementById(id) : document.querySelector<HTMLElement>(`${ROOT}.p-themeconfigurator-overlay`);
    return configurator?.matches(ROOT) ? configurator : null;
}

// closes an overlay on a click outside of it (the page itself stays usable while it is open)
function onPointerDown(event: PointerEvent): void {
    // during the cross-fade of a change the pointer hits <html>: the cross-fade ends, the click goes on in onClick
    if (transition) {
        transition.skipTransition();
        return;
    }
    const target = event.target instanceof Element ? event.target : null;
    // an external toggle button toggles it on click itself; the picker of p:colorPicker (one for the page) is appended
    // to the body
    if (!target || target.closest("[data-tc-toggle], #clr-picker")) {
        return;
    }
    // the panel of a p:selectOneMenu is appended to the body, its id is the one of the menu + _panel
    const panel = target.closest("[id$='_panel']");
    const owner = panel ? document.getElementById(panel.id.slice(0, -"_panel".length)) : null;
    document.querySelectorAll<HTMLElement>(`${ROOT}.p-themeconfigurator-open`).forEach(configurator => {
        if (!configurator.contains(owner ?? target) && toggle(configurator, false)) {
            // the click itself may blur the toggle button again: keep it unless the click focused another element
            setTimeout(() => {
                if (!document.activeElement || document.activeElement === document.body) {
                    configurator.querySelector<HTMLElement>("[data-tc-toggle]")?.focus({ preventScroll: true });
                }
            });
        }
    });
}

function onKeyDown(event: KeyboardEvent): void {
    if (event.key === "Escape") {
        document.querySelectorAll<HTMLElement>(`${ROOT}.p-themeconfigurator-open`).forEach(c => toggle(c, false));
    }
}

/**
 * Opens or closes the overlay of a configurator.
 * @returns whether the focus was inside of the panel and went back to the toggle button
 */
function toggle(configurator: HTMLElement, open?: boolean): boolean {
    const value = open ?? !configurator.classList.contains("p-themeconfigurator-open");
    const panel = configurator.querySelector<HTMLElement>(".p-themeconfigurator-panel");
    const button = configurator.querySelector<HTMLElement>("[data-tc-toggle]");
    const restore = !value && !!panel && panel.contains(document.activeElement);
    configurator.classList.toggle("p-themeconfigurator-open", value);
    button?.setAttribute("aria-expanded", String(value));
    if (restore) {
        button?.focus({ preventScroll: true });
    }
    if (value) {
        panel?.focus({ preventScroll: true });
    }
    return restore;
}

function copy(button: HTMLElement): void {
    const text = snippet();
    const label = button.querySelector(".p-button-text");
    const done = (): void => {
        if (label) {
            const original = label.textContent;
            label.textContent = "Copied";
            setTimeout(() => label.textContent = original, 1500);
        }
    };
    if (navigator.clipboard && window.isSecureContext) {
        navigator.clipboard.writeText(text).then(done);
    }
    else {
        const area = document.createElement("textarea");
        area.value = text;
        document.body.appendChild(area);
        area.select();
        document.execCommand("copy");
        area.remove();
        done();
    }
}

// ---- refresh: the configurators show the current values

function refresh(): void {
    readDefaults();
    refreshSettings();
    refreshTokenFields();
    refreshFont();
    refreshColors();
    const css = snippet();
    all("[data-tc-snippet]").forEach(pre => pre.textContent = css);
    document.querySelectorAll<HTMLElement>(ROOT).forEach(c => refreshed.add(c));
    // lets pages (e.g. a token reference) react to changes
    document.dispatchEvent(new CustomEvent("p-theme-change"));
}

// the elements of all configurators
function all(selector: string): HTMLElement[] {
    return Array.from(document.querySelectorAll<HTMLElement>(`${ROOT} ${selector}`));
}

// the PrimeFaces component of an element
function component<N extends keyof PrimeFaces.ComponentRegistry>(element: Element | null): PrimeFaces.Component<N> | null {
    return element?.id ? PrimeFaces.getComponentById(element.id) as PrimeFaces.Component<N> | null : null;
}

// listens to a PrimeFaces input once, a new instance (AJAX update) again
function bind<C extends object>(input: C | null, listen: (input: C) => void): C | null {
    if (input && !bound.has(input)) {
        bound.add(input);
        listen(input);
    }
    return input;
}

function refreshSettings(): void {
    all("[data-tc-setting]").forEach(element => {
        const setting = SETTINGS[element.dataset["tcSetting"] ?? ""];
        const buttons = bind(component<"SelectOneButton">(element), input => {
            input.cfg.change = () => setting?.apply(input.getSelectedValue() ?? "");
        });
        if (buttons && setting && buttons.getSelectedValue() !== setting.value()) {
            buttons.selectValue(setting.value());
        }
    });
}

// the numeric tokens: a p:slider, the value as output; marked when changed
function refreshTokenFields(): void {
    all("[data-tc-token]").forEach(field => {
        const token = field.dataset["tcToken"] ?? "";
        const unit = field.dataset["tcUnit"] ?? "";
        const value = tokens[token] ?? defaults[token] ?? "";
        const slider = bind(component<"Slider">(field.querySelector(".p-slider")), input => {
            input.cfg.onSlide = (_event, data) => {
                setToken(token, data.value + unit);
                changeLater();
            };
        });
        // the slider being dragged or moved by keyboard keeps its own value
        if (slider && !slider.jq[0]?.contains(document.activeElement)) {
            slider.setValue(toUnit(value, unit));
        }
        const output = field.querySelector("output");
        if (output) {
            output.textContent = value;
        }
        field.classList.toggle("p-themeconfigurator-changed", token in tokens);
    });
}

function refreshFont(): void {
    const font = tokens[FONT] ?? "";
    all("[data-tc-font]").forEach(field => {
        const menu = bind(component<"SelectOneMenu">(field.querySelector(".p-selectonemenu")), input => {
            input.jq.on("change", () => {
                setToken(FONT, input.getSelectedValue());
                change();
            });
        });
        if (menu && menu.getSelectedValue() !== font) {
            menu.selectValue(font);
        }
        field.classList.toggle("p-themeconfigurator-changed", !!font);
    });
}

// the swatches of the chosen colors, the color picker shows the primary color (also of a swatch or the preset)
function refreshColors(): void {
    const surface = tokens["--p-surface-500"]?.match(/--p-([a-z]+)-500/)?.[1] ?? "";
    all(".p-themeconfigurator-swatch").forEach(swatch => {
        const primary = swatch.getAttribute("data-tc-primary");
        const pressed = primary !== null ? primary === tokens[PRIMARY] : swatch.getAttribute("data-tc-surface") === surface;
        swatch.setAttribute("aria-pressed", String(pressed));
    });
    // the swatch of the preset's own surface
    all('[data-tc-surface=""]').forEach(swatch => swatch.style.background = defaults["--p-surface-500"] ?? "");

    const fields = all("[data-tc-color]");
    const hex = fields.length ? toHex(getComputedStyle(root).getPropertyValue("--p-primary-500").trim()) : null;
    fields.forEach(field => {
        const picker = bind(component<"ColorPicker">(field.querySelector(".p-colorpicker")), input => {
            input.jq.on("input", () => {
                if (input.getColor() !== shownColor) {
                    setToken(PRIMARY, input.getColor());
                    changeLater();
                }
            });
        });
        if (hex && picker && picker.getColor() !== hex) {
            shownColor = hex;
            picker.setColor(hex);
        }
    });
}

// the tokens the configurator shows: the token fields of the markup and the fixed ones
function names(): string[] {
    return all("[data-tc-token]").map(field => field.dataset["tcToken"] ?? "")
        .concat(EXTRA)
        .filter((name, i, list) => name && list.indexOf(name) === i);
}

// the theme values: computed without the inline overrides of the configurator
function readDefaults(): void {
    const list = names();
    const inline: Record<string, string> = {};
    list.forEach(name => {
        inline[name] = root.style.getPropertyValue(name);
        root.style.removeProperty(name);
    });
    const style = getComputedStyle(root);
    list.forEach(name => defaults[name] = style.getPropertyValue(name).trim());
    list.forEach(name => {
        if (inline[name]) {
            root.style.setProperty(name, inline[name]);
        }
    });
}

function toUnit(value: string, unit: string): number {
    const n = parseFloat(value);
    if (isNaN(n)) {
        return 0;
    }
    if (unit === "px" && /rem$/.test(value)) {
        return n * 16;
    }
    if (unit === "rem" && /px$/.test(value)) {
        return n / 16;
    }
    return n;
}

function toHex(color: string): string | null {
    const probe = document.createElement("span");
    probe.style.color = color;
    document.body.appendChild(probe);
    const computed = getComputedStyle(probe).color;
    probe.remove();
    // only possible for sRGB results
    const rgb = /^rgba?\(/.test(computed) ? computed.match(/[\d.]+/g) : null;
    return rgb && rgb.length >= 3
        ? "#" + rgb.slice(0, 3).map(c => ("0" + Math.round(parseFloat(c)).toString(16)).slice(-2)).join("")
        : null;
}

/**
 * The CSS of the changes, split like the theme build: literal values on :root, values with var() also on
 * [data-p-scope] (resolved per scope).
 */
function snippet(): string {
    const literal: string[] = [];
    const referencing: string[] = [];
    const add = (name: string, value: string): void => {
        (/var\(/.test(value) ? referencing : literal).push(`    ${name}: ${value};`);
    };
    const primary = tokens[PRIMARY];
    if (primary) {
        add(PRIMARY, primary);
    }
    names().forEach(name => {
        const value = tokens[name];
        if (value !== undefined && value !== defaults[name]) {
            add(name, value);
        }
    });
    const css: string[] = [];
    if (literal.length || referencing.length) {
        css.push("/* literal values on :root (they inherit into scopes and density areas), var() references also on [data-p-scope] */");
    }
    if (literal.length) {
        css.push(":root {", literal.join("\n"), "}");
    }
    if (referencing.length) {
        css.push((literal.length ? "\n" : "") + ":root, [data-p-scope] {", referencing.join("\n"), "}");
    }
    if (settings.scheme) {
        css.push((css.length ? "\n" : "") + `:root {\n    color-scheme: ${settings.scheme};\n}`);
    }
    if (settings.density) {
        css.push((css.length ? "\n" : "") + `/* density: <html data-p-density="${settings.density}"> */`);
    }
    return css.length ? css.join("\n") : "/* no changes: the theme defaults are used */";
}
