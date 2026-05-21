# Bài 1 — CV theo STAR Format

> Bạn là Node dev chuyển Java. CV phải thể hiện **transferable skill** + **Java project học được**.

## 📖 Tip cho candidate transitioning Node → Java

| Sai | Đúng |
|---|---|
| "Self-learning Java" | "1.5 years Node.js production + Java self-study with project portfolio" |
| Liệt kê tech | Mỗi tech kèm số liệu impact |
| Hide Node background | Use Node experience làm leverage — bạn đã có production thinking |
| 3 trang CV | 1 trang |

## 1. STAR

- **S**ituation: bối cảnh.
- **T**ask: nhiệm vụ.
- **A**ction: hành động.
- **R**esult: kết quả (CÓ SỐ LIỆU).

## 2. Bullet tệ vs tốt

❌ **Tệ**: "Worked on backend, implemented APIs."

✅ **Tốt**: "Reduced order list API p99 latency from 2.3s to 180ms (-92%) by introducing covering index and DTO projection on 5M-row table, eliminating N+1 with @EntityGraph."

→ Số liệu + technique + impact.

## 3. Cấu trúc CV (1 trang)

```
[Name]
[Phone] | [Email] | LinkedIn | GitHub

SUMMARY (3-4 dòng)
Backend engineer with 1.5+ years Node.js production experience; recently
completed deep self-study of Java/Spring Boot stack covering distributed
patterns, Kafka exactly-once, and database performance tuning. Built
mini-booking-platform end-to-end as competence demonstration.

EXPERIENCE
[Company X] — Backend Developer (MM/YYYY – Present)
• Bullet 1 (high impact, có số)
• Bullet 2
• Bullet 3

EDUCATION
[University] — [Degree] (Year)

PROJECTS
mini-booking-platform — github.com/...
Spring Boot 3 + Postgres + Redis + Kafka. Implemented distributed lock
preventing double-booking, transactional outbox for reliable events,
covering index + EntityGraph reducing 51 queries → 2.

SKILLS
Languages: Java 21, Node.js, JavaScript, TypeScript
Frameworks: Spring Boot, Hibernate, Express.js
Data: PostgreSQL, MySQL, Redis, Kafka, MongoDB
DevOps: Docker, Kubernetes (basic), GitHub Actions
Observability: Prometheus, Grafana, OpenTelemetry, Jaeger
```

## 4. 10 bullet templates

Theo war stories tuần 5-8:

1. "Eliminated cache stampede on hot product endpoint by implementing single-flight with Redisson RLock; **DB query rate dropped X% at cache expiry**, p99 latency stable under 1k concurrent load test."

2. "Designed distributed lock with Redisson for booking flow to handle concurrent reservations on same room; **prevented double-booking** under 100 concurrent load test (1 success guaranteed)."

3. "Implemented transactional outbox pattern with polling publisher to guarantee atomic 'save + publish event'; **zero events lost** during chaos test (kill app mid-transaction)."

4. "Optimized order listing query 2.3s → 180ms (**-92%**) on 5M-row table by replacing offset pagination with keyset cursor, adding covering composite index, EntityGraph eliminating N+1 (51 queries → 2)."

5. "Implemented Kafka exactly-once read-process-write pipeline using transactional producer + sendOffsetsToTransaction; verified no duplicate downstream under restart chaos test."

6. "Reduced p99 API latency by 40% through HikariCP pool sizing (5 → 20) and identifying long-tx leaks via `leak-detection-threshold`."

7. "Set up observability stack (Prometheus + OpenTelemetry + Jaeger), enabling root-cause discovery of slow API in <5 min vs >30 min."

8. "Refactored payment module from switch-case (6 types, 400 LOC) to **Strategy pattern with Spring map injection**, reducing cyclomatic complexity 32 → 4."

9. "Wrote integration tests with Testcontainers (Postgres + Kafka + Redis), CI test pass rate **stable 100%** vs flaky H2-mock previously."

10. "Implemented rate limiter using Redis sliding window log (Lua script) protecting API at 1k req/s/IP; reduced bot abuse traffic ~80%."

## 5. Anti-pattern

- "Familiar with X" — meaningless.
- "Helped team to..." — không clear bạn làm gì.
- Liệt kê tech không context.
- > 1 trang (cho < 5 năm exp).
- Photo, hobbies, irrelevant info.

## 6. Bài tập

1. Viết nháp CV ở `CV.md`.
2. Mỗi job/project: 3-5 bullet STAR.
3. Show CV cho 1 senior dev review.
4. Update LinkedIn match.
5. Export PDF.
