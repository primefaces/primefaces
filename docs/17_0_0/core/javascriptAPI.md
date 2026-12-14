# Javascript API

PrimeFaces renders unobtrusive JavaScript which cleanly separates behavior from the HTML. Client side engine is powered
by jQuery.

The available methods and constants are fully documented,
[click here to access the JavaScript API Docs](jsdocs/index.html).

To enable features such as code autocompletion or type checking, a type declaration file (`*.d.ts`) is available as
well:

* Install it via NPM (`npm install -D primefaces`) or via yarn `yarn add -D primefaces`.
* Use it either with a
  [triple-slash directive](https://www.typescriptlang.org/docs/handbook/triple-slash-directives.html#-reference-path-):
  `/// <reference path="./path/to/PrimeFaces.d.ts" />`
* Or by adding `primefaces` to the `compilerOptions.types` array in the `tsconfig.json`.
* Alternatively, you can also download the type declarations file directly from here:
  [main](../PrimeFaces.d.ts) and [sub](../PrimeFaces-module.d.ts)

## PrimeFaces Core (PrimeFaces.*)

[PrimeFaces](jsdocs/classes/Core.html) is the main JavaScript object providing utilities and namespace.

| Method | Description |
| --- | --- |
[PrimeFaces.addSubmitParam(el, name, param)](jsdocs/classes/Core.html#addsubmitparam) | Adds request parameters dynamically to the element.
[PrimeFaces.changeTheme(theme)](jsdocs/classes/Core.html#changetheme) | Changes theme on the fly with no page refresh.
[PrimeFaces.debounce(fn, delay)](jsdocs/classes/Core.html#debounce) | Creates a debounced version of the provided function that delays invoking the function until after the specified delay. The debounced function will only execute once the delay has elapsed and no additional function calls were made. Each new function call resets the delay timer.
[PrimeFaces.deleteCookie(name, cfg)](jsdocs/classes/Core.html#deletecookie) | Deletes a cookie with given and and options.
[PrimeFaces.escapeClientId(id)](jsdocs/classes/Core.html#escapeclientid) | Escaped Jakarta Faces ids with semi colon to work with jQuery.
[PrimeFaces.getCookie(name)](jsdocs/classes/Core.html#getcookie) | Returns cookie with given name.
[PrimeFaces.getComponentById(clientid)](jsdocs/classes/Core.html#getcomponentbyid) | Returns the component instance from the client id
[PrimeFaces.getComponentsByType(type)](jsdocs/classes/Core.html#getcomponentsbytype) | Returns an array of component instances of the specified type, where type is any concrete class of [`PrimeFaces.component.*`](jsdocs/modules/component.html).
[PrimeFaces.info(msg)](jsdocs/classes/Core.html#info), [debug(msg)](jsdocs/classes/Core.html#debug), [warn(msg)](jsdocs/classes/Core.html#warn), [error(msg)](jsdocs/classes/Core.html#error) | Client side log API.
[PrimeFaces.queueTask(fn, delay)](jsdocs/classes/Core.html#queuetask) | Queues a microtask if delay is 0 or less and setTimeout if > 0.
[PrimeFaces.scrollTo(scrollTarget, duration, topOffset)](jsdocs/classes/Core.html#scrollto) | Scrolls to a component with given client id or jQuery element. The scroll animation can be customized with a duration and an optional offset from the top of the target element.
[PrimeFaces.setCookie(name, value, cfg)](jsdocs/classes/Core.html#setcookie) | Sets a cookie with given name, value and options. e.g. PrimeFaces.setCookie('name', 'test'); PrimeFaces.setCookie('name','test',{expires:7, path:'/'}) Second example creates cookie for entire site that expires in 7 days.
[PrimeFaces.setGlobalLocaleValue(name, value)](jsdocs/classes/Core.html#setgloballocalevalue) | Overwrites the given locale setting for all locales: PrimeFaces.setGlobalLocaleValue('firstDayOfWeek', 1);
[PrimeFaces.skinInput(input)](jsdocs/classes/Core.html#skininput) | Progressively enhances an input element with theming.


## PrimeFaces Utilities (PrimeFaces.utils.*)

[PrimeFaces.utils](jsdocs/classes/Utils.html) is the namespace for various utilities needed by PrimeFaces.

| Method | Description |
| --- | --- |
[PrimeFaces.utils.isVisibleInViewport(element, offset)](jsdocs/classes/Utils.html#isvisibleinviewport) | Checks if an element is currently visible within the browser viewport, with an optional offset. Returns true if the element is visible within the viewport, false otherwise.
[PrimeFaces.utils.disableAnimations()](jsdocs/classes/Utils.html#disableanimations) | Disables all CSS and jQuery animations.
[PrimeFaces.utils.enableAnimations()](jsdocs/classes/Utils.html#enableanimations) | Enables all CSS and jQuery animations.
[PrimeFaces.utils.killswitch()](jsdocs/classes/Utils.html#killswitch) | Killswitch that stops all AJAX requests, running Pollers and IdleMonitors.
[PrimeFaces.utils.position(element, options)](jsdocs/classes/Utils.html#position) | Positions an element relative to another element, a mouse event or the window, e.g. `PrimeFaces.utils.position($('#panel'), { my: 'left top', at: 'left bottom', of: $('#button'), collision: 'flipfit' })`. Replaces the jQuery UI `$.fn.position(options)`.
[PrimeFaces.utils.getTextSelection(element)](jsdocs/classes/Utils.html#gettextselection) | Gets the selection of a text input or textarea (`start`, `end`, `length`, `text`), `null` if the element doesn't support a text selection.
[PrimeFaces.utils.setTextSelection(element, start, end)](jsdocs/classes/Utils.html#settextselection) | Selects a range of the text of a text input or textarea, or places the caret when `end` is omitted.
[PrimeFaces.utils.replaceTextSelection(element, text)](jsdocs/classes/Utils.html#replacetextselection) | Replaces the selected text of a text input or textarea and places the caret after it.


## PrimeFaces Effects (PrimeFaces.effects.*)

[PrimeFaces.effects](jsdocs/classes/Effects.html) animates elements with effects (`blind`, `bounce`, `clip`, `drop`,
`explode`, `fade`, `fold`, `highlight`, `puff`, `pulsate`, `scale`, `shake`, `size`, `slide`, `transfer`), see
[Effect](../components/effect.md). It replaces the jQuery UI effects.

| Method | Description |
| --- | --- |
[PrimeFaces.effects.run(element, effect, options)](jsdocs/classes/Effects.html#run) | Runs an effect in the mode given by `options.mode` or in the default mode of the effect, e.g. `PrimeFaces.effects.run($('#msg'), 'pulsate', { times: 3 })`.
[PrimeFaces.effects.show(element, effect, options)](jsdocs/classes/Effects.html#show) | Shows an element with an effect, e.g. `PrimeFaces.effects.show($('#panel'), 'blind', { duration: 500 })`.
[PrimeFaces.effects.hide(element, effect, options)](jsdocs/classes/Effects.html#hide) | Hides an element with an effect.
[PrimeFaces.effects.toggle(element, effect, options)](jsdocs/classes/Effects.html#toggle) | Shows a hidden or hides a visible element with an effect.
[PrimeFaces.effects.stop(element)](jsdocs/classes/Effects.html#stop) | Finishes the running and queued effects of an element immediately.
[PrimeFaces.effects.register(effect, mode, implementation)](jsdocs/classes/Effects.html#register) | Registers a custom effect.


## PrimeFaces Interactions (PrimeFaces.interactions.*)

[PrimeFaces.interactions](jsdocs/classes/Interactions.html) makes elements draggable,
droppable, sortable and resizable with pointer events (mouse, pen and touch). It replaces the jQuery UI interactions,
the options, callbacks, `ui` arguments and events stay compatible, the CSS classes have the `p-` prefix
(`p-draggable-dragging`, `p-sortable-placeholder`, ...).

| Method | Description |
| --- | --- |
[PrimeFaces.interactions.draggable(element, options)](jsdocs/classes/Interactions.html#draggable) | Makes the elements draggable or updates their options, e.g. `PrimeFaces.interactions.draggable($('#panel'), { handle: '.header', containment: 'parent' })`.
[PrimeFaces.interactions.droppable(element, options)](jsdocs/classes/Interactions.html#droppable) | Makes the elements droppables or updates their options, e.g. `PrimeFaces.interactions.droppable($('#trash'), { accept: '.item', drop: fn })`.
[PrimeFaces.interactions.sortable(element, options)](jsdocs/classes/Interactions.html#sortable) | Makes the items of the elements sortable or updates their options, e.g. `PrimeFaces.interactions.sortable($('#list'), { items: 'li', update: fn })`.
[PrimeFaces.interactions.resizable(element, options)](jsdocs/classes/Interactions.html#resizable) | Makes the elements resizable or updates their options, e.g. `PrimeFaces.interactions.resizable($('#box'), { handles: 'e,s,se', minWidth: 100 })`.
[PrimeFaces.interactions.instance(element, type)](jsdocs/classes/Interactions.html#instance) | Gets the interaction of the first element, e.g. `PrimeFaces.interactions.instance($('#list'), 'sortable').cancel()`.
[PrimeFaces.interactions.enable(element, type)](jsdocs/classes/Interactions.html#enable) | Enables the interaction of the given type, e.g. `PrimeFaces.interactions.enable($('#list'), 'sortable')`.
[PrimeFaces.interactions.disable(element, type)](jsdocs/classes/Interactions.html#disable) | Disables the interaction of the given type.
[PrimeFaces.interactions.destroy(element, type)](jsdocs/classes/Interactions.html#destroy) | Removes the interaction of the given type.
[PrimeFaces.interactions.dragDrop.current](jsdocs/classes/Interactions.html#dragdrop) | The draggable or sortable that is dragged right now (formerly `$.ui.ddmanager.current`).

The jQuery plugins `$(element).draggable(...)`, `droppable(...)`, `sortable(...)` and `resizable(...)` of jQuery UI
do not exist anymore, see the migration guide.


## PrimeFaces Environment (PrimeFaces.env.*)

[PrimeFaces.env](jsdocs/classes/Environment.html) is the namespace for detecting the used client and features.

| Method | Description |
| --- | --- |
[PrimeFaces.env.mobile](jsdocs/classes/Environment.html#mobile) | If the used client is a mobile browes
[PrimeFaces.env.touch](jsdocs/classes/Environment.html#touch) | If the client supports touch
[PrimeFaces.env.ios](jsdocs/classes/Environment.html#ios) | If the client is iOS
[PrimeFaces.env.android](jsdocs/classes/Environment.html#android) | If the client is Android
[PrimeFaces.env.browser](jsdocs/classes/Environment.html#browser) | The detected browser and platform flags, e.g. `PrimeFaces.env.browser.safari` (formerly `$.browser`)
[PrimeFaces.env.prefersReducedMotion](jsdocs/classes/Environment.html#prefersreducedmotion) | If the client prefers reduced motion
[PrimeFaces.env.preferredColorSchemeDark](jsdocs/classes/Environment.html#preferredcolorschemedark) | If the client prefers dark color scheme
[PrimeFaces.env.preferredColorSchemeLight](jsdocs/classes/Environment.html#preferredcolorschemelight) | If the client prefers light color scheme
[PrimeFaces.env.getTheme()](jsdocs/classes/Environment.html#gettheme) | Gets the currently loaded PrimeFaces theme
[PrimeFaces.env.getThemeContrast()](jsdocs/classes/Environment.html#getthemecontrast) | Gets the current theme contrast mode (light or dark)


## PrimeFaces Component (PrimeFaces.component.*)

Contains custom [PrimeFaces component classes](jsdocs/modules/component.html) like;

- [PrimeFaces.component.DataTable](jsdocs/classes/component.DataTable.html)
- [PrimeFaces.component.VerticalTree](jsdocs/classes/component.VerticalTree.html)
- [PrimeFaces.component.Poll](jsdocs/classes/component.Poll.html)
- and more...

Most of the components have a corresponding client side component with same name.

_PrimeFaces.components_ is an object with all current component instances, with the key being the name of the component (`ref`).

`PrimeFaces.widget` and `PrimeFaces.widgets` are deprecated aliases of `PrimeFaces.component` and
`PrimeFaces.components` (same objects), as are the base classes `BaseWidget`, `DeferredWidget` and
`DynamicOverlayWidget` of `BaseComponent`, `DeferredComponent` and `DynamicOverlayComponent`.

## PrimeFaces AJAX (PrimeFaces.ajax.*)

See: [AJAX / JavaScript API](/core/ajaxJavascriptApi.md)

## PrimeFaces Client Side Validation (CSV) (PrimeFaces.validation.*)

See: [Client Side Validation](/core/csvJavascriptAPI.md)


