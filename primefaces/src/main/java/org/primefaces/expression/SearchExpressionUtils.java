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
package org.primefaces.expression;

import org.primefaces.cdk.api.Function;
import org.primefaces.component.api.PrimeClientComponent;
import org.primefaces.util.ComponentTraversalUtils;
import org.primefaces.util.LangUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.faces.FacesException;
import jakarta.faces.component.UIComponent;
import jakarta.faces.component.search.SearchExpressionContext;
import jakarta.faces.component.search.SearchExpressionHint;
import jakarta.faces.component.visit.VisitHint;
import jakarta.faces.context.FacesContext;

public class SearchExpressionUtils {

    // NOTE: Faces implementations require a modifiable hints set for #resolveComponent and #resolveClientId
    // So don't use it for this calls
    public static final Set<SearchExpressionHint> HINTS_IGNORE_NO_RESULT =
            Collections.unmodifiableSet(EnumSet.of(SearchExpressionHint.IGNORE_NO_RESULT));
    public static final Set<SearchExpressionHint> HINTS_RESOLVE_CLIENT_SIDE =
            Collections.unmodifiableSet(EnumSet.of(SearchExpressionHint.RESOLVE_CLIENT_SIDE));
    public static final Set<SearchExpressionHint> HINTS_IGNORE_NO_RESULT_RESOLVE_CLIENT_SIDE =
            Collections.unmodifiableSet(EnumSet.of(SearchExpressionHint.RESOLVE_CLIENT_SIDE,
                    SearchExpressionHint.IGNORE_NO_RESULT));

    private SearchExpressionUtils() {
    }

    public static Set<SearchExpressionHint> hintsIgnoreNoResult() {
        return EnumSet.of(SearchExpressionHint.IGNORE_NO_RESULT);
    }

    public static Set<SearchExpressionHint> hintsIgnoreNoResultResolveClientSide() {
        return EnumSet.of(SearchExpressionHint.IGNORE_NO_RESULT,
                SearchExpressionHint.RESOLVE_CLIENT_SIDE);
    }

    public static Set<SearchExpressionHint> hintsResolveClientSide() {
        return EnumSet.of(SearchExpressionHint.RESOLVE_CLIENT_SIDE);
    }


    public static UIComponent contextlessOptionalResolveComponent(FacesContext context, UIComponent component, String expression) {
        return contextlessResolveComponent(context, component, expression, hintsIgnoreNoResult());
    }

    public static UIComponent contextlessResolveComponent(FacesContext context, UIComponent component, String expression) {
        return contextlessResolveComponent(context, component, expression, EnumSet.noneOf(SearchExpressionHint.class));
    }

    public static UIComponent contextlessResolveComponent(FacesContext context, UIComponent component, String expression,
            Set<SearchExpressionHint> hints) {

        if (LangUtils.isBlank(expression)) {
            return null;
        }

        AtomicReference<UIComponent> result = new AtomicReference<>();

        context.getApplication().getSearchExpressionHandler().resolveComponent(
            SearchExpressionContext.createSearchExpressionContext(context, component, hints, null),
            expression,
            (ctx, target) -> {
                result.set(target);
            });

        return result.get();
    }

    public static List<UIComponent> contextlessResolveComponents(FacesContext context, UIComponent component, String expression) {
        return contextlessResolveComponents(context, component, expression, EnumSet.noneOf(SearchExpressionHint.class));
    }

    public static List<UIComponent> contextlessResolveComponents(FacesContext context, UIComponent component, String expression,
            Set<SearchExpressionHint> hints) {
        if (LangUtils.isBlank(expression)) {
            return null;
        }
        List<UIComponent> result = new ArrayList<>();

        context.getApplication().getSearchExpressionHandler().resolveComponents(
            SearchExpressionContext.createSearchExpressionContext(context, component, hints, null),
            expression,
            (ctx, target) -> {
                result.add(target);
            });

        return result;
    }

    public static String resolveClientIdsAsString(FacesContext context, UIComponent component, String expression) {
        return resolveClientIdsAsString(context, component, expression,
                null,
                null);
    }

    public static String resolveClientIdsAsString(FacesContext context, UIComponent component, String expression,
                                                  Set<SearchExpressionHint> hints, Set<VisitHint> visitHints) {

        if (LangUtils.isBlank(expression)) {
            return null;
        }

        List<String> clientIds = context.getApplication().getSearchExpressionHandler().resolveClientIds(
                SearchExpressionContext.createSearchExpressionContext(context, component, hints, visitHints),
                expression);

        return String.join(",", clientIds);
    }

    public static String resolveClientIdsForClientSide(FacesContext context, UIComponent component, String expression) {
        return resolveClientIdsAsString(context, component, expression,
                HINTS_RESOLVE_CLIENT_SIDE,
                null);
    }

    public static String resolveOptionalClientIdsForClientSide(FacesContext context, UIComponent component, String expression) {
        return resolveClientIdsAsString(context, component, expression,
                HINTS_IGNORE_NO_RESULT_RESOLVE_CLIENT_SIDE,
                null);
    }

    public static String resolveClientId(FacesContext context, UIComponent component, String expression) {
        if (LangUtils.isBlank(expression)) {
            return null;
        }
        return context.getApplication().getSearchExpressionHandler().resolveClientId(
                SearchExpressionContext.createSearchExpressionContext(context, component),
                expression);
    }

    public static String resolveOptionalClientIdForClientSide(FacesContext context, UIComponent component, String expression) {
        if (LangUtils.isBlank(expression)) {
            return null;
        }

        return context.getApplication().getSearchExpressionHandler().resolveClientId(
                SearchExpressionContext.createSearchExpressionContext(context, component, hintsIgnoreNoResultResolveClientSide(), null),
                expression);
    }

    public static String resolveClientIdForClientSide(FacesContext context, UIComponent component, String expression) {
        if (LangUtils.isBlank(expression)) {
            return null;
        }

        return context.getApplication().getSearchExpressionHandler().resolveClientId(
                SearchExpressionContext.createSearchExpressionContext(context, component, hintsResolveClientSide(), null),
                expression);
    }

    // used by p:resolveClientId
    @Function(description = "Returns the clientId of the resolved component for the given expression.")
    public static String resolveClientId(String expression, UIComponent source) {
        if (LangUtils.isBlank(expression)) {
            return null;
        }
        FacesContext context = FacesContext.getCurrentInstance();
        return context.getApplication().getSearchExpressionHandler().resolveClientId(
                SearchExpressionContext.createSearchExpressionContext(context, source),
                expression);
    }

    // used by p:resolveComponent
    @Function(description = "Returns the resolved UIComponent for the given expression.")
    public static UIComponent resolveComponent(String expression, UIComponent source) {
        return contextlessResolveComponent(FacesContext.getCurrentInstance(), source, expression);
    }

    // used by p:resolveClientIds
    @Function(description = "Returns the clientIds of the resolved components for the given expression.")
    public static String resolveClientIds(String expressions, UIComponent source) {
        return resolveClientIdsAsString(FacesContext.getCurrentInstance(), source, expressions);
    }

    // used by p:resolveRef
    @Function(description = "Returns the name (ref) of the client side component of the resolved component for the given expression.")
    public static String resolveRef(String expression, UIComponent component) {
        FacesContext context = FacesContext.getCurrentInstance();
        UIComponent resolvedComponent = contextlessResolveComponent(FacesContext.getCurrentInstance(), component, expression);

        if (resolvedComponent != null) {
            if (resolvedComponent instanceof PrimeClientComponent clientComponent) {
                return clientComponent.resolveRef(context);
            }
            else {
                throw new FacesException("Component with clientId " + resolvedComponent.getClientId() + " has no client side component");
            }
        }

        return null; // won't occur, a ComponentNotFoundException will be thrown
    }

    // used by p:closestRef
    @Function(description = "Returns the name (ref) of the client side component of the closest parent component of the given component.")
    public static String closestRef(UIComponent component) {
        PrimeClientComponent clientComponent = ComponentTraversalUtils.closest(PrimeClientComponent.class, component, true);
        if (clientComponent != null) {
            return clientComponent.resolveRef(FacesContext.getCurrentInstance());
        }
        else {
            throw new FacesException("Component with clientId " + component.getClientId() + " has no client side component as parent");
        }
    }

    /**
     * @deprecated use {@link #resolveRef(String, UIComponent)} (p:resolveRef) instead
     * @param expression the search expression
     * @param component the source component
     * @return the name (ref) of the client side component
     */
    // used by p:resolveWidgetVar
    @Deprecated(since = "17.0.0", forRemoval = true)
    @Function(description = "Deprecated, use p:resolveRef instead.", deprecated = true)
    public static String resolveWidgetVar(String expression, UIComponent component) {
        return resolveRef(expression, component);
    }

    /**
     * @deprecated use {@link #closestRef(UIComponent)} (p:closestRef) instead
     * @param component the component
     * @return the name (ref) of the client side component
     */
    // used by p:closestWidgetVar
    @Deprecated(since = "17.0.0", forRemoval = true)
    @Function(description = "Deprecated, use p:closestRef instead.", deprecated = true)
    public static String closestWidgetVar(UIComponent component) {
        return closestRef(component);
    }
}
