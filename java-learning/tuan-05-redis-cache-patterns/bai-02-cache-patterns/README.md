# Bài 2 — Cache Patterns

> Bạn đã cache với Node + Redis. Bài này gọi tên các pattern + giải thích "khi key thay đổi, để cũ hay update?" mà ông anh hỏi.

---

## 📖 Bảng tra

| Pattern | Mô tả 1 dòng |
|---|---|
| **Cache-Aside** (Lazy Loading) | App đọc cache, miss → query DB → populate cache |
| **Read-Through** | Cache TỰ load từ DB khi miss (app không biết) |
| **Write-Through** | Ghi cache → cache đồng thời ghi DB, sync |
| **Write-Behind** (Write-Back) | Ghi cache → cache flush DB async |
| **Write-Around** | Ghi thẳng DB, không update cache |
| **Stale data** | Data cũ trong cache |
| **Cache invalidation** | Xóa cache khi DB update |
| **Double-delete** | Delete cache trước + sau update DB để chống race |

---

## 1. Năm pattern

### 1. Cache-Aside (Lazy Loading) — phổ biến nhất

```java
public Room get(Long id) {
    Room val = (Room) redis.opsForValue().get("room:" + id);
    if (val == null) {
        val = roomRepo.findById(id).orElseThrow();
        redis.opsForValue().set("room:" + id, val, Duration.ofMinutes(10));
    }
    return val;
}

public void update(Room room) {
    roomRepo.save(room);
    redis.delete("room:" + room.getId());   // invalidate
}
```

**Pros**: simple, app control. **Cons**: cache miss = round-trip DB.

### 2. Read-Through

App đọc qua cache layer. Cache miss → cache TỰ load từ DB. App không biết.

Spring `@Cacheable`:
```java
@Cacheable(value = "rooms", key = "#id")
public Room get(Long id) {
    return roomRepo.findById(id).orElseThrow();
}
```

→ Spring tự handle: kiểm tra cache, miss → gọi method, lưu kết quả.

### 3. Write-Through

App ghi qua cache → cache ghi DB ngay. Sync.

**Pros**: cache luôn fresh. **Cons**: write latency = cache + DB.

### 4. Write-Behind (Write-Back)

App ghi vào cache → cache flush xuống DB **async**.

**Pros**: write nhanh. **Cons**: mất data nếu cache crash trước flush.

### 5. Write-Around

App ghi thẳng DB, KHÔNG cập nhật cache. Cache miss next read → populate.

**Pros**: tránh cache thrash với data ít đọc.

---

## 2. "Khi update DB, INVALIDATE hay UPDATE cache?" — câu của ông anh

### Lựa chọn A — DELETE cache (RECOMMEND, đơn giản)

```
write DB → delete cache
next read → cache miss → load from DB → populate fresh
```

### Lựa chọn B — UPDATE cache

```
write DB → set cache = new value
```

**B nguy hiểm** vì race condition:
```
T1 (read): get cache → empty → query DB → got old_val
T2 (write): update DB = new_val
T2: set cache = new_val
T1: set cache = old_val   ← STALE forever đến TTL!
```

→ Chọn A (delete) trong 95% case.

### Double-delete pattern (cho race condition mạnh)

```
delete cache   ← xóa lần 1
update DB
sleep 500ms   ← đợi reader chậm hoàn thành
delete cache  ← xóa lần 2
```

→ Đảm bảo cache bị clear sau update.

---

## 3. Tương đương Node

```javascript
// Cache-aside
async function getRoom(id) {
    const cached = await redis.get(`room:${id}`);
    if (cached) return JSON.parse(cached);
    const room = await db.room.findUnique({ where: { id } });
    await redis.set(`room:${id}`, JSON.stringify(room), 'EX', 600);
    return room;
}
```

→ Concept identical.

---

## 4. Câu hỏi interview

### Q1: Cache-aside vs read-through?
> Aside: app explicit (check, miss, load, set). Read-through: cache transparent (app không biết DB).

### Q2: Khi update DB, em invalidate hay update cache?
> **Invalidate** (delete). Update cache có race condition: T1 read old, T2 write new + set cache, T1 set cache old → stale.

### Q3: Write-through vs write-behind?
> Through: sync, cache + DB cùng lúc. Behind: async, cache trước, DB sau. Đánh đổi latency vs durability.

### Q4: Cache có inconsistency với DB. Cách giải quyết?
> TTL ngắn + double-delete pattern + CDC binlog invalidate (tuần 8). Accept eventual consistency.

### Q5: Spring `@Cacheable` thuộc pattern nào?
> Read-through (Spring transparent handle).

---

## 5. Bài tập

### 5.1 — Cache-aside cho `GET /rooms/{id}`
1. Implement với Spring Data Redis.
2. Đo cache hit/miss qua Micrometer counter.
3. Bench 1000 req → quan sát hit rate.

### 5.2 — Race condition demo
1. 2 thread: thread A read (slow query simulate), thread B write + delete cache.
2. Quan sát stale value trong cache.
3. Fix bằng double-delete + sleep.

### 5.3 — @Cacheable
1. Add `@Cacheable("rooms")` lên service.
2. Add `@CacheEvict("rooms", key = "#room.id")` lên update method.
3. Test cache work.

### 5.4 — Write-behind
1. Implement: ghi cache ngay, flush DB sau 5s (Scheduled task).
2. Demo data loss khi crash giữa.
