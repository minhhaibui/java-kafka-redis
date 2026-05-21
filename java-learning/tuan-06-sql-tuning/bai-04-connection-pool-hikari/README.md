# Bài 4 — HikariCP Connection Pool

> Node `pg` lib có pool default size 10. Java có **HikariCP** — pool nhanh nhất, default của Spring Boot. Sizing đúng là critical.

## 📖 Bảng tra

| Thuật ngữ | Nghĩa |
|---|---|
| **Connection pool** | Reuse DB connection, tránh mở mới mỗi request |
| **HikariCP** | Lib pool default Spring Boot |
| **Pool size** | Số connection tối đa |
| **Connection timeout** | Time chờ khi pool full |
| **Idle timeout** | Time idle trước khi close connection |
| **Leak detection** | Phát hiện thread giữ connection quá lâu |
| **Pool exhaustion** | Pool hết connection → request chờ |

## 1. Tại sao cần pool

Tạo connection DB tốn ~50-100ms (TCP + auth + session init). Pool reuse → mỗi request ~0.1ms.

Node `pg.Pool` cũng cùng concept.

## 2. HikariCP — default Spring Boot

```yaml
spring:
  datasource:
    hikari:
      maximum-pool-size: 10
      minimum-idle: 5
      connection-timeout: 30000        # ms wait khi pool full
      idle-timeout: 600000              # ms idle trước close
      max-lifetime: 1800000             # ms tổng đời connection
      validation-timeout: 5000
      leak-detection-threshold: 60000   # log nếu giữ > 60s
```

## 3. Sizing pool — CÔNG THỨC

Theo PostgreSQL wiki:
```
pool_size = ((core_count * 2) + effective_spindle_count)
```

Modern (SSD): `pool_size ≈ 2 × core_count`.

DB 8-core → pool ~16.

> **KHÔNG phải càng nhiều càng tốt**. Quá nhiều → DB context switch + lock contention → throughput giảm.

## 4. Pool exhaustion — debug

```
Connection wait timeout. Stack trace ...
```

Nguyên nhân:
1. **Long-running query** (no index).
2. **Long transaction** (gọi external API trong @Transactional → giữ connection cả 30s).
3. **Connection leak** (raw JDBC không close).
4. **Pool quá nhỏ** với concurrency cao.

### Fix bằng leak detection
```yaml
spring.datasource.hikari.leak-detection-threshold: 60000
```

→ Log stack trace của thread giữ connection > 60s.

## 5. Multiple datasource (master + replica)

```java
@Bean
@Primary
@ConfigurationProperties("spring.datasource.master")
public DataSource master() { return DataSourceBuilder.create().build(); }

@Bean
@ConfigurationProperties("spring.datasource.replica")
public DataSource replica() { return DataSourceBuilder.create().build(); }
```

Tách read/write — bài 5.

## 6. Câu hỏi interview

### Q1: Tại sao cần connection pool?
> Tránh cost ~100ms mở connection mỗi request.

### Q2: Pool size đặt bao nhiêu?
> ~2 × core_count DB. KHÔNG càng nhiều càng tốt.

### Q3: Pool exhaustion debug ra sao?
> Bật `leak-detection-threshold` → log thread giữ connection lâu.

### Q4: HikariCP nhanh hơn pool khác ở điểm gì?
> JIT-friendly, ConcurrentBag (lock-free), ít allocation.

### Q5: Long-tx ảnh hưởng pool thế nào?
> Giữ connection lâu → pool drain → app treo dù DB rỗi.

## 7. Bài tập

1. Pool size 5, 20 thread cùng query sleep 2s → `connection timeout`.
2. `leak-detection-threshold: 5000`. Tạo leak intentional → log stack.
3. Bench throughput pool size 5/10/20/50 với 100 concurrent. Vẽ chart.
4. Reproduce long-tx: @Transactional + sleep 10s → quan sát pool drain.
