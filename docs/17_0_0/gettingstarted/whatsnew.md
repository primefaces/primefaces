# What is new?

This page contains a list of big features. Please check the GitHub issues for all changes.

## 17.0.0

### PrimeFaces

Look into [migration guide](https://primefaces.github.io/primefaces/17_0_0/#/../migrationguide/17_0_0) for more enhancements and changes.

* Theming
    * New [token based theming](/core/theming.md) with the themes Aura, Lara, Nora, Material, Metal and Glass: pure CSS design tokens, light and dark mode, primary color, density and icons customizable with CSS variables. The themes are part of the `primefaces` jar and replace the SASS based themes (`primefaces-themes`).
    * Works together with [Tailwind CSS](/core/tailwind.md) v4: the utilities use the tokens of the theme.
    * [User settings](/core/theming.md?id=user-settings) (`primefaces.THEME_CONFIGURATOR`): color scheme, density, input style and tokens chosen by the user are applied before the first paint, preset and direction come from cookies. The composite component [themeConfigurator](/core/theming.md?id=theme-configurator) (`xmlns:pc="jakarta.faces.composite/primefaces"`) lets the user change them; `#{p:theme()}` and `#{p:dir()}` return the preset and direction of the request.
* Accessibility
    * The [preferences of the user](/core/theming.md?id=user-preferences-and-accessibility) are respected without configuration: light or dark mode, reduced motion (also for JavaScript animations), reduced transparency and the contrast themes of Windows, where selection, focus and icons stay visible.
    * Small icon controls have a hit area of at least 24px (WCAG 2.2).
* Live reload
    * The page is reloaded in the browser when one of its XHTML, CSS or JavaScript files was changed; stylesheets are replaced without a reload, errors, also of AJAX requests, are shown in an overlay. Enabled by default in the project stage `Development`, can be disabled with the context param `primefaces.LIVE_RELOAD`, see [Live Reload](/core/livereload.md).
* AI coding agents
    * `llms.txt` and a generated taglib JSON (all tags with attributes, facets and AJAX events) for AI coding agents, plus a sample `AGENTS.md`, see [AI Coding Agents](/gettingstarted/agents.md).
* Maven plugin
    * The new goals `check-tags` and `check-el` report unknown tags, attributes, values, facets and events in XHTML pages and mistakes in EL expressions at build time, see [Maven Plugin](/gettingstarted/mavenplugin.md).
* MoveScriptsToBottom
    * Scripts with the attribute `data-p-no-move` are not moved to the bottom.
* Style classes
    * The style classes of the components use the prefix `p-` instead of the jQuery UI prefix `ui-` (e.g. `ui-widget` -> `p-component`, `ui-state-active` -> `p-state-active`, `ui-datatable` -> `p-datatable`), only the Grid CSS (`ui-g`, `ui-grid`, ...) keeps its names, see [migration guide](https://primefaces.github.io/primefaces/17_0_0/#/../migrationguide/17_0_0?id=style-classes).
* Client side components
    * The client side API is `PrimeFaces.component` (e.g. `PrimeFaces.component.DataTable`) instead of `PrimeFaces.widget`, the instances are in `PrimeFaces.components`; the old names are deprecated aliases, see [Client Side Components](/core/components.md).
    * The name of the client side component is set with the new attribute `ref` (e.g. `<p:dialog ref="dlg">`), `widgetVar` is deprecated.
* jQuery UI removed
    * PrimeFaces does not ship jQuery UI and jQuery UI Touch Punch anymore. Drag and drop, sorting and resizing are PrimeFaces' own implementation based on pointer events (mouse, pen and touch): `PrimeFaces.interactions`; positioning and effects are `PrimeFaces.utils.position` and `PrimeFaces.effects` (Web Animations API), see [migration guide](https://primefaces.github.io/primefaces/17_0_0/#/../migrationguide/17_0_0?id=jquery-ui).
    * The resource `jquery/jquery-plugins.js` was removed, its remaining jQuery extensions are part of `core.js`.
    * The jQuery TouchSwipe plugin was removed, swipe and long tap are `PrimeFaces.interactions.swipe` (pointer events).
* PrimeIcons removed
    * PrimeFaces does not ship PrimeIcons anymore, applications that use `pi pi-*` classes add the icon font themselves, see [Font Icons](/core/fonticons.md).
    * The icons the components draw themselves can be used in applications as well: `icon="p-icon p-icon-trash"`, see [PrimeFaces Internal Icons](/core/fonticons.md?id=primefaces-internal-icons).
* Calendar removed
    * `p:calendar` (based on the jQuery UI datepicker) was removed, use [DatePicker](/components/datepicker.md) instead, see [migration guide](https://primefaces.github.io/primefaces/17_0_0/#/../migrationguide/17_0_0?id=calendar).
* Tag
    * Added `outlined` property to display the tag with an outlined style.
* SelectOneButton, SelectManyButton
    * Added `layout="separated"` to display the options as individual buttons with a gap, see [SelectOneButton](/components/selectonebutton.md?id=separated-layout).
* SplitButton
    * The first menu item is used as the default command if the SplitButton has no own value, icon or command, see [SplitButton](/components/splitbutton.md?id=first-item-as-default).
* TreeTable
    * Added `stripedRows` property to display striped rows, like DataTable.
* Tree, TreeTable
    * Added `nodeKey` property (or `TreeNode#setNodeKey`): nodes are identified by a key instead of their position. Inputs and actions reach the right node and the selection is kept when the model is loaded again, see [Node keys](/components/tree.md?id=node-keys).
    * The row key of a node is called node path now, e.g. `data-nodepath` in the browser.
    * Added `DefaultTreeNode.builder()` to create trees, also from hierarchical data, and with lazy loaded children.
    * The children of lazy nodes are only loaded when the node is expanded, not anymore by filtering, sorting or exporting.
    * Checkbox selection works with every `TreeNode`, `CheckboxTreeNode` is not required anymore. `TreeSelection` selects nodes in Java including their children and parents.
    * `TreeDragDropEvent` returns the nodes in the target tree with `getDroppedNode()` / `getDroppedNodes()`.
* DataTable, TreeTable, DataView
    * A loading bar is shown at the top and the rows fade while paging, sorting or filtering (DataView: paging and layout change) takes longer than 250 ms. The component gets `p-state-loading` and `aria-busy="true"` while the request runs; paging is ignored until it is done.
* AutoComplete, SelectOneMenu, SelectOneListbox, SelectManyMenu
    * Row variants `p-rows-striped` (list and table mode), `p-rows-gridlines`, `p-rows-sm` and `p-rows-lg` (table mode with `p:column` children), set with `panelClass` (AutoComplete, SelectOneMenu) or `styleClass` (SelectOneListbox, SelectManyMenu).
* SelectManyMenu
    * Added `showToggleAll` property to display a checkbox that selects or unselects all items, and `showSelectionCount` property to display the number of selected items.
* Dialog Framework
    * Added AJAX event `dialogClose` to CommandButton, CommandLink and MenuItem, fired when the user closes the dialog without returning a value, see [Dialog Framework](/core/dialogframework.md?id=dialog-closed-by-the-user).
* Media
    * Added `title` property (accessible name of the `object` element) and `fallback` facet (content shown when the media cannot be displayed).
* DatePicker
    * Added `builtInValidation` property to skip the server side validation of `mindate` / `maxdate`, `disabledDates`, `enabledDates`, `disabledDays` and the order of the range dates.
* PickList
    * Transfer and move up/down/top/bottom actions are announced to screen readers (e.g. "Moved to Target: 2", "Moved Up: 1") including the number of moved items, the texts are the new aria labels `movedToTarget`, `movedToSource`, `movedUp`, `movedDown`, `movedTop` and `movedBottom`, see [PickList](/components/picklist.md).
* New components
    * [Deferred](/components/deferred.md): loads its content via AJAX after the page was rendered, when it becomes visible or on demand, and shows a placeholder until then. It replaces the deferred loading of `p:outputPanel`, which is deprecated.
    * [InputOtp](/components/inputotp.md): input for one-time passwords and PINs, one input per character.
    * [InputPhone](/components/inputphone.md): input for international phone numbers with a country selector, the value is the number in the E.164 format, validated in the browser (also with client side validation) and, with Google's libphonenumber, on the server.
    * [TriStateManyCheckbox](/components/tristatemanycheckbox.md): group of checkboxes with three states each, the value is a Map of the item values to their states (moved from PrimeFaces Extensions).
    * [Callback](/components/callback.md): client behavior that executes JavaScript on an event of a component instead of an AJAX request (moved from PrimeFaces Extensions as `pe:javascript`).
