# Bài 3 — Cache Stampede (Thundering Herd)

> **Edge case #1 ông anh kể.** Có thể bạn gặp ở Node mà không biết tên. War story #1 build ở đây.

---

## 📖 Bảng tra

| Thuật ngữ | Nghĩa |
|---|---|
| **Cache stampede** | Nhiều request cùng miss 1 key → tsunami DB query |
| **Thundering herd** | Đồng nghĩa với stampede |
| **Single-flight** | Chỉ 1 thread load, các thread khác chờ kết quả |
| **Probabilistic early expiration / XFetch** | Random refresh trước expire |
| **Stale-while-revalidate** | Trả stale value, refresh ngầm background |
| **Redisson** | Java Redis client mạnh với distributed lock built-in |

---

## 1. Vấn đề

```
Thời gian: 12:00:00.000
Cache key "product:hot": TTL còn 1ms
1000 user cùng GET /products/hot

12:00:00.001: TTL hết → 1000 request cùng MISS
1000 thread cùng query DB
DB load 1000x → DB crash
```

### Tương đương Node
```javascript
async function getProduct(id) {
    let val = await redis.get(`product:${id}`);
    if (!val) {
        val = await db.product.findUnique({ where: { id } });   // ← 1000 lần
        await redis.set(`product:${id}`, JSON.stringify(val), 'EX', 600);
    }
    return val;
}
```

Cùng vấn đề ở Node.

---

## 2. Ba cách fix

### Fix 1 — Single-flight / Distributed Lock (đơn giản nhất)

```java
public Product get(Long id) {
    String key = "product:" + id;
    String lockKey = "lock:product:" + id;
    
    Product val = (Product) redis.opsForValue().get(key);
    if (val != null) return val;
    
    // Try lock — chỉ 1 thread vào load
    Boolean locked = redis.opsForValue().setIfAbsent(lockKey, "1", Duration.ofSeconds(5));
    if (Boolean.TRUE.equals(locked)) {
        try {
            val = productRepo.findById(id).orElseThrow();
            redis.opsForValue().set(key, val, Duration.ofMinutes(10));
            return val;
        } finally {
            redis.delete(lockKey);
        }
    } else {
        // Thread khác đang load → chờ + retry
        Thread.sleep(50);
        return get(id);
    }
}
```

### Fix 2 — Probabilistic Early Expiration (XFetch)

Trước khi TTL hết, random một fraction request "tự nguyện" refresh:

```java
double beta = 1.0;
long age = (now - cached.created()) / 1000;   // seconds
boolean shouldRefresh = -age * beta * Math.log(Math.random()) >= ttl;

if (cached == null || shouldRefresh) {
    refresh();
}
```

→ Trải đều load refresh, không pile-up tại expire.

### Fix 3 — Stale-While-Revalidate (SWR)

Trả stale value cho user, refresh **async** ở background.

```
read cache:
  - Fresh (within TTL/2): return ngay.
  - Stale (between TTL/2 and TTL): return stale + asyncRefresh().
  - Expired: block load.
```

→ User KHÔNG bao giờ thấy chậm. Tốt cho UX.

---

## 3. Redisson — recommend

Java library cho Redis có built-in distributed lock + watchdog (auto-renew TTL).

```java
@Bean
public RedissonClient redisson() {
    Config config = new Config();
    config.useSingleServer().setAddress("redis://localhost:6379");
    return Redisson.create(config);
}

// Sử dụng:
public Product get(Long id) {
    String key = "product:" + id;
    Product val = cache.get(key);
    if (val != null) return val;
    
    RLock lock = redisson.getLock("lock:product:" + id);
    boolean acquired = lock.tryLock(3, 10, TimeUnit.SECONDS);  // wait 3s, lease 10s
    try {
        // Double-check sau khi acquire (thread khác có thể đã load)
        val = cache.get(key);
        if (val != null) return val;
        
        val = productRepo.findById(id).orElseThrow();
        cache.set(key, val, Duration.ofMinutes(10));
        return val;
    } finally {
        if (lock.isHeldByCurrentThread()) lock.unlock();
    }
}
```

**Redisson watchdog**: nếu thread còn alive nhưng làm việc lâu, watchdog tự renew lock TTL → không bị early-expire.

---

## 4. Câu hỏi interview

### Q1: Cache stampede là gì?
> Nhiều request cùng miss 1 key → tsunami query DB → DB overload.

### Q2: Cách fix nào tốt nhất?
> Phụ thuộc:
> - Simple: single-flight với Redis SETNX hoặc Redisson lock.
> - Smooth load: XFetch probabilistic.
> - Tốt UX: stale-while-revalidate.

### Q3: Khi nào KHÔNG cần lo stampede?
> Traffic thấp, hoặc data refresh đều, hoặc cache không có TTL.

### Q4: Redisson hỗ trợ gì hơn raw Redis?
> RLock với watchdog auto-renew, ReadWriteLock, Semaphore, BloomFilter, RedissonMap distributed... gần như framework cao cấp dùng Redis.

---

## 5. Bài tập

### 5.1 — Reproduce stampede
1. Mock DB call sleep 500ms.
2. 1000 thread cùng `getProduct(1)` sau cache expire.
3. Đếm DB call (counter atomic) → expect ~1000.

### 5.2 — Fix bằng SETNX
1. Add lock logic với Redis `setIfAbsent`.
2. Reproduce → expect chỉ ~1 DB call, 999 retry.

### 5.3 — Fix bằng Redisson RLock
1. Add Redisson dep.
2. Replace SETNX bằng `RLock.tryLock`.
3. Test watchdog: simulate work 30s với lease 5s → quan sát watchdog renew.

### 5.4 — Stale-while-revalidate
1. Lưu value kèm `refreshAt = TTL * 0.7` trước expire.
2. Access trong window stale → return stale + async refresh.

→ **War story #1**: "Em phát hiện stampede ở X qua metric cache miss spike mỗi 5 phút. Fix bằng Redisson, DB load -90%..."
