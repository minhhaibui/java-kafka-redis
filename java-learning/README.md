# Lộ trình học Java Backend — 12 tuần

> Dành cho Node.js dev (~1.5 năm) chuyển sang Java backend mid-level.
> Mỗi bài học có: **Lý thuyết → Câu hỏi interview thường gặp → Bài tập thực hành → Self-check**.

## Cách sử dụng

1. Mỗi tuần là 1 folder `tuan-XX-*`, mỗi bài là 1 folder `bai-XX-*`.
2. Mở `README.md` của bài → đọc lý thuyết → làm bài tập trong `src/` → tự trả lời câu hỏi cuối bài.
3. **Không skip bài tập** — kiến thức không code lại sẽ quên trong 1 tuần.
4. Mỗi cuối tuần viết 1 file `WEEKLY_NOTES.md` tổng kết bằng lời của bạn (luyện diễn đạt cho interview).
5. Project xuyên suốt: `mini-booking-platform` — sẽ build từ tuần 3 trở đi.

## Bản đồ 12 tuần

| Tuần | Chủ đề | Mục tiêu |
|---|---|---|
| [01](tuan-01-java-core/) | Java Core cho Node.js dev | Nắm phần Java khác Node: JVM, GC, Generics, Stream, Concurrency |
| [02](tuan-02-spring-boot-core/) | Spring Boot — IoC, DI, AOP | Trả lời được câu @Transactional + AOP |
| [03](tuan-03-spring-data-jpa/) | Spring Data JPA + Hibernate | Hiểu N+1, lock optimistic/pessimistic |
| [04](tuan-04-db-index-internals/) | DB Index Internals | Trả lời chuỗi câu hỏi index của interviewer |
| [05](tuan-05-redis-cache-patterns/) | Redis Cache Patterns | Stampede, avalanche, penetration, hot key, distributed lock |
| [06](tuan-06-sql-tuning/) | SQL Tuning thực tế | Slow query, N+1 fix, keyset pagination, HikariCP |
| [07](tuan-07-kafka-fundamentals/) | Kafka — ordering, idempotency, transactions | Master cả phần ông anh không trả lời được (transactions) |
| [08](tuan-08-distributed-patterns/) | Outbox, Saga, CDC | War story #2: outbox pattern |
| [09](tuan-09-system-design/) | System Design | CAP, rate limiter, circuit breaker, mock design |
| [10](tuan-10-design-patterns/) | Design Patterns ứng dụng | Strategy, Template, Proxy (AOP), Builder |
| [11](tuan-11-testing-observability/) | Testing + Observability | Testcontainers, MDC, Micrometer, tracing |
| [12](tuan-12-interview-polish/) | CV + Mock Interview | STAR format, war stories, behavioral |

## 4 war stories cuối cùng (target cho interview)

Bạn sẽ build từng cái qua 12 tuần:

1. **Cache stampede gặp ở "production"** → fix bằng single-flight lock → giảm DB load X% (tuần 5)
2. **Distributed lock cho booking race condition** → 2 user đặt cùng 1 phòng (tuần 5)
3. **Outbox pattern fix lost event** sau khi service crash giữa lúc commit (tuần 8)
4. **Query chậm Y giây → đánh covering index** → còn Z ms (tuần 4)

## Setup trước khi bắt đầu

```bash
# Cài Java 21 (LTS)
brew install openjdk@21

# Cài Maven hoặc Gradle (chọn Maven cho dễ)
brew install maven

# Cài Docker (cho Postgres/Redis/Kafka từ tuần 5)
brew install --cask docker

# IDE: IntelliJ IDEA Community Edition (free)
brew install --cask intellij-idea-ce
```

Verify:

```bash
java -version    # phải hiện 21
mvn -version
docker --version
```
