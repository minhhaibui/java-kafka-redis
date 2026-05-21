# Bài 1 — Redis Data Structures

> Redis API identical giữa Node và Java — chỉ là client library khác. Bạn dùng `ioredis`/`node-redis`, Java dùng `Lettuce`/`Jedis`/`Redisson` thông qua Spring Data Redis.

---

## 📖 Bảng tra Java client ↔ Node client

| Java (Spring Data Redis) | Node (ioredis) | Use case |
|---|---|---|
| `RedisTemplate<K,V>` | `new Redis()` | Client chính |
| `redis.opsForValue().set(k, v)` | `redis.set(k, v)` | String |
| `redis.opsForValue().get(k)` | `redis.get(k)` | Get |
| `redis.opsForValue().set(k, v, ttl)` | `redis.set(k, v, 'EX', sec)` | Set + TTL |
| `redis.opsForHash().put(k, f, v)` | `redis.hset(k, f, v)` | Hash |
| `redis.opsForList().leftPush(k, v)` | `redis.lpush(k, v)` | List |
| `redis.opsForSet().add(k, v)` | `redis.sadd(k, v)` | Set |
| `redis.opsForZSet().add(k, v, score)` | `redis.zadd(k, score, v)` | Sorted set |
| `redis.delete(k)` | `redis.del(k)` | Delete |
| Lua script (`DefaultRedisScript`) | `redis.eval(script, ...)` | Atomic complex op |

---

## 1. Bảy data structure cốt lõi

| Type | Command chính | Use case thực tế |
|---|---|---|
| **String** | `SET / GET / INCR / SETEX` | Cache JSON, counter, distributed lock value |
| **Hash** | `HSET / HGET / HGETALL` | Object nhiều field (user profile) — tiết kiệm hơn JSON String |
| **List** | `LPUSH / RPUSH / LPOP / BRPOP` | Queue đơn giản, recent activity |
| **Set** | `SADD / SREM / SMEMBERS / SINTER` | Tags, online users, set operations (union/intersect) |
| **Sorted Set** | `ZADD / ZRANGE / ZRANGEBYSCORE` | Leaderboard, rate limiter (sliding window), priority queue |
| **Bitmap** | `SETBIT / GETBIT / BITCOUNT` | Daily active user, feature flag per user |
| **HyperLogLog** | `PFADD / PFCOUNT` | Approximate unique count — chỉ 12KB cho 100M unique |

→ Concept identical Node và Java — chỉ syntax client lib khác.

---

## 2. Spring Boot Redis setup

```xml
<!-- pom.xml -->
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-data-redis</artifactId>
</dependency>
```

```yaml
# application.yml
spring:
  data:
    redis:
      host: localhost
      port: 6379
```

```java
@Configuration
public class RedisConfig {
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory cf) {
        var t = new RedisTemplate<String, Object>();
        t.setConnectionFactory(cf);
        t.setKeySerializer(new StringRedisSerializer());
        t.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        return t;
    }
}

@Service
@RequiredArgsConstructor
public class RoomCacheService {
    private final RedisTemplate<String, Object> redis;
    
    public void cache(String key, Room room, Duration ttl) {
        redis.opsForValue().set(key, room, ttl);
    }
    
    public Room get(String key) {
        return (Room) redis.opsForValue().get(key);
    }
}
```

→ Tương đương Node:
```javascript
const Redis = require('ioredis');
const redis = new Redis();

async function cache(key, room, ttlSec) {
    await redis.set(key, JSON.stringify(room), 'EX', ttlSec);
}
```

---

## 3. Hash vs JSON String — memory comparison

```java
// Cách 1: String chứa JSON
redis.opsForValue().set("user:1", "{\"id\":1,\"name\":\"alice\",\"email\":\"a@x\"}");

// Cách 2: Hash
redis.opsForHash().putAll("user:1", Map.of("id", 1, "name", "alice", "email", "a@x"));
```

Hash:
- Tiết kiệm memory hơn JSON string (overhead Redis ít hơn).
- Update 1 field không phải rewrite full.

→ Cho user profile, prefer Hash.

---

## 4. Sorted Set — rate limiter ví dụ

```java
// Sliding window: 100 req/minute per user
Long now = System.currentTimeMillis();
String key = "rate:" + userId;

redis.opsForZSet().removeRangeByScore(key, 0, now - 60_000);   // xóa cũ
Long count = redis.opsForZSet().zCard(key);
if (count >= 100) throw new RateLimitException();
redis.opsForZSet().add(key, UUID.randomUUID().toString(), now); // add timestamp
redis.expire(key, Duration.ofMinutes(1));
```

Lua script atomic version: tuần 9 bài rate limiting.

---

## 5. Persistence

| | RDB (Redis Database) | AOF (Append-Only File) |
|---|---|---|
| Cách | Snapshot file định kỳ | Log mọi write command |
| Recovery time | Nhanh | Chậm (replay log) |
| Data loss | Mất gap giữa snapshot | < 1s với fsync everysec |
| File size | Nhỏ | Lớn |

Production: **both** — AOF for durability + RDB snapshot for fast restart.

---

## 6. Single-thread của Redis — pitfall

Redis 1 thread chạy mọi command. 1 command chậm → BLOCK tất cả.

**KHÔNG dùng** trong production:
- `KEYS *` — scan tất cả key (dùng `SCAN` thay).
- `LRANGE 0 -1` trên list lớn.
- `SMEMBERS` set lớn.

---

## 7. Câu hỏi interview

### Q1: Tại sao Hash tiết kiệm hơn nhiều String?
> 1 hash key duy nhất + field bên trong, ít metadata overhead. Update field không phải rewrite full object.

### Q2: Sorted set rate limiter hoạt động ra sao?
> ZADD timestamp, ZREMRANGEBYSCORE old, ZCARD đếm trong window.

### Q3: HyperLogLog đếm chính xác?
> KHÔNG — sai số ~0.81%, đổi lấy memory tiny (12KB cho 100M unique).

### Q4: RDB vs AOF?
> RDB: snapshot, restart nhanh, gap loss. AOF: log mọi write, durable, restart chậm.

### Q5: Tại sao Redis single-thread mà nhanh?
> In-memory + non-blocking I/O + simple data structure → CPU không phải bottleneck. Single-thread tránh lock overhead.

### Q6: Pitfall single-thread?
> 1 command chậm block tất cả. Tránh `KEYS *`, scan key lớn, list lớn. Dùng `SCAN` cho iterate.

---

## 8. Bài tập

### 8.1 — Cache user profile Hash vs JSON
1. Cache 1000 user qua 2 cách: String JSON vs Hash.
2. `MEMORY USAGE` so sánh.

### 8.2 — Leaderboard
1. ZADD game score cho 1000 user.
2. Top 10: `ZREVRANGE leaderboard 0 9 WITHSCORES`.
3. Get rank: `ZREVRANK leaderboard userId`.

### 8.3 — Online user counter
1. HyperLogLog: `PFADD online user1, user2, ...`.
2. Compare với SET (chính xác) — memory + speed.

### 8.4 — Rate limiter sliding window
1. Implement bằng ZSET + Lua script atomic.
2. Test với 200 req/s, limit 100/s.
