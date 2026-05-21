# Bài 5 — Metrics (Micrometer) + Tracing (OpenTelemetry)

> Node có `prom-client`, `@opentelemetry`. Java có Micrometer + OpenTelemetry tích hợp sâu vào Spring Boot.

## 📖 Bảng tra

| Java | Node tương đương |
|---|---|
| **Micrometer** | `prom-client` |
| **MeterRegistry** | Prometheus registry |
| `Counter` / `Timer` / `Gauge` | counter/histogram/gauge |
| `@Timed` | manual histogram |
| **OpenTelemetry** | `@opentelemetry/api` (same standard) |
| **Span** | span (same) |
| **Trace propagation** | W3C `traceparent` header (cross-language) |

## 1. Metrics — Micrometer + Prometheus

```xml
<dependency>
  <groupId>io.micrometer</groupId>
  <artifactId>micrometer-registry-prometheus</artifactId>
</dependency>
```

```yaml
management:
  endpoints.web.exposure.include: health,metrics,prometheus
  metrics.tags:
    application: ${spring.application.name}
```

Endpoint `/actuator/prometheus` exposes metrics.

## 2. Auto-metrics Spring Boot có sẵn

- `http.server.requests` — latency, count, status code.
- `jvm.memory.used`, `jvm.gc.pause`.
- `hikaricp.connections.active`, `.pending`.
- `process.cpu.usage`, `system.load.average.1m`.

## 3. Custom metric

```java
@Service
@RequiredArgsConstructor
public class BookingService {
    private final MeterRegistry registry;
    
    public Booking book(Request req) {
        Timer.Sample sample = Timer.start(registry);
        try {
            registry.counter("booking.created", "type", req.type()).increment();
            return result;
        } catch (Exception e) {
            registry.counter("booking.failed", "reason", e.getClass().getSimpleName()).increment();
            throw e;
        } finally {
            sample.stop(registry.timer("booking.duration"));
        }
    }
}
```

Hoặc `@Timed`:
```java
@Timed(value = "booking.duration", percentiles = {0.5, 0.95, 0.99})
public Booking book(...) { ... }
```

## 4. RED method

3 metric cho service:
- **R**ate: requests/sec.
- **E**rror: error rate.
- **D**uration: latency (p50, p95, p99).

## 5. Distributed Tracing — OpenTelemetry

```
Trace = end-to-end request
   ├── Span (service A handle)
   │     ├── Span (service A → DB)
   │     └── Span (service A → service B)
   │            └── Span (service B handle)
```

## 6. Setup OTel Spring Boot

```xml
<dependency>
  <groupId>io.micrometer</groupId>
  <artifactId>micrometer-tracing-bridge-otel</artifactId>
</dependency>
<dependency>
  <groupId>io.opentelemetry</groupId>
  <artifactId>opentelemetry-exporter-otlp</artifactId>
</dependency>
```

```yaml
management:
  tracing:
    sampling.probability: 1.0    # 100% dev; prod 0.01-0.1
  otlp:
    tracing.endpoint: http://jaeger:4317
```

→ Span tự gen cho HTTP, JDBC, Kafka, Redis. View Jaeger UI.

## 7. Manual span

```java
@Autowired Tracer tracer;

Span span = tracer.spanBuilder("bookingValidation").startSpan();
try (var scope = span.makeCurrent()) {
    validate(req);
} catch (Exception e) {
    span.recordException(e);
    throw e;
} finally {
    span.end();
}
```

## 8. Trace propagation cross-service

HTTP header `traceparent: 00-{trace-id}-{span-id}-{flags}`. Spring `RestClient`/Feign tự propagate.

→ Cross-language (Node → Java → Python) đều hiểu cùng standard.

## 9. Combine: Logs + Traces + Metrics

```
- Metric alert "booking p99 > 5s" trigger.
- Grafana → drill down endpoint.
- Click trace ID → Jaeger → thấy span DB chậm.
- Click logs với trace ID → xem log cụ thể.
```

→ "3 pillars of observability".

## 10. Câu hỏi interview

### Q1: RED method là gì?
> Rate, Error, Duration.

### Q2: Metric vs Log vs Trace?
> Metric: aggregate. Log: discrete event. Trace: causality.

### Q3: Distributed tracing propagate qua đâu?
> HTTP header W3C `traceparent`.

### Q4: Sampling 100% vs 1% khi nào?
> Dev/staging 100%. Prod 1-10% giảm cost.

### Q5: Tracing overhead?
> ~1-5%, acceptable.

## 11. Bài tập

1. Prometheus scrape `/actuator/prometheus`.
2. Custom counter `booking.created` tag `type`.
3. Jaeger local + OTLP export.
4. Manual span quanh distributed lock acquire.
5. Slow API → tìm bottleneck qua Jaeger.

---

## 🎉 Hết tuần 11

Project booking production-ready.
