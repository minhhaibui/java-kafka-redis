# Bài 4 — CDC với Debezium

## 📖 Bảng tra

| Thuật ngữ | Nghĩa |
|---|---|
| **CDC** (Change Data Capture) | Stream DB changes như event |
| **Binlog** (MySQL) | Log mọi write của MySQL |
| **WAL** (Write-Ahead Log) | Postgres equivalent |
| **Debezium** | Connector mạnh nhất cho CDC |
| **Kafka Connect** | Framework chạy Debezium |
| **Replication slot** | Postgres feature giữ WAL cho subscriber |

## 1. CDC = Change Data Capture

Đọc **binlog (MySQL) / WAL (Postgres)** → stream từng row change sang Kafka.

```
DB binlog/WAL ──Debezium──→ Kafka topic
                              ├── public.orders   (changes của bảng orders)
                              ├── public.outbox   (cho outbox pattern)
                              └── public.users
```

## 2. Use case

### 1. Outbox publisher (thay polling)
- Debezium đọc table `outbox` → push Kafka.
- No polling thread, low latency.

### 2. Sync DB → search engine / data warehouse
- DB → Kafka → Elasticsearch / BigQuery / S3.

### 3. Cache invalidation
- DB update → CDC event → invalidate Redis key.

### 4. Audit / replication
- Source of truth từ DB, không phụ thuộc app.

## 3. Setup Debezium

```yaml
# docker-compose.yml
services:
  kafka-connect:
    image: debezium/connect:2.4
    environment:
      BOOTSTRAP_SERVERS: kafka:9092
      GROUP_ID: 1
      CONFIG_STORAGE_TOPIC: connect_configs
      OFFSET_STORAGE_TOPIC: connect_offsets
```

Register connector:
```bash
curl -X POST http://localhost:8083/connectors -H "Content-Type:application/json" -d '{
  "name": "outbox-connector",
  "config": {
    "connector.class": "io.debezium.connector.postgresql.PostgresConnector",
    "database.hostname": "postgres",
    "database.dbname": "app",
    "table.include.list": "public.outbox",
    "transforms": "outbox",
    "transforms.outbox.type": "io.debezium.transforms.outbox.EventRouter"
  }
}'
```

Debezium có **Outbox Event Router**: đọc `outbox` → route topic dynamic theo `aggregate_type`.

## 4. Pitfall

- **Schema drift**: connector fail nếu schema không tương thích.
- **Initial snapshot**: lần đầu connect → snapshot toàn bảng → lâu cho table lớn.
- **Replication slot leak** (Postgres): connector down lâu → slot giữ WAL → disk full.
- **DDL**: `ALTER TABLE` OK; `DROP COLUMN` có thể break consumer.

## 5. Câu hỏi interview

### Q1: CDC là gì?
> Stream DB changes như event.

### Q2: Debezium đọc gì?
> Binlog MySQL / WAL Postgres.

### Q3: Khi nào dùng CDC thay polling outbox?
> Low latency, scale, không muốn app code.

### Q4: Replication slot là gì?
> Postgres feature giữ WAL cho subscriber. Leak slot → disk full.

### Q5: CDC duplicate event?
> Có khi connector restart → consumer phải idempotent.

## 6. Bài tập

1. Setup Debezium + Postgres + Kafka.
2. Tạo bảng outbox → INSERT → Kafka topic nhận event.
3. Apply EventRouter transform → route topic theo aggregate_type.
4. Test failover: kill Debezium → recover → no event lost.
5. Cache invalidation: CDC `users` → invalidate Redis `user:{id}`.
