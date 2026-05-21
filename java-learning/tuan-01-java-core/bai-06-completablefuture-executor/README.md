# Bài 6 — CompletableFuture & ExecutorService

> **Đây là phần Node dev SẼ thấy KHÁC nhất.** Node có `async/await` đẹp như mơ. Java có nhiều layer: `Thread` → `ExecutorService` → `Future` → `CompletableFuture`. Bài này map từng cái sang Node để bạn hiểu nhanh.

---

## 📖 Bảng tra cứu Node.js ↔ Java async

| Node.js | Java | Nghĩa |
|---|---|---|
| `Promise<T>` | `CompletableFuture<T>` | Future có giá trị T |
| `Promise.resolve(x)` | `CompletableFuture.completedFuture(x)` | Tạo Future đã xong |
| `Promise.all([...])` | `CompletableFuture.allOf(...)` | Đợi tất cả |
| `Promise.race([...])` | `CompletableFuture.anyOf(...)` | Đợi cái đầu tiên |
| `.then(f)` | `.thenApply(f)` | Map (1→1) |
| `.then(asyncF)` | `.thenCompose(asyncF)` | flatMap (Promise<Promise<X>> → Promise<X>) |
| `.catch(f)` | `.exceptionally(f)` hoặc `.handle(f)` | Catch error |
| `.finally(f)` | `.whenComplete((v,e) -> ...)` | Chạy dù success/fail |
| `await p` | `p.get()` hoặc `p.join()` | Block lấy giá trị (Java) |
| `Promise.allSettled` | `.handle` mỗi cái + `allOf` | Đợi tất cả không quan tâm fail |
| **Event loop** | `ExecutorService` (thread pool) | Cơ chế chạy async |
| (single-thread mặc định) | Thread pool nhiều thread | Worker pool |
| `setTimeout(f, 1000)` | `ScheduledExecutorService.schedule` | Trì hoãn |
| **Worker Thread** | `Thread` / `virtual thread` | Thread thật |
| **libuv thread pool (FS/DNS)** | `ForkJoinPool.commonPool` | Pool ngầm dùng cho async |

---

## 1. Tại sao không tạo Thread bằng tay

```java
new Thread(() -> doWork()).start();   // ← BAD trong production
```

Vấn đề:
- Mỗi thread tốn ~1MB stack → 1000 thread = 1GB RAM.
- Context switching giữa thread đắt.
- Không reuse — tạo/destroy tốn time.

→ Dùng **thread pool** (`ExecutorService`).

**Tương đương Node**: bạn KHÔNG tạo Worker mỗi request — bạn dùng event loop hoặc `worker_threads` pool.

---

## 2. ExecutorService — Thread Pool

```java
ExecutorService pool = Executors.newFixedThreadPool(10);
pool.submit(() -> doWork());     // submit Runnable / Callable
pool.shutdown();                  // graceful, đợi task xong
// pool.shutdownNow();            // force, interrupt
```

### Các loại pool có sẵn

| Factory | Đặc điểm | Khi nào dùng |
|---|---|---|
| `newFixedThreadPool(n)` | n thread cố định, queue unbounded | CPU-bound, concurrency biết trước |
| `newCachedThreadPool()` | Grow theo demand, idle 60s thì kill | I/O-bound, burst |
| `newSingleThreadExecutor()` | 1 thread | Serialize task FIFO |
| `newScheduledThreadPool(n)` | Cho delayed/periodic | Replace `Timer` |
| `newVirtualThreadPerTaskExecutor()` | Java 21+, virtual threads | I/O-bound, scale cao |

### Production: tự dùng ThreadPoolExecutor

```java
new ThreadPoolExecutor(
    10,                                       // corePoolSize
    50,                                       // maxPoolSize
    60, TimeUnit.SECONDS,                     // keepAliveTime
    new ArrayBlockingQueue<>(100),            // workQueue (BOUNDED!)
    new ThreadPoolExecutor.CallerRunsPolicy() // reject policy
);
```

**Reject policy** — khi queue đầy:
- `AbortPolicy` (default) — throw exception.
- `CallerRunsPolicy` — thread đang gọi `submit` tự chạy task (back-pressure).
- `DiscardPolicy` — silently drop.
- `DiscardOldestPolicy` — drop task cũ nhất.

---

## 3. Future vs CompletableFuture

### Future (cũ, hạn chế)

```java
Future<Integer> f = pool.submit(() -> compute());
Integer result = f.get();   // BLOCK đến khi xong — không thực sự async!
```

Vấn đề: chỉ có `.get()` block. Không chain được, không callback.

### CompletableFuture (Java 8+, giống Promise)

```java
CompletableFuture
    .supplyAsync(() -> fetchUser(id), pool)        // tương đương Promise<User>
    .thenApply(user -> enrich(user))               // .then() — map 1→1
    .thenCompose(user -> fetchOrders(user))        // .then(async) — flatMap
    .thenAccept(orders -> System.out.println(orders))   // .then() void
    .exceptionally(ex -> { log(ex); return null; });    // .catch()
```

---

## 4. So sánh code side-by-side

### Sequence

**Node:**
```javascript
async function process(id) {
    const user = await fetchUser(id);
    const enriched = await enrich(user);
    const orders = await fetchOrders(enriched);
    return orders;
}
```

**Java:**
```java
CompletableFuture<List<Order>> process(long id) {
    return CompletableFuture.supplyAsync(() -> fetchUser(id), pool)
        .thenCompose(user -> CompletableFuture.supplyAsync(() -> enrich(user), pool))
        .thenCompose(user -> CompletableFuture.supplyAsync(() -> fetchOrders(user), pool));
}
```

→ Java hơi dài vì không có `await`. Nhưng tư duy chain giống.

### Parallel

**Node:**
```javascript
async function fetchAll(id) {
    const [orders, recs] = await Promise.all([
        fetchOrders(id),
        fetchRecs(id)
    ]);
    return { orders, recs };
}
```

**Java:**
```java
CompletableFuture<Result> fetchAll(long id) {
    CompletableFuture<List<Order>> orders = CompletableFuture.supplyAsync(() -> fetchOrders(id), pool);
    CompletableFuture<List<Rec>> recs    = CompletableFuture.supplyAsync(() -> fetchRecs(id), pool);
    return orders.thenCombine(recs, (o, r) -> new Result(o, r));
}
// hoặc allOf:
CompletableFuture<Void> both = CompletableFuture.allOf(orders, recs);
```

---

## 5. thenApply vs thenCompose vs thenCombine

| Method | Tương đương Node | Mục đích |
|---|---|---|
| `thenApply(f)` | `.then(syncFn)` | Map: T → R |
| `thenCompose(f)` | `.then(asyncFn)` | flatMap: T → CompletableFuture<R> (tránh CF<CF<R>>) |
| `thenCombine(other, fn)` | `Promise.all([a,b]).then(([a,b]) => ...)` | Kết hợp 2 CF |
| `thenAccept(f)` | `.then(v => sideEffect(v))` | Side effect, return void |
| `thenRun(f)` | `.then(() => doSomething())` | Không nhận value |

---

## 6. `*Async` suffix — quan trọng cho production

```java
cf.thenApply(f);                  // chạy trên thread của stage trước
cf.thenApplyAsync(f);             // chạy trên ForkJoinPool.commonPool (default)
cf.thenApplyAsync(f, customPool); // chạy trên pool tự chỉ định ← RECOMMEND
```

> Production: **luôn truyền custom executor** vào `*Async`. `commonPool` share toàn JVM → dễ nghẽn ở chỗ khác.

---

## 7. Virtual threads (Java 21+) — game changer cho Node dev

```java
Thread.startVirtualThread(() -> doWork());

// Hoặc qua executor:
try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
    executor.submit(() -> doWork());
}
```

- Cực nhẹ (~vài KB stack thay vì ~1MB).
- Có thể có **hàng triệu** virtual thread.
- Hoàn hảo cho **I/O-bound** (DB call, HTTP call) — Node event loop có thể được thay bằng pattern blocking đơn giản với virtual threads.
- Map sang carrier thread (OS thread) khi cần CPU.

> Java 21+ với virtual threads cho phép viết "blocking code đẹp như sync" mà vẫn scale như async — gần như xóa sổ pain async/await. Nếu app chủ yếu I/O, dùng virtual thread thay reactive (WebFlux).

**Tương đương Node**: virtual thread giống coroutine của Go/Kotlin. Node không có thật sự — Node dùng event loop.

---

## 8. Đợi và lấy kết quả

```java
CompletableFuture<String> cf = ...;
String result = cf.get();            // BLOCK, throws checked exceptions
String result = cf.join();           // BLOCK, throws unchecked
String result = cf.getNow("default"); // không block, return default nếu chưa xong
String result = cf.get(2, SECONDS);   // BLOCK tối đa 2s, throws TimeoutException
```

> Node `await` luôn ẩn danh dưới. Java có 4 cách lấy giá trị — cho `.join()` trong code đơn giản (unchecked exceptions).

---

## 9. Câu hỏi interview thường gặp

### Q1: Tại sao không `new Thread()` mỗi request?
> Mỗi thread tốn ~1MB stack, context switch đắt, không reuse. Dùng thread pool để reuse + giới hạn concurrency.

### Q2: Future khác CompletableFuture?
> Future chỉ có `.get()` block, không chain. CompletableFuture chain được, callback được, exception handling tốt — giống Promise của JS.

### Q3: thenApply vs thenCompose?
> Map (T → R) vs flatMap (T → CF<R>). Dùng thenCompose khi callback trả CF khác.

### Q4: Khi nào dùng CallerRunsPolicy?
> Khi muốn back-pressure: queue đầy → caller tự chạy task → tự nhiên chậm lại thay vì drop hoặc throw.

### Q5: Virtual threads thay được reactive (WebFlux)?
> Cho phần lớn I/O-bound use case: YES. Cho streaming có backpressure (real-time data pipeline): reactive vẫn cần.

### Q6: `.get()` vs `.join()`?
> Giống nhau, `get()` throws checked `InterruptedException + ExecutionException`. `join()` throws unchecked. Modern code prefer `join()` cho đỡ wrap exception.

---

## 10. Bài tập

### 10.1 — Sequential → Parallel với CompletableFuture
File: `src/AsyncRefactor.java` (đã có)

Sequential expected ~1.5s (3 × 500ms). Parallel expected ~1s (user + orders||recs).

### 10.2 — Custom ThreadPoolExecutor + reject policy
File: `src/CustomPool.java` (mình sẽ tạo)

1. Pool core=2, max=4, queue=2.
2. Submit 10 task sleep 1s.
3. Test 3 reject policy, quan sát hành vi.

### 10.3 — allOf + collect kết quả
File: `src/AllOfDemo.java` (mình sẽ tạo)

1. Fetch 10 ID song song.
2. `CompletableFuture.allOf(...)` đợi.
3. Collect `List<Result>`.

### 10.4 — Virtual threads (Java 21)
File: `src/VirtualThreads.java` (mình sẽ tạo)

1. 100,000 virtual thread mỗi cái sleep 1s.
2. So với `newFixedThreadPool(100)` cùng 100k task.
3. Quan sát memory + thời gian.

---

## 11. Self-check

- [ ] Tôi giải thích được tại sao không dùng `new Thread()`.
- [ ] Tôi viết pipeline CompletableFuture có thenCompose + exceptionally.
- [ ] Tôi biết config ThreadPoolExecutor đúng cho production.
- [ ] Tôi biết virtual threads khi nào dùng.
- [ ] Tôi map được mọi Promise method sang CompletableFuture.
