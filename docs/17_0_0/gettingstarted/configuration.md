# Configuration

PrimeFaces does not require any mandatory configuration and follows configuration by exception
pattern of JavaEE. Here is the list of all configuration options defined with a context-param such as;

```xml
<context-param>
    <param-name>primefaces.THEME</param-name>
    <param-value>aura</param-value>
</context-param>
```


| Name | Default   | Description                                                                                                                                                                                  |
| --- |-----------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| CLIENT_SIDE_LOCALISATION | false     | Adds `"locales/locale-" + locale.getLanguage() + ".js"` automatically for your locale.                                                                                                       |
| CLIENT_SIDE_VALIDATION | false     | Enables/disables global client side validation .                                                                                                                                             |
| COOKIES_SAME_SITE | Strict    | Defines the SameSite value for all cookies, which will be added by PrimeFaces. Only supported in Faces 4.0 or higher.                                                                        |
| CSP | false     | Enable Content Security Policy to prevent cross-site scripting (XSS), clickjacking and other code injection attacks. Values `true`, `false`, `reportOnly` and `policyProvided`               |
| CSP_POLICY | null      | Custom CSP Policy that allows you to allowlist sites that you need JavaScript from such as `script-src 'self' https: *.googleapis.com`                                                       |
| CSP_REPORT_ONLY_POLICY | null      | When CSP is `reportOnly` this can be a directive for report only back to a URI endpoint like `report-uri /csp-violation-report-endpoint/`.                                                   |
| DIR | ltr       | Defines orientation; 'ltr' or 'rtl' for right-to-left support.                                                                                                                               |
| DYNAMIC_CONTENT_LIMIT | 200       | The limit of dynamic streamed contents while requesting a single view.                                                                                                                       |
| EARLY_POST_PARAM_EVALUATION | false     | Make p:ajax behave like f:ajax for queued AJAX requests. See: https://github.com/primefaces/primefaces/issues/109                                                                            |
| EXCEPTION_TYPES_TO_IGNORE_IN_LOGGING | null      | Comma separated list of exceptions for PrimeExceptionHandler to ignore e.g. `jakarta.faces.application.ViewExpiredException,jakarta.persistence.RollbackException`.                          |
| FLEX | false     | Use PrimeFlex instead of Grid CSS in components with responsive-modes. (not implemented by all components yet)                                                                               |
| HIDE_RESOURCE_VERSION | false     | Determines whether to hide version information in resource paths.                                                                                                                            |
| INTERPOLATE_CLIENT_SIDE_VALIDATION_MESSAGES | false     | Whether to load messages for the client side validation (CSV) from server via the MessageInterpolator.                                                                                       |
| LIVE_RELOAD | true      | Reloads the page in the browser when one of its XHTML, CSS or JavaScript files was changed. Only active in the project stage `Development`, see [Live Reload](/core/livereload.md).          |
| MARK_INPUT_AS_INVALID_ON_ERROR_MSG | false     | Marks a input as invalid, when a FacesMessage is added for a UIInput with 'SEVERITY_ERROR'. This will show the red border on the client side, when the input is updated.                     |
| MOVE_SCRIPTS_TO_BOTTOM | false     | Moves all inline scripts to end of body tag for better performance and smaller HTML output.  Values `true`, `false` and `defer`. Defer will set the scripts to the `defer` script attribute. A script with the attribute `data-p-no-move` stays where it is (e.g. one that must run before the first paint). |
| MULTI_VIEW_STATE_STORE | session   | Store MultiViewState per Session ('session') or per ClientWindow ('client-window')                                                                                                           |
| RESET_VALUES | false     | When enabled, AJAX updated inputs are always reset.                                                                                                                                          |
| SUBMIT | full      | Defines ajax submit mode; 'full' or 'partial'.                                                                                                                                               |
| THEME | aura      | Theme of the application: aura, lara, nora, material, metal, glass or a custom theme, see [Theming](/core/theming.md). 'none' or an empty value means no theme.                                                                                                                                                |
| THEME_CONFIGURATOR | false     | Applies the theme settings of the user (color scheme, density, input style, tokens) before the first paint, and the preset and direction chosen by the user (cookies `primefaces.theme` and `primefaces.dir`) instead of `THEME` and `DIR`, see [Theming](/core/theming.md?id=user-settings). |
| TOUCHABLE | true      | Globally enables/disables touch support on browsers that support touch.                                                                                                                      |
| TRANSFORM_METADATA | false     | Transforms bean validation metadata to HTML attributes.                                                                                                                                      |

## faces-config.xml

Some features are not enabled with a context-param, their classes have to be registered in the `faces-config.xml` of the application:

| Feature | Parent element | Element | Class |
| --- | --- | --- | --- |
| [Client Window](/core/clientwindow.md?id=primefaces-clientwindow) | `factory` | `client-window-factory` | `org.primefaces.clientwindow.PrimeClientWindowFactory` |
| [Dialog Framework](/core/dialogframework.md?id=configuration) | `application` | `action-listener` | `org.primefaces.application.DialogActionListener` |
| | `application` | `navigation-handler` | `org.primefaces.application.DialogNavigationHandler` |
| | `application` | `view-handler` | `org.primefaces.application.DialogViewHandler` |
| [Error Handling](/core/errorhandling.md) | `application` | `el-resolver` | `org.primefaces.application.exceptionhandler.PrimeExceptionHandlerELResolver` |
| | `factory` | `exception-handler-factory` | `org.primefaces.application.exceptionhandler.PrimeExceptionHandlerFactory` |
| [Lifecycle](/components/lifecycle.md) | `lifecycle` | `phase-listener` | `org.primefaces.component.lifecycle.LifecyclePhaseListener` |
