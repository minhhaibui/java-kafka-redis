# Bài 6 — Partitioning

> Ông anh kể "partition" — bạn từ Node có thể chưa gặp khái niệm này. Bài này giải thích nhanh.

---

## 📖 Bảng tra

| Thuật ngữ | Nghĩa nôm na |
|---|---|
| **Partition** | Chia 1 bảng logic thành nhiều "sub-table" theo key |
| **Partition pruning** | Optimizer biết WHERE match partition nào → skip partition khác |
| **RANGE / LIST / HASH / KEY** | 4 loại chia partition |
| **Sharding** | Chia data sang nhiều DB instance KHÁC NHAU (vs partition: cùng DB) |

---

## 1. Partition là gì

Chia 1 bảng logic thành nhiều bảng vật lý ngầm. Query đến bảng → optimizer chỉ scan partition liên quan.

```sql
CREATE TABLE orders (id BIGINT, created_at DATE, ...)
PARTITION BY RANGE (YEAR(created_at)) (
  PARTITION p2023 VALUES LESS THAN (2024),
  PARTITION p2024 VALUES LESS THAN (2025),
  PARTITION p2025 VALUES LESS THAN (2026),
  PARTITION p_future VALUES LESS THAN MAXVALUE
);

-- Query:
SELECT * FROM orders WHERE created_at = '2024-06-01';
-- → optimizer biết chỉ scan p2024
```

→ Đỡ phải scan p2023 + p2025.

## 2. Các loại

### RANGE (phổ biến nhất)
```sql
PARTITION BY RANGE (YEAR(created_at)) (
  PARTITION p2024 VALUES LESS THAN (2025),
  PARTITION p2025 VALUES LESS THAN (2026)
);
```

### LIST
```sql
PARTITION BY LIST (region) (
  PARTITION p_asia VALUES IN ('VN', 'JP', 'KR'),
  PARTITION p_us VALUES IN ('US', 'CA')
);
```

### HASH
```sql
PARTITION BY HASH (user_id) PARTITIONS 16;
-- → phân bổ đều, không range query
```

### KEY (MySQL)
Giống HASH nhưng dùng internal hash function.

---

## 3. Lợi ích

- **Partition pruning**: tự skip partition không liên quan.
- **Drop old data nhanh**: `ALTER TABLE ... DROP PARTITION p2023` → instant (vs DELETE chậm).
- **Multi-tier storage**: hot partition trên SSD, cold trên HDD.
- **Bulk insert**: load partition mới without locking toàn bảng.

## 4. Nhược điểm

- **UNIQUE constraint phải include partition key** → hạn chế business unique.
- **Foreign key KHÔNG support** trên partitioned table (MySQL).
- **Partition pruning chỉ work khi WHERE có partition key**.
- Phức tạp hơn — không nên dùng nếu bảng < 50M row.

---

## 5. Partition vs Sharding

| | Partitioning | Sharding |
|---|---|---|
| Phạm vi | Cùng DB instance | Nhiều DB instance |
| Logical | 1 bảng | Nhiều cluster |
| Routing | DB tự lo | App phải route (Vitess, Citus, app code) |
| Use case | Time-series, archive | Massive scale (10s of TB) |

---

## 6. Tương đương Node ORM

- Sequelize/Prisma KHÔNG có abstraction native cho partition.
- Phải migration SQL thủ công.
- Query qua ORM works bình thường — DB tự partition prune.

---

## 7. Câu hỏi interview

### Q1: Khi nào dùng partition?
> Time-series data, archive cũ, table > 100M row, query thường filter theo time/region.

### Q2: RANGE vs HASH?
> RANGE: cho range query + archive. HASH: phân bổ đều, không hỗ trợ range.

### Q3: Partition pruning là gì?
> Optimizer biết WHERE match partition nào → skip partition khác → đỡ scan.

### Q4: Tại sao UNIQUE phải include partition key?
> UNIQUE cần check toàn bộ — nếu không có partition key trong unique key thì phải scan toàn partition để check duplicate.

### Q5: Partition vs Sharding khác gì?
> Partition cùng DB; sharding nhiều DB instance. Partition đơn giản hơn, sharding phức tạp nhưng scale infinitely.

---

## 8. Bài tập

### 8.1 — Setup partitioned table
1. `orders_partitioned` RANGE theo `year(created_at)`, 5 partition.
2. Insert 100k row trải đều theo năm.

### 8.2 — Partition pruning
```sql
EXPLAIN SELECT * FROM orders_partitioned WHERE created_at = '2024-06-01';
-- MySQL: quan sát cột `partitions` chỉ có `p2024`
-- Postgres: quan sát plan chỉ scan p2024
```

### 8.3 — Drop partition
```sql
ALTER TABLE orders_partitioned DROP PARTITION p2023;
-- So time với DELETE FROM orders WHERE year(created_at) = 2023;
```

→ Drop partition gần như instant, DELETE quét + log → chậm nhiều.
