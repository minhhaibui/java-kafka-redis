# Bài 5 — Hot Key

> Edge case #4 — 1 key bị query quá nhiều, Redis node chứa nó overload.

---

## 📖 Bảng tra

| Thuật ngữ | Nghĩa |
|---|---|
| **Hot key** | Key bị access cực nhiều — 1 Redis node nghẽn |
| **Hash slot** | Redis Cluster chia keyspace thành 16384 slot |
| **Local cache** | Cache trong JVM, sub-ms latency |
| **Caffeine** | Java in-memory cache mạnh nhất (như `lru-cache` của Node) |
| **Multi-tier cache** | Local + Redis (+ DB) — read-side amplification |
| **Key sharding** | Tách 1 key thành N key, random read/aggregate write |

---

## 1. Vấn đề

Redis Cluster phân bố key qua slot → node. 1 key cực hot (1M req/s) → 1 slot dồn về 1 node → node nóng/treo, các node khác idle.

Ví dụ thực tế:
- Live stream celebrity feed
- Flash sale 1 sản phẩm
- Cache token rate limiter cho 1 API key khổng lồ

---

## 2. Fix 1 — Local cache trước Redis (multi-tier)

```
App → Local cache (Caffeine ~µs) → Redis (~ms) → DB
```

```java
// Caffeine = lru-cache Node tương đương
LoadingCache<String, Room> local = Caffeine.newBuilder()
    .maximumSize(10_000)
    .expireAfterWrite(Duration.ofSeconds(5))   // TTL ngắn
    .build(key -> {
        // miss local → check Redis
        Object val = redis.opsForValue().get(key);
        if (val != null) return (Room) val;
        Room db = roomRepo.findById(key).orElse(null);
        redis.opsForValue().set(key, db, Duration.ofMinutes(5));
        return db;
    });
```

→ Mỗi app instance cache riêng → 99% request hit local, KHÔNG chạm Redis.

### Tương đương Node
```javascript
const LRU = require('lru-cache');
const local = new LRU({ max: 10000, ttl: 5000 });

async function getRoom(id) {
    let val = local.get(id);
    if (val) return val;
    val = await redis.get(`room:${id}`);
    if (!val) {
        val = await db.room.findUnique({ where: { id } });
        await redis.set(`room:${id}`, JSON.stringify(val), 'EX', 300);
    }
    local.set(id, val);
    return val;
}
```

### Trade-off
Stale lên đến 5s giữa các instance (mỗi instance Caffeine riêng).

---

## 3. Fix 2 — Key sharding (split hot key)

Tách 1 key thành N copy:
```
product:123:shard:0
product:123:shard:1
...
product:123:shard:9
```

- Read: random shard.
- Write: ghi cả N shard.

→ Phân tán load qua nhiều node.

**Use case kinh điển**: counter (page view). INCR random shard, đọc thì SUM.

```java
// page view counter
int shard = ThreadLocalRandom.current().nextInt(10);
redis.opsForValue().increment("pageview:product:123:shard:" + shard);

// Đọc total
long total = 0;
for (int i = 0; i < 10; i++) {
    Long v = (Long) redis.opsForValue().get("pageview:product:123:shard:" + i);
    if (v != null) total += v;
}
```

---

## 4. Fix 3 — Replica

Setup Redis với nhiều replica. Read query trên replica, master chỉ write.

```yaml
spring.data.redis.lettuce.pool.read-from: replica_preferred
```

---

## 5. Phát hiện hot key

```bash
# Redis 4.0+
redis-cli --hotkeys

# Slow log
redis-cli SLOWLOG GET 10

# App-level: Prometheus counter per key prefix
```

---

## 6. Cache coherence với multi-tier

Vấn đề: app A update DB + invalidate Redis, app B vẫn có Caffeine cũ.

Fix:
- TTL ngắn (5-30s).
- Pub/Sub: app A publish `cache.invalidate` channel, app B subscribe → clear Caffeine.

```java
@Component
public class CacheInvalidator {
    @EventListener
    public void onUpdate(EntityUpdatedEvent e) {
        redisTemplate.convertAndSend("cache.invalidate", e.getKey());
    }
}

@Component
public class CacheListener {
    @StreamListener("cache.invalidate")
    public void onInvalidate(String key) {
        caffeine.invalidate(key);
    }
}
```

---

## 7. Câu hỏi interview

### Q1: Hot key là gì, hậu quả?
> 1 key access quá nhiều → 1 Redis node nghẽn, throughput dropped.

### Q2: Cách phát hiện?
> `redis-cli --hotkeys`, slowlog, app-level metric per key prefix.

### Q3: Caffeine khác Redis?
> Caffeine in-process JVM, sub-µs latency, không cross-instance. Redis network, ~ms, cross-instance share.

### Q4: Multi-tier có nhược điểm gì?
> Stale giữa instance, invalidation phức tạp (cần Pub/Sub broadcast).

### Q5: Key sharding khi nào?
> Counter (write-heavy), hot read key có thể tách.

---

## 8. Bài tập

### 8.1 — Caffeine + Redis 2-tier
1. Add `caffeine` dep.
2. Implement `getRoom(id)` với Caffeine trước Redis.
3. Bench 10000 req cùng key → đo Redis op count trước/sau.

### 8.2 — Key sharding counter
1. `pageView(productId)` ghi `INCR counter:productId:shard:{random}`.
2. Read: sum 10 shard.
3. Bench với single key.

### 8.3 — Pub/Sub invalidate
1. App A update DB + publish.
2. App B subscribe + invalidate Caffeine.
3. Test 2 instance.
