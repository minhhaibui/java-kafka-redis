# Bài 1 — Slow Query Log

> Node bạn có thể bật `logging: true` trong Sequelize. Production cần tool chuyên — bài này nhanh.

## 📖 Bảng tra

| Tool | DB | Tương đương Node |
|---|---|---|
| `slow query log` | MySQL | log Sequelize |
| `pt-query-digest` (Percona) | MySQL | (không có direct) |
| `pg_stat_statements` | Postgres | extension cũng dùng được từ Node |
| `auto_explain` | Postgres | (không có direct) |
| `EXPLAIN ANALYZE` | Both | giống |

---

## 1. MySQL slow query log

```sql
SET GLOBAL slow_query_log = ON;
SET GLOBAL long_query_time = 0.5;             -- query > 500ms log
SET GLOBAL log_queries_not_using_indexes = ON;
SHOW VARIABLES LIKE 'slow_query_log_file';
```

→ File log thô vô vọng. Dùng `pt-query-digest`:

```bash
pt-query-digest /var/log/mysql/slow.log > report.txt
```

Output (top 10 query tốn time nhất):
```
# Rank  Query ID    Response time  Calls  R/Call
#  1    0x12345abc  250.5s (72%)   1500   0.167s
#  2    0x67890def  45.2s (13%)    200    0.226s
```

→ Tối ưu top 1-2.

## 2. Postgres

### pg_stat_statements
```sql
CREATE EXTENSION pg_stat_statements;

SELECT query, calls, total_exec_time, mean_exec_time
FROM pg_stat_statements
ORDER BY total_exec_time DESC LIMIT 10;
```

### auto_explain
```
auto_explain.log_min_duration = 500ms
auto_explain.log_analyze = true
```
→ Auto log EXPLAIN ANALYZE cho query chậm.

## 3. Workflow

```
1. Enable slow log (long_query_time 100-500ms tùy app)
2. Chạy production 1-7 ngày
3. pt-query-digest aggregate → top 10
4. Cho mỗi query top:
   a. EXPLAIN → tìm full scan / filesort / temporary
   b. Thử CREATE INDEX
   c. EXPLAIN lại
   d. Vẫn slow → refactor query (JOIN order, subquery → JOIN, materialized view)
5. Đo với production traffic
```

## 4. Câu hỏi interview

1. **Làm sao biết query nào chậm trong production?** → slow log + pt-query-digest hoặc pg_stat_statements.
2. **Threshold long_query_time nên đặt bao nhiêu?** → Tùy SLA. API p99 < 500ms → set 100ms.
3. **APM (Datadog/New Relic) thay được slow log?** → Có, nhưng slow log free + chính xác hơn ở query level.

## 5. Bài tập

1. Local MySQL bật slow log threshold 50ms.
2. Chạy 1000 query mix (1 vài cố ý chậm).
3. `pt-query-digest` → đọc report.
4. Top 3 → tối ưu → đo lại.
5. Postgres: install `pg_stat_statements`, làm tương tự.
