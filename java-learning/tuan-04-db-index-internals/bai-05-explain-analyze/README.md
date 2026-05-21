# Bài 5 — Đọc EXPLAIN / EXPLAIN ANALYZE

> Trả lời câu **"Làm sao em biết query đã ăn index?"** Node dev có thể dùng `pg_explain` hoặc Sequelize logging nhưng ít khi đọc kỹ. Java interviewer hỏi sâu hơn.

---

## 📖 Bảng tra

| Thuật ngữ | Nghĩa nôm na |
|---|---|
| **EXPLAIN** | Lệnh cho DB show query plan dự kiến |
| **EXPLAIN ANALYZE** | Chạy thật + đo time (Postgres, MySQL 8+) |
| **Query plan** | Cây operation DB sẽ thực thi |
| **Sequential scan / Full scan** | Đọc toàn bộ bảng → TỆ |
| **Index scan** | Đọc qua index → TỐT |
| **Index only scan** | Hoàn toàn trong index (covering) → TỐT NHẤT |
| **Filesort** | Sort sau query → TỆ khi data lớn |
| **Temporary table** | Tạo bảng tạm cho complex query → TỆ |
| **ICP** | Index Condition Pushdown — push WHERE xuống index level |
| **Buffer hit / read** | Cache RAM vs disk read (Postgres) |

---

## 1. EXPLAIN MySQL — các cột quan trọng

```sql
EXPLAIN SELECT * FROM orders WHERE user_id = 1;
```

| Cột | Ý nghĩa |
|---|---|
| **type** | Cách join/access. Từ TỐT → TỆ: `system > const > eq_ref > ref > range > index > ALL` |
| **key** | Index đang dùng. `NULL` = full scan |
| **possible_keys** | Index có thể dùng |
| **rows** | Số row estimate sẽ scan |
| **filtered** | % row sau khi áp WHERE |
| **Extra** | `Using index`, `Using filesort`, `Using temporary`... |

### `type` — đọc kỹ

| type | Mô tả | Tốt? |
|---|---|---|
| `const` | 1 row qua PK / UNIQUE | TỐT NHẤT |
| `eq_ref` | 1 row per join key (PK / UNIQUE) | RẤT TỐT |
| `ref` | Nhiều row per key dùng index | TỐT |
| `range` | Range scan (BETWEEN, >, <) | OK |
| `index` | Full scan trên index (chứ không phải data) | KHÔNG TỐT |
| `ALL` | **Full table scan** | TỆ NHẤT |

### `Extra` — đọc kỹ

| Extra | Nghĩa |
|---|---|
| `Using index` | **COVERING** — không lookup table → tốt |
| `Using where` | Filter sau khi đọc → có thể table lookup |
| `Using filesort` | ORDER BY không match index → sort sau → tệ data lớn |
| `Using temporary` | Tạo bảng tạm (GROUP BY/DISTINCT phức tạp) → tệ |
| `Using index condition` | ICP — push WHERE xuống index → tốt |

---

## 2. EXPLAIN Postgres

```sql
EXPLAIN ANALYZE SELECT * FROM orders WHERE user_id = 1;
```

Output:
```
Index Scan using idx_user on orders (cost=0.43..123.45 rows=287 width=100) (actual time=0.05..2.3 rows=287 loops=1)
  Index Cond: (user_id = 1)
```

| Phần | Nghĩa |
|---|---|
| `Index Scan` | Dùng index (good) |
| `Seq Scan` | Full scan (bad) |
| `Index Only Scan` | Covering (best) |
| `cost=0.43..123.45` | Cost estimate (đơn vị abstract) |
| `rows=287` | Estimate số row |
| `actual time=...` | Time thực (chỉ có với ANALYZE) |
| `loops=1` | Số lần lặp |

---

## 3. EXPLAIN ANALYZE — chạy thật

```sql
EXPLAIN ANALYZE SELECT ...;
```

Cho thấy:
- `rows estimate` vs `actual rows` → phát hiện stats sai.
- Time thực mỗi step.
- Buffer hit/read (Postgres) → biết bao nhiêu page từ cache vs disk.

### Postgres EXPLAIN format đẹp hơn

```sql
EXPLAIN (ANALYZE, BUFFERS, FORMAT JSON) SELECT ...;
```

→ JSON dễ parse, có cache hit info.

---

## 4. Workflow tối ưu query

```
1. EXPLAIN → tìm `type=ALL` (MySQL) hoặc `Seq Scan` (Postgres) hoặc `Using filesort`.
2. Đoán index cần → CREATE INDEX.
3. EXPLAIN lại → confirm `type=ref/range` hoặc `Index Scan`, Extra=`Using index`.
4. EXPLAIN ANALYZE → so estimate vs actual.
5. Stats sai → ANALYZE TABLE.
6. Lặp.
```

---

## 5. Bật log SQL từ Spring Boot

```yaml
spring:
  jpa:
    show-sql: true
    properties:
      hibernate.format_sql: true

logging:
  level:
    org.hibernate.SQL: DEBUG
    org.hibernate.type.descriptor.sql.BasicBinder: TRACE   # show parameter values
```

→ Console in mọi SQL có format → copy ra EXPLAIN.

---

## 6. Câu hỏi interview

### Q1: Làm sao biết query đã ăn index?
> EXPLAIN, xem `key` ≠ NULL (MySQL) hoặc `Index Scan` (Postgres). `type` ≠ ALL.

### Q2: `Using filesort` là gì? Cách fix?
> Sort sau query vì ORDER BY không match index order. Fix: index có column ORDER BY theo đúng thứ tự.

### Q3: `rows` trong EXPLAIN có chính xác không?
> Estimate dựa stats — không actual. Dùng EXPLAIN ANALYZE để biết actual.

### Q4: Tại sao optimizer chọn full scan dù có index?
> Selectivity thấp, stats lỗi thời, hoặc cost full scan thấp hơn cost index scan + lookup. FORCE INDEX nếu chắc chắn.

### Q5: EXPLAIN ANALYZE khác EXPLAIN?
> ANALYZE chạy thật → đo actual time + rows. EXPLAIN chỉ estimate.

---

## 7. Bài tập

### 7.1 — Đọc plan 5 query
1. JOIN, GROUP BY, ORDER BY, subquery, EXISTS.
2. EXPLAIN từng cái.
3. Ghi bảng `type/key/rows/Extra` cho mỗi.

### 7.2 — Tối ưu Using filesort
1. Query có ORDER BY không match index.
2. EXPLAIN → quan sát `Using filesort`.
3. Tạo index match ORDER BY → EXPLAIN lại.

### 7.3 — Stats lỗi thời
1. Insert 1M row.
2. Query → optimizer estimate sai.
3. ANALYZE → quan sát estimate đúng hơn.

### 7.4 — Force index
1. Query dùng wrong index do optimizer sai.
2. FORCE INDEX (...) override.
3. EXPLAIN ANALYZE so 2 plan.
