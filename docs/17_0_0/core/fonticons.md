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
<p:commandButton value="Delete" icon="p-icon p-icon-trash"/>
<i class="p-icon p-icon-search"></i>
```

| Icons | Classes |
| --- | --- |
| Close, clear | `p-icon-close`, `p-icon-clear` |
| Check | `p-icon-check`, `p-icon-indeterminate` |
| Plus, minus | `p-icon-plus`, `p-icon-minus`, `p-icon-zoom-in`, `p-icon-zoom-out` |
| Chevrons | `p-icon-up`, `p-icon-down`, `p-icon-prev`, `p-icon-next`, `p-icon-dropdown`, `p-icon-collapsed`, `p-icon-expanded` |
| Double chevrons | `p-icon-first`, `p-icon-last`, `p-icon-top`, `p-icon-bottom` |
| Arrows | `p-icon-arrow-up`, `p-icon-arrow-down`, `p-icon-arrow-left`, `p-icon-arrow-right` |
| Sort | `p-icon-sort`, `p-icon-sort-asc`, `p-icon-sort-desc` |
| Actions | `p-icon-search`, `p-icon-edit`, `p-icon-trash`, `p-icon-copy`, `p-icon-reset`, `p-icon-upload`, `p-icon-show`, `p-icon-hide`, `p-icon-minimize`, `p-icon-maximize`, `p-icon-restore` |
| Objects | `p-icon-file`, `p-icon-list`, `p-icon-grid`, `p-icon-options`, `p-icon-home`, `p-icon-calendar`, `p-icon-star`, `p-icon-star-filled`, `p-icon-palette` |
| Color scheme | `p-icon-light`, `p-icon-dark`, `p-icon-system` |
| Messages | `p-icon-info`, `p-icon-success`, `p-icon-warn`, `p-icon-error`, `p-icon-fatal` |
| Filter | `p-icon-equal`, `p-icon-not-equal`, `p-icon-less`, `p-icon-less-equal`, `p-icon-greater`, `p-icon-greater-equal`, `p-icon-starts-with`, `p-icon-not-starts-with`, `p-icon-ends-with`, `p-icon-not-ends-with`, `p-icon-contains`, `p-icon-not-contains`, `p-icon-between`, `p-icon-not-between`, `p-icon-empty`, `p-icon-not-empty` |
| Loading (rotates) | `p-icon-loading` |

It is the small set the components need, not a general purpose icon library: use an icon font for everything else. The
classes are named after the meaning, so another theme or an overridden token (`--p-icon-trash` for `p-icon-trash`, see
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
