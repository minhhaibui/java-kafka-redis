# Bài 6 — DLQ & Retry Topic

## 📖 Bảng tra

| Thuật ngữ | Nghĩa |
|---|---|
| **DLQ** (Dead Letter Queue) | Topic chứa msg fail mãi |
| **Poison pill** | Msg gây consumer fail vĩnh viễn |
| **Retry topic** | Topic riêng cho retry với delay |
| **Exponential backoff** | Retry delay tăng dần |

## 1. Poison pill problem

Msg gây consumer fail mãi (JSON malformed, business permanent fail):
- Try → fail → retry → fail → ...
- Partition **stuck** — không advance offset → traffic sau bị block.

## 2. Solution: DLQ

Sau N retry fail → push sang `topic.DLQ` → ack offset gốc → consumer advance.

```java
@Bean
public DefaultErrorHandler errorHandler(KafkaTemplate<?, ?> template) {
    return new DefaultErrorHandler(
        new DeadLetterPublishingRecoverer(template),
        new FixedBackOff(1000L, 3L)  // 3 retry, 1s between
    );
}

@KafkaListener(topics = "orders")
public void handle(Order order) {
    // throw → after 3 retry → DLQ → ack original
}
```

DLQ tự đặt tên: `orders.DLT` (Spring Kafka default).

## 3. Retry topic pattern (advanced)

Thay vì retry in-memory block partition → tách sang retry topic:

```
orders → fail → orders.retry.5s → orders.retry.30s → orders.retry.5m → orders.DLQ
```

Mỗi retry topic delay khác. Consumer chính KHÔNG bị block.

Spring `@RetryableTopic`:
```java
@RetryableTopic(
    attempts = "4",
    backoff = @Backoff(delay = 1000, multiplier = 2),
    dltTopicSuffix = ".dlq"
)
@KafkaListener(topics = "orders")
public void handle(Order order) { ... }
```

→ Auto-create `orders-retry-0`, `orders-retry-1`, `orders-retry-2`, `orders.dlq`.

## 4. DLQ monitoring

- Alert: DLQ topic > 0 msg → on-call.
- Replay tool: đọc DLQ → push lại topic gốc sau khi fix.

## 5. Schema evolution + skip pitfall

Msg fail vì schema mới consumer chưa support → vào DLQ + alert. **Đừng skip silently**.

## 6. Câu hỏi interview

### Q1: Poison pill là gì?
> Msg fail block partition.

### Q2: DLQ giải quyết ra sao?
> Sau N retry → push DLQ + ack original.

### Q3: Retry topic vs in-memory retry?
> Retry topic không block partition; in-memory đơn giản nhưng block khi backoff lâu.

### Q4: Khi nào KHÔNG retry?
> Business permanent error (not found, bad request) → push DLQ ngay.

## 7. Bài tập

1. Producer gửi 10 msg, 1 JSON sai.
2. Consumer fail → `DefaultErrorHandler` 3 retry → DLQ.
3. Replay tool: đọc DLQ → fix → push lại.
4. Implement `@RetryableTopic` với 3 retry topic.

---

## 🎉 Hết tuần 7
Bạn giờ master mọi câu Kafka — **plus** transactions vượt qua ông anh.
