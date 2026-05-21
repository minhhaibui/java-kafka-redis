# Bài 2 — Clustered vs Secondary Index

> Trả lời câu **"Index lưu ở đâu?"** mà ông anh kể. Khái niệm này không Java/Node specific — bạn dùng Postgres/MySQL từ Node cũng cần biết.

---

## 📖 Bảng tra

| Thuật ngữ | Nghĩa nôm na |
|---|---|
| **Clustered index** | Index có data CHÍNH lưu cùng leaf (InnoDB, không có ở Postgres) |
| **Secondary index** | Index leaf chỉ chứa key + con trỏ về clustered |
| **Heap table** | Bảng không có clustered index (Postgres default, MySQL MyISAM) |
| **Tuple** | 1 row trong Postgres |
| **ctid** | Postgres tuple ID (vị trí vật lý) |
| **ROWID** | Hidden PK của InnoDB nếu không khai báo |
| **Table lookup / back to table** | Sau khi tìm trong secondary phải sang clustered lấy data |

---

## 1. Clustered Index (InnoDB MySQL)

- **Leaf node của clustered index CHÍNH LÀ DATA**.
- 1 table chỉ có **1 clustered index** (mặc định là PRIMARY KEY).
- Nếu không có PK → InnoDB dùng UNIQUE NOT NULL đầu tiên; không có nữa → tự tạo hidden ROWID.

→ **Bảng InnoDB chính là cây B+ với key là PK, leaf chứa cả row.**

## 2. Secondary Index

- Leaf chứa **key + giá trị PK** (KHÔNG phải data).
- Lookup data: tìm trong secondary → lấy PK → tìm trong clustered (gọi là **table lookup** hoặc **back to table**).
- **2 lần leo cây B+**.

```
SELECT * FROM orders WHERE user_id = 123;

1. Secondary index (idx_user)
   user_id=123 → pk=[1001, 1042, 1099]

2. Clustered index (PK)
   pk=1001 → full row
   pk=1042 → full row
   pk=1099 → full row
```

## 3. Hệ quả thực tế

- **PK ngắn càng tốt** (thường BIGINT 8 byte) vì secondary index nhân bản PK ở mọi leaf entry.
- **Secondary chậm gần gấp đôi clustered** vì 2 lần lookup.
- **Covering index** (bài 3) giải quyết bằng cách thêm column vào index → không cần lookup.

---

## 4. Postgres khác MySQL InnoDB

| | MySQL InnoDB | Postgres |
|---|---|---|
| Clustered index | PK | KHÔNG có clustered |
| Secondary leaf | Chứa PK | Chứa `ctid` (tuple location) |
| Heap | KHÔNG | CÓ — table là heap |
| Reindex sau update | Không cần | Có thể fragment, `VACUUM` định kỳ |

→ Postgres mọi index đều là secondary, trỏ tới ctid (vị trí trong heap).

---

## 5. UUID làm PK — coi chừng

Trong Node bạn quen dùng UUID (vd `crypto.randomUUID()`) hay MongoDB ObjectID. Đẹp ở chỗ distributed-friendly nhưng:

- **UUID random** → leaf insert ngẫu nhiên → **page split nhiều** → fragmentation → chậm.
- **PK 16 bytes** (vs BIGINT 8) → secondary index lớn gấp đôi.

### Giải pháp

- **UUIDv7** (sortable, time-based) → insert tuần tự ở cuối → không split.
- Hoặc **BIGINT auto-increment** + UUID phụ làm external ID.

---

## 6. Câu hỏi interview

### Q1: Index lưu ở đâu?
> Cùng tablespace với table. Clustered index lưu cùng data (InnoDB). Secondary tách file riêng (logically).

### Q2: Clustered khác Secondary index?
> Clustered leaf = data, 1 per table. Secondary leaf = key + PK (InnoDB) hoặc ctid (Postgres), nhiều cái được.

### Q3: Tại sao secondary index của InnoDB phải 2 lần lookup?
> Leaf chỉ chứa PK, phải sang clustered lookup data.

### Q4: Nếu table không có PK thì InnoDB làm sao?
> Dùng UNIQUE NOT NULL đầu tiên. Không có nữa → tự tạo hidden 6-byte ROWID.

### Q5: PK dùng UUID có hại gì?
> UUID random → insert ngẫu nhiên trong B+Tree → page split, fragmentation. Solution: UUIDv7 sortable hoặc BIGINT + UUID phụ.

---

## 7. Bài tập

### 7.1 — Quan sát index trên table
```sql
-- MySQL
SHOW INDEX FROM orders;

-- Postgres
\d+ orders
SELECT * FROM pg_indexes WHERE tablename = 'orders';
```

### 7.2 — UUID random vs sortable bench
1. Tạo 2 table: `orders_uuid_random` (PK UUID), `orders_uuid_v7` (PK UUIDv7).
2. Insert 100k row mỗi bảng.
3. So thời gian + table size + index fragmentation.

### 7.3 — Table lookup detection
```sql
EXPLAIN SELECT amount FROM orders WHERE secondary_col = ?;
```
Quan sát Extra column (MySQL) — nếu có `Using where` → có table lookup. Nếu `Using index` → covering, không lookup.
