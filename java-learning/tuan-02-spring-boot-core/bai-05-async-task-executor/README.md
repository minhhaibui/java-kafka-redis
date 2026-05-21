# Bài 5 — @Async & Custom TaskExecutor

> Node `async function` là native — bạn không cần config. Java cần đánh dấu method với `@Async` + setup thread pool. Bài này map cho bạn hiểu nhanh.

---

## 📖 Bảng tra cứu

| Spring | Node | Nghĩa |
|---|---|---|
| `@Async` | (không tương đương) | Đánh dấu method chạy thread khác |
| `@EnableAsync` | (không cần) | Bật @Async cho app |
| `ThreadPoolTaskExecutor` | `worker_threads` pool | Pool quản thread cho @Async |
| `TaskDecorator` | (không tương đương) | Wrap task trước khi submit |
| `CompletableFuture<T>` return | `Promise<T>` | Return type của @Async |
| `AsyncUncaughtExceptionHandler` | `process.on('unhandledRejection')` | Catch lỗi async void |

> **Lưu ý**: @Async dùng proxy AOP giống @Transactional → cùng self-invocation bug.

---

## 1. Setup

```java
@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean(name = "taskExecutor")
    public Executor taskExecutor() {
        var executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(16);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("async-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.initialize();
        return executor;
    }
}

@Service
public class NotifyService {
    @Async("taskExecutor")
    public CompletableFuture<String> sendEmail(String to) {
        // chạy trên thread pool, không block caller
        return CompletableFuture.completedFuture("sent");
    }
}
```

---

## 2. Pitfall (giống Node async/await pitfall nhưng Java-specific)

### a. Cùng self-invocation bug như @Transactional
```java
this.async();   // ← không qua proxy → chạy SYNC, không async!
```

### b. Method phải public
@Async với proxy CGLIB/JDK chỉ work trên method public.

### c. Return type chỉ được
- `void` (fire and forget)
- `Future<T>` / `CompletableFuture<T>` (caller có thể wait)

### d. Default executor `SimpleAsyncTaskExecutor` không pool thread
→ Mỗi call tạo thread MỚI → tốn RAM, sập với load cao. **Production phải config custom executor**.

### e. Exception trong @Async void bị NUỐT
```java
@Async
public void send() {
    throw new RuntimeException("boom");   // không ai thấy!
}
```

Fix: implement `AsyncUncaughtExceptionHandler`:
```java
@Configuration
@EnableAsync
public class AsyncConfig implements AsyncConfigurer {
    @Override
    public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
        return (ex, method, params) -> {
            log.error("Async exception in {}", method.getName(), ex);
        };
    }
}
```

---

## 3. @Async + @Transactional — bẫy lớn

```java
@Async
@Transactional
public void foo() { ... }
```

Tx context **KHÔNG propagate** sang thread mới — vì tx được lưu trong `ThreadLocal`. Thread async là thread khác → không có tx của caller.

→ Nếu cần tx, declare `@Transactional` BÊN TRONG `@Async` method (sẽ start tx mới trên thread async).

---

## 4. Câu hỏi interview

### Q1: @Async hoạt động ra sao?
> AOP proxy intercept method, submit `Runnable`/`Callable` lên `TaskExecutor`. Method gốc chạy trên thread khác, caller nhận `Future`/`CompletableFuture` (hoặc void).

### Q2: Default executor là gì, dùng được production không?
> `SimpleAsyncTaskExecutor` — tạo thread MỚI mỗi call, KHÔNG pool. KHÔNG dùng production.

### Q3: @Async return void thì handle exception kiểu gì?
> Implement `AsyncUncaughtExceptionHandler`, register qua `AsyncConfigurer`.

### Q4: @Transactional + @Async cùng method work không?
> Async chạy thread khác → tx context KHÔNG propagate. Cần tx thì declare `@Transactional` ở method async (start tx mới trên thread đó).

---

## 5. Bài tập

### 5.1 — Custom executor + @Async
1. Config `ThreadPoolTaskExecutor`.
2. `@Async sendEmail()` log thread name.
3. Gọi 10 lần → quan sát log `async-1`...`async-4` pool (không phải `main`).

### 5.2 — Self-invocation
1. Service có `outer()` gọi `this.sendEmail()` (@Async).
2. Quan sát: `sendEmail()` chạy trên thread `main` — không async!
3. Fix bằng `self.sendEmail()`.

### 5.3 — Async exception handler
1. @Async void throw exception.
2. Quan sát: log không hiện exception.
3. Add `AsyncUncaughtExceptionHandler` → quan sát log.

### 5.4 — @Transactional + @Async pitfall
1. Method @Async @Transactional.
2. Verify tx KHÔNG được carry sang thread mới (check `TransactionSynchronizationManager.isActualTransactionActive()`).
