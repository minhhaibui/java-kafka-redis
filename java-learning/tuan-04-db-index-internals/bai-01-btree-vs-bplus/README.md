# Bài 1 — B-Tree vs B+Tree

> Bạn dùng PostgreSQL/MySQL/MongoDB từ Node → đã đánh index nhưng có thể chưa hiểu CẤU TRÚC nội bộ. Bài này không Java/Node specific — kiến thức DB chung. Interviewer Java sẽ hỏi sâu hơn Node interview.

---

## 📖 Bảng tra thuật ngữ

| Thuật ngữ | Nghĩa nôm na |
|---|---|
| **B-Tree** | Balanced Tree — cây cân bằng (multi-way), height O(log N) |
| **B+Tree** | Variant của B-Tree, leaf chứa hết data + linked list giữa leaf |
| **Node / Page** | 1 ô trong cây, thường 1 disk page ~16KB (InnoDB) |
| **Leaf node** | Node lá (cuối cây) |
| **Internal node** | Node giữa, chỉ chứa key + con trỏ con |
| **Fanout** | Số con tối đa của 1 node |
| **Cardinality** | Số giá trị unique trong column |
| **BST** | Binary Search Tree — cây nhị phân (mỗi node 2 con) |
| **Full scan** | Đọc toàn bộ bảng, không dùng index |
| **Disk I/O** | Lần đọc/ghi đĩa — chậm gấp 100x so với RAM |

---

## 1. Tại sao DB không dùng HashMap (như JS Object)

HashMap cho O(1) get nhưng:
- KHÔNG range query (`WHERE age BETWEEN 20 AND 30`).
- KHÔNG sort (`ORDER BY`).
- Resize tốn kém.

→ DB cần cấu trúc cây.

### Tại sao không BST (Binary Search Tree)?

BST có thể imbalanced → worst case O(N) khi insert sorted data.

```
Insert 1, 2, 3, 4, 5 vào BST:
1
 \
  2
   \
    3
     \  → linked list, O(N)
```

→ Cần cây **balanced** + **fanout cao** để giảm disk I/O.

---

## 2. B-Tree

- Mỗi node chứa **key + value + con trỏ con**.
- Balanced — height O(log N).
- Mỗi node = 1 disk page (~16KB InnoDB).
- Fanout cao (vài trăm key/node) → cây thấp, ít I/O.

## 3. B+Tree — DB modern dùng cái này

Khác B-Tree ở 2 điểm chính:

1. **Internal node chỉ chứa key** (không có value).
2. **Leaf node chứa tất cả key + value**, và **leaf nối doubly-linked list**.

```
                   [30 | 70]                    ← internal: chỉ key
                  ╱     |      ╲
              [10|20] [40|50|60] [80|90]        ← internal
              ╱  ╲    ╱   |   ╲   ╱   ╲
            ...  ...  ...        ...
        [1,a][3,c][8,e]→[10,j]→...→[90,z]       ← LEAF: key+value, doubly linked
```

### Lợi ích

1. **Internal node nhỏ** (chỉ key) → fanout cao hơn → cây thấp hơn → ít disk I/O.
2. **Range query nhanh**: tìm leaf đầu, walk linked list — không cần leo cây nhiều lần.
3. **Full scan via index**: walk linked list từ leaf đầu → cuối.

---

## 4. Ví dụ tốc độ thực tế

Bảng 1M row, mỗi page chứa 100 entry → B+Tree height ~ 3-4 level.

| | Query bằng index | Full scan |
|---|---|---|
| Disk read | ~4 | ~10,000 |
| Time | ~vài ms | ~vài giây |

→ Speedup ~2500x.

---

## 5. Index trong ORM bạn quen

### Sequelize
```javascript
const User = sequelize.define('User', {...}, {
    indexes: [{ unique: true, fields: ['email'] }]
});
```

### Prisma
```prisma
model User {
    email String @unique  // ← unique index
    @@index([userId, status])  // ← composite index
}
```

### JPA (Java)
```java
@Entity
@Table(indexes = @Index(columnList = "email", unique = true))
public class User { ... }
```

→ Concept same. Implement bên dưới đều là B+Tree.

---

## 6. Câu hỏi interview

### Q1: Tại sao MySQL chọn B+Tree mà không phải BST/Hash?
> BST không balanced (worst O(N)). Hash không range query, không sort. B+Tree: balanced, fanout cao → disk I/O ít, range query qua linked leaf nhanh.

### Q2: B-Tree khác B+Tree?
> B-Tree: value ở mọi node. B+Tree: value chỉ ở leaf, internal chỉ key, leaf liên kết doubly-linked.

### Q3: Height của B+Tree với 1M row?
> ~3-4 level với fanout ~100-200.

### Q4: Index complexity so với full scan?
> B+Tree: O(log N) = ~20 cho 1M row. Full scan: O(N) = 1M row.

### Q5: Tại sao mỗi node = 1 disk page?
> Disk I/O đắt — đọc 1 page (16KB) tốn time gần bằng đọc 1 byte. Đặt cả node trong 1 page → 1 disk I/O lấy được nhiều key/value.

---

## 7. Bài tập

### 7.1 — Setup test data 1M row
```sql
CREATE TABLE orders (
  id BIGSERIAL PRIMARY KEY,
  user_id BIGINT NOT NULL,
  amount NUMERIC(10,2),
  status VARCHAR(20),
  created_at TIMESTAMP
);

-- Insert 1M random orders (Postgres)
INSERT INTO orders (user_id, amount, status, created_at)
SELECT floor(random() * 100000)::bigint, random() * 1000, 'COMPLETED',
       NOW() - (random() * 365 * interval '1 day')
FROM generate_series(1, 1000000);
```

### 7.2 — Đo tốc độ với/không index
```sql
EXPLAIN ANALYZE SELECT * FROM orders WHERE user_id = 123;
-- Note "actual time"

CREATE INDEX idx_user ON orders(user_id);

EXPLAIN ANALYZE SELECT * FROM orders WHERE user_id = 123;
-- So sánh time
```

### 7.3 — Range query
```sql
EXPLAIN ANALYZE SELECT * FROM orders WHERE created_at BETWEEN '2024-01-01' AND '2024-02-01';
-- Thêm index theo created_at
CREATE INDEX idx_created ON orders(created_at);
-- Đo lại
```

→ Quan sát index dùng cho range tốt (nhờ doubly-linked leaf).
