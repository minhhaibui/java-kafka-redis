# Bài 6 — Distributed Lock (Redlock, Fencing Token, Redisson)

> **War story #2: booking race condition.** Node cũng có vấn đề này (nhiều cluster process). Bài này deep dive cách Java giải.

---

## 📖 Bảng tra

| Thuật ngữ | Nghĩa |
|---|---|
| **Distributed lock** | Mutex cross-process / cross-service qua external storage (Redis/Zookeeper) |
| **SETNX** | SET if Not eXists — atomic command cho lock |
| **Lease time** | TTL của lock |
| **Watchdog** | Background thread auto-renew lease |
| **Fencing token** | Monotonic counter, storage reject ghi nếu token cũ |
| **Redlock** | Algorithm Antirez đề xuất cho Redis Cluster |
| **Reentrant** | Thread đã giữ lock có thể acquire lại |
| **GC pause** | JVM Stop-The-World có thể vượt qua lease time |

---

## 1. Vấn đề distributed lock giải quyết

`synchronized` Java chỉ work trong 1 JVM. App có 5 instance → 5 thread cùng vào critical section → race.

→ Cần lock **cross-process**.

### So với Node
Node single-thread/JVM → ít gặp. Nhưng nếu chạy `cluster` mode hoặc K8s scale → cùng vấn đề.

---

## 2. Approach 1 — SETNX naive

```java
String key = "lock:room:" + roomId;
String value = UUID.randomUUID().toString();  // identity của lock holder

// Cố lock — TTL 10s
Boolean acquired = redis.opsForValue().setIfAbsent(key, value, Duration.ofSeconds(10));
if (Boolean.TRUE.equals(acquired)) {
    try {
        bookRoom(roomId);
    } finally {
        // Phải KIỂM TRA value trước khi delete — tránh xóa nhầm lock thread khác
        String unlockScript = """
            if redis.call('get', KEYS[1]) == ARGV[1] then
                return redis.call('del', KEYS[1])
            else
                return 0
            end
        """;
        redis.execute(new DefaultRedisScript<>(unlockScript, Long.class), List.of(key), value);
    }
} else {
    throw new LockBusyException();
}
```

### Tại sao unlock phải LUA atomic?

```java
// ❌ BAD
if (redis.get(key).equals(value)) {   // T1: thấy đúng value
    redis.delete(key);                  // T2: giữa T1 và T2, lock đã expire + thread khác lấy → XÓA NHẦM
}
```

→ Phải atomic. Lua script chạy trên Redis là atomic.

---

## 3. Approach 2 — Fencing Token (defense in depth)

Trường hợp tệ:
```
T1 acquire lock, value=token1, TTL=10s
T1 GC pause 15s → lock expire
T2 acquire lock, value=token2
T1 thức dậy, tin nó còn lock → ghi DB
T2 cũng ghi DB
→ Cả 2 ghi! Lock không hữu hiệu.
```

**Fix**: mỗi lock kèm **fencing token** monotonic increasing. DB layer reject ghi nếu token < last seen.

```java
long token = redis.opsForValue().increment("lock:room:" + roomId + ":token");

// Khi ghi DB:
// UPDATE room SET ..., last_token = :token WHERE id = :id AND last_token < :token
// → Reject nếu T1 (token=1) cố ghi sau T2 (token=2).
```

→ Yêu cầu storage support compare-and-set (DB row, version, etc.).

---

## 4. Approach 3 — Redlock (controversial)

Antirez đề xuất: lấy lock trên ≥N/2+1 node của Redis Cluster trong 1 timeout.

**Critique** (Martin Kleppmann): không safe tuyệt đối với GC pause + clock skew.

**Verdict**:
- Business booking → Redlock + fencing token OK.
- Absolute correctness (banking) → Zookeeper/etcd.

---

## 5. Approach 4 — Redisson (RECOMMEND)

Library Java wrap mọi thứ + thêm:
- **Watchdog** auto-renew TTL.
- **Reentrant**.
- **Fair lock**, ReadWriteLock.
- **Spin/wait** với timeout.

```java
RLock lock = redisson.getLock("lock:room:" + roomId);
boolean acquired = lock.tryLock(3, 30, TimeUnit.SECONDS);  // wait 3s, lease 30s
if (!acquired) throw new LockBusyException();
try {
    bookRoom(roomId);
} finally {
    if (lock.isHeldByCurrentThread()) lock.unlock();
}
```

**Watchdog**: nếu thread alive nhưng chưa unlock, background thread renew lock TTL mỗi 1/3 lease. Tránh lock leak khi work lâu.

---

## 6. Tương đương Node

```javascript
const Redlock = require('redlock');
const redlock = new Redlock([redis], { retryCount: 3 });

const lock = await redlock.acquire([`lock:room:${roomId}`], 30000);
try {
    await bookRoom(roomId);
} finally {
    await lock.release();
}
```

→ Concept identical. Node lib `redlock` tương đương Redisson.

---

## 7. So sánh các approach

| | Naive SETNX | + Fencing | Redlock | Redisson | Zookeeper |
|---|---|---|---|---|---|
| Mutex cross-process | ✅ | ✅ | ✅ | ✅ | ✅ |
| Safe khi GC pause | ❌ | ✅ | ⚠️ | ⚠️ | ✅ |
| Auto-renew TTL | ❌ | ❌ | ❌ | ✅ | ✅ |
| Reentrant | ❌ | ❌ | ❌ | ✅ | ⚠️ |
| Complexity | Low | Medium | High | Low (lib) | High |

---

## 8. Lock acquisition pattern production

```
1. tryLock(waitTime, leaseTime) — có timeout
2. Trong critical section:
   - Làm việc nhanh nhất có thể
   - KHÔNG gọi external API blocking lâu
   - Check Thread.interrupted() định kỳ
3. finally:
   - Check isHeldByCurrentThread() trước unlock
   - Unlock
```

---

## 9. DB pessimistic lock vs distributed lock

Cho booking, có thể dùng pessimistic lock DB (`SELECT FOR UPDATE`) như tuần 3 bài 5.

| | DB pessimistic | Redis distributed |
|---|---|---|
| Hot row | DB row lock — DB nghẽn | Redis nhẹ hơn |
| Cross-service | KHÔNG | ✅ |
| Lock leak khi crash | DB tự release | TTL tự expire |
| Latency | DB roundtrip | Redis (faster) |

→ 1 service + DB → pessimistic OK. Cross-service (payment + inventory) → distributed.

---

## 10. Câu hỏi interview

### Q1: 2 user cùng đặt 1 phòng — em xử lý ra sao? (WAR STORY)
> Chọn approach (optimistic / pessimistic / Redis distributed) + giải thích trade-off + evidence (test 100 concurrent → 1 success).

### Q2: SETNX naive có vấn đề gì?
> Unlock không atomic → có thể xóa nhầm. Không auto-renew → GC pause = lock leak.

### Q3: Fencing token là gì?
> Monotonic counter mỗi acquire. Storage layer reject ghi nếu token cũ → chống GC pause race.

### Q4: Redlock có vấn đề gì?
> Không safe tuyệt đối với clock skew + GC pause. Cần fencing token hoặc Zookeeper cho absolute correctness.

### Q5: Redisson watchdog hoạt động ra sao?
> Background thread renew TTL mỗi 1/3 leaseTime nếu thread giữ lock còn alive. Tự cancel khi unlock hoặc thread chết.

### Q6: Khi nào KHÔNG dùng distributed lock?
> Khi DB lock đủ (1 service, hot row hiếm) — đơn giản hơn.

---

## 11. Bài tập

### 11.1 — SETNX naive + Lua unlock
1. `tryLock/unlock` thủ công với SpringDataRedis.
2. 100 thread cùng book 1 room → chỉ 1 thành công.
3. Edge case: T1 lock + sleep 11s + T2 lock + T1 wake unlock → check không ảnh hưởng T2.

### 11.2 — Redisson RLock
1. Add Redisson dep + config RedissonClient.
2. Refactor BookingService dùng RLock.
3. Test 100 concurrent.
4. Quan sát log watchdog renew.

### 11.3 — Booking war story
1. `POST /bookings`:
   - Acquire `lock:room:{roomId}` (wait 2s, lease 30s).
   - Check conflict booking trong `checkin-checkout`.
   - INSERT booking.
   - Release.
2. Test: 2 thread cùng POST same room → 1 success.
3. Test: khác room → cả 2 success.

### 11.4 — Fencing token (nâng cao)
1. Add `last_lock_token` column vào `room`.
2. Mỗi acquire `INCR lock:room:{id}:token`.
3. UPDATE với `WHERE last_lock_token < :token`.
4. Demo simulate GC pause → T1 token cũ → reject.

---

## 🎉 Hết tuần 5
