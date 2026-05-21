# Bài 5 — Mock System Design

> Practice 5 đề. 45 phút/đề.

## 📖 Framework trả lời

**Đừng dive code.** Đi qua 6 step:

### 1. Clarify (5 phút)
- Scope use case?
- Scale: user, QPS, data size?
- Latency target?
- Read/write ratio?
- Consistency requirement?

### 2. Estimate (5 phút)
- DAU/MAU.
- QPS = DAU × action / 86400 × peak_ratio.
- Storage = entry_size × total × replication.
- Bandwidth.

### 3. API design (5 phút)
- 3-5 endpoint chính. REST hoặc gRPC.
- Request/response format.

### 4. Data model + storage (10 phút)
- SQL or NoSQL? Why?
- Schema chính.
- Indexing.
- Partitioning?

### 5. High-level architecture (10 phút)
- Vẽ: Client → CDN → LB → API → Service → DB/Cache/Queue.
- Service boundary.
- Async vs sync.

### 6. Deep dive (10 phút) — INTERVIEWER LEADS
- 1-2 bottleneck/feature → đi sâu.
- Cache, sharding, replication, EC.
- Failure scenarios + recovery.

---

## 5 đề practice

### Đề 1 — URL Shortener (tinyurl)
Hint:
- Long URL → short code 6-7 char.
- Base62 + counter, hoặc hash + collision retry.
- Read >> write → heavy cache.
- KV (DynamoDB) hoặc SQL với index trên short code.

Deep dive: collision, custom alias, analytics, expiration.

### Đề 2 — Rate Limiter
(Đã làm bài 3 — design full)

### Đề 3 — Booking System (= mini-booking-platform)
Hint:
- Inventory, search, booking tx, payment.
- Race condition → distributed lock OR pessimistic DB.
- Eventually consistent search (Elasticsearch).
- Saga payment + notification.

Deep dive: war stories (lock, outbox).

### Đề 4 — Newsfeed (Facebook/Twitter)
Hint:
- Push vs pull vs hybrid.
- Push: fanout on write → fast read, slow write, celebrity problem.
- Pull: fanout on read → simple, slow read.
- Hybrid: push cho normal, pull cho celebrity.
- Timeline cache Redis Sorted Set (score=ts).
- Ranking algorithm.

### Đề 5 — Notification Service
Hint:
- Channel: email, push, SMS, in-app.
- Async: API → Kafka → workers per channel.
- Idempotency per notification ID.
- Retry + DLQ.
- Rate limit per user per channel.
- Template service.

---

## Cách practice

1. Chọn 1 đề.
2. Bấm giờ 45 phút.
3. Tự nói/vẽ giấy hoặc Miro/draw.io.
4. So với reference (Alex Xu / Engineering blog).
5. Identify gap → đọc thêm.

## Resource

- **"System Design Interview" Vol 1 + 2** — Alex Xu.
- High Scalability blog.
- Engineering blogs: Uber, Netflix, Discord, Figma.
- ByteByteGo Newsletter.

---

## 🎉 Hết tuần 9
