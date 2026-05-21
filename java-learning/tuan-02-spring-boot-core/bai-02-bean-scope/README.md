# Bài 2 — Bean Scope

> Node hầu như chỉ có 1 "scope" tự nhiên — module export 1 lần, dùng chung. Spring có 5 scope. Bài này nhanh.

---

## 📖 Bảng tra cứu

| Spring scope | Tương đương Node | Khi nào dùng |
|---|---|---|
| `singleton` (default) | `module.exports = new X()` | Stateless service, repository |
| `prototype` | `module.exports = () => new X()` (factory) | Stateful object cần copy |
| `request` | (Express request middleware tạo object) | 1 instance / HTTP request |
| `session` | (Express session) | 1 instance / HTTP session |
| `application` | (Express `app.locals`) | 1 instance / ServletContext (~ global) |

---

## 1. Năm scope

```java
@Service
@Scope("singleton")  // mặc định — có thể bỏ
public class StatelessService { ... }

@Component
@Scope("prototype")
public class StatefulObject { ... }   // Mỗi lần getBean → instance MỚI

@Component
@Scope("request")
public class RequestScopedBean { ... }   // Web only

@Component
@Scope("session")
public class SessionScopedBean { ... }   // Web only
```

---

## 2. Bug kinh điển — Prototype trong Singleton

```java
@Service   // singleton
public class OrderService {
    @Autowired
    private PrototypeBean bean;   // ← inject 1 LẦN duy nhất
}
```

Vấn đề: `PrototypeBean` đáng ra phải tạo mới mỗi lần. Nhưng vì `OrderService` là singleton, Spring chỉ inject **1 LẦN khi tạo OrderService** → tất cả call dùng cùng 1 instance `PrototypeBean` → không khác gì singleton.

### Fix 1 — `ObjectProvider` (RECOMMEND)

```java
@Service
@RequiredArgsConstructor
public class OrderService {
    private final ObjectProvider<PrototypeBean> beanProvider;
    
    public void doWork() {
        PrototypeBean bean = beanProvider.getObject();  // ← lấy MỚI mỗi lần
        bean.use();
    }
}
```

### Fix 2 — `@Lookup`

```java
@Service
public abstract class OrderService {
    @Lookup
    public abstract PrototypeBean getBean();
    // Spring auto-override, mỗi call trả instance mới
}
```

---

## 3. Câu hỏi interview

### Q1: Spring bean default scope là gì?
> Singleton.

### Q2: Singleton của Spring khác singleton GoF pattern?
> Spring singleton = 1 instance per ApplicationContext. GoF singleton = 1 instance per JVM (toàn process).

### Q3: Inject prototype vào singleton, prototype có thực sự "prototype" không?
> KHÔNG. Spring chỉ inject 1 lần lúc tạo singleton → mọi call sau dùng cùng instance. Fix với `ObjectProvider` hoặc `@Lookup`.

### Q4: `@Scope("request")` cần điều kiện gì?
> Phải trong web context (có `RequestContextFilter`). Chỉ work cho HTTP request.

---

## 4. Bài tập

### 4.1 — Bug prototype in singleton
1. Tạo `@Component @Scope("prototype") class Counter { int n; }`.
2. Inject vào `@Service SingletonService` rồi `counter.n++` mỗi call.
3. Gọi 3 lần → quan sát: `n` tăng đến 3 (KHÔNG reset) → prototype không hoạt động.
4. Fix bằng `ObjectProvider<Counter>` → quan sát `n = 1` mỗi call.

### 4.2 — Request-scoped bean
1. Tạo `@Scope("request") class RequestContext { UUID id = UUID.randomUUID(); }`.
2. Inject vào controller, return `id`.
3. Gọi 2 request → 2 UUID khác nhau. Cùng 1 request (qua nhiều service) → cùng UUID.
