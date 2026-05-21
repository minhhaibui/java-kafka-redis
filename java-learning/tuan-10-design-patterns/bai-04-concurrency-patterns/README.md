# Bài 4 — Concurrency Patterns

## 📖 Bảng tra

| Pattern | Tương đương Node |
|---|---|
| **Producer-Consumer** | (gần) Worker queue Bull/BullMQ |
| **Future/Promise** | Promise (đã học) |
| **Read-Write Lock** | (Node không cần, single-thread) |
| **ThreadLocal** | AsyncLocalStorage |
| **Immutable Object** | `Object.freeze`, records |

## 1. Producer-Consumer

Decouple producer vs consumer rate qua queue.

```java
BlockingQueue<Task> queue = new LinkedBlockingQueue<>(1000);

// Producer
new Thread(() -> {
    while (true) {
        Task t = produce();
        queue.put(t);  // blocks if full
    }
}).start();

// Consumer (multiple)
for (int i = 0; i < 4; i++) {
    new Thread(() -> {
        while (true) {
            Task t = queue.take();  // blocks if empty
            process(t);
        }
    }).start();
}
```

**Variants**:
- `ArrayBlockingQueue` (bounded, fixed).
- `LinkedBlockingQueue` (optional bounded).
- `PriorityBlockingQueue` (priority order).
- `SynchronousQueue` (no buffer, direct handoff).

## 2. Future / Promise
(Đã học tuần 1 bài 6.)

## 3. Read-Write Lock

Nhiều reader đồng thời, exclusive writer.

```java
ReadWriteLock rw = new ReentrantReadWriteLock();

Object read() {
    rw.readLock().lock();
    try { return data; }
    finally { rw.readLock().unlock(); }
}

void write(Object newData) {
    rw.writeLock().lock();
    try { data = newData; }
    finally { rw.writeLock().unlock(); }
}
```

**Use case**: read-heavy + occasional write (cache, config).

## 4. ThreadLocal

Mỗi thread giữ 1 copy.

```java
ThreadLocal<UserContext> userCtx = new ThreadLocal<>();

userCtx.set(currentUser);
try {
    // userCtx.get() trong sub method
} finally {
    userCtx.remove();  // ← QUAN TRỌNG với thread pool
}
```

→ Tương đương Node: `AsyncLocalStorage` (Node 12+).

**Use case**: user context, transaction, SecurityContext (Spring).
**Pitfall**: với thread pool, không remove → leak context sang request khác.

## 5. Immutable Object

Object không đổi sau khi tạo → thread-safe miễn phí.

```java
public final class Money {
    private final long amount;
    private final String currency;
}
```

Java 14+ `record` là immutable:
```java
public record Money(long amount, String currency) {}
```

→ Tương đương Node: `Object.freeze`, hoặc convention không mutate.

## 6. Câu hỏi interview

### Q1: Producer-Consumer dùng gì để decouple?
> BlockingQueue.

### Q2: ArrayBlockingQueue vs LinkedBlockingQueue?
> Fixed array vs linked list. Array có throughput ổn hơn.

### Q3: ReadWriteLock khi nào dùng?
> Read-heavy, ít write (cache).

### Q4: ThreadLocal pitfall với thread pool?
> Leak nếu không remove.

### Q5: Immutable lợi gì?
> Thread-safe, dễ reason, hashable.

## 7. Bài tập

1. Job processor: 1 producer + 4 consumer + LinkedBlockingQueue 100.
2. Bench LinkedBlocking vs ArrayBlocking vs SynchronousQueue cho 1M task.
3. Cache thread-safe với ReadWriteLock — compare synchronized.
4. ThreadLocal user context: filter set → service dùng → filter remove.
