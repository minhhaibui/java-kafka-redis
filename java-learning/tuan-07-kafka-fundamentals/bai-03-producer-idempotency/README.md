# Bài 3 — Producer Idempotency

## 📖 Bảng tra

| Thuật ngữ | Nghĩa |
|---|---|
| **Idempotent** | Gửi N lần = gửi 1 lần (no duplicate) |
| **PID** (Producer ID) | Unique mỗi producer instance |
| **Sequence number** | Counter per partition, increment mỗi msg |
| `enable.idempotence` | Config bật idempotent producer |

## 1. Vấn đề: duplicate khi retry

```
1. Producer send msg X
2. Broker receive + ghi log
3. ACK lost (network)
4. Producer timeout → retry
5. Broker ghi X lần 2 → DUPLICATE
```

## 2. Solution: `enable.idempotence=true`

```yaml
spring.kafka.producer.properties.enable.idempotence: true
spring.kafka.producer.acks: all
```

Kafka gen:
- **PID** unique per producer.
- **Sequence number** per partition, increment.

Broker dedup theo `(PID, partition, sequence)`:
- Sequence đã thấy → skip duplicate.
- Sequence gap → error (out of order).

→ **Exactly-once trong 1 producer session**.

### Side-effect bật idempotence

Tự động set:
- `acks=all`
- `max.in.flight.requests.per.connection ≤ 5`
- `retries=Integer.MAX_VALUE`

## 3. Limit

- PID **reset khi producer restart** → có thể duplicate cross-session.
- Chỉ dedup tại broker, không qua các topic khác.

→ Cần **transactional producer** (bài 5) cho exactly-once cross-session.

## 4. Tương đương Node `kafkajs`
```javascript
const producer = kafka.producer({ idempotent: true });
```

## 5. Câu hỏi interview

### Q1: Producer gửi duplicate khi nào?
> Retry sau ACK lost.

### Q2: `enable.idempotence=true` hoạt động sao?
> PID + sequence number per partition, broker dedup.

### Q3: Idempotent có exactly-once không?
> Trong 1 session: yes. Cross-session (producer restart): KHÔNG. Cần transactional.

### Q4: `max.in.flight.requests` ảnh hưởng gì?
> > 1 + retry có thể đảo thứ tự. Idempotence ép ≤ 5 + sequence check để giữ thứ tự.

## 6. Bài tập

1. Producer KHÔNG idempotent: simulate network glitch (kill broker giữa send) → duplicate.
2. Bật `enable.idempotence=true` → repeat → no duplicate.
3. Bench throughput trước/sau (slight slower do constraint).
4. Restart producer giữa → check vẫn duplicate cross-session.
