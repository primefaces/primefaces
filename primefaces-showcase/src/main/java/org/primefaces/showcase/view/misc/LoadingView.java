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
package org.primefaces.showcase.view.misc;

import org.primefaces.model.LazyDataModel;
import org.primefaces.model.TreeNode;
import org.primefaces.showcase.domain.Country;
import org.primefaces.showcase.domain.Customer;
import org.primefaces.showcase.domain.Document;
import org.primefaces.showcase.service.CountryService;
import org.primefaces.showcase.service.CustomerService;
import org.primefaces.showcase.service.DocumentService;
import org.primefaces.showcase.view.data.datatable.LazyCustomerDataModel;

import java.io.Serializable;
import java.util.List;
import java.util.concurrent.TimeUnit;

import jakarta.annotation.PostConstruct;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

@Named
@ViewScoped
public class LoadingView implements Serializable {

    @Inject
    private CustomerService customerService;

    @Inject
    private DocumentService documentService;

    @Inject
    private CountryService countryService;

    private LazyDataModel<Customer> customers;
    private LazyDataModel<Customer> liveScrollCustomers;
    private LazyDataModel<Customer> virtualScrollCustomers;
    private TreeNode<Document> tree;
    private TreeNode<Document> treeTable;

    @PostConstruct
    public void init() {
        // LazyCustomerDataModel waits 1.5s in load() like a slow datasource
        customers = new LazyCustomerDataModel(customerService.getCustomers(200));
        liveScrollCustomers = new LazyCustomerDataModel(customerService.getCustomers(200));
        virtualScrollCustomers = new LazyCustomerDataModel(customerService.getCustomers(200));
        tree = documentService.createDocuments();
        treeTable = documentService.createDocuments();
    }

    /**
     * Listener of the expand / rowToggle / tabChange events: simulates a slow server, so the loading state is visible.
     */
    public void slow() {
        sleep(1500);
    }

    /** The options of the dynamic SelectOneMenu, slow when its panel is loaded. */
    public List<String> getCountryNames() {
        slowOnce("_dynamicload");
        return countryService.getCountries().stream().map(Country::getName).toList();
    }

    /** The content of the dynamic Fieldset, slow when it is loaded. */
    public String getFieldsetContent() {
        slowOnce("_contentLoad");
        return "Loaded on the first expand: the toggler becomes a spinner meanwhile.";
    }

    /**
     * Simulates a slow server once per request, when the request loads dynamic content (a parameter ending with the
     * given suffix): getters are called more than once.
     */
    private static void slowOnce(String suffix) {
        FacesContext context = FacesContext.getCurrentInstance();
        boolean loading = context.getExternalContext().getRequestParameterMap().keySet().stream()
                .anyMatch(name -> name.endsWith(suffix));
        if (loading && context.getAttributes().putIfAbsent(LoadingView.class.getName() + suffix, true) == null) {
            sleep(1500);
        }
    }

    public List<String> completeCountry(String query) {
        sleep(1000);
        String lowerCaseQuery = query.toLowerCase();
        return countryService.getCountries().stream()
                .map(Country::getName)
                .filter(name -> name.toLowerCase().contains(lowerCaseQuery))
                .limit(10)
                .toList();
    }

    private static void sleep(long millis) {
        try {
            TimeUnit.MILLISECONDS.sleep(millis);
        }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public LazyDataModel<Customer> getCustomers() {
        return customers;
    }

    public LazyDataModel<Customer> getLiveScrollCustomers() {
        return liveScrollCustomers;
    }

    public LazyDataModel<Customer> getVirtualScrollCustomers() {
        return virtualScrollCustomers;
    }

    public TreeNode<Document> getTree() {
        return tree;
    }

    public TreeNode<Document> getTreeTable() {
        return treeTable;
    }
}
