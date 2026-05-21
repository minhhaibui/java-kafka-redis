# Bài 3 — Composite Index, Leftmost Prefix, Covering Index

> **Bài quan trọng nhất tuần 4.** Câu "covering index" của ông anh nằm ở đây. Là Node dev đã đánh index nhưng có thể chưa biết khi nào index "thực sự tối ưu" — bài này giải thích.

---

## 📖 Bảng tra

| Thuật ngữ | Nghĩa nôm na |
|---|---|
| **Composite index** | Index trên nhiều column `(a, b, c)` |
| **Leftmost prefix rule** | Index `(a,b,c)` dùng được khi WHERE có a, hoặc a,b, hoặc a,b,c |
| **Covering index** | Index chứa **tất cả** column query cần → không cần table lookup |
| **Index-only scan** | Query chạy hoàn toàn trong index, không sang clustered |
| **Cardinality** | Số giá trị unique trong column |
| **Selectivity** | cardinality / total rows |

---

## 1. Composite Index

```sql
CREATE INDEX idx_user_status_date ON orders(user_id, status, created_at);
```

→ 1 cây B+ với key composite `(user_id, status, created_at)`. Sort theo `user_id` trước, rồi `status`, rồi `created_at`.

## 2. Leftmost Prefix Rule

Index `(a, b, c)` dùng được khi WHERE có:
- **a**, hoặc
- **a, b**, hoặc
- **a, b, c**

KHÔNG dùng được khi WHERE chỉ có **b**, hoặc **c**, hoặc **b, c**.

| Query | Dùng index? |
|---|---|
| `WHERE a = ?` | ✅ |
| `WHERE a = ? AND b = ?` | ✅ |
| `WHERE a = ? AND b = ? AND c = ?` | ✅ |
| `WHERE b = ?` | ❌ |
| `WHERE a = ? AND c = ?` | Partial — chỉ a |
| `WHERE a > ? AND b = ?` | Chỉ a (range break leftmost cho b) |

### Quy tắc thiết kế

1. **Equality column TRƯỚC range column**.
2. **Selectivity cao TRƯỚC** (column có nhiều giá trị unique).

---

## 3. Covering Index — CÂU INTERVIEW HOT

```sql
-- Bảng có user_id, status, amount, name, ...
-- Index: idx(user_id, status)

SELECT amount FROM orders WHERE user_id = 1 AND status = 'OK';
```

Query cần `amount`. Secondary index `(user_id, status)` chỉ có 2 column này → phải table lookup sang clustered để lấy `amount`.

### Fix bằng covering index

```sql
CREATE INDEX idx_cover ON orders(user_id, status, amount);
```

→ Tất cả column trong query (`user_id`, `status`, `amount`) đều có trong index → **KHÔNG cần table lookup**.

EXPLAIN sẽ hiện `Extra: Using index` (MySQL) hoặc `Index Only Scan` (Postgres).

### Trade-off

- ✅ Query nhanh hơn (1 lookup thay 2).
- ❌ Index lớn hơn (chứa thêm column).
- ❌ Slow hơn INSERT/UPDATE (maintain index lớn).

→ Dùng cho **hot read endpoint**.

---

## 4. Index khi nào BỊ BỎ QUA (anti-pattern)

```sql
-- ❌ Function trên column
SELECT * FROM orders WHERE YEAR(created_at) = 2024;
-- Fix:
SELECT * FROM orders WHERE created_at >= '2024-01-01' AND created_at < '2025-01-01';

-- ❌ Cast type ngầm
SELECT * FROM users WHERE id = '123';   -- id là BIGINT, '123' string
-- Fix: WHERE id = 123

-- ❌ LIKE leading wildcard
SELECT * FROM users WHERE name LIKE '%john%';
-- Fix: full-text search hoặc trigram index

-- ❌ OR khác column
SELECT * FROM orders WHERE user_id = 1 OR amount > 100;
-- Fix: UNION 2 query

-- ❌ Negation
SELECT * FROM orders WHERE status != 'OK';
-- → DB thường full scan vì negation match đa số row
```

→ Đây là **anti-pattern** mọi Node dev hay viết mà không biết phá index.

---

## 5. Cách check query đã dùng index

```sql
EXPLAIN SELECT * FROM orders WHERE user_id = 1;
-- MySQL: tìm `key`, `Using index` trong Extra
-- Postgres: tìm `Index Scan` / `Index Only Scan`

EXPLAIN ANALYZE SELECT * FROM orders WHERE user_id = 1;
-- Chạy thật + đo time
```

(Bài 5 đi sâu EXPLAIN.)

---

## 6. Câu hỏi interview

### Q1: "Khi đã ăn index rồi thì chúng đã thực sự tối ưu chưa?" (CÂU HOT)
> Phải kiểm tra **covering**: EXPLAIN Extra = `Using index` (MySQL) hoặc `Index Only Scan` (Postgres). Nếu chỉ `Using where` thì vẫn table lookup → có thể tối ưu thêm bằng thêm column vào index.

### Q2: Index `(a, b, c)` dùng được khi WHERE b=? không?
> KHÔNG. Vi phạm leftmost prefix.

### Q3: Tại sao function trên column phá index?
> DB phải tính function cho từng row → không match index theo giá trị raw. Vd index theo `created_at` không khớp với `YEAR(created_at)`.

### Q4: Composite index, thứ tự column nên đặt sao?
> Equality trước range. Selectivity cao trước (nhiều giá trị unique).

### Q5: Covering index nhược điểm?
> Index lớn → tốn disk, chậm INSERT/UPDATE. Chỉ dùng cho hot read.

---

## 7. Bài tập

### 7.1 — Composite + leftmost
1. Bảng `orders` 1M row, index `(user_id, status)`.
2. EXPLAIN 4 query:
   - `WHERE user_id = ?`
   - `WHERE status = ?`
   - `WHERE user_id = ? AND status = ?`
   - `WHERE user_id = ? OR status = ?`
3. Lập bảng: cái nào dùng index, cái nào full scan.

### 7.2 — Covering index
1. `SELECT amount FROM orders WHERE user_id = ?`.
2. EXPLAIN với index `(user_id)` → Extra hiển thị gì?
3. `DROP INDEX`, tạo `(user_id, amount)`.
4. EXPLAIN lại → Extra giờ là `Using index` (covering).
5. So sánh thời gian.

### 7.3 — Index killer refactor
1. `WHERE YEAR(created_at) = 2024` → no index.
2. Refactor → `WHERE created_at >= '2024-01-01' AND created_at < '2025-01-01'` → use index.
3. Bench speedup.

→ **War story #4**: "Em tối ưu query Xs → Yms bằng covering index sau khi EXPLAIN thấy table lookup..."
