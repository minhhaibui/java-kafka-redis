# Bài 2 — Partitioning, Ordering, Partition Sizing

> Trả lời 2 câu của ông anh: ordering + tính số partition + consumer.

## 📖 Bảng tra

| Thuật ngữ | Nghĩa |
|---|---|
| **Partition key** | Determinant để Kafka route msg vào partition |
| **Round-robin** | Phân bổ msg đều khi không có key |
| **Sticky partitioner** | Default Kafka 2.4+ — batch theo partition cho hiệu suất |
| **Rebalance** | Reassign partition khi consumer join/leave |
| **Cooperative rebalance** | Incremental rebalance, không stop-the-world |
| **Throughput per partition** | ~10 MB/s write, ~tens MB/s read |

## 1. Ordering — quy tắc vàng

**Order guarantee chỉ trong 1 partition**.

→ Cùng `key` → cùng partition → đảm bảo thứ tự.

```java
kafka.send("user-events", String.valueOf(userId), eventJson);
// Tất cả event của user 123 vào cùng partition → tuần tự.
```

### Tương đương kafkajs
```javascript
await producer.send({
    topic: 'user-events',
    messages: [{ key: userId, value: JSON.stringify(event) }]
});
```

### Limit ordering

Trong 1 partition, **multi-thread consumer** có thể out-of-order. Để safe → **1 consumer thread** per partition.

## 2. Partition sizing — công thức

```
target_throughput = peak msg/sec × peak size kB
per_partition_throughput ≈ 10 MB/s write

num_partition = max(
    target_write / per_partition_write,
    target_read / per_partition_read
)
```

**Ví dụ**:
- Peak: 50k msg/sec × 1KB = 50 MB/s.
- 50/10 ≈ 5 partition (write-bound).
- 4 consumer group cùng đọc → cần 4× = 20 partition.
- → Chọn 20.

### Trade-off

| Quá ít | Quá nhiều |
|---|---|
| Không scale consumer | Overhead broker (metadata, file handle) |
| Throughput bottleneck | Rebalance chậm |
| | End-to-end latency cao |

**Rule of thumb**: max 1-2k partition per broker.

## 3. Consumer count

```
num_consumer_per_group ≤ num_partition
```

Throughput cần cao + processing chậm → tăng consumer (đến giới hạn partition).

**Tính**:
- Avg processing 100ms/msg.
- Throughput cần 1000 msg/s.
- → 100 thread = 100 consumer → cần ≥ 100 partition.

## 4. Rebalance

Khi consumer join/leave group → partition reassign:
- **Stop-the-world** (default): pause hết → reassign → resume.
- **Sticky/Cooperative** (`CooperativeStickyAssignor`): incremental, chỉ chuyển partition cần.

```yaml
spring.kafka.consumer.properties.partition.assignment.strategy: org.apache.kafka.clients.consumer.CooperativeStickyAssignor
```

## 5. Câu hỏi interview

### Q1: Đảm bảo message đẩy đúng thứ tự?
> Cùng partition = cùng key.

### Q2: Tính số partition thế nào?
> Target throughput / per_partition_throughput. Kết hợp consumer count.

### Q3: Số consumer trong group?
> ≤ số partition. ≥ ceil(throughput / per_consumer_throughput).

### Q4: Rebalance impact giảm thế nào?
> Sticky/Cooperative assignor.

## 6. Bài tập

1. Topic 6 partition, key = userId.
2. Producer: 100 event cho 5 user.
3. Consumer single: in (partition, offset, key). Quan sát event cùng user ở cùng partition.
4. 2 consumer cùng group → quan sát assign.
5. Thêm consumer 3 → trigger rebalance, quan sát log.
6. Bench 1 partition vs 10 partition throughput.
