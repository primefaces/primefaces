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

import org.primefaces.component.selectonemenu.SelectOneMenu;
import org.primefaces.mock.FacesContextMock;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import jakarta.el.ValueExpression;
import jakarta.faces.component.UISelectItems;
import jakarta.faces.context.FacesContext;
import jakarta.faces.model.SelectItem;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * {@code f:selectItems} with a {@code Map} value, see jakartaee/faces#772.
 */
class SelectRendererSelectItemsTest {

    private FacesContext context;
    private SelectRenderer<SelectOneMenu> renderer;
    private SelectOneMenu menu;
    private UISelectItems items;

    @BeforeEach
    void setup() {
        context = new FacesContextMock();
        renderer = new SelectRenderer<>() { };
        menu = new SelectOneMenu();
        items = new UISelectItems();
        menu.getChildren().add(items);
    }

    @AfterEach
    void teardown() {
        context.release();
    }

    @Test
    void map_defaults() {
        Map<Object, Object> map = new LinkedHashMap<>();
        map.put("Label 1", 1);
        map.put(null, 2);
        items.setValue(map);

        List<SelectItem> result = renderer.getSelectItems(context, menu);

        assertEquals(2, result.size());
        assertEquals("Label 1", result.get(0).getLabel());
        assertEquals(1, result.get(0).getValue());
        assertEquals("", result.get(1).getLabel());
        assertEquals(2, result.get(1).getValue());
    }

    @Test
    void map_varIsEntry() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("k1", "v1");
        map.put("k2", "v2");
        items.setValue(map);
        items.getAttributes().put("var", "e");
        items.setValueExpression("itemLabel", varExpression("e", e -> ((Map.Entry<?, ?>) e).getKey() + "=" + ((Map.Entry<?, ?>) e).getValue()));
        items.setValueExpression("itemValue", varExpression("e", e -> ((Map.Entry<?, ?>) e).getKey()));

        List<SelectItem> result = renderer.getSelectItems(context, menu);

        assertEquals(2, result.size());
        assertEquals("k1=v1", result.get(0).getLabel());
        assertEquals("k1", result.get(0).getValue());
        assertEquals("k2=v2", result.get(1).getLabel());
        assertEquals("k2", result.get(1).getValue());
        assertFalse(context.getExternalContext().getRequestMap().containsKey("e"));
    }

    @Test
    void map_varWithoutItemAttributes() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("k1", "v1");
        items.setValue(map);
        items.getAttributes().put("var", "e");

        List<SelectItem> result = renderer.getSelectItems(context, menu);

        assertEquals("k1", result.get(0).getLabel());
        assertEquals("v1", result.get(0).getValue());
    }

    private static ValueExpression varExpression(String var, Function<Object, Object> fn) {
        ValueExpression ve = mock(ValueExpression.class);
        when(ve.getValue(any())).thenAnswer(i -> fn.apply(FacesContext.getCurrentInstance().getExternalContext().getRequestMap().get(var)));
        return ve;
    }
}
