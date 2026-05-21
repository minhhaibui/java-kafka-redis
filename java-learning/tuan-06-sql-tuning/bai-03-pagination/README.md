# Bài 3 — Pagination: Offset vs Keyset

> "Pagination cho 10M row làm sao" — câu hỏi phổ biến. Bạn từ Node có thể quen `OFFSET/LIMIT` — bài này dạy cursor pagination cho table lớn.

## 📖 Bảng tra

| Thuật ngữ | Nghĩa |
|---|---|
| **Offset/Limit** | `LIMIT 20 OFFSET 1000` — đơn giản, chậm khi offset lớn |
| **Keyset / Cursor pagination** | Dùng giá trị cuối page trước làm anchor |
| **Cursor** | Encoded "vị trí" để query page tiếp |
| **Deep pagination** | Page sâu (page 1000+) — offset bị bể |
| `Page<T>` vs `Slice<T>` | Spring Data: Page có COUNT, Slice không |

## 1. Offset/Limit — bẫy

```sql
SELECT * FROM orders ORDER BY created_at DESC LIMIT 20 OFFSET 100000;
```

DB phải scan + skip 100000 row → chậm dần.

→ OK cho page 1-50, **bể** ở page 5000.

## 2. Keyset Pagination

Dùng giá trị row cuối làm cursor:

```sql
-- Page 1
SELECT * FROM orders
ORDER BY created_at DESC, id DESC
LIMIT 20;
-- Lưu (last_created_at, last_id) làm cursor

-- Page 2
SELECT * FROM orders
WHERE (created_at, id) < (:last_created_at, :last_id)
ORDER BY created_at DESC, id DESC
LIMIT 20;
```

→ DB seek qua index → O(log N) per page → **constant time per page**.

## 3. So sánh

| | Offset | Keyset |
|---|---|---|
| Random access (jump page 100) | ✅ | ❌ |
| Deep pagination | ❌ chậm | ✅ |
| Insert/delete khi paginate | data shift | stable |
| Total count | ✅ | Cần COUNT(*) riêng |
| API design | `?page=5&size=20` | `?cursor=xxx&limit=20` |

## 4. Sort key phải UNIQUE

```sql
ORDER BY created_at DESC  -- ❌ không đủ nếu trùng created_at
```

→ Thêm secondary unique:
```sql
ORDER BY created_at DESC, id DESC
```

## 5. Spring Data implementation

```java
@Query("""
    SELECT o FROM Order o
    WHERE (o.createdAt < :cursorCreatedAt
        OR (o.createdAt = :cursorCreatedAt AND o.id < :cursorId))
    ORDER BY o.createdAt DESC, o.id DESC
""")
List<Order> findByCursor(Instant cursorCreatedAt, Long cursorId, Pageable limit);
```

Encode cursor cho client:
```
cursor = base64({"createdAt":"2024-...","id":12345})
```

## 6. Spring Data `Page` vs `Slice`

- `Page<T>` → thêm `COUNT(*)` query → biết total page → **đắt với big table**.
- `Slice<T>` → 1 query LIMIT n+1, biết có next hay không, không count total.

→ Big table: **dùng Slice**.

## 7. Câu hỏi interview

### Q1: Tại sao offset paginate chậm dần?
> DB scan + skip toàn bộ row trước offset.

### Q2: Keyset pagination là gì?
> Dùng giá trị cuối page làm anchor, query với WHERE > anchor.

### Q3: Khi nào dùng offset, khi nào keyset?
> Offset: UI có jump-to-page. Keyset: infinite scroll, deep pagination, API.

### Q4: Page<T> vs Slice<T>?
> Page có COUNT(*) đắt. Slice không.

### Q5: Cursor cần encode?
> Có, để hide implementation + chống tamper.

## 8. Bài tập

1. Bảng 10M row.
2. Offset paginate page 1 vs page 10000 → đo time.
3. Implement keyset → time stable cả page 10000.
4. Controller `/orders?cursor=&limit=20` trả `{items, nextCursor}`.
5. Edge case: ngày trùng nhau → đảm bảo không miss/duplicate.
