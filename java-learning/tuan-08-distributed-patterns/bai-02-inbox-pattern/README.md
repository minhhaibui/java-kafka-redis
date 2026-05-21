# Bài 2 — Inbox Pattern

## 📖 Bảng tra

| Thuật ngữ | Nghĩa |
|---|---|
| **Inbox table** | DB table track event đã consume |
| **Idempotency key** | UUID/eventId unique mỗi event |
| **Effect exactly-once** | Side-effect chỉ apply 1 lần (dù delivery N lần) |

## 1. Mục đích

Counterpart của outbox: đảm bảo consumer xử lý event **idempotent** + at-least-once → **effect exactly-once**.

## 2. Schema

```sql
CREATE TABLE inbox (
  event_id UUID PRIMARY KEY,
  consumed_at TIMESTAMP DEFAULT NOW()
);
```

## 3. Pattern

```java
@KafkaListener(topics = "bookings")
@Transactional
public void handle(BookingEvent event) {
    // Step 1: check + insert idempotency key
    if (inboxRepo.existsById(event.eventId())) return;
    inboxRepo.save(new InboxRecord(event.eventId()));
    
    // Step 2: business logic — cùng tx với inbox insert
    notifyService.send(event);
    metricsService.increment(event);
}
```

**Quan trọng**: insert inbox + business logic **CÙNG 1 tx**.

Nếu business fail → tx rollback → inbox cũng rollback → re-process được.

→ Tránh: insert inbox xong, business throw → restart skip (vì inbox đã có) → MẤT side-effect.

## 4. Hoặc dùng `INSERT IGNORE / ON CONFLICT`

```sql
INSERT INTO inbox (event_id) VALUES (?) ON CONFLICT DO NOTHING;
-- Check rows affected: 0 = đã có, skip
```

## 5. Tại sao không thuần "check + insert"?

2 thread cùng process cùng eventId:
```
T1: check inbox → not exists
T2: check inbox → not exists
T1: insert + business
T2: insert (UNIQUE conflict!) + business → DUPLICATE!
```

→ Phải tx + UNIQUE constraint serialize qua DB lock.

## 6. Câu hỏi interview

### Q1: Inbox khác outbox?
> Outbox: producer side, ghi event chưa publish. Inbox: consumer side, track đã xử lý.

### Q2: Tại sao inbox + business phải cùng tx?
> Tránh race "insert inbox success → business fail → restart skip".

### Q3: Outbox + Inbox = exactly-once?
> **Effect** exactly-once (idempotent), không phải Kafka exactly-once.

### Q4: Inbox vs Kafka transaction?
> Inbox: DB side-effect dedup. Kafka tx: Kafka send + offset commit atomic.

## 7. Bài tập

1. Implement Inbox trong consumer booking.
2. Send 1 event 5 lần manual → consumer process 1 lần.
3. Test crash giữa inbox insert + business → restart vẫn process.
4. Bench throughput trước/sau (1 INSERT thêm/event).
