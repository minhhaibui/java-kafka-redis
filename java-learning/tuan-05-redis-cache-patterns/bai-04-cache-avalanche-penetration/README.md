# Bài 4 — Cache Avalanche & Penetration

> Edge case #2 và #3 ông anh kể.

---

## 📖 Bảng tra

| Thuật ngữ | Nghĩa |
|---|---|
| **Cache avalanche** | Nhiều key cùng expire 1 lúc → all miss → DB crash |
| **Cache penetration** | Query key KHÔNG tồn tại trong DB → cache không cache null → mỗi request hit DB |
| **TTL jitter** | TTL = base + random offset, để spread expire time |
| **Bloom filter** | Probabilistic structure: "có thể có" hoặc "chắc chắn không có" |
| **NULL marker** | Sentinel value cache để chỉ "không có trong DB" |

---

## 1. Cache Avalanche

**Vấn đề**: bulk populate cache 1 lúc → tất cả cùng expire 1 lúc.

```
00:00:00: cache populate 10000 key, TTL=10min (cùng giá trị)
00:10:00: TẤT CẢ expire cùng lúc → tsunami DB query
```

### Fix — TTL Jitter

```java
Duration baseTtl = Duration.ofMinutes(10);
Duration jitter  = Duration.ofSeconds(random.nextInt(180));  // 0-3 phút
Duration ttl     = baseTtl.plus(jitter);
redis.opsForValue().set(key, value, ttl);
```

→ Spread expire time, không cùng lúc.

Hoặc populate stagger (chia batch theo thời gian).

### Tương đương Node
```javascript
const ttl = 600 + Math.floor(Math.random() * 180);   // 600-780s
await redis.set(key, value, 'EX', ttl);
```

---

## 2. Cache Penetration

**Vấn đề**: query key không tồn tại trong DB → cache không cache null → mỗi request đều miss + query DB.

```
GET /products/9999999  (KHÔNG tồn tại)
→ cache miss → DB miss → return null
→ KHÔNG cache null
→ Attacker spam ID không tồn tại → DB liên tục
```

### Fix 1 — Cache NULL với TTL ngắn

```java
public Product get(Long id) {
    Object cached = redis.opsForValue().get("product:" + id);
    if (cached != null) {
        return cached == NULL_MARKER ? null : (Product) cached;
    }
    Product val = productRepo.findById(id).orElse(null);
    if (val == null) {
        redis.opsForValue().set("product:" + id, NULL_MARKER, Duration.ofMinutes(1));  // cache null
        return null;
    }
    redis.opsForValue().set("product:" + id, val, Duration.ofMinutes(10));
    return val;
}
```

**Lưu ý**: TTL null SHORT (1-5 phút) — nếu data về sau có thật, không muốn cache null lâu.

### Fix 2 — Bloom Filter

Bloom filter: structure probabilistic trả lời "có thể có" hoặc "chắc chắn KHÔNG có". Memory siêu nhỏ.

```
1. INSERT vào DB → ADD ID vào bloom filter.
2. Query → check bloom trước.
   - Bloom "chắc chắn không có" → trả null ngay, KHÔNG hit DB.
   - Bloom "có thể có" → query DB như bình thường.
```

False positive: ~1% (configurable). False negative: 0%.

Java implement:
```java
// Guava
BloomFilter<Long> bf = BloomFilter.create(Funnels.longFunnel(), 1_000_000, 0.01);
bf.put(productId);
if (bf.mightContain(queryId)) { /* query DB */ }
else { return null; }   // chắc chắn không có
```

Hoặc Redis RedisBloom module: `BF.ADD`, `BF.EXISTS`.

### Fix 3 — Validate input ở API layer

ID không hợp lệ (negative, format sai) → reject ở controller, không hit cache/DB.

---

## 3. So sánh 3 edge case

| Edge case | Khi xảy ra | Fix |
|---|---|---|
| **Stampede** | 1 key, nhiều request cùng miss | Single-flight, XFetch, SWR |
| **Avalanche** | Nhiều key cùng expire | TTL jitter, stagger populate |
| **Penetration** | Key không tồn tại DB | Cache null, Bloom filter |

---

## 4. Câu hỏi interview

### Q1: Cache avalanche khác stampede?
> Avalanche: nhiều key cùng expire 1 lúc. Stampede: 1 key, nhiều request cùng miss.

### Q2: TTL jitter công thức?
> `ttl = base + random(0, jitter)`. Vd base=10min, jitter=3min → TTL 10-13min trải đều.

### Q3: Cache penetration là gì?
> Query key không có trong DB → cache không cache null → mỗi request đều miss + hit DB → có thể là attack.

### Q4: Bloom filter có false negative không?
> KHÔNG. Bloom answer "không có" luôn đúng (no false negative). Chỉ có false positive (~1%).

### Q5: Khi nào dùng cache null vs bloom filter?
> Cache null: case bình thường, vài key không có. Bloom: chống attack hoặc khi có nhiều ID không tồn tại.

---

## 5. Bài tập

### 5.1 — Reproduce avalanche
1. Populate 100 key TTL=10s (cùng lúc).
2. Đợi expire, 1000 concurrent get → đo DB query count.
3. Add jitter (TTL = 10s + random 0-5s) → đo lại.

### 5.2 — Reproduce penetration
1. 1000 request với ID = `-9999999` (không tồn tại).
2. Đếm DB query → expect 1000.
3. Add cache NULL TTL 1min → đo lại.

### 5.3 — Bloom filter
1. Add Guava BloomFilter cho all productId.
2. Query check bloom trước → đo DB query.
3. Test false positive rate.
