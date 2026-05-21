# Bài 1 — Kafka: Producer, Consumer, Broker, Topic, Partition

> Kafka không Java-specific — concept y hệt Node `kafkajs`. Chỉ là client library + Spring Kafka wrapper. Bạn có thể đã dùng từ Node.

## 📖 Bảng tra Kafka ↔ Node `kafkajs`

| Kafka concept | Java (Spring Kafka) | Node (kafkajs) |
|---|---|---|
| Topic | `KafkaTemplate` | `producer.send({ topic: ... })` |
| Partition | `int` trong `ProducerRecord` | `partition` field |
| Producer | `KafkaTemplate.send()` | `producer.send()` |
| Consumer | `@KafkaListener` | `consumer.run({ eachMessage })` |
| Consumer Group | `groupId` | `groupId` config |
| Offset | auto/manual commit | manual commit pattern |
| `acks=all` | producer property | producer config |
| Headers | `ProducerRecord.headers()` | `headers` field |

→ Concept identical. Switch giữa Node và Java chỉ là syntax client.

## 1. Khái niệm

```
Producer  ──→  Broker (Topic)  ──→  Consumer Group
                  ├── partition 0
                  ├── partition 1
                  └── partition 2
```

### Topic
- "Logical channel" cho message.
- VD: `orders`, `payments`, `notifications`.

### Partition
- 1 topic chia N partition.
- Mỗi partition = **append-only log** (immutable, sequential).
- Mỗi message có **offset** (số tự nhiên tăng dần).
- **Order chỉ guarantee trong 1 partition**, không phải toàn topic.

### Broker
- Server Kafka. Cluster có nhiều broker.
- Mỗi partition có 1 **leader** + N **follower** (replication).
- Read/write qua leader, follower replicate async.

### Producer
- Push message vào topic.
- Có thể chỉ định **key** → key quyết định partition (`hash(key) % numPartitions`).
- Không key → round-robin / sticky.

### Consumer
- Pull message.
- Track **offset** → resume khi restart.
- Auto-commit hoặc manual commit.

### Consumer Group
- N consumer cùng `groupId` chia partition.
- **1 partition → 1 consumer trong group**.
- Số consumer > số partition → consumer thừa **idle**.

## 2. Tại sao Kafka nhanh

- **Sequential disk write** — nhanh như memory.
- **Page cache OS** — không copy data nhiều lần.
- **Zero-copy** (`sendfile()`) — gửi file straight tới socket.
- **Batch** — producer/consumer batch nhiều msg.

## 3. Replication & acks

Producer `acks`:
- `acks=0`: fire-and-forget. Mất data nếu broker crash.
- `acks=1`: leader ack. Mất nếu leader crash trước replicate.
- `acks=all`: tất cả in-sync replica ack. **Bền nhất** — recommend.

## 4. Spring Kafka basic

```java
@Service
@RequiredArgsConstructor
public class OrderProducer {
    private final KafkaTemplate<String, OrderEvent> kafka;
    
    public void publish(OrderEvent event) {
        kafka.send("orders", event.orderId(), event);  // key = orderId
    }
}

@Service
public class OrderConsumer {
    @KafkaListener(topics = "orders", groupId = "order-service")
    public void handle(OrderEvent event) {
        process(event);
    }
}
```

```yaml
spring:
  kafka:
    bootstrap-servers: localhost:9092
    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JsonSerializer
      acks: all
    consumer:
      group-id: order-service
      key-deserializer: org.apache.kafka.common.serialization.StringDeserializer
      value-deserializer: org.springframework.kafka.support.serializer.JsonDeserializer
      properties.spring.json.trusted.packages: "*"
```

### Tương đương kafkajs Node
```javascript
const { Kafka } = require('kafkajs');
const kafka = new Kafka({ brokers: ['localhost:9092'] });

const producer = kafka.producer();
await producer.send({ topic: 'orders', messages: [{ key: orderId, value: JSON.stringify(event) }] });

const consumer = kafka.consumer({ groupId: 'order-service' });
await consumer.subscribe({ topic: 'orders' });
await consumer.run({ eachMessage: async ({ message }) => { ... } });
```

## 5. Câu hỏi interview

### Q1: Topic vs partition vs offset?
> Topic logical, partition physical, offset position trong partition.

### Q2: Order guarantee thế nào?
> Chỉ trong partition. Cùng key → cùng partition → order.

### Q3: Consumer group để làm gì?
> Scale — mỗi message 1 group đọc 1 lần. Nhiều group đọc song song toàn message.

### Q4: Replication ra sao?
> Leader + follower. ACK theo `acks` config.

### Q5: Tại sao Kafka throughput cao?
> Sequential disk, page cache, zero-copy, batch.

### Q6: Consumer > số partition?
> Bị idle.

## 6. Bài tập

1. `docker-compose up` Kafka.
2. CLI tạo topic 3 partition.
3. CLI producer gửi 30 msg.
4. 2 consumer cùng group → quan sát chia partition.
5. Spring Kafka producer + consumer.
6. Bench batch vs no-batch throughput.
