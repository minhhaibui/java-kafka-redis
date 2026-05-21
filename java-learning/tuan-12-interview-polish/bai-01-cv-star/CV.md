# [Your Name]

[Phone] | [Email] | linkedin.com/in/[you] | github.com/[you]

## Summary

Backend engineer with 1.5+ years building Node.js services in production.
Recently completed deep self-study of Java/Spring Boot ecosystem covering
distributed patterns (outbox, distributed locks), Kafka exactly-once
semantics, and database performance tuning. Built `mini-booking-platform`
end-to-end as proof of competence.

## Experience

### [Company Name] — Backend Developer
*MM/YYYY – Present*

- **[Bullet 1]** — situation, action với technique cụ thể, kết quả có số.
- **[Bullet 2]** — ...
- **[Bullet 3]** — ...
- **[Bullet 4]** — ...

## Projects

### mini-booking-platform
*Personal — github.com/[you]/mini-booking-platform*

- Spring Boot 3, Java 21, PostgreSQL 16, Redis 7, Kafka 3.x.
- **Distributed lock with Redisson** preventing double-booking under 100 concurrent reservations on same room.
- **Transactional outbox pattern** with polling publisher; zero event loss in chaos testing.
- **Query optimization** — eliminated N+1 (51 → 2 queries) with @EntityGraph; added covering composite index (user_id, status, created_at) reducing booking list p99 from 1.2s → 95ms.
- **Kafka exactly-once** read-process-write pipeline using transactional producer.
- Observability: Prometheus + OpenTelemetry + Jaeger; structured JSON logs with MDC request tracing.
- **Test coverage 85%** with JUnit 5 + Testcontainers (Postgres/Kafka/Redis).

## Education

[University] — [Degree] — [Year]

## Skills

**Languages**: Java 21 · JavaScript · TypeScript
**Frameworks**: Spring Boot 3 · Hibernate · Express.js
**Data**: PostgreSQL · MySQL · Redis · Apache Kafka · MongoDB
**Patterns**: Outbox · Saga · CQRS · Distributed Locks · Circuit Breaker
**DevOps**: Docker · Docker Compose · GitHub Actions · Kubernetes (basic)
**Observability**: Prometheus · Micrometer · OpenTelemetry · Jaeger · Grafana
**Testing**: JUnit 5 · Mockito · Testcontainers · AssertJ

---

*Fill in bracketed [...] sections với data thực của bạn.*
