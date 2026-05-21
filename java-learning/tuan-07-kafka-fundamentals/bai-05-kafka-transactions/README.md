# Bài 5 — Kafka Transactions (Exactly-Once)

> **Bài quan trọng nhất tuần 7.** Ông anh KHÔNG trả lời được. Master để vượt qua interview.

## 📖 Bảng tra

| Thuật ngữ | Nghĩa |
|---|---|
| **Transactional producer** | Producer dùng tx, multi-send atomic |
| `transactional.id` | Unique persistent ID, sống qua restart |
| `sendOffsetsToTransaction` | Gắn offset commit vào tx, atomic với send |
| `isolation.level=read_committed` | Consumer chỉ thấy msg committed |
| **Read-process-write** | Pattern consume A → process → produce B |
| **Zombie producer** | Producer cũ restart, coordinator fence ra |

## 1. Vấn đề cần exactly-once

Pattern read-process-write:
```
1. Consume msg X từ topic A (offset 100)
2. Process → result Y
3. Produce Y sang topic B
4. Commit offset 100

Crash giữa 3-4:
- Restart → consume X lại → produce Y lần 2 → DUPLICATE downstream
```

Idempotent producer chỉ giải retry trong session. Cần **transaction** để atomic: produce + commit offset.

## 2. Setup

```yaml
spring.kafka.producer.transaction-id-prefix: tx-       # bật transactional
spring.kafka.producer.properties.enable.idempotence: true
spring.kafka.producer.acks: all

spring.kafka.consumer.isolation-level: read_committed  # chỉ đọc msg committed
```

## 3. Code pattern

```java
@Bean
public KafkaTransactionManager kafkaTxManager(ProducerFactory<?,?> pf) {
    return new KafkaTransactionManager(pf);
}

@Transactional("kafkaTxManager")
public void processOrder(ConsumerRecord<String, OrderEvent> in) {
    OrderEvent event = in.value();
    PaymentEvent out = process(event);
    kafkaTemplate.send("payments", out.id(), out);
    // Spring Kafka auto sendOffsetsToTransaction → commit offset input as part of tx
}
```

Hoặc thấp hơn:
```java
producer.initTransactions();
producer.beginTransaction();
try {
    producer.send(new ProducerRecord<>("payments", out));
    Map<TopicPartition, OffsetAndMetadata> offsets = Map.of(
        new TopicPartition("orders", 0), new OffsetAndMetadata(101)
    );
    producer.sendOffsetsToTransaction(offsets, consumer.groupMetadata());
    producer.commitTransaction();
} catch (Exception e) {
    producer.abortTransaction();
}
```

## 4. Cốt lõi

- **`transactional.id`**: unique per producer **persistent** (sống qua restart). Coordinator fence zombie producer cũ.
- **`sendOffsetsToTransaction`**: gắn offset commit vào tx → atomic với send.
- **`isolation.level=read_committed`**: KHÔNG đọc msg trong tx chưa commit.

## 5. Transaction state log

Kafka có internal topic `__transaction_state` lưu state tx. Producer crash giữa tx → coordinator detect timeout → **abort** → msg marked aborted → consumer skip.

## 6. So sánh

| | Idempotent | Transactional |
|---|---|---|
| Dedup retry trong session | ✅ | ✅ |
| Cross session | ❌ | ✅ |
| Atomic multi-partition send | ❌ | ✅ |
| Atomic send + offset commit | ❌ | ✅ |
| Read-process-write EOS | ❌ | ✅ |
| Throughput overhead | Tiny | ~10-30% |

## 7. Limit

- **Chỉ exactly-once trong Kafka**. Side-effect DB → cần outbox (tuần 8).
- Throughput giảm — trade-off chấp nhận cho correctness.
- `transactional.id` phải stable per producer → K8s: theo pod name.

## 8. Câu hỏi interview

### Q1: Exactly-once Kafka hoạt động sao?
> Transactional producer atomic send + sendOffsetsToTransaction, consumer read_committed.

### Q2: `transactional.id` để làm gì?
> Identify producer cross-restart, coordinator fence zombie cũ.

### Q3: `read_committed` khác `read_uncommitted`?
> Chỉ đọc msg đã commit, không thấy in-progress tx.

### Q4: Có giải quyết EOS với DB side-effect?
> KHÔNG. Cần outbox pattern.

### Q5: Tại sao cần idempotent + transactional?
> Tx wrap multi-send. Mỗi send vẫn cần dedup retry internal → idempotent.

## 9. Bài tập

### 9.1 — Transactional producer
1. Spring Kafka `transaction-id-prefix`.
2. `KafkaTemplate` trong `@Transactional` method.
3. Test: send 2 msg → throw giữa → cả 2 KHÔNG xuất hiện ở consumer `read_committed`.

### 9.2 — Read-process-write EOS
1. Topic `orders` → consumer → topic `payments`.
2. Wrap `@Transactional("kafkaTxManager")`.
3. Test crash scenarios:
   - Crash sau process trước send → no duplicate.
   - Crash sau send trước offset commit → no duplicate.

### 9.3 — Consumer isolation
1. Producer transactional, send + abort.
2. Consumer `read_uncommitted` → THẤY msg (rồi thấy abort).
3. Consumer `read_committed` → KHÔNG thấy.

→ **Bạn giờ trả lời được câu mà ông anh không trả lời được.**
