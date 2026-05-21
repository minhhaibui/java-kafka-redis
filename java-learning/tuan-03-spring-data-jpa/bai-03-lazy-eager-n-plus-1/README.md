# Bài 3 — LAZY vs EAGER & N+1 Problem

> **N+1 là một trong những vấn đề ORM HOT NHẤT.** Có trong Sequelize, Prisma, Mongoose, Hibernate. Bạn có thể đã gặp ở Node mà không biết tên. Bài này gọi tên + cách fix Java-specific.

---

## 📖 Bảng tra cứu fix N+1

| JPA | Sequelize | Prisma | Mongoose |
|---|---|---|---|
| `JOIN FETCH` | `include` | `include` | `populate` |
| `@EntityGraph` | (không trực tiếp) | (config-driven) | — |
| `@BatchSize(50)` | (không có sẵn) | — | — |
| DTO projection | `attributes: ['id', ...]` + raw query | `select` | `select` |

---

## 1. LAZY vs EAGER — recap

```java
@ManyToOne(fetch = FetchType.LAZY)
private User user;   // ← chỉ proxy, query khi access

@ManyToOne(fetch = FetchType.EAGER)
private User user;   // ← load ngay với Order
```

**Quy tắc vàng**: luôn LAZY cho @ManyToOne / @OneToOne. EAGER = "đường dẫn đến địa ngục".

---

## 2. N+1 problem là gì

```java
List<Order> orders = orderRepo.findAll();      // 1 query: SELECT * FROM orders
for (Order o : orders) {
    System.out.println(o.getUser().getName()); // mỗi order 1 query: SELECT * FROM users WHERE id=?
}
// Total: 1 + N queries
```

50 order → 51 query. 1000 order → 1001 query. App chậm thê thảm.

### Tương đương Node với Sequelize
```javascript
const orders = await Order.findAll();
for (const o of orders) {
    console.log((await o.getUser()).name);  // N+1!
}
// Fix: include
const orders = await Order.findAll({ include: User });
```

---

## 3. Bốn cách fix Java

### Fix 1 — `JOIN FETCH` (đơn giản, inline)

```java
@Query("SELECT o FROM Order o JOIN FETCH o.user")
List<Order> findAllWithUser();
```

→ 1 query SELECT có JOIN. Tương đương `{ include: User }` của Sequelize.

### Fix 2 — `@EntityGraph` (declarative, reusable)

```java
@EntityGraph(attributePaths = {"user", "items"})
@Query("SELECT o FROM Order o")
List<Order> findAllGraph();
```

→ Hibernate tự gen JOIN cho các `attributePaths`.

### Fix 3 — `@BatchSize` (giảm N+1 thành N/k+1)

```java
@OneToMany
@BatchSize(size = 50)
private List<Item> items;
```

→ Thay vì 1 query/order, Hibernate batch:
```sql
SELECT * FROM items WHERE order_id IN (?, ?, ..., ?)   -- 50 ID 1 lần
```

→ 1000 order → 1 + 20 query thay vì 1001.

### Fix 4 — DTO projection (BEST cho read API)

```java
public record OrderSummary(Long id, String userName, BigDecimal amount) {}

@Query("""
    SELECT new com.app.OrderSummary(o.id, o.user.name, o.amount)
    FROM Order o
    WHERE o.status = 'COMPLETED'
""")
List<OrderSummary> findCompletedSummaries();
```

→ Chỉ select field cần → SQL nhẹ, không lazy load, không full entity.

---

## 4. Cartesian product trap — JOIN FETCH 2 collection

```java
@Query("SELECT o FROM Order o JOIN FETCH o.items JOIN FETCH o.tags")
// Order có 10 items + 5 tags → result có 10 × 5 = 50 row → duplicate
```

Hibernate throw `MultipleBagFetchException` để cảnh báo.

### Fix
- Dùng `Set<Item>` thay `List<Item>`.
- Hoặc `DISTINCT`: `SELECT DISTINCT o ...`.
- Hoặc tách 2 query (Hibernate ưa cách này hơn).

---

## 5. Detect N+1 — tooling

### a. Bật log SQL
```yaml
spring:
  jpa:
    show-sql: true
    properties:
      hibernate.format_sql: true
logging:
  level:
    org.hibernate.SQL: DEBUG
```

→ Đếm số SQL trong console mỗi request.

### b. Hibernate Statistics
```yaml
spring.jpa.properties.hibernate.generate_statistics: true
```

```java
@Test
void noNPlusOne() {
    SessionFactory sf = em.getEntityManagerFactory().unwrap(SessionFactory.class);
    Statistics stat = sf.getStatistics();
    stat.clear();
    
    orderService.findAllWithItems();
    
    assertThat(stat.getPrepareStatementCount()).isLessThanOrEqualTo(2);
}
```

→ CI fail nếu N+1 introduced.

### c. datasource-proxy lib
Log mỗi SQL kèm thread name, time → detect duplicate.

---

## 6. Câu hỏi interview

### Q1: N+1 là gì?
> 1 query gốc + N query con khi access lazy field trong loop. Vd 50 order → 51 query thay vì 1-2.

### Q2: Cách detect tự động?
> Enable `hibernate.generate_statistics` → assert `getPrepareStatementCount()` trong test. CI fail nếu N+1.

### Q3: JOIN FETCH vs EntityGraph?
> JOIN FETCH inline JPQL, gọn. EntityGraph declarative, reusable, có thể combine với nhiều @Query.

### Q4: Tại sao không EAGER tất cả?
> Load object chain (User → Department → ...) → waste memory + IO. EAGER không tắt được khi không cần.

### Q5: MultipleBagFetchException là gì?
> JOIN FETCH 2 collection cùng lúc → cartesian product. Fix: Set thay List, hoặc 2 query.

---

## 7. Bài tập

### 7.1 — Reproduce N+1
1. Order – User – Item entity. Insert 100 order.
2. `orderRepo.findAll()` rồi loop access `o.getUser()`.
3. Enable show-sql → đếm query.

### 7.2 — Fix bằng 4 cách
1. JOIN FETCH → đếm lại.
2. @EntityGraph → đếm lại.
3. @BatchSize → đếm lại.
4. DTO projection → đếm lại.
5. So bench thời gian.

### 7.3 — Cartesian trap
1. JOIN FETCH 2 collection → quan sát MultipleBagFetchException.
2. Fix bằng Set.
3. Fix bằng 2 query.

### 7.4 — Assertion test
1. Viết test: `assertThat(getPrepareStatementCount()).isLessThanOrEqualTo(2)`.
2. Add code N+1 → test fail.
3. Fix → test pass.

→ **War story #4**: "Em từng tối ưu 1 endpoint từ 51 query xuống 1 query bằng @EntityGraph + covering index..."
