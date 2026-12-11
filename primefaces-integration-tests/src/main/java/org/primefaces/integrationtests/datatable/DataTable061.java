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
package org.primefaces.integrationtests.datatable;

import org.primefaces.model.MatchMode;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import jakarta.annotation.PostConstruct;
import jakarta.faces.convert.DateTimeConverter;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.Data;
import lombok.Value;

@Named
@ViewScoped
@Data
public class DataTable061 implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private List<Employee> employees;
    private List<Employee> filteredEmployees;
    private List<Employee> filteredEmployeesAuto;
    private List<Employee> filteredEmployeesPlain;
    private List<Employee> filteredEmployeesSticky;
    private Integer salaryFilter;
    private List<Integer> salaryRange;
    private List<ColumnModel> columns = List.of(new ColumnModel("First name", "firstName"), new ColumnModel("Last name", "lastName"));
    private List<ColumnModel> salaryColumns = List.of(new ColumnModel("Salary", "salary"));
    private Map<String, Object> filters = new HashMap<>();

    @Inject
    private EmployeeService service;

    @PostConstruct
    public void init() {
        employees = service.getEmployees();
    }

    public void applyDefaultSalaryFilter() {
        salaryFilter = 2500;
    }

    public void applyDefaultSalaryFilters() {
        filters.put("salary", 2500);
    }

    public void resetSalaryRange() {
        salaryRange = new ArrayList<>();
    }

    public List<MatchMode> getRoleMatchModes() {
        return List.of(MatchMode.EQUALS, MatchMode.NOT_EQUALS);
    }

    public DateTimeConverter getBirthDateConverter() {
        DateTimeConverter converter = new DateTimeConverter();
        converter.setPattern("yyyy-MM-dd");
        converter.setType("localDate");
        return converter;
    }

    public boolean filterNothing(Object value, Object filter, Locale locale) {
        return true;
    }

    @Value
    public static class ColumnModel implements Serializable {
        @Serial private static final long serialVersionUID = 1L;
        private String header;
        private String property;
    }
}
