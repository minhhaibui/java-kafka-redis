# Bài 5 — Concurrency Basics: Thread, synchronized, volatile, Atomic

> **Đây là khoảng cách LỚN NHẤT giữa Node.js và Java.** Node single-thread → bạn KHÔNG BAO GIỜ gặp race condition. Java multi-thread → race condition là cơm bữa, mỗi `count++` cần suy nghĩ. Bài này là **nền** cho distributed lock + outbox sau này.

---

## 📖 Bảng tra cứu khái niệm

| Java | Node.js tương đương / có không? | Nghĩa nôm na |
|---|---|---|
| **Thread** | Worker Thread / cluster process | Đơn vị thực thi |
| `new Thread()` | `new Worker(...)` | Tạo thread |
| `synchronized` | (Node không cần) | Lock object để serialize access |
| `ReentrantLock` | (Node không cần) | Lock object, có tryLock, fair |
| `volatile` | (Node không cần) | Đảm bảo biến không cache vào CPU register |
| `AtomicInteger` | `Atomics` (SharedArrayBuffer) | Tăng/giảm atomic không lock |
| `ConcurrentHashMap` | (Node không cần) | Map thread-safe |
| **CAS** (Compare-And-Swap) | `Atomics.compareExchange` | Instruction CPU atomic |
| **Race condition** | (Node hiếm khi gặp) | 2 thread đọc-ghi cùng lúc → data sai |
| **Deadlock** | (Node hiếm) | 2 thread giữ lock đợi nhau → đứng yên |
| **Reentrant** | — | Thread đang giữ lock có thể acquire lại |
| **ThreadLocal** | `AsyncLocalStorage` (Node 12+) | Biến riêng cho mỗi thread |
| **Happens-before** | — | Quy tắc visibility memory giữa thread |
| **JMM** | — | Java Memory Model — quy tắc memory access |

> **Tại sao Node không có?** Vì JS chạy single-thread, không có 2 thread cùng đụng 1 biến. Worker Thread của Node có SharedArrayBuffer + Atomics, nhưng dev ít khi dùng. Java thì **mọi request là 1 thread** (servlet model) → bắt buộc thread-safe.

---

## 1. Race condition — bug Node dev không quen

```java
class Counter {
    int count = 0;
    void increment() { count++; }   // ← không atomic!
}
```

`count++` thực ra là 3 lệnh CPU:
1. **READ** count vào CPU register.
2. **ADD** 1.
3. **WRITE** lại vào memory.

2 thread chạy song song:
```
Thread A: READ count=5
Thread B: READ count=5
Thread A: ADD → 6, WRITE 6
Thread B: ADD → 6, WRITE 6   ← Đáng ra phải 7!
```

→ **Lost update**. 1 thread đè kết quả thread khác.

### Tại sao Node không gặp?

JS chạy trên 1 event loop:
```javascript
let count = 0;
function increment() { count++; }
// 1000 setTimeout(increment) → vẫn đúng 1000 vì single-thread
```

V8 chạy `count++` đến lúc xong rồi mới chuyển sang task khác. Java thì OS có thể switch giữa 3 lệnh CPU bất kỳ lúc nào.

---

## 2. Bốn cách fix race condition (BẮT BUỘC NẮM)

### Cách 1 — `synchronized` keyword

```java
class Counter {
    int count = 0;
    synchronized void increment() { count++; }
    // tương đương: void increment() { synchronized(this) { count++; } }
}
```

- Lock theo **object** (`this`) hoặc **class** (`static synchronized` → lock `Counter.class`).
- Có thể lock theo **block**: `synchronized(myLockObject) { ... }`.
- **Reentrant**: thread đang giữ lock có thể vào tiếp method synchronized khác cùng object.

→ Giống concept "mutex" trong C/Go.

### Cách 2 — `ReentrantLock`

```java
class Counter {
    final ReentrantLock lock = new ReentrantLock();
    int count = 0;

    void increment() {
        lock.lock();
        try {
            count++;
        } finally {
            lock.unlock();  // ← QUAN TRỌNG: unlock trong finally
        }
    }
}
```

Linh hoạt hơn `synchronized`:
- `tryLock(timeout)` — chờ tối đa N giây.
- `lockInterruptibly()` — có thể bị interrupt.
- Fair lock — FIFO theo thứ tự thread đợi.

**Phải nhớ unlock trong finally** — không thì lock leak vĩnh viễn → deadlock.

### Cách 3 — `AtomicInteger` (lock-free)

```java
class Counter {
    AtomicInteger count = new AtomicInteger(0);
    void increment() { count.incrementAndGet(); }
}
```

- Dùng **CAS** (Compare-And-Swap) — 1 instruction CPU atomic.
- Pseudo-code CAS:
  ```
  CAS(addr, expected, new):
      if memory[addr] == expected:
          memory[addr] = new
          return true
      else:
          return false
  ```
- Java loop CAS đến khi thành công:
  ```
  while True:
      old = read count
      new = old + 1
      if CAS(count, old, new): break
  ```
- Nhanh hơn lock khi **contention thấp** (ít thread tranh).

Họ hàng: `AtomicLong`, `AtomicReference<T>`, `AtomicBoolean`, `LongAdder` (cho high contention).

### Cách 4 — `ConcurrentHashMap` (cho map)

Đã nói ở bài 2.

---

## 3. `volatile` — visibility, KHÔNG phải atomicity

Concept Node không có. Vấn đề: trong Java multi-thread, **CPU có cache** (L1/L2). Thread A ghi biến → vào cache CPU của A → thread B đọc → có thể đọc giá trị cũ từ cache CPU của B.

```java
class StopFlag {
    boolean stop = false;        // KHÔNG volatile
    void run() {
        while (!stop) { /* work */ }
    }
}
// Thread khác set stop=true → có thể KHÔNG được thread chạy `run()` nhìn thấy!
```

Fix:
```java
class StopFlag {
    volatile boolean stop = false;
    void run() { while (!stop) { /* work */ } }
}
```

### `volatile` đảm bảo

1. **Visibility**: thread nào đọc cũng thấy giá trị **MỚI NHẤT** (flush cache, đọc memory chính).
2. **No reorder**: compiler/CPU không reorder lệnh quanh biến này.

### `volatile` KHÔNG đảm bảo

**Atomicity!** `volatile int count; count++;` vẫn race condition.

→ Quy tắc:
- Dùng `volatile` cho **flag boolean** hoặc **single-writer multi-reader**.
- KHÔNG dùng cho counter.

---

## 4. Deadlock — kinh điển

```java
synchronized(lockA) {
    synchronized(lockB) { ... }    // Thread 1: A → B
}

// Thread 2:
synchronized(lockB) {
    synchronized(lockA) { ... }    // Thread 2: B → A
}
```

Cảnh:
- Thread 1 giữ A, đợi B.
- Thread 2 giữ B, đợi A.
- Cả 2 đợi nhau vĩnh viễn → app treo.

### Phòng

1. **Lock theo thứ tự cố định** — vd "luôn lock A trước B" cho mọi nơi.
2. Dùng `tryLock(timeout)` → time out thay vì đợi mãi.
3. Tránh nested lock nếu có thể.

### Debug

```bash
jstack <pid>   # in stack tất cả thread
# Tìm dòng: "Found one Java-level deadlock"
```

VisualVM cũng detect deadlock tự động.

---

## 5. Bảng so sánh 4 cách fix

| Tool | Atomicity | Visibility | Performance | Use case |
|---|---|---|---|---|
| `synchronized` | ✅ | ✅ | Medium | Multi-statement critical section |
| `ReentrantLock` | ✅ | ✅ | Medium | Cần tryLock / timeout / fair |
| `Atomic*` | ✅ (CAS) | ✅ | **High** (low contention) | Counter, flag |
| `volatile` | ❌ | ✅ | High | Flag đơn lẻ, single-writer |

---

## 6. Khái niệm phụ — Happens-before, ThreadLocal, wait/notify

### Happens-before
Quy tắc visibility memory: action A "happens-before" B nếu kết quả A nhìn thấy được ở B.
- `synchronized` block: unlock của 1 thread → lock của thread kế tiếp.
- `volatile` write → volatile read.
- `Thread.start()` → code trong thread.
- Code trong thread → `Thread.join()` return.

→ Không nhớ chi tiết cũng OK, biết khái niệm "có quy tắc memory model" là đủ.

### ThreadLocal — biến riêng mỗi thread

```java
ThreadLocal<String> userCtx = new ThreadLocal<>();
userCtx.set("alice");
// trong sub method:
userCtx.get();  // "alice"
```

Tương đương `AsyncLocalStorage` của Node 12+.

**Use case**: request context, transaction context, Spring `SecurityContext`.

**Pitfall** với thread pool: phải `userCtx.remove()` cuối request, không thì thread bị reuse → leak context sang request khác.

### wait / notify (legacy)
Cơ chế thread communication cũ. Modern dùng `Lock.newCondition()` hoặc `BlockingQueue`. Bỏ qua được.

---

## 7. Câu hỏi interview thường gặp

### Q1: synchronized vs volatile?
> synchronized: atomicity + visibility, lock entire block. volatile: chỉ visibility, không atomicity.

### Q2: AtomicInteger có dùng lock không?
> KHÔNG, dùng CAS (Compare-And-Swap) — 1 instruction CPU atomic, không cần lock.

### Q3: CAS có nhược điểm gì?
> ABA problem — value đổi A→B→A, CAS không phát hiện (giải bằng `AtomicStampedReference`). Busy-wait khi contention cao → CPU tốn.

### Q4: Deadlock là gì, cách tránh?
> 2+ thread đợi vòng tròn lock. Tránh bằng lock ordering hoặc tryLock timeout.

### Q5: `synchronized(this)` khác `static synchronized` ở điểm gì?
> Instance lock (theo object) vs class lock (theo `MyClass.class` — 1 lock duy nhất cho cả class).

### Q6: ReentrantLock là gì, sao "reentrant"?
> Thread đang giữ lock có thể acquire LẠI lock đó mà không deadlock — count tăng, unlock đủ số lần mới release thật. synchronized cũng reentrant.

### Q7: ThreadLocal là gì? Pitfall?
> Mỗi thread giữ 1 copy riêng. Pitfall với thread pool: phải remove, không thì leak sang request khác.

---

## 8. Bài tập

### 8.1 — Race condition + 4 cách fix
File: `src/Concurrency.java` (đã có) — **đây là output cuối tuần của bạn**

1. Counter `count++` từ 10 thread × 10000 lần. Expected 100,000.
2. Implement 5 version: unsafe, synchronized, ReentrantLock, AtomicInteger, LongAdder.
3. Bench thời gian từng cái.
4. Viết bảng kết quả + observation vào `CONCURRENCY_NOTES.md`.

### 8.2 — Deadlock
File: `src/DeadlockDemo.java` (mình sẽ tạo)

1. 2 thread, 2 lock A/B.
2. Run → deadlock.
3. `jstack <pid>` → tìm "Found one Java-level deadlock".
4. Fix bằng lock ordering.

### 8.3 — volatile flag
File: `src/VolatileFlag.java` (mình sẽ tạo)

1. Worker thread `while (!stop) { ... }`.
2. Main thread sleep 1s rồi set `stop = true`.
3. Test KHÔNG có `volatile` — có thể loop mãi (JIT inline). Có `volatile` — dừng đúng.

### 8.4 — Producer-Consumer với BlockingQueue
File: `src/ProducerConsumer.java` (mình sẽ tạo)

1. Producer thread bỏ 100 task vào `LinkedBlockingQueue` capacity 10.
2. 3 Consumer thread lấy ra xử lý.
3. Quan sát producer block khi queue đầy, consumer block khi queue rỗng.

---

## 9. Self-check

- [ ] Tôi code lại được 4 cách fix race condition không nhìn.
- [ ] Tôi giải thích được tại sao `volatile` không thay được `synchronized` cho counter.
- [ ] Tôi đã tạo deadlock thật và xem stack trace.
- [ ] Tôi giải thích CAS hoạt động ra sao.
- [ ] Tôi đã bench 4 cách → biết Atomic nhanh nhất ở low contention.
- [ ] Tôi giải thích được ThreadLocal pitfall với thread pool.
