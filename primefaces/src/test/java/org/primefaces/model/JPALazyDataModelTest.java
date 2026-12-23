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
package org.primefaces.model;

import org.primefaces.mock.FacesContextMock;

import java.beans.PropertyDescriptor;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.convert.Converter;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.*;

class JPALazyDataModelTest {

    @BeforeEach
    void setUp() {
        new FacesContextMock();
    }

    @Test
    void countExecutesSingleQuery() {
        Fixture fixture = createMocksForCount();

        int count = fixture.model.count(Collections.emptyMap());

        assertEquals(5, count);
        Mockito.verify(fixture.countTypedQuery, Mockito.times(1)).getSingleResult();
    }

    @Test
    void loadExecutesSingleQuery() {
        Fixture fixture = createMocksForLoad();

        List<TestEntity> result = fixture.loadAndWrap(0, 3);

        assertEquals(3, result.size());
        Mockito.verify(fixture.entityTypedQuery, Mockito.times(1)).setFirstResult(0);
        Mockito.verify(fixture.entityTypedQuery, Mockito.times(1)).setMaxResults(3);
        Mockito.verify(fixture.entityTypedQuery, Mockito.times(1)).getResultList();
    }

    @Test
    void getRowDataWithoutConverterResolvesFromWrappedData() {
        Fixture fixture = createMocksForGetRowDataWithoutConverter();

        TestEntity entity = fixture.model.getRowData("1");

        assertNotNull(entity);
        assertEquals("1", entity.getId());
        Mockito.verify(fixture.entityTypedQuery, Mockito.never()).getSingleResult();
    }

    @Test
    void rowSelectionResolvesFromLastLoadedPage() {
        // Mirrors the full server-side call sequence of DataTable050Test#rowSelection:
        // initial render: count() + load(first=0, size=3)
        // checkbox click decodes selection: getRowData(rowKey=1) + getRowData(rowKey=3)
        // form submit re-renders table: count() + load(first=0, size=3)
        Fixture fixture = createMocksForRowSelectionWorkflow();

        // Arrange - initial render
        fixture.countLoadAndWrap(0, 3);

        // Act - row selection decodes each selected row key via a DB lookup
        TestEntity entity1 = fixture.model.getRowData("1");
        TestEntity entity3 = fixture.model.getRowData("3");

        // Assert - selection
        assertNotNull(entity1);
        assertEquals("1", entity1.getId());
        assertNotNull(entity3);
        assertEquals("3", entity3.getId());

        // Act - form submit re-renders the table
        fixture.countLoadAndWrap(0, 3);

        // Assert - full call counts over the whole workflow
        Mockito.verify(fixture.countTypedQuery, Mockito.times(2)).getSingleResult();
        Mockito.verify(fixture.entityTypedQuery, Mockito.times(2)).getResultList();
        Mockito.verify(fixture.entityTypedQuery, Mockito.never()).getSingleResult();
    }

    @Test
    @SuppressWarnings("unchecked")
    void getRowDataWithConverterDoesNotQueryDatabase() {
        Fixture fixture = createMocksForGetRowDataWithConverter();

        TestEntity entity = fixture.model.getRowData("1");

        assertNotNull(entity);
        assertEquals("1", entity.getId());
        Mockito.verify(fixture.entityManager, Mockito.never()).createQuery(Mockito.any(CriteriaQuery.class));
        Mockito.verify(fixture.criteriaBuilder, Mockito.never()).createQuery(Mockito.any(Class.class));
    }

    @Test
    void filtersAreCombinedWithBinaryAnd() {
        // CriteriaBuilder#and(Predicate...) was removed in Jakarta Persistence 4.0,
        // whereas and(Expression, Expression) exists in all versions
        Predicate p1 = Mockito.mock(Predicate.class);
        Predicate p2 = Mockito.mock(Predicate.class);
        Predicate p3 = Mockito.mock(Predicate.class);
        Predicate p1AndP2 = Mockito.mock(Predicate.class);
        Predicate all = Mockito.mock(Predicate.class);
        CountWithFilters fixture = createMocksForCountWithFilters(p1, p2, p3);
        Mockito.when(fixture.ctx.criteriaBuilder.and(p1, p2)).thenReturn(p1AndP2);
        Mockito.when(fixture.ctx.criteriaBuilder.and(p1AndP2, p3)).thenReturn(all);

        assertEquals(5, fixture.model.count(Collections.emptyMap()));

        Mockito.verify(fixture.countQuery).where(all);
        Mockito.verify(fixture.ctx.criteriaBuilder, Mockito.never()).and(Mockito.<Predicate[]>any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void emptyPredicate() throws Exception {
        JpaContext ctx = createJpaContext();
        JPALazyDataModel<TestEntity> model = createModel(ctx.entityManager, null);
        CriteriaBuilder cb = ctx.criteriaBuilder;
        Expression<Object> field = Mockito.mock(Expression.class);
        Expression<String> fieldAsString = Mockito.mock(Expression.class);
        Expression<String> trimmed = Mockito.mock(Expression.class);
        Expression<Integer> length = Mockito.mock(Expression.class);
        Predicate isNull = Mockito.mock(Predicate.class);
        Predicate trimmedIsNull = Mockito.mock(Predicate.class);
        Predicate blank = Mockito.mock(Predicate.class);
        Predicate nullOrBlank = Mockito.mock(Predicate.class);
        Predicate notNullOrBlank = Mockito.mock(Predicate.class);
        Mockito.when(cb.isNull(field)).thenReturn(isNull);
        Mockito.when(field.as(String.class)).thenReturn(fieldAsString);
        Mockito.when(cb.trim(fieldAsString)).thenReturn(trimmed);
        Mockito.when(cb.isNull(trimmed)).thenReturn(trimmedIsNull);
        Mockito.when(cb.length(trimmed)).thenReturn(length);
        Mockito.when(cb.equal(length, 0)).thenReturn(blank);
        Mockito.when(cb.or(trimmedIsNull, blank)).thenReturn(nullOrBlank);
        Mockito.when(nullOrBlank.not()).thenReturn(notNullOrBlank);

        // a String property: null or blank, by the length of the trimmed value (Oracle: '' is NULL, = '' is never true)
        PropertyDescriptor name = new PropertyDescriptor("name", TestEntity.class);
        FilterMeta empty = FilterMeta.builder().field("name").matchMode(MatchMode.EMPTY).build();
        assertSame(nullOrBlank, model.createPredicate(empty, name, ctx.root, cb, field, null, Locale.ROOT));
        FilterMeta notEmpty = FilterMeta.builder().field("name").matchMode(MatchMode.NOT_EMPTY).build();
        assertSame(notNullOrBlank, model.createPredicate(notEmpty, name, ctx.root, cb, field, null, Locale.ROOT));
        Mockito.verify(cb, Mockito.never()).equal(Mockito.any(Expression.class), Mockito.eq(""));

        // other properties: null
        PropertyDescriptor other = Mockito.mock(PropertyDescriptor.class);
        Mockito.doReturn(Integer.class).when(other).getPropertyType();
        assertSame(isNull, model.createPredicate(empty, other, ctx.root, cb, field, null, Locale.ROOT));

        // a collection property (e.g. @ElementCollection): no elements, isNull() fails in Hibernate
        Expression<Collection<String>> tags = Mockito.mock(Expression.class);
        Predicate isEmpty = Mockito.mock(Predicate.class);
        Predicate isNotEmpty = Mockito.mock(Predicate.class);
        Mockito.when(cb.isEmpty(tags)).thenReturn(isEmpty);
        Mockito.when(isEmpty.not()).thenReturn(isNotEmpty);
        PropertyDescriptor collection = Mockito.mock(PropertyDescriptor.class);
        Mockito.doReturn(List.class).when(collection).getPropertyType();
        assertSame(isEmpty, model.createPredicate(empty, collection, ctx.root, cb, tags, null, Locale.ROOT));
        assertSame(isNotEmpty, model.createPredicate(notEmpty, collection, ctx.root, cb, tags, null, Locale.ROOT));
        Mockito.verify(cb, Mockito.never()).isNull(tags);
    }

    @Test
    void singleFilterIsAppliedWithoutAnd() {
        Predicate p1 = Mockito.mock(Predicate.class);
        CountWithFilters fixture = createMocksForCountWithFilters(p1);

        assertEquals(5, fixture.model.count(Collections.emptyMap()));

        Mockito.verify(fixture.countQuery).where(p1);
        Mockito.verify(fixture.ctx.criteriaBuilder, Mockito.never()).and(Mockito.any(), Mockito.any());
        Mockito.verify(fixture.ctx.criteriaBuilder, Mockito.never()).and(Mockito.<Predicate[]>any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void createTypedQueryRethrowsPersistenceExceptionsUnwrapped() {
        JpaContext ctx = createJpaContext();
        CriteriaQuery<TestEntity> entityQuery = Mockito.mock(CriteriaQuery.class);
        Mockito.when(ctx.entityManager.createQuery(entityQuery)).thenThrow(new IllegalArgumentException("invalid query"));
        JPALazyDataModel<TestEntity> model = createModel(ctx.entityManager, null);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> model.createTypedQuery(ctx.entityManager, entityQuery));
        assertEquals("invalid query", ex.getMessage());
    }

    @SuppressWarnings("unchecked")
    private static CountWithFilters createMocksForCountWithFilters(Predicate... filters) {
        JpaContext ctx = createJpaContext();
        CriteriaQuery<Long> countQuery = Mockito.mock(CriteriaQuery.class);
        TypedQuery<Long> countTypedQuery = Mockito.mock(TypedQuery.class);
        Expression<Long> countExpression = Mockito.mock(Expression.class);
        Mockito.when(ctx.criteriaBuilder.createQuery(Long.class)).thenReturn(countQuery);
        Mockito.when(countQuery.from(TestEntity.class)).thenReturn(ctx.root);
        Mockito.when(ctx.criteriaBuilder.count(ctx.root)).thenReturn(countExpression);
        Mockito.when(countQuery.select(countExpression)).thenReturn(countQuery);
        Mockito.when(ctx.entityManager.createQuery(countQuery)).thenReturn(countTypedQuery);
        Mockito.when(countTypedQuery.getSingleResult()).thenReturn(5L);

        JPALazyDataModel<TestEntity> model = new JPALazyDataModel<>();
        new JPALazyDataModel.Builder<>(model)
                .entityClass(TestEntity.class)
                .entityManager(() -> ctx.entityManager)
                .rowKeyField("id")
                .rowKeyType(String.class)
                .rowKeyProvider(TestEntity::getId)
                .filterEnricher((filterBy, cb, cq, root, predicates) -> predicates.addAll(Arrays.asList(filters)))
                .build();
        return new CountWithFilters(ctx, model, countQuery);
    }

    private static class CountWithFilters {
        final JpaContext ctx;
        final JPALazyDataModel<TestEntity> model;
        final CriteriaQuery<Long> countQuery;

        CountWithFilters(JpaContext ctx, JPALazyDataModel<TestEntity> model, CriteriaQuery<Long> countQuery) {
            this.ctx = ctx;
            this.model = model;
            this.countQuery = countQuery;
        }
    }

    private static JPALazyDataModel<TestEntity> createModel(EntityManager em, Converter<TestEntity> converter) {
        JPALazyDataModel<TestEntity> model = new JPALazyDataModel<>();
        JPALazyDataModel.Builder<TestEntity, JPALazyDataModel<TestEntity>> builder =
                new JPALazyDataModel.Builder<>(model)
                        .entityClass(TestEntity.class)
                        .entityManager(() -> em);
        if (converter != null) {
            builder.rowKeyConverter(converter);
        }
        else {
            builder.rowKeyField("id")
                    .rowKeyType(String.class)
                    .rowKeyProvider(entity -> entity.getId());
        }
        builder.build();
        return model;
    }

    @SuppressWarnings("unchecked")
    private static JpaContext createJpaContext() {
        EntityManager em = Mockito.mock(EntityManager.class);
        CriteriaBuilder cb = Mockito.mock(CriteriaBuilder.class);
        Root<TestEntity> root = Mockito.mock(Root.class);
        Mockito.when(em.getCriteriaBuilder()).thenReturn(cb);
        return new JpaContext(em, cb, root);
    }

    @SuppressWarnings("unchecked")
    private static Fixture createMocksForCount() {
        JpaContext ctx = createJpaContext();
        CriteriaQuery<Long> countQuery = Mockito.mock(CriteriaQuery.class);
        TypedQuery<Long> countTypedQuery = Mockito.mock(TypedQuery.class);
        Expression<Long> countExpression = Mockito.mock(Expression.class);

        Mockito.when(ctx.criteriaBuilder.createQuery(Long.class)).thenReturn(countQuery);
        Mockito.when(countQuery.from(TestEntity.class)).thenReturn(ctx.root);
        Mockito.when(ctx.criteriaBuilder.count(ctx.root)).thenReturn(countExpression);
        Mockito.when(countQuery.select(countExpression)).thenReturn(countQuery);
        Mockito.when(ctx.entityManager.createQuery(countQuery)).thenReturn(countTypedQuery);
        Mockito.when(countTypedQuery.getSingleResult()).thenReturn(5L);

        return new Fixture(createModel(ctx.entityManager, null), ctx.entityManager, ctx.criteriaBuilder,
                countTypedQuery, null, null);
    }

    @SuppressWarnings("unchecked")
    private static Fixture createMocksForLoad() {
        JpaContext ctx = createJpaContext();
        CriteriaQuery<TestEntity> entityQuery = Mockito.mock(CriteriaQuery.class);
        TypedQuery<TestEntity> entityTypedQuery = Mockito.mock(TypedQuery.class);

        Mockito.when(ctx.criteriaBuilder.createQuery(TestEntity.class)).thenReturn(entityQuery);
        Mockito.when(entityQuery.from(TestEntity.class)).thenReturn(ctx.root);
        Mockito.when(entityQuery.select(ctx.root)).thenReturn(entityQuery);
        Mockito.when(ctx.entityManager.createQuery(entityQuery)).thenReturn(entityTypedQuery);
        Mockito.when(entityTypedQuery.getResultList()).thenReturn(Arrays.asList(
                new TestEntity("1", "a"),
                new TestEntity("2", "b"),
                new TestEntity("3", "c")));

        return new Fixture(createModel(ctx.entityManager, null), ctx.entityManager, ctx.criteriaBuilder,
                null, entityQuery, entityTypedQuery);
    }

    @SuppressWarnings("unchecked")
    private static Fixture createMocksForGetRowDataWithoutConverter() {
        JpaContext ctx = createJpaContext();
        CriteriaQuery<TestEntity> entityQuery = Mockito.mock(CriteriaQuery.class);
        TypedQuery<TestEntity> entityTypedQuery = Mockito.mock(TypedQuery.class);

        Mockito.when(ctx.criteriaBuilder.createQuery(TestEntity.class)).thenReturn(entityQuery);
        Mockito.when(entityQuery.from(TestEntity.class)).thenReturn(ctx.root);
        Mockito.when(entityQuery.select(ctx.root)).thenReturn(entityQuery);
        Mockito.when(ctx.entityManager.createQuery(entityQuery)).thenReturn(entityTypedQuery);
        Mockito.when(entityTypedQuery.getResultList()).thenReturn(
                Arrays.asList(new TestEntity("1", "a"), new TestEntity("2", "b"), new TestEntity("3", "c")));

        JPALazyDataModel<TestEntity> model = createModel(ctx.entityManager, null);
        // Simulate what DataTable does after load(): set wrappedData so getRowData() resolves in-memory
        model.setWrappedData(model.load(0, 3, Collections.emptyMap(), Collections.emptyMap()));

        return new Fixture(model, ctx.entityManager, ctx.criteriaBuilder, null, entityQuery, entityTypedQuery);
    }

    @SuppressWarnings("unchecked")
    private static Fixture createMocksForRowSelectionWorkflow() {
        JpaContext ctx = createJpaContext();
        // count query
        CriteriaQuery<Long> countQuery = Mockito.mock(CriteriaQuery.class);
        TypedQuery<Long> countTypedQuery = Mockito.mock(TypedQuery.class);
        Expression<Long> countExpression = Mockito.mock(Expression.class);
        Mockito.when(ctx.criteriaBuilder.createQuery(Long.class)).thenReturn(countQuery);
        Mockito.when(countQuery.from(TestEntity.class)).thenReturn(ctx.root);
        Mockito.when(ctx.criteriaBuilder.count(ctx.root)).thenReturn(countExpression);
        Mockito.when(countQuery.select(countExpression)).thenReturn(countQuery);
        Mockito.when(ctx.entityManager.createQuery(countQuery)).thenReturn(countTypedQuery);
        Mockito.when(countTypedQuery.getSingleResult()).thenReturn(100L);

        // load + getRowData query (share the same CriteriaQuery<TestEntity> mock)
        CriteriaQuery<TestEntity> entityQuery = Mockito.mock(CriteriaQuery.class);
        TypedQuery<TestEntity> entityTypedQuery = Mockito.mock(TypedQuery.class);
        List<TestEntity> page1 = Arrays.asList(new TestEntity("1", "a"), new TestEntity("2", "b"), new TestEntity("3", "c"));

        Mockito.when(ctx.criteriaBuilder.createQuery(TestEntity.class)).thenReturn(entityQuery);
        Mockito.when(entityQuery.from(TestEntity.class)).thenReturn(ctx.root);
        Mockito.when(entityQuery.select(ctx.root)).thenReturn(entityQuery);
        Mockito.when(ctx.entityManager.createQuery(entityQuery)).thenReturn(entityTypedQuery);
        Mockito.when(entityTypedQuery.getResultList()).thenReturn(page1);

        return new Fixture(createModel(ctx.entityManager, null), ctx.entityManager, ctx.criteriaBuilder,
                countTypedQuery, entityQuery, entityTypedQuery);
    }

    private static Fixture createMocksForGetRowDataWithConverter() {
        JpaContext ctx = createJpaContext();
        return new Fixture(createModel(ctx.entityManager, new TestEntityConverter()), ctx.entityManager,
                ctx.criteriaBuilder, null, null, null);
    }

    private static class JpaContext {
        final EntityManager entityManager;
        final CriteriaBuilder criteriaBuilder;
        final Root<TestEntity> root;

        JpaContext(EntityManager entityManager, CriteriaBuilder criteriaBuilder, Root<TestEntity> root) {
            this.entityManager = entityManager;
            this.criteriaBuilder = criteriaBuilder;
            this.root = root;
        }
    }

    private static class Fixture {
        final JPALazyDataModel<TestEntity> model;
        final EntityManager entityManager;
        final CriteriaBuilder criteriaBuilder;
        final TypedQuery<Long> countTypedQuery;
        final CriteriaQuery<TestEntity> entityQuery;
        final TypedQuery<TestEntity> entityTypedQuery;

        Fixture(JPALazyDataModel<TestEntity> model, EntityManager entityManager, CriteriaBuilder criteriaBuilder,
                TypedQuery<Long> countTypedQuery,
                CriteriaQuery<TestEntity> entityQuery, TypedQuery<TestEntity> entityTypedQuery) {
            this.model = model;
            this.entityManager = entityManager;
            this.criteriaBuilder = criteriaBuilder;
            this.countTypedQuery = countTypedQuery;
            this.entityQuery = entityQuery;
            this.entityTypedQuery = entityTypedQuery;
        }

        List<TestEntity> loadAndWrap(int first, int pageSize) {
            // Mirror what DataTable does after load(): set wrappedData so that getRowData()
            // can resolve row keys in-memory without an extra database query.
            List<TestEntity> loaded = model.load(first, pageSize, Collections.emptyMap(), Collections.emptyMap());
            model.setWrappedData(loaded);
            return loaded;
        }

        void countLoadAndWrap(int first, int pageSize) {
            model.count(Collections.emptyMap());
            loadAndWrap(first, pageSize);
        }
    }

    public static class TestEntity {
        private String id;
        private String name;

        public TestEntity() {
        }

        public TestEntity(String id, String name) {
            this.id = id;
            this.name = name;
        }

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

    private static class TestEntityConverter implements Converter<TestEntity> {

        @Override
        public String getAsString(FacesContext context, UIComponent component, TestEntity value) {
            return value == null ? null : value.getId();
        }

        @Override
        public TestEntity getAsObject(FacesContext context, UIComponent component, String value) {
            return value == null ? null : new TestEntity(value, "name-" + value);
        }
    }
}
