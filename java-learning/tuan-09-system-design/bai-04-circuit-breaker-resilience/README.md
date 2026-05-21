# Bài 4 — Circuit Breaker, Retry, Bulkhead (Resilience4j)

## 📖 Bảng tra

| Thuật ngữ | Nghĩa |
|---|---|
| **Circuit breaker** | State machine: CLOSED → OPEN → HALF_OPEN |
| **Retry** | Auto retry với backoff |
| **Bulkhead** | Isolate thread pool per dependency |
| **Fallback** | Default response khi dependency fail |
| **Cascading failure** | 1 service down kéo nhiều service |
| **Resilience4j** | Java lib (replace Hystrix) |
| **Exponential backoff + jitter** | Retry delay tăng dần + random offset |

## 1. Vấn đề

Service A gọi B. B chậm/down → A hold thread → A treo → cascade failure.

→ Cần **graceful degradation**.

## 2. Circuit Breaker

State machine 3 trạng thái:

```
CLOSED (normal)
   ↓ failure rate ≥ threshold
OPEN (fail fast, fallback)
   ↓ sau wait duration
HALF_OPEN (thử vài request)
   ↓ OK?    ↓ Fail?
CLOSED     OPEN
```

```java
CircuitBreakerConfig config = CircuitBreakerConfig.custom()
    .failureRateThreshold(50)
    .slidingWindowSize(10)
    .waitDurationInOpenState(Duration.ofSeconds(30))
    .permittedNumberOfCallsInHalfOpenState(3)
    .build();

CircuitBreaker cb = CircuitBreaker.of("payment", config);

Supplier<String> decorated = CircuitBreaker.decorateSupplier(cb,
    () -> paymentClient.charge());

String result = Try.ofSupplier(decorated)
    .recover(t -> "fallback")
    .get();
```

## 3. Retry

```java
RetryConfig retryConfig = RetryConfig.custom()
    .maxAttempts(3)
    .waitDuration(Duration.ofMillis(500))
    .retryExceptions(IOException.class)
    .ignoreExceptions(BusinessException.class)
    .build();
```

**Best practice**:
- **Exponential backoff + jitter** (500ms, 1s, 2s + random).
- Chỉ retry **transient errors** (5xx, network), KHÔNG retry 4xx.
- Idempotent operation.
- Limit total retry duration.

## 4. Bulkhead

Isolate thread pool per dependency:
- App có pool 100. Service B chậm → 80 thread nghẽn ở B → 20 thread cho rest → gần chết.

→ Bulkhead: 30 thread cho B, 30 cho C, 40 còn lại.

```java
BulkheadConfig bcfg = BulkheadConfig.custom()
    .maxConcurrentCalls(30)
    .maxWaitDuration(Duration.ofMillis(100))
    .build();
```

## 5. Combo

```java
@CircuitBreaker(name = "payment", fallbackMethod = "fallback")
@Retry(name = "payment")
@Bulkhead(name = "payment", type = Type.THREADPOOL)
public String charge(Request req) {
    return paymentClient.charge(req);
}

public String fallback(Request req, Throwable t) {
    log.warn("Fallback: {}", t.getMessage());
    return "PENDING";
}
```

## 6. Timeout — BẮT BUỘC

```java
RestClient client = RestClient.builder()
    .requestFactory(new SimpleClientHttpRequestFactory() {{
        setConnectTimeout(3000);
        setReadTimeout(5000);
    }})
    .build();
```

> Default timeout của nhiều HTTP client là **vô hạn** — nguy hiểm.

## 7. Câu hỏi interview

### Q1: Circuit breaker 3 state?
> CLOSED / OPEN / HALF_OPEN.

### Q2: Exponential backoff + jitter tại sao?
> Tránh thundering herd khi mass retry.

### Q3: Bulkhead là gì?
> Isolate resource per dependency.

### Q4: Khi nào KHÔNG retry?
> 4xx business error, non-idempotent.

### Q5: Cascading failure chống thế nào?
> Circuit breaker + bulkhead + timeout.

## 8. Bài tập

1. Resilience4j vào project booking.
2. Mock PaymentService throw 500 random 50% → trigger circuit OPEN.
3. Bench fallback latency vs no circuit (50% fail = 50% slow timeout).
4. Retry với exponential backoff + jitter.
5. Bulkhead 2 dependency, isolate thread pool.
