# Tiến độ build lộ trình học

> Note: cập nhật mỗi lần làm việc với Claude.

## Trạng thái: ✅ TOÀN BỘ 12 TUẦN — Node-friendly version (Rewrite v2)

Last update: 2026-05-21

**Rewrite v2 (2026-05-21)**: Tất cả 65 bài đã được rewrite theo style "Node.js comparison":
- Bảng tra cứu Java ↔ Node ở đầu mỗi bài.
- Code Java side-by-side với Node tương đương khi có thể.
- Định nghĩa mọi thuật ngữ Java-specific bằng analogies Node dev hiểu.
- Phân biệt khái niệm Node KHÔNG CÓ (checked exception, multi-thread, JVM bytecode).

---

## ✅ ĐÃ XONG

### Khung tổng thể
- [x] Folder skeleton đầy đủ 12 tuần / 66 bài (86 directory)
- [x] `README.md` master cho toàn bộ lộ trình
- [x] `MEMORY.md` lưu profile + progress vào memory system

### Tuần 1 — Java Core (HOÀN CHỈNH README + starter code)
- [x] README tuần + 7 bài lý thuyết chi tiết
- [x] 9 file Java starter code

### Tuần 2 — Spring Boot Core (6 bài, README đầy đủ)
- [x] IoC/DI, Bean scope, AOP, @Transactional deep dive, @Async, Config

### Tuần 3 — Spring Data JPA (6 bài, README đầy đủ)
- [x] Entity mapping, persistence context, N+1, JPQL projection, locks, project booking

### Tuần 4 — Database Index Internals (6 bài, README đầy đủ)
- [x] B+Tree, clustered/secondary, composite/covering, cardinality, EXPLAIN, partitioning

### Tuần 5 — Redis Cache Patterns (6 bài, README đầy đủ)
- [x] Data structures, cache patterns, stampede, avalanche/penetration, hot key, distributed lock

### Tuần 6 — SQL Tuning (5 bài, README đầy đủ)
- [x] Slow log, N+1 detect, pagination keyset, HikariCP, read-write split

### Tuần 7 — Kafka Fundamentals (6 bài, README đầy đủ)
- [x] Producer/Consumer/Broker, partitioning/ordering, producer idempotent, consumer idempotent
- [x] **Kafka transactions exactly-once** (cái ông anh không trả lời được)
- [x] DLQ + retry topic

### Tuần 8 — Distributed Patterns (5 bài, README đầy đủ)
- [x] Outbox, Inbox, Saga, CDC Debezium, Event Sourcing/CQRS

### Tuần 9 — System Design (5 bài, README đầy đủ)
- [x] CAP/PACELC, load balancing/consistent hashing, rate limiting, circuit breaker, mock SD

### Tuần 10 — Design Patterns (5 bài, README đầy đủ)
- [x] Creational, structural, behavioral, concurrency, refactor project

### Tuần 11 — Testing + Observability (5 bài, README đầy đủ)
- [x] JUnit/Mockito, Spring Boot Test slices, Testcontainers, Logging/MDC, Metrics/Tracing

### Tuần 12 — Interview Polish (4 bài, README đầy đủ + template)
- [x] CV STAR format + template `CV.md`
- [x] 4 war stories scripts đầy đủ:
  - `war-story-1-cache-stampede.md`
  - `war-story-2-distributed-lock.md`
  - `war-story-3-outbox-pattern.md`
  - `war-story-4-query-tuning.md`
- [x] 30 câu mock interview
- [x] 10 câu behavioral

---

## ⏳ CHƯA LÀM (Nice-to-have, không blocker)

### Starter code bổ sung (Tuần 2-11)
README đã đủ để bắt đầu học, nhưng có thể bổ sung starter code Java cho:
- [ ] Tuần 2 — Spring Boot core: project Spring với @Transactional bug demo, @Async demo
- [ ] Tuần 3 — JPA: project booking CRUD setup
- [ ] Tuần 4 — DB index: SQL scripts setup + 1M row test data
- [ ] Tuần 5 — Redis: SETNX lock, Redisson booking lock skeleton
- [ ] Tuần 6 — SQL tuning: HikariCP demo, keyset pagination implementation
- [ ] Tuần 7 — Kafka: docker-compose + producer/consumer/transactional examples
- [ ] Tuần 8 — Outbox skeleton + Debezium config
- [ ] Tuần 9-10-11 — System design diagrams, pattern examples, Testcontainers example

### Tuần 1 — 2 file Java còn thiếu (low priority)
- [ ] `bai-02-collections/src/TreeMapRange.java`
- [ ] `bai-02-collections/src/MutableKeyBug.java`
- [ ] Một vài file starter trong bài 03, 04, 06, 07

---

## 📋 GỢI Ý KHI USER QUAY LẠI

### Nếu user muốn bắt đầu học
Thứ tự đề xuất:
1. Đọc master `README.md` để có overview.
2. Bắt đầu Tuần 1 — `tuan-01-java-core/` có starter code, dễ bắt nhịp.
3. Mỗi cuối tuần viết `WEEKLY_NOTES.md` ghi lại insights.
4. Cuối tuần 3 bắt đầu build project `mini-booking-platform` xuyên suốt.

### Nếu user muốn mình build tiếp
Có thể request:
1. **Bổ sung starter code** cho tuần X — mình sẽ tạo Java/SQL files với TODO để user fill.
2. **Build skeleton project `mini-booking-platform`** — Spring Boot 3 + Postgres + Redis + Kafka, đầy đủ pom.xml + docker-compose.
3. **Expand 1 bài cụ thể** — nếu user muốn deeper deep dive.
4. **Mock interview Q&A** — mình sẽ play role interviewer, user trả lời.
5. **Code review** — user code 1 bài tập, mình review.

---

## 🔗 Liên kết nhanh

- Master plan: [README.md](README.md)
- Project xuyên suốt: [tuan-03-spring-data-jpa/bai-06-project-booking-crud/](tuan-03-spring-data-jpa/bai-06-project-booking-crud/)
- 4 war stories: [tuan-12-interview-polish/bai-02-war-stories/](tuan-12-interview-polish/bai-02-war-stories/)
- CV template: [tuan-12-interview-polish/bai-01-cv-star/CV.md](tuan-12-interview-polish/bai-01-cv-star/CV.md)
- 30 mock Q&A: [tuan-12-interview-polish/bai-03-mock-interview/](tuan-12-interview-polish/bai-03-mock-interview/)

## 📊 Số liệu

- 12 tuần × ~5-6 bài/tuần = **66 bài**
- README files: ~78 (66 bài + 12 tuần + master + war story files + CV)
- Starter Java files: 9 (Tuần 1)
- Total đọc: ~90 files
