# CommandLink

CommandLink extends standard Jakarta Faces commandLink with Ajax capabilities.

## Getting Started with CommandLink
CommandLink is used just like the standard h:commandLink, difference is form is submitted with
ajax by default.


```java
public class BookBean {
    public void saveBook() {
    //Save book
    }
}
```
```xhtml
<p:commandLink action="#{bookBean.saveBook}">
    <h:outputText value="Save" />
</p:commandLink>
```

## Icon
An icon is added as child. While an Ajax request of the link is running, the loading spinner takes the place of the icon.
PrimeIcons and FontAwesome Free icons are recognized, icons of other icon fonts are marked with the `p-custom-icon`
style class (otherwise the spinner follows the text), see [Font Icons](/core/fonticons.md). If the link contains several
icons, the spinner replaces the first one.

```xhtml
<p:commandLink action="#{bookBean.saveBook}">
    <i class="fa-solid fa-floppy-disk"></i> Save
</p:commandLink>

<p:commandLink action="#{bookBean.saveBook}">
    <i class="p-custom-icon bi bi-floppy"></i> Save
</p:commandLink>
```

## Client Side API
Component: `PrimeFaces.component.CommandLink`

| Method | Params | Return Type | Description |
| --- | --- | --- | --- |
| disable() | - | void | Disables the link.
| enable() | - | void | Enables the link.

## Skinning
CommandLink renders an HTML anchor element that `style` and `styleClass` attributes apply.
Following is the list of structural style classes;

| Class | Applies |
| --- | --- |
| .p-custom-icon | Icon of another icon font inside of the link, set by the application; replaced by the spinner while loading.
| .p-state-loading | Anchor element; when `disableOnAjax` is set and an Ajax request triggered by the link is in progress.
