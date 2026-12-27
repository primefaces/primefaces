# SplitButton

SplitButton displays a command by default and additional ones in an overlay.

## Getting started with SplitButton
SplitButton usage is similar to a regular commandButton. Additional commands are placed inside
the component and displayed in an overlay. In example below, clicking the save button invokes save
method of the bean and updates messages. Nested options defined as menuitems do ajax, non-ajax
requests as well as regular navigation to an external url.

```xhtml
<p:splitButton value="Save" action="#{buttonBean.save}" update="messages" icon="pi pi-save">
    <p:menuitem value="Update" action="#{buttonBean.update}" update="messages" icon="pi pi-refresh"/>
    <p:menuitem value="Delete" action="#{buttonBean.delete}" ajax="false" icon="pi pi-times"/>
    <p:divider />
    <p:menuitem value="Homepage" url="http://www.primefaces.org" icon="pi pi-external-link"/>
</p:splitButton>
```

## First Item as Default
If the SplitButton has no own value, icon or command, the first menu item is used as default, e.g. when the available
commands depend on the state of the page. The first rendered item provides the value, icon, title, disabled state and
command of the button and is not shown in the menu.

```xhtml
<p:splitButton>
    <p:menuitem value="Publish" action="#{buttonBean.publish}" update="messages" rendered="#{buttonBean.publishable}"/>
    <p:menuitem value="Save" action="#{buttonBean.save}" update="messages" icon="pi pi-save"/>
    <p:menuitem value="Delete" action="#{buttonBean.delete}" update="messages" icon="pi pi-times"/>
</p:splitButton>
```

* This only applies if none of `value`, `icon`, `action`, `actionListener` and `onclick` is set, and there is no action
listener, `click` behavior (e.g. `p:ajax`) or `p:overlayPanel` inside the SplitButton. An attribute with an expression
counts as set, even if its current value is `null`.
* `title`, `ajax`, `update`, `process` and the other AJAX attributes of the SplitButton are ignored, the ones of the item are used.
* If the first item is disabled, the button is disabled, the other items are still available in the menu.
* The dropdown button is not rendered when there is only one item. If there is no item, only the empty container is
rendered, so the SplitButton can still be updated.
* Items in a `p:submenu` and items of a `model` are supported, items with custom content are never used as default.
* `p:confirm` and the dialog framework events of the item work as usual.
* If the item is a link (`url` or `outcome`), its `onclick` runs before the navigation. As with `p:button`, a `return` in it,
e.g. `onclick="return confirm('Leave?')"`, always prevents the navigation, use `if (!confirm('Leave?')) return false;` instead.

## Client Side API
Component: `PrimeFaces.component.SplitButton`

| Method | Params | Return Type | Description |
| --- | --- | --- | --- |
| show() | - | void | Displays overlay.
| hide() | - | void | Hides overlay.
| disable() | - | void | Disables the button.
| enable() | - | void | Enables the button.

## Skinning
SplitButton renders a container element which `style` and `styleClass` applies. Following is the list of
structural style classes;

| Class | Applies |
| --- | --- |
| .p-splitbutton | Container element.
| .p-button | Button element
| .p-splitbutton-menubutton | Dropdown button
| .p-button-text-only | Button element when icon is not used
| .p-button-text | Label of button
| .p-menu | Container element of menu
| .p-menu-list | List container
| .p-menuitem | Each menu item
| .p-menuitem-link | Anchor element in a link item
| .p-menuitem-text | Text element in an item

As skinning style classes are global, see the main theming section for more information.

