# Bài 2 — Detect & Fix N+1 production-grade

> Tuần 3 bài 3 đã giải khái niệm. Bài này tooling detect tự động.

## 📖 Bảng tra

| Tool | Tương đương Node |
|---|---|
| **Hibernate Statistics** | Sequelize logging count |
| **datasource-proxy** | `sequelize.options.logging` wrap |
| **Quickperf** | (không có direct) |
| `@ExpectMaxSelect(1)` | manual count |

## 1. 4 cách detect

### a. Hibernate Statistics
```yaml
spring.jpa.properties.hibernate.generate_statistics: true
logging.level.org.hibernate.stat: DEBUG
```

→ Log cuối mỗi tx:
```
Statistics: ... query count=51, entity loads=50
```

51 query/endpoint = đỏ.

### b. datasource-proxy
```xml
<dependency>
  <groupId>net.ttddyy</groupId>
  <artifactId>datasource-proxy</artifactId>
</dependency>
```
Wrap DataSource → log mỗi SQL kèm thread, time, detect duplicate.

### c. Test assertion
```java
@Test
void noNPlusOne() {
    SessionFactory sf = em.getEntityManagerFactory().unwrap(SessionFactory.class);
    Statistics stat = sf.getStatistics();
    stat.clear();
    
    orderService.findAllWithItems();
    
    assertThat(stat.getPrepareStatementCount()).isLessThan(3);
}
```

→ CI fail khi dev introduce N+1.

### d. Quickperf
```java
@QuickPerf
@ExpectMaxSelect(1)
@Test
void test() { ... }
```

## 2. Recap 5 cách fix (đã học tuần 3 bài 3)

| Cách | Khi nào dùng | Caveat |
|---|---|---|
| `JOIN FETCH` JPQL | Hot path đọc | 1 collection thôi |
| `@EntityGraph` | Reusable | Tương tự |
| `@BatchSize(50)` global | Default cho lazy | N/50 query thay vì N |
| DTO projection | Read-only API | Best practice |
| `@Fetch(SUBSELECT)` | Lazy collection | 1 query bonus |

## 3. Cartesian product workaround

JOIN FETCH 2 collection → duplicate. 2 fix:

### A. Tách 2 query
```java
@Query("SELECT DISTINCT o FROM Order o JOIN FETCH o.items WHERE o.id IN :ids")
List<Order> findWithItems(List<Long> ids);

@Query("SELECT DISTINCT o FROM Order o JOIN FETCH o.tags WHERE o.id IN :ids")
List<Order> findWithTags(List<Long> ids);
```

### B. Set thay List → bypass `MultipleBagFetchException`

## 4. Câu hỏi interview

### Q1: Detect N+1 tự động trong CI?
> Hibernate statistics assert `getPrepareStatementCount()`.

### Q2: JOIN FETCH 2 collection bị lỗi gì?
> `MultipleBagFetchException` + cartesian product.

### Q3: `@BatchSize(50)` hoạt động sao?
> Hibernate batch IN clause với 50 ID/round → N/50 query.

### Q4: N+1 nguy hiểm gì ở production?
> Scale cao → DB load = N × request → crash.

## 5. Bài tập

1. Endpoint `GET /users/{id}/bookings` với room info.
2. Naive → enable statistics → đếm query.
3. Fix 4 cách → đo query count + time.
4. Test assert ≤ 2 query.
5. Reproduce MultipleBagFetchException → fix.

→ **War story #4**: "Em từng tối ưu 51 query → 2 query bằng @EntityGraph..."
