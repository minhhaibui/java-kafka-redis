# War Story #3 — Outbox Pattern cho Lost Event

## Script gốc

### Context (15s)
"Trong booking platform, sau khi booking tạo thành công, hệ thống cần publish event `BookingCreated` lên Kafka để notification service + audit service consume. Ban đầu em code: `@Transactional → save booking → kafkaTemplate.send`."

### Problem (20s)
"Em chạy chaos test: kill app process giữa lúc commit DB và kafkaTemplate.send. Kết quả: booking có trong DB nhưng event không lên Kafka — notification và audit miss. Đây là **dual-write problem** — 2 system không atomic."

### Investigation (30s)
"Em research: pattern phổ biến là **Transactional Outbox**. Ý tưởng: ghi event vào table `outbox` trong cùng transaction với business write → tách process khác relay event sang Kafka. Vì cả 2 ghi vào cùng DB transaction nên atomic, không bao giờ inconsistency."

### Solution (40s)
"Implementation:
1. Bảng `outbox(id UUID, aggregate_id, event_type, payload JSONB, created_at, processed_at NULL)`.
2. `BookingService.book()`: `@Transactional` ghi `booking` + ghi outbox row → commit cả 2 atomic.
3. `@Scheduled(fixedDelay=500ms)` worker query `WHERE processed_at IS NULL`, push từng batch lên Kafka, mark `processed_at`.
4. Kafka key = aggregate_id để giữ ordering trong cùng booking.
5. Consumer (notification, audit) dedup theo `event.id` qua Inbox pattern.

Trade-off:
- Polling lag ~500ms — cho production scale lớn em sẽ migrate sang Debezium CDC.
- Outbox table grow — cron cleanup `processed_at < NOW() - 7 days`."

### Impact (15s)
"Chaos test lại: kill app giữa chừng → restart → polling worker đẩy event còn lại lên Kafka. **Zero event lost** trong 50 lần chaos. Học được: dual-write là code smell trong distributed system — luôn dùng outbox khi cần atomic 'save DB + publish'."

## 3 follow-up

### Q1: "Polling 500ms có chậm không?"
A: "Cho most use case OK. Nếu cần realtime sub-100ms, em chuyển sang Debezium CDC — đọc binlog Postgres WAL trực tiếp, push outbox row lên Kafka không cần app code. Trade-off: cần thêm infra Kafka Connect."

### Q2: "Tại sao không dùng 2PC?"
A: "2PC (XA) block, không scale với microservice, support kém ở Kafka. Outbox + idempotent consumer là cách pragmatic được Microservices Patterns (Chris Richardson) recommend."

### Q3: "Consumer nhận duplicate event thì sao?"
A: "Outbox guarantee at-least-once, không exactly-once. Consumer phải idempotent — em implement Inbox pattern: insert event.id vào table `inbox` cùng transaction với business write; nếu event.id đã tồn tại thì skip. UNIQUE constraint đảm bảo dedup."
