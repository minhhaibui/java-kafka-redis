# Bài 4 — Cardinality, Selectivity, Khi nào KHÔNG đánh Index

> Là Node dev, có thể bạn quen "thấy chỗ nào chậm thì đánh index". Bài này dạy **khi nào KHÔNG nên** — index không phải bữa trưa miễn phí.

---

## 📖 Bảng tra

| Thuật ngữ | Nghĩa nôm na |
|---|---|
| **Cardinality** | Số giá trị unique trong column |
| **Selectivity** | cardinality / total rows (0–1) |
| **High selectivity** | Gần 1 — vd email (mỗi row 1 giá trị unique) |
| **Low selectivity** | Gần 0 — vd boolean, status (vài giá trị, lặp nhiều) |
| **Partial index** | Index chỉ trên subset row (Postgres feature) |
| **Index statistics** | DB cache info về cardinality để optimizer chọn index |
| **ANALYZE** | Lệnh refresh statistics |

---

## 1. Khái niệm

```
Bảng 1M row.
Column `email`: 1M giá trị unique → cardinality = 1M → selectivity = 1.0 (high)
Column `gender`: 2 giá trị (M/F) → cardinality = 2 → selectivity = 0.000002 (low)
```

## 2. Quy tắc

- **Selectivity cao** → index TỐT (vd email, UUID, user_id).
- **Selectivity thấp** → index có thể **VÔ DỤNG hoặc TỆ HƠN**.

Lý do: khi index match > 20-30% row, DB optimizer **thường chọn full scan** vì:
- Secondary index match 30% row = 300k lookup.
- Mỗi lookup sang clustered = 2 page read.
- → 600k page read.
- Full scan = ~10k page read.
- → Full scan **nhanh hơn**!

---

## 3. Khi nào KHÔNG đánh index

1. **Selectivity thấp** (boolean, gender, status với 2-3 giá trị).
2. **Table nhỏ** (<1000 row) — full scan luôn nhanh.
3. **Cột thường xuyên UPDATE** — mỗi update maintain lại index.
4. **Write-heavy table** — index làm chậm INSERT/UPDATE.
5. **Column rare-query** — index tốn space cho query hiếm chạy.

---

## 4. Partial Index — feature Postgres mạnh

```sql
-- Chỉ index những row 'PENDING' (số lượng nhỏ)
CREATE INDEX idx_pending ON orders(created_at) WHERE status = 'PENDING';
```

→ Index **nhỏ hơn** rất nhiều → query WHERE status='PENDING' siêu nhanh.

**Use case**: 90% order là COMPLETED, chỉ 10% PENDING (cần process). Index full sẽ tốn space cho 90% không bao giờ query.

MySQL không support trực tiếp → workaround tạo generated column rồi index.

---

## 5. Index Statistics

DB cache info cardinality để optimizer chọn index đúng. Stats lỗi thời → optimizer chọn sai.

```sql
-- MySQL
ANALYZE TABLE orders;

-- Postgres
ANALYZE orders;
-- Hoặc auto: autovacuum chạy ngầm
```

→ Sau import data lớn, **ANALYZE** ngay để optimizer có stats fresh.

### Force index (cẩn thận)

```sql
SELECT * FROM orders FORCE INDEX (idx_user) WHERE user_id = 1;
```

Dùng khi optimizer chọn sai. Là dấu hiệu cần xem lại stats / index design.

---

## 6. Tương đương Node ORM

| Java JPA | Sequelize | Prisma |
|---|---|---|
| `@Index(columnList = "x")` | `indexes: [{ fields: ['x'] }]` | `@@index([x])` |
| Partial (Postgres) | `where` option | partial index Prisma 5+ |
| `ANALYZE` | raw query | raw query |

→ ORM thường chỉ tạo full index. Partial / function index thường phải migration SQL thủ công.

---

## 7. Câu hỏi interview

### Q1: Nhược điểm của index?
> Tốn space, chậm INSERT/UPDATE, có thể bị optimizer bỏ qua nếu selectivity thấp.

### Q2: Khi nào KHÔNG đánh index?
> Selectivity thấp, write-heavy table, table nhỏ, column ít query.

### Q3: Tại sao index trên gender thường vô dụng?
> Selectivity ~0.5 → match 50% row → optimizer thường full scan nhanh hơn.

### Q4: Bảng có quá nhiều index thì sao?
> Write chậm (maintain hết), space lớn, optimizer chậm quyết định (xem xét nhiều plan).

### Q5: Stats lỗi thời ảnh hưởng gì?
> Optimizer chọn plan sai → query nhanh thành chậm. Fix: ANALYZE.

---

## 8. Bài tập

### 8.1 — Selectivity comparison
1. Bảng có `gender` (M/F) và `email` (unique).
2. Index cả 2.
3. EXPLAIN `WHERE gender='M'` vs `WHERE email='x@y.com'`. Quan sát index có dùng không.

### 8.2 — Index hại INSERT
1. Tạo bảng 5 index khác nhau.
2. Bench INSERT 100k row.
3. Drop 3 index → bench lại.
4. So sánh time INSERT.

### 8.3 — Partial index Postgres
1. `CREATE INDEX idx_pending ON orders(created_at) WHERE status = 'PENDING'`.
2. Compare size với full index `(created_at)`.
3. Bench query WHERE status='PENDING'.

### 8.4 — Force index
1. Query với stats lỗi thời → optimizer chọn sai.
2. ANALYZE → chọn đúng.
3. FORCE INDEX để override.
