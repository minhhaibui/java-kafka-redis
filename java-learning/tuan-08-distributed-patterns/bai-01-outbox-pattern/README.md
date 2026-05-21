# Bài 1 — Transactional Outbox Pattern

> **War story #3.** Pattern Node lẫn Java đều cần khi có "save DB + publish event". Concept không Java-specific.

## 📖 Bảng tra

| Thuật ngữ | Nghĩa |
|---|---|
| **Dual write** | Ghi 2 system (DB + Kafka) không atomic → có thể mismatch |
| **Outbox table** | DB table track event chưa publish |
| **Polling publisher** | Background thread quét outbox, push Kafka |
| **CDC publisher** | Debezium đọc binlog/WAL → push Kafka tự động |
| **Aggregate** | Object root trong DDD (vd Order, Booking) |

## 1. Vấn đề: dual-write

```java
@Transactional
public void createOrder(Order order) {
    orderRepo.save(order);                       // ghi DB
    kafkaTemplate.send("orders", order);         // publish Kafka
}
```

2 system khác nhau (DB + Kafka). **Không có distributed transaction**.

Fail scenarios:
1. DB commit OK → Kafka send fail → KHÔNG có event → downstream miss.
2. Kafka send OK → DB rollback → event nói "có order" nhưng DB không có.
3. App crash giữa commit DB và send Kafka → mất event.

### Tương đương Node
```javascript
await db.order.create({ data });        // DB save
await producer.send({ topic, value });  // Kafka publish
// Cùng vấn đề atomic
```

## 2. Solution: Outbox

**Ý tưởng**: ghi event vào DB **cùng tx business** → process khác relay sang Kafka.

```sql
CREATE TABLE outbox (
  id UUID PRIMARY KEY,
  aggregate_type VARCHAR(50),     -- "Order"
  aggregate_id VARCHAR(50),       -- "order:123"
  event_type VARCHAR(50),         -- "OrderCreated"
  payload JSONB,
  created_at TIMESTAMP,
  processed_at TIMESTAMP NULL,
  INDEX (processed_at, created_at)
);
```

```java
@Transactional
public void createOrder(Order order) {
    orderRepo.save(order);
    outboxRepo.save(new OutboxEvent(order, "OrderCreated"));
    // tx commit → cả 2 atomic
}
```

## 3. 2 cách relay

### A. Polling publisher

```java
@Scheduled(fixedDelay = 500)
@Transactional
public void publish() {
    List<OutboxEvent> events = outboxRepo.findUnprocessed(100);
    for (OutboxEvent e : events) {
        kafkaTemplate.send(e.topic, e.aggregateId, e.payload);
        e.markProcessed();
    }
}
```

✅ Đơn giản, no extra infra.
❌ Polling lag (~500ms), DB load.

### B. CDC (Debezium) — bài 4

Debezium đọc binlog → push outbox row sang Kafka. **No polling**, no app code, near-realtime.

## 4. Idempotent consumer bắt buộc

Outbox đảm bảo **at-least-once** (có thể duplicate khi crash giữa send và markProcessed).

→ Consumer phải dedup theo `event.id` (bài 2 Inbox).

## 5. Best practice

1. **Mỗi event 1 row** — không gộp.
2. **Event ID stable** — UUID khi insert outbox, KHÔNG re-gen.
3. **Cleanup**: cron delete `processed_at < NOW() - 7 days`.
4. **Aggregate_id làm Kafka key** → ordering per aggregate.
5. **Tách relay khỏi tx business** — relay async, không trong tx của business.

## 6. So với 2PC / XA

2PC cross DB + queue:
- Complex, slow, không scale.
- Hỗ trợ DB/queue kém.

→ **Outbox + idempotent consumer** là cách pragmatic modern.

## 7. Câu hỏi interview

### Q1: Tại sao không `@Transactional` + `kafkaTemplate.send` là xong?
> Dual write — không atomic. Có thể mất event.

### Q2: Outbox hoạt động ra sao?
> Ghi event vào table cùng tx → relay async qua polling/CDC.

### Q3: Polling vs CDC?
> Polling đơn giản, lag ~500ms. CDC nhanh, cần infra (Kafka Connect + Debezium).

### Q4: Outbox đảm bảo exactly-once?
> KHÔNG. At-least-once. Consumer phải idempotent.

### Q5: Bảng outbox lớn xử lý sao?
> Cleanup processed > N ngày. Có thể partition by time.

### Q6: App crash giữa tx?
> DB rollback → cả booking + outbox event đều rollback → consistency.

## 8. Bài tập

### 8.1 — Basic outbox + polling
1. Bảng `outbox` trong booking project.
2. `BookingService.book()` insert booking + insert outbox cùng tx.
3. `@Scheduled(fixedDelay=500ms)` publish unprocessed → Kafka.
4. Chaos test:
   - Crash sau insert outbox trước polling → restart → vẫn publish.
   - Crash trong polling sau send trước mark → restart → re-send (duplicate ở consumer).

### 8.2 — Aggregate ordering
1. Event có `aggregate_id = order:{id}`.
2. Polling batch theo aggregate_id giữ order.
3. Kafka key = aggregate_id → cùng partition.

### 8.3 — Cleanup
1. Cron delete outbox processed > 7 ngày.

→ **War story #3**: "Em từng có bug mất event do dual-write. Refactor outbox, từ X% lost → 0..."
