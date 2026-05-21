# Bài 4 — @Transactional Deep Dive

> **Bài quan trọng nhất tuần 2.** Node với Sequelize/Prisma dùng `sequelize.transaction(async (t) => { ... })`. Spring dùng `@Transactional` annotation — đơn giản hơn nhưng có **5 bug kinh điển** dev mới hay mắc.

---

## 📖 Bảng tra cứu

| Spring | Node (Sequelize/Prisma) | Nghĩa |
|---|---|---|
| `@Transactional` | `sequelize.transaction(async t => {...})` | Đánh dấu method chạy trong transaction |
| `propagation` | Lồng transaction handling | Hành vi khi đã có tx active |
| `isolation` | `t.isolationLevel` | Mức cô lập transaction (READ_COMMITTED, REPEATABLE_READ...) |
| `rollbackFor` | Auto rollback khi throw | Loại exception nào trigger rollback |
| **Self-invocation** | (Node không có vì không proxy) | Bug gọi nội bộ method @Transactional |
| `REQUIRED` | Default Sequelize | Join tx hiện tại hoặc tạo mới |
| `REQUIRES_NEW` | `t.afterCommit` patterns | Suspend tx hiện tại, tạo mới |
| `NESTED` | Savepoint trong tx | Savepoint, partial rollback |
| **Dirty read / Phantom read** | Cùng concept SQL standard | Anomaly khi concurrent |

---

## 1. Cách @Transactional hoạt động

1. Spring tạo proxy quanh bean (như bài 3).
2. Khi gọi method `@Transactional`, proxy intercept:
   - `txManager.beginTransaction()` — start tx.
   - Invoke method thật.
   - Nếu **không throw** → `commit()`.
   - Nếu **throw RuntimeException/Error** → `rollback()`.
   - Nếu **throw checked exception** → **commit** (default!).

```java
@Service
public class OrderService {
    @Transactional
    public Order create(Request req) {
        orderRepo.save(...);
        paymentRepo.save(...);
        // commit ở đây — atomic
    }
}
```

### So với Node

```javascript
// Sequelize
await sequelize.transaction(async (t) => {
    await Order.create({...}, { transaction: t });
    await Payment.create({...}, { transaction: t });
});
// Auto commit khi return, rollback khi throw
```

→ Spring tự động xử lý, không cần truyền `t` xuống mỗi call.

---

## 2. Propagation (7 cái, biết 4 cái chính)

Khi method `@Transactional` được gọi, nếu đã có tx → xử lý thế nào?

| Propagation | Đang có tx | Không có tx |
|---|---|---|
| **REQUIRED** (default) | **Join** | Tạo mới |
| **REQUIRES_NEW** | **Suspend** cũ, tạo mới | Tạo mới |
| **NESTED** | Savepoint trong tx hiện tại | Tạo mới |
| **SUPPORTS** | Join | Chạy KHÔNG tx |
| MANDATORY | Join | Throw exception |
| NEVER | Throw exception | Chạy không tx |
| NOT_SUPPORTED | Suspend, chạy không tx | Chạy không tx |

### Use case

**REQUIRES_NEW**: ghi audit log
```java
@Transactional(propagation = REQUIRES_NEW)
public void logAudit(...) { ... }
```
→ Audit phải commit DÙ business outer rollback. Tách tx mới.

**NESTED**: rollback partial nhưng giữ outer tx
```java
@Transactional(propagation = NESTED)
public void riskyStep() { ... }
```
→ Nếu fail, chỉ rollback savepoint, không rollback outer.

---

## 3. Isolation (4 level theo SQL standard)

Khi nhiều tx chạy đồng thời, có thể "nhìn thấy" data của nhau không?

| Level | Dirty Read | Non-repeatable Read | Phantom Read |
|---|---|---|---|
| READ_UNCOMMITTED | ✅ (thấy data uncommitted) | ✅ | ✅ |
| **READ_COMMITTED** | ❌ | ✅ | ✅ |
| REPEATABLE_READ (MySQL default) | ❌ | ❌ | ✅ (InnoDB dùng gap lock chặn được) |
| SERIALIZABLE | ❌ | ❌ | ❌ |

### Định nghĩa

- **Dirty read**: đọc data của tx khác CHƯA commit.
- **Non-repeatable read**: cùng query 2 lần trong 1 tx, kết quả khác (vì tx khác đã update + commit).
- **Phantom read**: cùng query range 2 lần, lần sau có row MỚI (tx khác insert).

→ Càng strict càng chậm. Default Postgres READ_COMMITTED, MySQL REPEATABLE_READ.

---

## 4. Rollback rules — bẫy

```java
@Transactional   // ← ROLLBACK chỉ với RuntimeException + Error
public void buy() {
    orderRepo.save(...);
    throw new RuntimeException("oops");   // ← rollback
}

@Transactional
public void buy() throws IOException {
    orderRepo.save(...);
    throw new IOException("oops");        // ← COMMIT! (checked exception default không rollback)
}
```

### Fix

```java
@Transactional(rollbackFor = Exception.class)  // rollback mọi exception
public void buy() throws IOException { ... }
```

→ Đây là một trong 5 bug kinh điển.

---

## 5. 5 BUG KINH ĐIỂN — phải nhớ

### Bug 1 — Self-invocation
(Bài 3 đã nói)
```java
@Service
public class OrderService {
    public void outer() {
        this.inner();   // ← @Transactional KHÔNG hoạt động
    }
    @Transactional
    public void inner() { ... }
}
```

### Bug 2 — Method không public
```java
@Transactional
private void doStuff() { ... }   // ← KHÔNG work với proxy default
```

`@Transactional` chỉ hoạt động trên method **public** với CGLIB/JDK proxy.

### Bug 3 — Catch exception → tx KHÔNG rollback
```java
@Transactional
public void buy() {
    try {
        riskyOp();   // throws
    } catch (Exception e) {
        log.error("error", e);   // ← EAT exception → tx COMMIT!
    }
}
```

### Bug 4 — REQUIRES_NEW vẫn commit dù outer rollback
```java
@Transactional
public void outer() {
    inner();   // REQUIRES_NEW → tách tx
    throw new RuntimeException();   // outer rollback
}
// inner đã commit ĐỘC LẬP, không bị outer rollback
```

→ Đôi khi ý đồ. Đôi khi bug.

### Bug 5 — Long-running transaction
```java
@Transactional
public void slow() {
    riskyOp();
    callExternalApi();   // ← API chậm 30s → giữ DB connection cả 30s
    saveResult();
}
```

→ Hold connection lâu → connection pool drain → cả app treo.

**Rule**: KHÔNG gọi external API trong `@Transactional`.

---

## 6. Câu hỏi interview thường gặp

### Q1: @Transactional hoạt động ra sao bên trong?
> Spring AOP proxy intercept method, gọi `txManager.begin()` trước, commit nếu success, rollback nếu RuntimeException/Error. Implement qua `Around` advice.

### Q2: Tại sao gọi nội bộ không có effect? (Self-invocation)
> `this.x()` gọi trên target object, không đi qua proxy → AOP advice không chạy. Fix: inject self, hoặc split.

### Q3: Default rollback rule?
> Rollback với `RuntimeException` + `Error`. KHÔNG rollback với checked exception. Override bằng `rollbackFor`.

### Q4: REQUIRED vs REQUIRES_NEW khác gì?
> REQUIRED: join tx hiện tại nếu có. REQUIRES_NEW: suspend tx hiện tại, tạo tx mới hoàn toàn độc lập.

### Q5: Isolation level nào của MySQL default?
> REPEATABLE_READ.

### Q6: Phantom read là gì?
> Query range 2 lần trong cùng tx, lần sau có row mới (tx khác đã insert). REPEATABLE_READ của MySQL InnoDB block bằng gap lock.

### Q7: Tại sao KHÔNG nên gọi REST API trong @Transactional?
> Giữ DB connection lâu, có thể timeout, connection pool drain. Pattern tốt: tách external call ra ngoài tx, hoặc dùng outbox pattern (tuần 8).

---

## 7. Bài tập

### 7.1 — Trigger rollback
1. `BookingService.book()` `@Transactional` insert booking + throw `RuntimeException`.
2. Check DB → no booking. Rollback OK.

### 7.2 — Checked exception KHÔNG rollback
1. Same nhưng throw `IOException` (checked).
2. Check DB → CÓ booking! Bug. Fix bằng `rollbackFor = Exception.class`.

### 7.3 — REQUIRES_NEW
1. 2 method: `outer()` @Transactional, `inner()` @Transactional(REQUIRES_NEW).
2. `inner()` save audit log; `outer()` save booking + gọi `inner()` + throw RuntimeException.
3. Check DB: audit committed, booking rolled back.

### 7.4 — Self-invocation
1. `this.inner()` từ outer → quan sát không có tx (xem log với `spring.jpa.show-sql=true`).
2. Inject self → `self.inner()` → quan sát tx start.

### 7.5 — Isolation test
1. 2 thread: thread 1 update row + sleep 5s + commit, thread 2 read row.
2. Test với READ_COMMITTED vs REPEATABLE_READ.
3. Quan sát thread 2 thấy giá trị gì.
