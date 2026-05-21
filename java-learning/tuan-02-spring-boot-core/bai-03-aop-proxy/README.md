# Bài 3 — AOP & Proxy (JDK vs CGLIB)

> **Concept hoàn toàn mới với Node dev**. Node dùng pattern "decorator function" / middleware. Java có **AOP** (Aspect-Oriented Programming) — chính thức và mạnh hơn. Đây là cơ chế ngầm dưới @Transactional, @Cacheable, @Async... — phải hiểu để debug.

---

## 📖 Bảng tra cứu

| Java/Spring | Node tương đương | Nghĩa |
|---|---|---|
| **AOP** | Express middleware, decorator | Tách cross-cutting concern (log, transaction, security) khỏi business |
| **Aspect** | (gần) Middleware function | Class chứa cross-cutting logic |
| **Advice** | Middleware body | Code chạy tại join point |
| **Pointcut** | Route pattern `/api/*` | Expression chọn method target |
| **Join point** | Request đi qua middleware | Thời điểm advice apply |
| **Proxy** | Wrapped function (decorator) | Object đại diện cho object thật, intercept call |
| **JDK Dynamic Proxy** | (Node không có concept) | Proxy implement interface |
| **CGLIB** | (Node không có) | Proxy subclass của target |
| `@Around` | `app.use((req, res, next) => { ... next() ... })` | Wrap method, control proceed |
| `@Before` | Middleware before route | Chạy trước method |
| `@After` | Middleware after | Chạy sau method |

> **Tóm tắt**: AOP của Spring = middleware chain của Express, nhưng cài cấp method level (không phải HTTP level), dùng proxy ngầm.

---

## 1. AOP là gì — vì sao cần

### Vấn đề: code duplicate xuyên class

```java
public class OrderService {
    public Order create(Request req) {
        log.info("ENTER create");      // ← logging
        long start = System.nanoTime();// ← metrics
        try {
            // business
            return order;
        } finally {
            log.info("EXIT create, took {}ns", System.nanoTime() - start);
        }
    }
    
    public Order update(...) {
        log.info("ENTER update");
        // ... same pattern
    }
}
```

→ Logging/metrics code lặp ở mọi method. Khó maintain.

### Giải pháp: AOP

```java
@Aspect
@Component
public class LoggingAspect {
    @Around("@annotation(Loggable)")
    public Object log(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.nanoTime();
        log.info("ENTER {}", pjp.getSignature());
        try {
            return pjp.proceed();   // ← gọi method gốc
        } finally {
            log.info("EXIT {} took {}ns", pjp.getSignature(), System.nanoTime() - start);
        }
    }
}

public class OrderService {
    @Loggable
    public Order create(Request req) { ... }
    
    @Loggable
    public Order update(...) { ... }
}
```

→ Logic logging gom 1 chỗ. Method business sạch.

---

## 2. Cách proxy hoạt động — ngầm dưới

Khi Spring scan bean có `@Aspect` apply, nó **không trả về object thật**, mà trả về **proxy**:

```
Caller → Proxy.create() → Aspect (log start) → real OrderService.create() → Aspect (log end) → return
```

### 2 loại proxy

| | JDK Dynamic Proxy | CGLIB |
|---|---|---|
| Yêu cầu | Target phải implement interface | Có thể là class concrete |
| Cách work | Tạo proxy class implement cùng interface | Tạo subclass của target |
| Final method | OK | KHÔNG hoạt động (subclass không override được) |
| Final class | OK | KHÔNG hoạt động |
| Spring default | Khi target có interface | Khi không có interface |
| Spring Boot 2+ | **CGLIB là default cho tất cả** | |

---

## 3. Self-invocation bug — CỰC QUAN TRỌNG

Đây là bug **hot nhất** liên quan AOP. **Sẽ bị hỏi 90%** khi nói về @Transactional.

```java
@Service
public class OrderService {
    public void outer() {
        this.inner();   // ← KHÔNG đi qua proxy → @Loggable KHÔNG có hiệu lực!
    }

    @Loggable
    public void inner() { ... }
}
```

### Vì sao?

Khi caller gọi `service.outer()`, request đi qua proxy → vào method `outer()` thật của target object.

Trong `outer()`, `this.inner()` gọi method `inner()` trên TARGET object (chứ không phải proxy). Proxy không intercept call này. Aspect không chạy.

### So với Node Express

Tương tự: bạn không thể "trigger middleware từ giữa handler" — middleware chỉ chạy khi request ĐI VÀO. Trong AOP, advice chỉ chạy khi method được gọi TỪ NGOÀI proxy.

### Fix

**Cách 1**: Inject `self` (chính nó):
```java
@Service
public class OrderService {
    @Autowired
    private OrderService self;   // ← Spring inject PROXY của chính class này
    
    public void outer() {
        self.inner();   // ← đi qua proxy → @Loggable chạy
    }
    
    @Loggable
    public void inner() { ... }
}
```

**Cách 2**: Tách `inner()` sang service khác.

**Cách 3** (advanced): AspectJ compile-time weaving — weave aspect vào bytecode trực tiếp, không dùng proxy.

---

## 4. Các loại Advice

| Annotation | Mục đích | Tương đương Express middleware |
|---|---|---|
| `@Before` | Chạy trước method | `app.use((req,res,next) => { log(); next(); })` |
| `@After` | Chạy sau (dù success/fail) | finally block |
| `@AfterReturning` | Chạy sau success | (sau khi handler resp xong) |
| `@AfterThrowing` | Chạy sau exception | Error middleware |
| `@Around` | Wrap method, control proceed | `(req,res,next) => { ... next() ... }` |

`@Around` là mạnh nhất — bạn nhận `ProceedingJoinPoint`, tự gọi `pjp.proceed()` để execute method gốc.

---

## 5. Câu hỏi interview

### Q1: AOP là gì, ứng dụng đâu trong Spring?
> Tách cross-cutting concern (log, transaction, security, cache, async) khỏi business code. Spring dùng AOP cho `@Transactional`, `@Cacheable`, `@Async`, `@PreAuthorize`...

### Q2: JDK proxy vs CGLIB khác gì?
> JDK: target phải implement interface, proxy là class implement cùng interface. CGLIB: tạo subclass của target, không cần interface, nhưng không work với final method/class.

### Q3: Tại sao gọi method `@Transactional` từ chính class đó không có effect? (CÂU ĐINH)
> Self-invocation: `this.x()` gọi method trên target object trực tiếp, không đi qua proxy → AOP advice không chạy. Fix: inject `self` (proxy của chính nó) hoặc tách method sang service khác.

### Q4: `@Around` vs `@Before` khác gì?
> `@Around` control proceed — có thể không gọi target. `@Before` chỉ chạy trước, không can thiệp.

### Q5: Tại sao Spring Boot mặc định dùng CGLIB?
> Để @Transactional work cho cả class không implement interface — đa số service business không có interface riêng.

---

## 6. Bài tập

### 6.1 — Viết `@Loggable` aspect
1. Tạo annotation `@Loggable`.
2. Aspect `@Around("@annotation(Loggable)")` log thời gian.
3. Service `OrderService.create()` annotated `@Loggable`.
4. Controller gọi `orderService.create(...)` → quan sát log.

### 6.2 — Reproduce self-invocation bug
1. Service có 2 method `outer()` và `inner()` (inner có `@Loggable`).
2. `outer()` gọi `this.inner()`.
3. Controller gọi `outer()` → quan sát log: chỉ thấy log cho `outer` (nếu outer cũng có @Loggable), KHÔNG có log cho `inner`.
4. Fix bằng inject self: `OrderService self;` rồi `self.inner()` → giờ thấy log.

### 6.3 — Compare JDK vs CGLIB
1. Tạo service implement interface → quan sát proxy class name (qua `service.getClass().getName()` log lúc startup).
2. Tạo service không có interface → quan sát CGLIB subclass name.
