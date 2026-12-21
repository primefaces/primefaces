# Font Icons

Icon fonts are fonts that contain symbols and glyphs instead of letters or numbers.
They are popular for web designers since you can style them with CSS the same way as regular text.
Also, since they are vectors they are easily scale-able.
They are small, so they load quickly and they are supported in all browsers.

Every `icon` attribute of PrimeFaces takes plain style classes, so any icon font can be used, e.g. PrimeIcons,
FontAwesome, Material Symbols or Bootstrap Icons. PrimeFaces does not ship an icon font: add the one you like to
your application. The icons the components draw themselves (dropdown, close, sort, checkbox, loading, ...) come from
the theme and need no icon font. Applications can use these
[PrimeFaces Internal Icons](/core/fonticons.md?id=primefaces-internal-icons) as well.

## PrimeFaces Internal Icons

The icons the components draw themselves: SVGs in the CSS of PrimeFaces ([Lucide](https://lucide.dev) by default). They
need no icon font and are not [PrimeIcons](/core/fonticons.md?id=primeicons), which is an icon font. Use them with the class
`p-icon` and the class of the icon, in the `icon` attributes and in own markup:

```xml
<p:commandButton value="Delete" icon="p-icon p-trash-icon"/>
<i class="p-icon p-search-icon"></i>
```

| Icons | Classes |
| --- | --- |
| Close, clear | `p-close-icon`, `p-clear-icon` |
| Check | `p-check-icon`, `p-indeterminate-icon` |
| Plus, minus | `p-plus-icon`, `p-minus-icon`, `p-zoom-in-icon`, `p-zoom-out-icon` |
| Chevrons | `p-up-icon`, `p-down-icon`, `p-prev-icon`, `p-next-icon`, `p-dropdown-icon`, `p-collapsed-icon`, `p-expanded-icon` |
| Double chevrons | `p-first-icon`, `p-last-icon`, `p-top-icon`, `p-bottom-icon` |
| Arrows | `p-arrow-up-icon`, `p-arrow-down-icon`, `p-arrow-left-icon`, `p-arrow-right-icon` |
| Sort | `p-sort-icon`, `p-sort-asc-icon`, `p-sort-desc-icon` |
| Actions | `p-search-icon`, `p-edit-icon`, `p-trash-icon`, `p-copy-icon`, `p-reset-icon`, `p-upload-icon`, `p-show-icon`, `p-hide-icon`, `p-maximize-icon`, `p-restore-icon` |
| Objects | `p-file-icon`, `p-list-icon`, `p-grid-icon`, `p-options-icon`, `p-home-icon`, `p-calendar-icon`, `p-star-icon`, `p-star-filled-icon`, `p-palette-icon` |
| Color scheme | `p-light-icon`, `p-dark-icon`, `p-system-icon` |
| Messages | `p-info-icon`, `p-success-icon`, `p-warn-icon`, `p-error-icon`, `p-fatal-icon` |
| Filter | `p-equal-icon`, `p-not-equal-icon`, `p-less-icon`, `p-less-equal-icon`, `p-greater-icon`, `p-greater-equal-icon`, `p-starts-with-icon`, `p-not-starts-with-icon`, `p-ends-with-icon`, `p-not-ends-with-icon`, `p-contains-icon`, `p-not-contains-icon`, `p-between-icon`, `p-not-between-icon`, `p-empty-icon`, `p-not-empty-icon` |
| Loading (rotates) | `p-loading-icon` |

It is the small set the components need, not a general purpose icon library: use an icon font for everything else. The
classes are named after the meaning, so another theme or an overridden token (`--p-icon-trash` for `p-trash-icon`, see
[Theming](/core/theming.md?id=icons)) may show another picture.

## Cascade layer

Load the stylesheet of the icon font in the `primefaces.vendor` cascade layer, like PrimeFaces does with its other
third-party CSS. Then the component CSS wins over the rules of the font, e.g. the icon of a loading button is hidden
while the spinner is shown. A stylesheet without layer wins over all PrimeFaces CSS, so a rule like
`.pi { display: inline-block; }` of the font would keep the icon visible.

```xml
<h:head>
    <style>@import url("...") layer(primefaces.vendor);</style>
</h:head>
```

## PrimeIcons

[PrimeIcons](https://github.com/primefaces/primeicons) 7.0.0 is available as WebJar:

```xml
<dependency>
    <groupId>org.webjars.npm</groupId>
    <artifactId>primeicons</artifactId>
    <version>7.0.0</version>
</dependency>
```

The servlet container serves the WebJar under `/webjars`; the font URLs of the stylesheet are relative to it:

```xml
<style>@import url("#{request.contextPath}/webjars/primeicons/7.0.0/primeicons.css") layer(primefaces.vendor);</style>
```

```xml
<i class="pi pi-check"></i>
<p:commandButton value="Save" icon="pi pi-check"/>
```

## FontAwesome

PrimeFaces supports FontAwesome 4.x, 5.x, and 6.x+, include it via your pom.xml:

```xml
<dependency>
    <groupId>org.webjars</groupId>
    <artifactId>font-awesome</artifactId>
    <version>6.7.2</version>
</dependency>
```

The `-jsf` variant of the stylesheet resolves the font URLs through the Faces resource handler. Add
`v4-shims.min-jsf.css` as well to keep using the `fa fa-{icon}` syntax of 4.x.

```xml
<style>@import url("#{resource['webjars:font-awesome/6.7.2/css/all.min-jsf.css']}") layer(primefaces.vendor);</style>
```

```xml
<i class="fa-solid fa-house"></i>
<p:commandButton value="Save" icon="fa-solid fa-floppy-disk"/>
```

## Other icon fonts

Any other icon font works the same way: add its stylesheet in the `primefaces.vendor` layer and use its classes in
the `icon` attributes. Stylesheets from a CDN can be imported directly:

```xml
<style>@import url("https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css") layer(primefaces.vendor);</style>
```

## The p-custom-icon class

The components render the icons of the application with the class `p-custom-icon`, whatever icon font they are from,
followed by the class of their place in the component:

```html
<span class="p-custom-icon p-menuitem-icon pi pi-user"></span>
```

It gives the icon the icon size of the theme (`--p-icon-size`), everything else comes from the icon font. Use it for
icons in own markup as well: without it, an icon has the size of the text around it. Inside of a `p:commandLink` it also
marks the icon the loading spinner replaces, see [CommandLink](/components/commandlink.md?id=icon).

```xml
<i class="p-custom-icon bi bi-search"></i>
```

Do not combine the classes of an icon font with `p-icon`, the class of the
[PrimeFaces Internal Icons](/core/fonticons.md?id=primefaces-internal-icons): it draws the SVG of the theme in place of the
glyph.
