/*
 * The MIT License
 *
 * Copyright (c) 2009-2026 PrimeFaces
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package org.primefaces.renderkit;

import org.primefaces.application.exceptionhandler.PrimeExceptionHandler;
import org.primefaces.application.livereload.LiveReload;
import org.primefaces.application.resource.DynamicContentType;
import org.primefaces.application.resource.MoveScriptsToBottomResponseWriter;
import org.primefaces.clientwindow.PrimeClientWindow;
import org.primefaces.clientwindow.PrimeClientWindowUtils;
import org.primefaces.config.PrimeConfiguration;
import org.primefaces.context.PrimeApplicationContext;
import org.primefaces.context.PrimeRequestContext;
import org.primefaces.util.Constants;
import org.primefaces.util.EscapeUtils;
import org.primefaces.util.FacetUtils;
import org.primefaces.util.LangUtils;
import org.primefaces.util.LocaleUtils;
import org.primefaces.util.ResourceUtils;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.faces.FacesException;
import jakarta.faces.FacesWrapper;
import jakarta.faces.application.ProjectStage;
import jakarta.faces.application.Resource;
import jakarta.faces.component.UIComponent;
import jakarta.faces.component.UIViewRoot;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.context.ResponseWriter;
import jakarta.faces.lifecycle.ClientWindow;
import jakarta.faces.render.Renderer;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Renders head content based on the following order
 * - First Facet
 * - Theme configurator script (primefaces.THEME_CONFIGURATOR)
 * - Live reload script (only in project stage Development)
 * - Theme CSS
 * - Middle Facet
 * - Registered Resources
 * - Client Validation Scripts
 * - Locales
 * - PF Client Side Settings
 * - PF Initialization Scripts
 * - Head Content
 * - Last Facet
 */
public class HeadRenderer extends Renderer<UIComponent> {

    private static final Logger LOGGER = Logger.getLogger(HeadRenderer.class.getName());
    private static final String LIBRARY = "primefaces";

    @Override
    public void encodeBegin(FacesContext context, UIComponent component) throws IOException {
        ResponseWriter writer = context.getResponseWriter();
        PrimeRequestContext requestContext = PrimeRequestContext.getCurrentInstance(context);
        PrimeApplicationContext applicationContext = requestContext.getApplicationContext();
        PrimeConfiguration configuration = applicationContext.getConfig();

        writer.startElement("head", component);
        writer.writeAttribute("id", component.getClientId(context), "id");

        //First facet
        UIComponent first = component.getFacet("first");
        if (FacetUtils.shouldRenderFacet(first)) {
            first.encodeAll(context);
        }

        //Theme
        String theme = requestContext.getTheme();

        // the settings of the user, before the first paint: written here, before the stylesheets, and not moved to the bottom
        if (configuration.isThemeConfiguratorEnabled()) {
            encodeThemeConfiguratorScript(context, writer);
        }

        LiveReload liveReload = LiveReload.getInstance(context);
        if (liveReload != null) {
            encodeLiveReloadScript(context, writer, liveReload);
        }

        // the tokens of the theme (aura, lara, nora, material, metal, glass or a custom primefaces-<name>/theme.css); the CSS of the
        // components is the same for every theme; "none" or an empty value: no theme
        if (LangUtils.isNotBlank(theme) && !"none".equals(theme)) {
            String themeLibrary = LIBRARY + "-" + theme;
            if (context.isProjectStage(ProjectStage.Development)
                    && context.getApplication().getResourceHandler().createResource("theme.css", themeLibrary) == null) {
                LOGGER.log(Level.WARNING, "Theme \"{0}\" not found (no {1}:theme.css), the components are rendered without "
                        + "their tokens. Use aura, lara, nora, material, metal, glass or a custom theme.", new Object[] {theme, themeLibrary});
            }
            encodeCSS(context, themeLibrary, "theme.css");
        }

        //Middle facet
        UIComponent middle = component.getFacet("middle");
        if (FacetUtils.shouldRenderFacet(middle)) {
            middle.encodeAll(context);
        }

        // normal CSV is a required dependency for some special components like fileupload
        encodeValidationResources(context, configuration);

        // encode client side locale
        encodeLocaleResources(context, configuration);

        //Registered Resources
        UIViewRoot viewRoot = context.getViewRoot();
        List<UIComponent> resources = new ArrayList<>(viewRoot.getComponentResources(context, "head"));
        moveResourceToTop(resources, "theme.css");
        for (int i = 0; i < resources.size(); i++) {
            UIComponent resource = resources.get(i);
            LOGGER.log(Level.FINE, () -> "HeadRenderer resource: " + resource.getAttributes().get("name"));
            resource.encodeAll(context);
        }

        encodeSettingScripts(context, requestContext, configuration, writer);

        // encode initialization scripts
        encodeInitScripts(context, requestContext, configuration, writer);
    }

    @Override
    public void encodeEnd(FacesContext context, UIComponent component) throws IOException {
        ResponseWriter writer = context.getResponseWriter();

        //Last facet
        UIComponent last = component.getFacet("last");
        if (FacetUtils.shouldRenderFacet(last)) {
            last.encodeAll(context);
        }

        writer.endElement("head");
    }

    protected void encodeCSS(FacesContext context, String library, String resource) throws IOException {
        ResourceUtils.addStyleSheetResource(context, library, resource);
    }

    protected void encodeJS(FacesContext context, String library, String script) throws IOException {
        ResourceUtils.addJavascriptResource(context, library, script);
    }

    protected void encodeThemeConfiguratorScript(FacesContext context, ResponseWriter writer) throws IOException {
        Resource resource = context.getApplication().getResourceHandler().createResource("theme.js", LIBRARY);
        if (resource == null) {
            LOGGER.log(Level.WARNING, "primefaces.THEME_CONFIGURATOR is enabled but {0}:theme.js was not found", LIBRARY);
            return;
        }
        writer.startElement("script", null);
        RendererUtils.encodeScriptTypeIfNecessary(context);
        writer.writeURIAttribute("src", context.getExternalContext().encodeResourceURL(resource.getRequestPath()), null);
        // only MoveScriptsToBottom knows (and removes) the marker
        if (PrimeApplicationContext.getCurrentInstance(context).getConfig().isMoveScriptsToBottom()) {
            writer.writeAttribute(MoveScriptsToBottomResponseWriter.NO_MOVE_ATTRIBUTE, "true", null);
        }
        writer.endElement("script");
    }

    protected void encodeLiveReloadScript(FacesContext context, ResponseWriter writer, LiveReload liveReload) throws IOException {
        ExternalContext externalContext = context.getExternalContext();
        String viewId = context.getViewRoot().getViewId();
        Resource script = context.getApplication().getResourceHandler().createResource("livereload.js", LIBRARY);
        Resource endpoint = context.getApplication().getResourceHandler().createResource("dynamiccontent.properties", LIBRARY, "text/plain");
        String url = endpoint.getRequestPath()
                + "&" + Constants.DYNAMIC_CONTENT_TYPE_PARAM + "=" + DynamicContentType.LIVE_RELOAD
                + "&" + Constants.DYNAMIC_CONTENT_PARAM + "=" + URLEncoder.encode(viewId, StandardCharsets.UTF_8);

        writer.startElement("script", null);
        RendererUtils.encodeScriptTypeIfNecessary(context);
        writer.writeURIAttribute("src", externalContext.encodeResourceURL(script.getRequestPath()), null);
        writer.writeAttribute("data-url", externalContext.encodeResourceURL(url), null);
        writer.writeAttribute("data-rendered", Long.toString(liveReload.getRenderTime(context, viewId)), null);
        writer.endElement("script");
    }

    protected void encodeValidationResources(FacesContext context, PrimeConfiguration configuration) {
        if (configuration.isClientSideValidationEnabled()) {
            // moment is needed for Date validation
            ResourceUtils.addJavascriptResource(context, "moment/moment.js");
        }
    }

    protected void encodeLocaleResources(FacesContext context, PrimeConfiguration configuration) {
        if (!configuration.isClientSideLocalizationEnabled()) {
            return;
        }

        try {
            final Locale locale = LocaleUtils.getCurrentLocale(context);
            ResourceUtils.addJavascriptResource(context, "locales/locale-" + locale.getLanguage() + ".js");
        }
        catch (FacesException e) {
            if (context.isProjectStage(ProjectStage.Development)) {
                LOGGER.log(Level.WARNING, "Failed to load client side locale.js. {0}", e.getMessage());
            }
        }
    }

    protected void encodeSettingScripts(FacesContext context, PrimeRequestContext requestContext,
                                       PrimeConfiguration configuration, ResponseWriter writer) throws IOException {

        ProjectStage projectStage = context.getApplication().getProjectStage();
        ExternalContext externalContext = context.getExternalContext();

        writer.startElement("script", null);
        RendererUtils.encodeScriptTypeIfNecessary(context);
        writer.write("if(window.PrimeFaces){");

        writer.write("PrimeFaces.settings={");
        writer.write("locale:'" + EscapeUtils.forJavaScript(LocaleUtils.getCurrentLocale(context).toString()) + "',");
        writer.write("viewId:'" + EscapeUtils.forJavaScript(context.getViewRoot().getViewId()) + "',");
        writer.write("contextPath:'" + EscapeUtils.forJavaScript(externalContext.getRequestContextPath()) + "',");
        writer.write("cookiesSecure:" + (requestContext.isSecure() && configuration.isCookiesSecure()));

        if (configuration.getCookiesSameSite() != null) {
            writer.write(",cookiesSameSite:'" + configuration.getCookiesSameSite() + "'");
        }

        writer.write(",validateEmptyFields:" + configuration.isValidateEmptyFields());
        writer.write(",considerEmptyStringNull:" + configuration.isInterpretEmptyStringAsNull());

        if (configuration.isEarlyPostParamEvaluation()) {
            writer.write(",earlyPostParamEvaluation:true");
        }

        if (configuration.isPartialSubmitEnabled()) {
            writer.write(",partialSubmit:true");
        }

        if (projectStage != ProjectStage.Production) {
            writer.write(",projectStage:'" + projectStage.toString() + "'");
        }

        Map<String, String> errorPages = getClientErrorPages(context, configuration.getErrorPages());
        if (!errorPages.isEmpty()) {
            int i = 0;
            writer.write(",errorPages:{");
            for (Map.Entry<String, String> entry : errorPages.entrySet()) {
                if (i > 0) {
                    writer.write(',');
                }

                String errorPageUrl = getErrorPageUrl(context, entry.getValue());
                errorPageUrl = externalContext.encodeActionURL(errorPageUrl);
                errorPageUrl = EscapeUtils.forJavaScript(errorPageUrl);

                writer.write("'" + (entry.getKey() == null ? "" : entry.getKey()) + "':'" + errorPageUrl + "'");

                i++;
            }
            writer.write("}");
        }

        writer.write("};");

        if (externalContext.getClientWindow() != null) {
            ClientWindow clientWindow = externalContext.getClientWindow();
            if (clientWindow instanceof PrimeClientWindow) {

                boolean initialRedirect = false;

                Object cookie = PrimeClientWindowUtils.getInitialRedirectCookie(context, clientWindow.getId());
                if (cookie instanceof Cookie servletCookie) {
                    initialRedirect = true;

                    // expire/remove cookie
                    servletCookie.setMaxAge(0);
                    ((HttpServletResponse) externalContext.getResponse()).addCookie(servletCookie);
                }
                writer.write(
                        String.format("PrimeFaces.clientwindow.init('%s', %s);",
                                PrimeClientWindowUtils.secureWindowId(clientWindow.getId()),
                                initialRedirect));
            }
        }

        writer.write("}");
        writer.endElement("script");
    }

    protected void encodeInitScripts(FacesContext context, PrimeRequestContext requestContext, PrimeConfiguration configuration,
                                    ResponseWriter writer) throws IOException {
        List<String> scripts = requestContext.getInitScriptsToExecute();

        if (scripts.isEmpty()) {
            return;
        }

        writer.startElement("script", null);
        RendererUtils.encodeScriptTypeIfNecessary(context);

        boolean moveScriptsToBottom = configuration.isMoveScriptsToBottom();

        if (!moveScriptsToBottom) {
            writer.write("(function(){const pfInit=()=>{");
            writer.write(String.join(";", scripts));
            writer.write("};if(window.$)$(pfInit);");
            writer.write("else if(document.readyState==='complete')pfInit();");
            writer.write("else document.addEventListener('DOMContentLoaded',pfInit)})();");
        }
        else {
            writer.write(String.join(";", scripts));
            writer.write(';');
        }

        writer.endElement("script");
    }

    /**
     * Moves a resource component to the top of the resources list based on its name.
     * This is used to ensure certain resources like theme.css are loaded first.
     *
     * @param resources The list of UIComponent resources to sort
     * @param resource The resource name suffix to move to the top
     */
    protected void moveResourceToTop(List<UIComponent> resources, String resource) {
        resources.sort((a, b) -> {
            String nameA = (String) a.getAttributes().get("name");
            String nameB = (String) b.getAttributes().get("name");
            if (nameA != null && nameA.endsWith(resource)) return -1;
            if (nameB != null && nameB.endsWith(resource)) return 1;
            return 0;
        });
    }

    /**
     * Gets the error pages which are passed to the client. The {@link PrimeExceptionHandler} already resolves the error page of
     * an exception on the server, so the client only needs the default error page (key <code>null</code>) for errors without a
     * usable response; the exception types are not disclosed. Other exception handlers leave the lookup to the client.
     *
     * @param context The {@link FacesContext}.
     * @param errorPages All configured error pages, by exception type.
     * @return The error pages to render.
     */
    protected Map<String, String> getClientErrorPages(FacesContext context, Map<String, String> errorPages) {
        if (!isPrimeExceptionHandlerActive(context)) {
            return errorPages;
        }

        String defaultErrorPage = errorPages.get(null);
        return defaultErrorPage == null ? Collections.emptyMap() : Collections.singletonMap(null, defaultErrorPage);
    }

    private static boolean isPrimeExceptionHandlerActive(FacesContext context) {
        Object handler = context.getExceptionHandler();
        while (handler != null) {
            if (handler instanceof PrimeExceptionHandler) {
                return true;
            }
            handler = handler instanceof FacesWrapper ? ((FacesWrapper<?>) handler).getWrapped() : null;
        }
        return false;
    }

    /**
     * Resolves the URL of a configured error page. EL is only evaluated in the location,
     * the context path is added as plain text because it may contain request data.
     */
    protected String getErrorPageUrl(FacesContext context, String location) {
        String value = context.getApplication().evaluateExpressionGet(context, location, String.class);
        return context.getExternalContext().getRequestContextPath() + (value == null ? "" : value);
    }
}
