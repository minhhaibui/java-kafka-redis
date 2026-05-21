# Bài 4 — Logging + MDC

> Node bạn dùng `winston`, `pino`. Java dùng `Logback` (SLF4J interface). MDC = trace context cho mỗi request.

## 📖 Bảng tra

| Java | Node tương đương |
|---|---|
| **SLF4J** | abstract logging interface |
| **Logback** | impl (như pino) |
| **Logstash encoder** | JSON encoder (pino mặc định JSON) |
| **MDC** | `AsyncLocalStorage` cho request context |
| **TaskDecorator** | wrap async để propagate context |

## 1. Logback config

```xml
<!-- logback-spring.xml -->
<configuration>
    <appender name="STDOUT" class="ch.qos.logback.core.ConsoleAppender">
        <encoder>
            <pattern>%d{ISO8601} [%thread] %-5level [%X{requestId},%X{userId}] %logger{36} - %msg%n</pattern>
        </encoder>
    </appender>
    
    <root level="INFO">
        <appender-ref ref="STDOUT"/>
    </root>
</configuration>
```

## 2. Structured logging (JSON) — production

```xml
<dependency>
  <groupId>net.logstash.logback</groupId>
  <artifactId>logstash-logback-encoder</artifactId>
</dependency>
```

```xml
<encoder class="net.logstash.logback.encoder.LogstashEncoder"/>
```

→ Log ra JSON, ELK/Datadog/Splunk parse structured.

## 3. MDC (Mapped Diagnostic Context)

ThreadLocal map cho metadata mỗi request.

```java
@Component
public class RequestIdFilter extends OncePerRequestFilter {
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) {
        String requestId = req.getHeader("X-Request-Id");
        if (requestId == null) requestId = UUID.randomUUID().toString();
        MDC.put("requestId", requestId);
        try {
            chain.doFilter(req, res);
        } finally {
            MDC.clear();   // ← QUAN TRỌNG với thread pool
        }
    }
}
```

→ Mỗi log line trong context request sẽ có `requestId`. Trace 1 request xuyên hệ thống.

→ Tương đương Node: `AsyncLocalStorage`.

## 4. MDC + @Async / @Scheduled

ThreadLocal không tự propagate sang thread mới.

```java
@Bean
public TaskDecorator mdcTaskDecorator() {
    return runnable -> {
        Map<String, String> context = MDC.getCopyOfContextMap();
        return () -> {
            if (context != null) MDC.setContextMap(context);
            try { runnable.run(); }
            finally { MDC.clear(); }
        };
    };
}
```

Set vào `ThreadPoolTaskExecutor.setTaskDecorator(decorator)`.

## 5. Log levels chuẩn

| Level | Khi nào |
|---|---|
| ERROR | Cần on-call. Có cause. |
| WARN | Bất thường nhưng tự recover. |
| INFO | Business event cấp cao. |
| DEBUG | Chi tiết, off prod. |
| TRACE | Cực chi tiết, dev only. |

## 6. Anti-pattern

```java
// ❌ String concat luôn chạy
log.info("user " + user);

// ✅ Lazy
log.info("user {}", user);

// ❌ Log password / PII
// ❌ Log trong vòng lặp 1M lần
// ❌ Catch exception nuốt không log
```

## 7. Câu hỏi interview

### Q1: MDC là gì?
> ThreadLocal map cho logging context.

### Q2: Tại sao MDC cần clear?
> Tránh leak sang request khác trong thread pool.

### Q3: Trace request xuyên N service?
> Propagate `X-Request-Id` qua header.

### Q4: Structured logging lợi gì?
> Search/filter/dashboard.

## 8. Bài tập

1. Setup logback-spring.xml với MDC pattern.
2. RequestIdFilter UUID per request.
3. @Async vẫn propagate MDC qua TaskDecorator.
4. Logstash encoder → output JSON.
5. Trace 1 request controller → service → repo, requestId xuất hiện mọi log.
