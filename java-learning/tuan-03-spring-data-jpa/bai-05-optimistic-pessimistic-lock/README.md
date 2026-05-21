# Bài 5 — Optimistic vs Pessimistic Lock

> **Đây là nền cho war story booking.** Node bạn có thể xài Sequelize `t.LOCK.UPDATE` ít — Java thì câu này phỏng vấn rất hay hỏi.

---

## 📖 Bảng tra cứu

| Java JPA | SQL standard | Sequelize | Concept |
|---|---|---|---|
| `@Version` | SQL standard | `version: true` trong model | Optimistic lock |
| `@Lock(LockModeType.PESSIMISTIC_WRITE)` | `SELECT ... FOR UPDATE` | `t.LOCK.UPDATE` | Pessimistic write lock |
| `@Lock(LockModeType.PESSIMISTIC_READ)` | `SELECT ... FOR SHARE` | `t.LOCK.SHARE` | Pessimistic read lock |
| `OptimisticLockingFailureException` | — | `OptimisticLockError` | Throw khi version conflict |
| `@Retryable` | — | manual | Auto retry method |

---

## 1. Vấn đề: 2 user cùng đặt phòng

```
Time   Thread A (User Alice)         Thread B (User Bob)
─────  ──────────────────────────    ──────────────────────────
T1     SELECT room WHERE id=1
       → status=AVAILABLE
T2                                   SELECT room WHERE id=1
                                     → status=AVAILABLE
T3     UPDATE room SET status='BOOKED', user_id=A WHERE id=1
T4                                   UPDATE room SET status='BOOKED', user_id=B WHERE id=1
                                     → OVERWRITE!
```

→ 2 booking, 1 phòng — bug.

### Tương đương Node Sequelize
```javascript
const room = await Room.findByPk(1);
if (room.status === 'AVAILABLE') {
    room.status = 'BOOKED';
    room.userId = userId;
    await room.save();
    // Race: 2 user cùng vào → cả 2 save → overwrite
}
```

→ Cùng vấn đề.

---

## 2. Cách 1 — Optimistic Lock (@Version)

```java
@Entity
public class Room {
    @Id Long id;
    String status;
    
    @Version
    Long version;   // ← magic
}
```

Hibernate auto thêm `version` vào UPDATE:
```sql
UPDATE room SET status=?, version=version+1
WHERE id=? AND version=?
-- Nếu version đã đổi (thread khác đã update) → 0 row affected
```

Nếu 0 row affected → throw `OptimisticLockingFailureException` → app retry hoặc báo lỗi user.

### Sequence với 2 thread

```
Thread A: SELECT → version=1, status=AVAILABLE
Thread B: SELECT → version=1, status=AVAILABLE
Thread A: UPDATE ... WHERE version=1 → success, version=2
Thread B: UPDATE ... WHERE version=1 → 0 rows → EXCEPTION
```

→ Thread B fail, có thể retry với data mới (giờ version=2, status=BOOKED → biết phòng đã hết).

### Pros / Cons

✅ Không lock DB → scale tốt với contention thấp.
✅ Simple, JPA tự xử.
❌ Conflict thường → user thấy nhiều exception → cần retry logic + UX cẩn thận.

### Retry với @Retryable

```java
@Retryable(value = OptimisticLockingFailureException.class,
           maxAttempts = 3,
           backoff = @Backoff(delay = 100))
public Booking book(Long roomId) { ... }
```

---

## 3. Cách 2 — Pessimistic Lock (SELECT FOR UPDATE)

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT r FROM Room r WHERE r.id = :id")
Optional<Room> findRoomForUpdate(@Param("id") Long id);
```

Hibernate gen:
```sql
SELECT * FROM room WHERE id=? FOR UPDATE
```

→ DB **lock row** đến khi tx commit. Thread khác `SELECT FOR UPDATE` cùng row → **chờ**.

### Sequence

```
Thread A: SELECT FOR UPDATE → lock row → status=AVAILABLE
Thread B: SELECT FOR UPDATE → CHỜ
Thread A: UPDATE → commit → release lock
Thread B: ← tiếp tục, thấy status=BOOKED → từ chối
```

### Pros / Cons

✅ Chống race triệt để ở DB level.
✅ Logic đơn giản, không cần retry.
❌ Lock DB → giảm throughput.
❌ Có thể deadlock nếu lock theo thứ tự không nhất quán.
❌ Hold lock = hold connection → connection pool cạn nhanh.

---

## 4. Cách 3 — Distributed Lock (Redis)

Đã đề cập, deep dive ở tuần 5 bài 6.

---

## 5. So sánh 3 cách

| | Optimistic (@Version) | Pessimistic (FOR UPDATE) | Distributed (Redis) |
|---|---|---|---|
| Lock ở đâu | App level (version check) | DB row lock | Redis |
| Throughput | Cao | Trung bình | Cao |
| Phù hợp khi | Conflict hiếm | Conflict thường, 1 service | Cross-service |
| User experience | Có exception → retry | Wait + success | Wait/fail fast |
| Risk | Retry storm | Deadlock, connection drain | Clock skew, Redis SPOF |

---

## 6. Câu hỏi interview

### Q1: Khi nào dùng optimistic, khi nào pessimistic?
> Optimistic: conflict hiếm + cần throughput cao (vd update user profile). Pessimistic: conflict thường + cần absolute guarantee + ngắn (vd booking hot room).

### Q2: `@Version` hoạt động ra sao?
> Hibernate auto thêm `WHERE version=?` vào UPDATE và `SET version=version+1`. Nếu 0 row affected → throw `OptimisticLockingFailureException`.

### Q3: SELECT FOR UPDATE có deadlock không?
> Có, nếu lock theo thứ tự không nhất quán giữa các tx (vd tx 1 lock A→B, tx 2 lock B→A).

### Q4: Optimistic + retry implement sao?
> Bắt `OptimisticLockingFailureException`, retry với exponential backoff, max 3-5 lần. Spring `@Retryable` annotation.

### Q5: 2 user cùng đặt 1 phòng — em xử lý ra sao? (CÂU HOT)
> War story tuần 5: chọn 1 trong 3 approach, giải thích trade-off, evidence (test concurrent → 1 success duy nhất).

---

## 7. Bài tập

### 7.1 — Optimistic
1. Add `@Version` vào Room.
2. 2 tx parallel update cùng room → tx 2 throw exception.
3. Wrap `@Retryable(maxAttempts=3, backoff=100ms)`.

### 7.2 — Pessimistic
1. `findRoomForUpdate` với @Lock.
2. 2 tx parallel → tx 2 chờ.
3. Đo thời gian chờ.

### 7.3 — Bench
1. 100 concurrent booking trên 1 room.
2. Optimistic: đếm retry, thấy lỗi.
3. Pessimistic: đo total time, check deadlock.
4. Viết bảng so sánh.
