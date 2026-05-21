# Tuần 4 — Database Index Internals

**Mục tiêu**: trả lời được CHUỖI câu hỏi index của ông anh — từ "B+tree là gì" đến "covering index có thực sự tối ưu chưa".

## 6 bài

| Bài | Chủ đề |
|---|---|
| [01](bai-01-btree-vs-bplus/) | B-Tree vs B+Tree, tại sao MySQL chọn B+ |
| [02](bai-02-clustered-secondary-index/) | InnoDB clustered vs secondary index, "Index lưu ở đâu" |
| [03](bai-03-composite-covering-index/) | Composite index, leftmost prefix, covering index |
| [04](bai-04-cardinality-selectivity/) | Khi nào KHÔNG nên đánh index |
| [05](bai-05-explain-analyze/) | Đọc EXPLAIN, type, key, rows, Extra |
| [06](bai-06-partitioning/) | RANGE/LIST/HASH partition |

## Setup

```bash
# Postgres + MySQL local (chọn 1, recommend MySQL vì interview hỏi nhiều)
docker run -d --name mysql -e MYSQL_ROOT_PASSWORD=root -p 3306:3306 mysql:8

# Tạo bảng + load 1M row test data — sẽ có script trong bai-01
```

## Tài liệu

- "Use The Index, Luke" — Markus Winand (free online, BẮT BUỘC ĐỌC)
- "High Performance MySQL" Chapter 5
