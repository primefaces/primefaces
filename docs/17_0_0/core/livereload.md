# Live Reload

Reloads the page in the browser during development when one of its XHTML, CSS or JavaScript files was changed.

## Configuration

Live reload is enabled by default in the project stage `Development` and never active in any other stage:

```xml
<context-param>
    <param-name>jakarta.faces.PROJECT_STAGE</param-name>
    <param-value>Development</param-value>
</context-param>
```

To disable it during development, add this to the `web.xml`:

```xml
<context-param>
    <param-name>primefaces.LIVE_RELOAD</param-name>
    <param-value>false</param-value>
</context-param>
```

With Mojarra 4.0, also set `jakarta.faces.FACELETS_REFRESH_PERIOD` to `0` during development. Its default is 2 seconds, so a file that
is changed twice in a short time may not be compiled again. `0` is already the default of Mojarra 4.1 and MyFaces.

## How it works

The browser asks the server every second whether the XHTML file of the view, or a template, include, composite component, script or
stylesheet used by it, was changed. If so, the page is reloaded; also after a restart of the application.

* If only stylesheets were changed, they are replaced without reloading the page: input, open dialogs and the scroll position are kept.
* Several changes within a second lead to a single reload.
* A tab that is not visible (another tab is active, the browser is minimized) does not ask. It is reloaded once when it is visible again.
* The page is requested once in the background before it is reloaded. If it can not be rendered (e.g. invalid XHTML), or now redirects to
  another page (e.g. an error or login page), it is not reloaded: an overlay shows the problem and the page is reloaded
  after the next change.
* For an exception, the overlay contains the stack trace, usually with the file and line of the mistake. No `ExceptionHandler` has to be
  registered for this. When the page is opened or reloaded manually, the error page or `ExceptionHandler` of the application is used as usual.

## AJAX errors

If an AJAX request fails, the overlay shows the stack trace, too. It has priority over the `ExceptionHandler`, `p:ajaxExceptionHandler`
and error pages of the application: disable live reload to test them with AJAX requests.

## Limitations

* The server has to see the changed file: it must serve the source folder, or the IDE has to copy the file on save.
* Except for stylesheets it is a normal reload: `@ViewScoped` beans and unsaved input are lost.
* Because of the request in the background, the view is built twice for each reload, including `preRenderView` listeners and `@ViewScoped` beans.
* Scripts and stylesheets are only detected if they are Faces resources (`h:outputScript`, `h:outputStylesheet`, `#{resource[...]}` in the
  view), not plain `<script>` and `<link>` tags or files imported by a stylesheet. SCSS and TypeScript have to be compiled first.
* The page needs a `h:head`.
* The requests of an open page can keep its HTTP session alive.

## Java changes

Live reload only covers the files of the view. Changes of Java classes need a restart or redeployment, or a tool that reloads them in the
running application, for example:

* [Quarkus](https://quarkus.io/guides/dev-mode-differences) dev mode
* [JRebel](https://www.jrebel.com/products/jrebel)
* [HotswapAgent](https://hotswapagent.org/)
* [Spring Boot DevTools](https://docs.spring.io/spring-boot/reference/using/devtools.html), which restarts the application automatically

The page is reloaded after a restart of the application, but not when a tool only replaces classes in the running application.
