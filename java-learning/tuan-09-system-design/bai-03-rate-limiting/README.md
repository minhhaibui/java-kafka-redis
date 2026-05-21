# Bài 3 — Rate Limiting

> "Design a rate limiter" — câu phỏng vấn cực phổ biến.

## 📖 Bảng tra

| Thuật ngữ | Nghĩa |
|---|---|
| **Token bucket** | Bucket có B token, refill R/s, mỗi request consume 1 |
| **Leaky bucket** | Queue size B, drain rate R |
| **Fixed window** | "100 req/minute", reset mỗi window |
| **Sliding window log** | Lưu timestamp mỗi request — chính xác nhất |
| **Sliding window counter** | Approximate giữa fixed window vs log |
| **Bucket4j** | Java library cho rate limiting |

## 1. Token Bucket (smooth + burst)

```
- Bucket capacity B token.
- Refill rate R token/s.
- Mỗi request consume 1.
- Empty → reject.
```

Cho phép **burst** (bucket đầy = B request). Smooth long-term R req/s.

```java
class TokenBucket {
    final long capacity;
    final double refillPerSec;
    double tokens;
    long lastRefill;
    
    synchronized boolean tryConsume() {
        long now = System.nanoTime();
        double elapsed = (now - lastRefill) / 1e9;
        tokens = Math.min(capacity, tokens + elapsed * refillPerSec);
        lastRefill = now;
        if (tokens >= 1) { tokens--; return true; }
        return false;
    }
}
```

## 2. Leaky Bucket
Queue size B, drain rate R. Smooth output, không burst.

## 3. Fixed Window
"100 req per 1 minute". Reset mỗi window.

**Bug**: burst đôi tại biên (last 1s của window N + first 1s của window N+1 = 2x limit).

## 4. Sliding Window Log
Lưu timestamp mỗi request → đếm trong window. Chính xác nhưng tốn memory.

## 5. Sliding Window Counter (compromise)
```
count = current_window_count + previous_window_count * (1 - elapsed/T)
```

## 6. Distributed: Redis Lua atomic

```lua
-- Sliding window log
local key = KEYS[1]
local now = tonumber(ARGV[1])
local window = tonumber(ARGV[2])
local limit = tonumber(ARGV[3])

redis.call('ZREMRANGEBYSCORE', key, 0, now - window)
local count = redis.call('ZCARD', key)
if count < limit then
    redis.call('ZADD', key, now, now)
    redis.call('EXPIRE', key, math.ceil(window / 1000))
    return 1
end
return 0
```

→ Atomic, distributed. Sorted Set.

## 7. Library Java: Bucket4j

```java
Bucket bucket = Bucket.builder()
    .addLimit(Bandwidth.simple(100, Duration.ofMinutes(1)))
    .build();

if (bucket.tryConsume(1)) {
    // ok
} else {
    return 429;
}
```

Có Redis backend cho distributed.

## 8. Multi-tier rate limiting

```
Client → Edge (CDN/Cloudflare) → API Gateway → App
           │                       │             │
           DDoS                   per-user      per-feature
```

## 9. Câu hỏi interview

### Q1: Token vs Leaky bucket?
> Token: cho phép burst. Leaky: smooth.

### Q2: Fixed window bug?
> Burst gấp đôi tại biên 2 window.

### Q3: Sliding window log vs counter?
> Log: chính xác, tốn mem. Counter: approximate.

### Q4: Distributed rate limiter sao?
> Redis Lua atomic.

### Q5: 429 vs 503?
> 429: client over rate. 503: server overload, retry-after.

## 10. Bài tập

1. Implement 4 algorithm in-memory.
2. Bench 200 req/s với limit 100/s — đo bao nhiêu pass mỗi algorithm.
3. Redis Lua script sliding window log.
4. Filter @RestController với `@RateLimit(100, perMinute=1)`.
5. Distributed test 2 instance + Redis → tổng 100 limit.
