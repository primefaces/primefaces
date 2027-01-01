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
package org.primefaces.showcase.util.taglib;

import org.primefaces.cdk.api.utils.ReflectionUtils;
import org.primefaces.cdk.spi.taglib.Tag;
import org.primefaces.cdk.spi.taglib.TagType;
import org.primefaces.cdk.spi.taglib.Taglib;
import org.primefaces.cdk.spi.taglib.TaglibJsonParser;
import org.primefaces.util.LangUtils;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.faces.FacesException;
import jakarta.faces.application.ResourceDependency;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;

import lombok.Getter;

@Named
@ApplicationScoped
@Getter
public class TagLibProvider {

    private Taglib taglib;
    private SortedMap<String, Tag> tags;
    private int componentCount;
    private final Map<String, String> rendererClasses = new ConcurrentHashMap<>();
    private final Map<String, List<ResourceDependency>> resourceDependencies = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        try (InputStream is = getClass().getResourceAsStream("/META-INF/primefaces.taglib.json")) {
            taglib = TaglibJsonParser.parse(is);
        }
        catch (IOException e) {
            throw new FacesException("Could not parse taglib!", e);
        }

        tags = new TreeMap<>();
        taglib.getTags().forEach(t -> tags.put(t.getTagName(), t));
        // rendered components only: no child-only tags like p:tab or p:menuitem
        componentCount = (int) taglib.getTags().stream()
                .filter(t -> t.getType() == TagType.COMPONENT && LangUtils.isNotBlank(t.getRendererType()))
                .count();
    }

    // not part of the taglib

    public String getRendererClass(Tag tag) {
        if (LangUtils.isBlank(tag.getRendererType())) {
            return null;
        }
        return rendererClasses.computeIfAbsent(tag.getTagName(), name -> {
            FacesContext context = FacesContext.getCurrentInstance();
            String family = context.getApplication().createComponent(tag.getComponentType()).getFamily();
            return context.getRenderKit().getRenderer(family, tag.getRendererType()).getClass().getName();
        });
    }

    public List<ResourceDependency> getResourceDependencies(Tag tag) {
        return resourceDependencies.computeIfAbsent(tag.getTagName(), name -> {
            String className = tag.getType() == TagType.BEHAVIOR ? tag.getBehaviorClass() : tag.getComponentClass();
            if (className == null) {
                return List.of();
            }
            return List.of(ReflectionUtils.tryToLoadClassForName(className).getAnnotationsByType(ResourceDependency.class));
        });
    }
}
