# Migrating a PrimeFaces template to PrimeFaces 17

Applications based on a PrimeFaces premium template (Ultima, Diamond, Apollo, Freya, ...) need a one-time migration of
the template for PrimeFaces 17. This page describes what changes, the steps of the migration and what to watch out
for. It was verified by migrating Ultima and Diamond; templates differ in names and structure, so map each step to what
your template contains.

Read first: the [migration guide 16.0.0 -> 17.0.0](../migrationguide/17_0_0.md) for the changes of the components and
[Theming](../17_0_0/core/theming.md) for the new themes.

## What changes

PrimeFaces 17 replaces the SASS themes with design token themes. A template that shipped its own copy of a PrimeFaces
theme becomes a pure layout on top of the PrimeFaces tokens:

| Before (16) | After (17) |
| --- | --- |
| Own copy of the PrimeFaces theme (SASS), compiled per color and per light / dim / dark (`primefaces-<template>-<color>[-dim\|-dark]`) | Removed. A built-in preset with token overrides |
| Component color = selected theme | One token: `--p-primary-base` |
| Layout / demo CSS compiled per scheme (`layout-light.css`, `layout-dark.css`, ...) | One stylesheet each, on top of the tokens, light and dark via `light-dark()` |
| Dark mode, input style, ripple, RTL and component color in the template configurator (server state, stylesheet switching) | `pc:themeConfigurator`; the template only adds its layout options |
| Own ripple | Provided by PrimeFaces |
| Own PrimeIcons copy | PrimeIcons WebJar |

## What you get

* Less code to maintain: no theme copy, no SASS build, plain CSS.
* Light, dark and system mode without reload, chosen by the user and kept across visits.
* Future PrimeFaces upgrades don't need a template theme update anymore; after this migration the normal migration
  guides apply.

## Starting point

This guide is based on the latest 16.x versions of the templates. PrimeTek doesn't release new template versions for
PrimeFaces 17. If your application is based on an older template version, first update it to the 16.x version; if you
don't have it, you can purchase it from PrimeTek via [contact@primetek.com.tr](mailto:contact@primetek.com.tr).

## Recommendations

| Topic | Recommendation |
| --- | --- |
| Preset | Material style templates (e.g. Ultima) start from `material`, the others from `aura`. |
| Color scheme | Keep the PrimeFaces default `light dark` (follows the system setting). Only standalone pages with fixed colors (e.g. landing) stay light. |
| Dim mode | No equivalent in 17, use dark. |
| Component colors | The colors of `pc:themeConfigurator` instead of the template's own color list. |
| Input style | Keep the template's default: filled -> `class="p-input-filled"` on `<html>`. |
| RTL | Only if the template has RTL CSS; otherwise disable the direction in the configurator. |
| Menu / topbar themes, menu mode | Stay server side in the template's settings bean, as today. |
| Dark menu | Every menu / topbar theme gets a dark variant from the template's former dark theme. |
| PrimeFlex 3 | Can stay; its color utilities need aliases for the old theme variables (step 6). |
| SASS | Remove it, including the SASS Maven plugin: the layout becomes plain CSS with custom properties and CSS nesting (step 5). |
| `widgetVar` | Can stay (deprecated, still works). |

## Steps

### 1. Know your template

Each template is organized a bit differently. Before changing anything, it helps to know where things are:

* Which bean holds the layout settings (often `app` or `guestPreferences`), and which of its settings are about the
  theme (scheme, component color, input style, ripple, RTL) and which about the layout (menu mode, menu / topbar
  themes)?
* Where is the theme copy (`resources/primefaces-<template>-*` and the theme SASS sources), and which stylesheets are
  built per scheme?
* Does the template ship its own ripple or a copy of PrimeIcons?
* Which pages have their own `<html>` (login, error, landing, ...)?
* Which logos and images change with the scheme or the menu / topbar theme?
* Does the template support RTL, what is its default input style, root font size and font?
* Where do the charts get their colors from?

### 2. Build and web.xml

* Upgrade PrimeFaces to 17 and Java to 17, remove `primefaces-themes` if present.
* `primefaces.THEME`: the preset instead of the template theme (no EL anymore).
* Remove `primefaces.DIR`: the direction comes from the user setting.
* Enable the user settings (see [User settings](../17_0_0/core/theming.md#user-settings)):

  ```xml
  <context-param>
      <param-name>primefaces.THEME_CONFIGURATOR</param-name>
      <param-value>true</param-value>
  </context-param>
  ```

### 3. Remove the theme copy

* Delete the template's copy of the PrimeFaces theme: the `primefaces-<template>-*` folders and the theme SASS sources.
* Delete the template ripple (scripts, styles, `data-p-ripple` attributes, ripple classes and spans). PrimeFaces has its
  own ripple for its components.
* Replace PrimeIcons copies and their `@font-face` rules with the PrimeIcons WebJar, see
  [PrimeIcons](17_0_0.md#primeicons).
* Keep the template fonts: PrimeFaces doesn't ship any `@font-face`.

Everything else of the template stays: the layout styles (menu, topbar, content, ...), the layout JavaScript, images
and fonts. For Freya, for example:

| Folder | What happens |
| --- | --- |
| `freya-layout/css/layout-light.scss`, `layout-dark.scss` | Replaced by one plain `layout.css` (step 5) |
| `freya-layout/css/primeicons.css`, `freya-layout/icons` | Deleted |
| `freya-layout/js`, `freya-layout/images` | Stay |
| `sass/layout` | Converted to plain CSS on top of the tokens (step 5) |
| `sass/variables/layout` | Replaced by CSS custom properties (step 5) |
| `sass/theme`, `sass/variables/theme`, `sass/overrides/_theme_*` | Deleted, replaced by token overrides (step 4) |
| `sass/overrides/_layout_*` | Own layout changes, converted to CSS like the layout |
| `primefaces-freya-*` | Deleted |
| SASS Maven plugin in the `pom.xml` | Removed |

### 4. Recreate the component look with tokens

The look of the components is now set with tokens on top of the preset, never by copying component CSS
(see [Overriding tokens](../17_0_0/core/theming.md#overriding-tokens)). The tokens have three levels: palettes
(`--p-blue-500`, `--p-surface-200`), semantic tokens (`--p-primary-color`, `--p-form-field-border-color`) and component
tokens (`--p-button-*`, `--p-datatable-*`). Override semantic tokens to change all components, component tokens for
single ones. Literal tokens are overridden on `:root`, tokens that reference other tokens on `:root, [data-p-scope]`
(see [Scoped overrides](../17_0_0/core/theming.md#scoped-overrides)).

```css
:root {
    --p-primary-base: #3f51b5;
    --p-border-radius-md: 4px;
    --p-typography-font-family: Roboto, sans-serif;
}

:root, [data-p-scope] {
    --p-button-border-radius: 4px;
}
```

Check against the template demo:

* **Primary color and radius** of the template.
* **Font family**: `aura`, `lara` and `nora` inherit the font of the page, set the template font.
* **Font size**: the presets size the components relative to the root font size; templates with a smaller root font
  size (e.g. 14px) get too small components until the typography tokens are adjusted.
* **Surfaces**: the surface palette (`--p-surface-0` to `--p-surface-950`) defines the backgrounds in light and dark
  mode at once. Setting it to the grey scale of the template gives the same backgrounds.
* **Preset details**: `material` follows Material 3 (pill buttons, surfaces tinted with the primary color); Material 2
  templates set the button radius and padding and neutral surfaces.

The theme configurator and the token reference (`/theming/tokens.xhtml`) of the showcase help to find the right tokens.
Only what can't be expressed with tokens becomes a small selector override on `p-*` classes.

### 5. Replace SASS with plain CSS on top of the tokens

The template layout was SASS, compiled per scheme. With the tokens, custom properties, CSS nesting, `light-dark()` and
`color-mix()` it doesn't need SASS anymore. Remove SASS and the SASS Maven plugin, and turn the layout into plain CSS:

* One stylesheet instead of one per scheme (`layout-light.scss` + `layout-dark.scss` -> `layout.css`, the same for
  demo styles); update the references. The partials can be merged into it or stay a few separate CSS files.
* SASS nesting stays as CSS nesting; mixins, loops and `@extend` are written out.
* SASS variables (`$bodyBgColor`, ...) become tokens or own custom properties (`--layout-body-bg`, ...), declared once.
  This also removes the `!default` chain between the variable files per scheme.

For the parts that differ between light and dark there are two ways, and they can be combined:

* **Custom properties with `light-dark()`** (recommended for colors): the value follows the color scheme of the page,
  the system setting and dark areas inside a light page, without JavaScript.

  ```css
  :root {
      --layout-body-bg: light-dark(var(--p-surface-50), var(--p-surface-950));
      --layout-divider-color: var(--p-content-border-color);
  }

  .layout-wrapper {
      background: var(--layout-body-bg);
  }
  ```

* **Selectors for light and dark**: a small script marks `<html>` with the effective scheme (see step 7), and the
  styles select it. This works for everything, also images, shadows and borders that only exist in one scheme, and
  can keep the exact values of the former light and dark variable files.

  ```css
  html[data-dark=true] .layout-wrapper {
      background: #3e4754;
  }
  ```

Then:

* Map the template variables by meaning to tokens, so the layout also follows the colors chosen in the theme
  configurator. The names differ from template to template:

  | Meaning | Token |
  | --- | --- |
  | Page background | `light-dark(var(--p-surface-50), var(--p-surface-950))` |
  | Text / muted text | `var(--p-text-color)` / `var(--p-text-muted-color)` |
  | Card / content background | `var(--p-content-background)` |
  | Divider / border | `var(--p-content-border-color)` |
  | Hover | `var(--p-content-hover-background)` |
  | Accent / primary | `var(--p-primary-color)` |

  The token reference of the showcase lists the others (overlays, highlight, tooltip, typography, ...).

* Colors that differ between light and dark use `light-dark(<light>, <dark>)`. A border that exists only in one scheme
  becomes e.g. `1px solid light-dark(transparent, var(--p-content-border-color))`.
* SASS color functions become CSS: `rgba($x, .7)` -> `color-mix(in srgb, var(--x) 70%, transparent)`, `darken()` on
  the accent -> a token like `--p-primary-hover-color`.
* Custom properties can't be used in `@media` queries: breakpoints become literals.
* Menu and topbar themes become classes that only set custom properties (`--menu-bg-color`, `--menu-text-color`, ...),
  used by one generic menu / topbar style. Only colors go into `light-dark()`; the dark value comes from the former dark
  theme of the template.
* Remove `color-scheme` declarations from menu / topbar theme classes: in 17 they switch all components below that
  element.
* RTL selectors (`.layout-rtl`) become `[dir=rtl]`. Remove RTL rules for PrimeFaces components that PrimeFaces mirrors
  itself (e.g. the breadcrumb separator).
* Selectors on PrimeFaces classes move from `ui-*` to `p-*`; the grid CSS (`ui-g*`) keeps its names. Most
  `!important` can go, PrimeFaces CSS is in cascade layers.
* The template's own CSS variables are often also used by the demo styles and JavaScript; replace them everywhere.

### 6. Aliases for PrimeFlex and the demo styles

PrimeFlex 3 color utilities (`surface-card`, `text-color`, `text-green-500`, ...) and the demo styles use the
variables of the old themes (`--primary-color`, `--text-color`, `--surface-card`, `--surface-border`, the palettes like
`--blue-500`, ...). Define them once as aliases of the matching tokens, e.g.
`--text-color: var(--p-text-color);`.

### 7. Template pages

Apply to the template and to every page with its own `<html>`:

* Reference the single stylesheets, remove ripple and theme related includes.
* Set the defaults on `<html>`: `dir="#{p:dir()}"` if the template supports RTL, `class="p-input-filled"` if its
  default input style is filled (it must be on `<html>`, otherwise the configurator can't switch it).
* Standalone pages with fixed colors (e.g. landing) get `color-scheme: light`.
* Logos and images that depend on the color scheme are switched on the client, the server doesn't know whether the user
  chose light, dark or system. A small script in the head that marks `<html>` with the effective scheme (e.g.
  `data-dark="true"`), updated on the `p-theme-change` event and on changes of the system setting, lets CSS switch
  them. Logos that also depend on the
  menu / topbar theme need both.
* `<meta name="theme-color">` needs real colors instead of a theme name.

### 8. Configurator and settings bean

* Replace the theme related parts of the template configurator (layout mode light / dark, input style, ripple, RTL,
  component theme) with `pc:themeConfigurator`
  (see [Theme configurator](../17_0_0/core/theming.md#theme-configurator)):

  ```xml
  <pc:themeConfigurator mode="inline" presets="" export="false"/>
  ```

  Color scheme, input style, density and colors are stored in the browser and applied without a request; a change of
  the direction reloads the page. The configurator needs more room than the config panel of most templates offers, so
  plan to widen it.
* Keep the layout options of the template (menu mode, menu and topbar themes, ...) next to it; show the menu themes in
  dark mode too.
* Remove the replaced properties, converters, logo and stylesheet logic from the settings bean and the replaced
  functions from the configurator JavaScript. The AJAX calls of the remaining layout options often still refer to the
  removed parts and need to be cleaned up as well.
* Replace remaining RTL expressions of the bean with `#{p:dir()}`.

### 9. Menu component and JavaScript

The template menu is a custom component. Adapt it to the 17 APIs (see
[Custom components and renderers](../migrationguide/17_0_0.md#custom-components-and-renderers) and
[Own JavaScript](../migrationguide/17_0_0.md#own-javascript)):

* The `Widget` interface is replaced by `PrimeClientComponent`.
* The resource `jquery/jquery-plugins.js` was removed.
* `ui-*` classes in the rendered markup become `p-*`, ripple markup is removed.
* `PrimeFaces.widget.BaseWidget` is `PrimeFaces.component.BaseComponent`.

jQuery UI is not shipped anymore; most template scripts only use plain jQuery and are not affected.

### 10. Pages

The application pages follow the [migration guide](../migrationguide/17_0_0.md): style classes (`ui-*` -> `p-*`),
removed attributes and components. Watch out for:

* classes in less obvious places: `*StyleClass` attributes, search expressions like `@(.ui-...)`, `<style>` blocks,
  strings in Java and JavaScript,
* classes that are not renamed 1:1: `ui-widget*` -> `p-component*`, icon classes -> the icon class of the component,
* classes the components look for (e.g. on confirm dialog buttons or float labels), which fail silently,
* removed icon attributes, set by icon tokens instead,
* components and attributes removed in earlier versions (e.g. the old chart components), which only fail at runtime.

### 11. Charts

Charts don't follow the tokens by themselves:

* Set the colors in JavaScript (chart extenders, own Chart.js code) from the tokens `--p-text-color`,
  `--p-text-muted-color`, `--p-content-border-color`.
* Reading a token with `getPropertyValue()` can return a `light-dark()` expression instead of a color, which chart
  libraries can't parse; the actual color has to be resolved first.
* Re-render the charts on the `p-theme-change` event and on changes of the system color scheme; AJAX based refreshes of
  the template are no longer needed.

### 12. Test

* Search the sources for leftovers: `ui-` classes (except `ui-g*` and the responsive grid classes), old theme
  variables without definition, removed resources (`jquery-plugins.js`, PrimeIcons copies, per scheme stylesheets) and
  removed bean properties.
* Check that the preset stylesheet loads, and that there are no errors in the browser console, no missing resources and
  no "unknown theme" warning in the server log.
* Check every page in light, dark and system mode, every menu mode and menu / topbar theme, RTL, input styles, mobile
  width, and that the settings survive a reload.
* Compare dialogs, forms, tables and dashboards with the old template demo and adjust the token overrides.

## What drives the effort

The plain template is the smaller part. The effort mainly depends on the application built on it:

* How much the template theme or the components were customized, and how much own CSS overrides PrimeFaces by
  selector.
* Changes to the template's menu, layout JavaScript and configurator.
* Own charts, dashboards and other parts with colors in code.
* Own JavaScript and UI tests that select PrimeFaces markup.
* Pages that still use components or attributes removed in earlier PrimeFaces versions.

## Typical pitfalls

* The components don't look like the template right away: font size, font family, surfaces and radius need token
  overrides.
* The dark mode logic of the template (logos, menu themes, charts) runs on the server and has to move to the client.
* A `color-scheme` in a menu or topbar theme turns every component inside dark.
* Search and replace of `ui-` with `p-` is not enough: some classes are renamed differently, some are only used by
  JavaScript or tests and fail silently.
* Removals of earlier PrimeFaces versions only show up at runtime, not in the build.
* The theme configurator stores its settings in the browser: without `primefaces.THEME_CONFIGURATOR` they are lost on
  the next page.
