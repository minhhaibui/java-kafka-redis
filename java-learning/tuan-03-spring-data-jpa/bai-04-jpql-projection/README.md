# Bài 4 — JPQL, Native Query, Projection

> Sequelize có `findAll({where, attributes, raw})`. Prisma có `findMany({where, select})`. Java JPA có 2 ngôn ngữ query: **JPQL** (object-oriented) và **native SQL**. Bài này map cho dễ hiểu.

---

## 📖 Bảng tra cứu

| JPA | Sequelize | Prisma |
|---|---|---|
| JPQL | (không có equivalent — Sequelize tự gen SQL) | (không có — Prisma cũng tự gen) |
| Native SQL | `sequelize.query(raw)` | `prisma.$queryRaw` |
| `@Query("SELECT...")` | findAll + where | findMany |
| DTO projection | `attributes: [...]` | `select: { id, name }` |
| Interface projection | (gần) `attributes` + raw map | — |
| Specification | `where: { [Op.and]: [...] }` | dynamic `where` |
| `@Param("x")` | `replacements: { x: val }` | template literal interpolation |

---

## 1. JPQL — Java Persistence Query Language

Giống SQL nhưng query theo **entity name** + **field name**, không phải table/column.

```java
@Query("SELECT o FROM Order o WHERE o.amount > :min")
List<Order> findByAmountGreaterThan(@Param("min") BigDecimal min);
```

- `Order` = tên class entity (không phải `orders` table).
- `o.amount` = field Java (không phải column `amount`).
- `:min` = named parameter, bind qua `@Param`.

### So với native SQL

```java
@Query(value = "SELECT * FROM orders WHERE amount > ?1", nativeQuery = true)
List<Order> findByAmountNative(BigDecimal min);
```

- Raw SQL — phải dùng tên column thật.
- `?1` = positional parameter.

### Khi nào dùng cái nào

| JPQL | Native |
|---|---|
| Object-oriented, portable | DB-specific feature (window function, CTE recursive, partial index, JSON ops) |
| Dễ refactor khi đổi tên field | Tối ưu cực hạn |
| 90% case | 10% case còn lại |

---

## 2. Spring Data JPA — query derivation

Spring Data tự gen SQL từ tên method (nếu pattern đơn giản):

```java
public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUserId(Long userId);
    List<Order> findByStatusAndAmountGreaterThan(String status, BigDecimal amount);
    Optional<Order> findFirstByUserIdOrderByCreatedAtDesc(Long userId);
    long countByStatus(String status);
    boolean existsByEmail(String email);
}
```

→ Đỡ viết SQL, IDE autocomplete. Nhưng đừng quá dài (`findByXAndYAndZOrderByA` 50 chars → khó đọc, dùng `@Query`).

---

## 3. Projection — 4 cách

### 1. Entity projection — load full object (mặc định)

```java
List<Order> orders = orderRepo.findByUserId(1L);   // full Order entity
```

Bất tiện: load mọi field + lazy collection.

### 2. DTO projection (BEST cho read API)

```java
public record OrderSummary(Long id, String userName, BigDecimal amount) {}

@Query("""
    SELECT new com.example.OrderSummary(o.id, o.user.name, o.amount)
    FROM Order o
    WHERE o.status = 'COMPLETED'
""")
List<OrderSummary> findCompletedSummaries();
```

→ SQL chỉ select 3 column. Không lazy. Không cần wrap response.

### 3. Interface projection

```java
public interface OrderSummary {
    Long getId();
    String getUserName();      // ← map từ user.name auto
    BigDecimal getAmount();
}

List<OrderSummary> findByStatus(String status);
```

Spring Data tự tạo proxy implement getter.

### 4. Tuple / Object[] (ít dùng)

```java
@Query("SELECT o.id, o.amount FROM Order o")
List<Object[]> findIdAndAmount();   // [Long, BigDecimal] mỗi row
```

Không type-safe.

---

## 4. Specifications — dynamic query

Khi WHERE có nhiều điều kiện optional:

```java
public List<Order> search(String status, BigDecimal minAmount, LocalDate from) {
    Specification<Order> spec = Specification.where(null);
    
    if (status != null)
        spec = spec.and((root, q, cb) -> cb.equal(root.get("status"), status));
    if (minAmount != null)
        spec = spec.and((root, q, cb) -> cb.greaterThan(root.get("amount"), minAmount));
    if (from != null)
        spec = spec.and((root, q, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), from));
    
    return orderRepo.findAll(spec);
}
```

### So với Sequelize/Prisma
```javascript
// Sequelize
const where = {};
if (status) where.status = status;
if (minAmount) where.amount = { [Op.gt]: minAmount };
await Order.findAll({ where });

// Prisma
const where = {};
if (status) where.status = status;
if (minAmount) where.amount = { gt: minAmount };
await prisma.order.findMany({ where });
```

→ Spring Specification verbose hơn. **QueryDSL** là alternative đẹp hơn (cần config).

---

## 5. Câu hỏi interview

### Q1: JPQL khác native SQL?
> JPQL theo entity name + field, portable cross-DB. Native theo table + column, không portable nhưng full feature DB.

### Q2: DTO projection lợi gì so với entity?
> Ít data hơn (chỉ field cần), không lazy field, không cần unwrap → mapper.

### Q3: Khi nào dùng native query?
> DB-specific feature (window function, JSON ops, full-text search), tối ưu cực hạn, hoặc query phức tạp JPQL không support.

### Q4: Specification vs QueryDSL?
> Specification có sẵn trong Spring Data (verbose). QueryDSL type-safe + syntax đẹp hơn, cần extra setup.

### Q5: Query derivation có limitation gì?
> Tên method quá dài khó đọc. Pattern không support phức tạp (GROUP BY, JOIN custom). Lúc đó dùng `@Query`.

---

## 6. Bài tập

### 6.1 — 3 query khác nhau
1. JPQL: `findByStatusAndAmountGreaterThan`.
2. Native SQL với CTE recursive.
3. DTO projection cho summary endpoint.
4. So sánh SQL gen.

### 6.2 — Specification dynamic
1. `OrderSearchService.search(status?, minAmount?, dateRange?)`.
2. Build spec với null check.
3. Test các combination.

### 6.3 — Bench projection
1. 10000 row trong Order.
2. Entity load vs DTO projection.
3. Measure heap + time.
