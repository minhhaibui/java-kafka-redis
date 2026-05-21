# Bài 4 — Consumer Idempotency

## 📖 Bảng tra

| Thuật ngữ | Nghĩa |
|---|---|
| **At-least-once** | Kafka default — có thể duplicate |
| **Exactly-once** | Effect = process 1 lần |
| **Idempotency key** | UUID/eventId unique mỗi event |
| **Dedup table** | DB table track event đã process |
| **Manual commit** | Consumer tự control khi commit offset |
| **Auto commit** | Kafka tự commit định kỳ (nguy hiểm) |

## 1. Vấn đề

Kafka guarantee **at-least-once** mặc định. Consumer process xong nhưng commit offset fail → restart → reprocess → side-effect 2 lần (vd charge 2 lần).

## 2. Solution: idempotent consumer

### Pattern 1 — Idempotency key + dedup table

```java
@KafkaListener(topics = "payments")
@Transactional
public void handle(PaymentEvent event) {
    if (processedEventRepo.existsById(event.id())) return;
    
    chargeCustomer(event);
    processedEventRepo.save(new ProcessedEvent(event.id(), Instant.now()));
}
```

DB UNIQUE constraint trên `event_id` chống duplicate.

### Pattern 2 — Upsert (idempotent operation)

Side-effect UPDATE → UPSERT thay INSERT:

```sql
INSERT INTO user (id, name) VALUES (?, ?)
ON CONFLICT (id) DO UPDATE SET name = EXCLUDED.name;
```

→ Process N lần = 1 lần.

### Pattern 3 — Versioned event

```java
event { id, version, payload }
// DB store last_version_per_id. Reject nếu version <= last_version.
```

→ Chống replay attack + out-of-order.

## 3. Manual commit — recommend production

```yaml
spring.kafka.consumer.enable-auto-commit: false
spring.kafka.listener.ack-mode: MANUAL
```

```java
@KafkaListener(topics = "x")
public void handle(ConsumerRecord<?,?> rec, Acknowledgment ack) {
    try {
        process(rec);
        ack.acknowledge();   // ← chỉ commit khi xử lý xong
    } catch (Exception e) {
        // không ack → reprocess sau
    }
}
```

> **Auto commit nguy hiểm**: commit theo interval, có thể commit trước khi process xong → mất message khi crash.

## 4. Câu hỏi interview

### Q1: Đảm bảo idempotent consumer?
> Dedup table + tx, hoặc UPSERT.

### Q2: Tại sao auto-commit nguy hiểm?
> Commit theo interval — có thể commit trước process → mất msg khi crash.

### Q3: Idempotency key đặt ở đâu?
> Producer gen UUID, put vào header hoặc payload.

### Q4: At-least-once vs exactly-once?
> AL: có thể duplicate, consumer phải dedup. EO: Kafka transaction (bài 5) hoặc app dedup.

## 5. Bài tập

1. Producer gửi event có `eventId = UUID`.
2. Consumer INSERT `(eventId, processedAt)` UNIQUE.
3. Test: gửi 100 event, restart consumer giữa → check no duplicate side-effect.
4. Refactor sang UPSERT.
5. Manual commit pattern: throw exception → reprocess.
