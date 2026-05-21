# Tuần 7 — Kafka Fundamentals

**Mục tiêu**: master ALL câu hỏi Kafka mà ông anh kể — INCLUDE Kafka transactions (cái ông anh KHÔNG trả lời được).

## 6 bài

| Bài | Chủ đề |
|---|---|
| [01](bai-01-producer-consumer-broker/) | Khái niệm: producer, consumer, broker, topic, partition, offset, group |
| [02](bai-02-partitioning-ordering/) | Partitioning, key-based routing, ordering guarantee, partition sizing |
| [03](bai-03-producer-idempotency/) | `enable.idempotence`, PID + sequence number |
| [04](bai-04-consumer-idempotency/) | Idempotency key, dedup table, upsert |
| [05](bai-05-kafka-transactions/) | **Exactly-once**, transactional.id, read_committed — **must master** |
| [06](bai-06-dlq-retry/) | DLQ, retry topic, poison pill |

## Setup

```yaml
# docker-compose.yml
services:
  zookeeper:
    image: confluentinc/cp-zookeeper:7.5.0
    environment:
      ZOOKEEPER_CLIENT_PORT: 2181
  kafka:
    image: confluentinc/cp-kafka:7.5.0
    depends_on: [zookeeper]
    ports: ["9092:9092"]
    environment:
      KAFKA_BROKER_ID: 1
      KAFKA_ZOOKEEPER_CONNECT: zookeeper:2181
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://localhost:9092
      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1
      KAFKA_TRANSACTION_STATE_LOG_REPLICATION_FACTOR: 1
      KAFKA_TRANSACTION_STATE_LOG_MIN_ISR: 1
```

## Tài liệu

- Confluent docs (free, official)
- "Kafka: The Definitive Guide" — Gwen Shapira (Confluent)
- "Designing Data-Intensive Applications" — Chapter 11
