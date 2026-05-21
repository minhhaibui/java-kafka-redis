# Bài 1 — IoC, DI, Bean Lifecycle

> **Concept khó nhất cho Node dev**: trong Express bạn `require(...)` và `new Service()` tự tay. Spring "lo" hết cho bạn — bạn KHÔNG được `new`, mà phải declare và Spring inject. Bài này giải thích why + how.

---

## 📖 Bảng tra cứu Spring ↔ Node

| Spring | Node tương đương | Nghĩa |
|---|---|---|
| **IoC** (Inversion of Control) | (nâng cao) NestJS, InversifyJS có | "Đảo ngược control" — framework gọi code bạn |
| **DI** (Dependency Injection) | Tự tay `new`, hoặc inversify/awilix lib | Framework "tiêm" dependency vào |
| **ApplicationContext** | (gần) NestJS Module | Container quản tất cả bean |
| **Bean** | Module/Service instance | Object được Spring quản lý |
| `@Component` / `@Service` / `@Repository` | Class/function export | Đánh dấu class là bean |
| `@Autowired` | `@Inject` (Nest) hoặc constructor param | Inject dependency |
| `@Configuration` | (gần) Module decorator | Class chứa config bean |
| `@Bean` | `provide()` | Method tạo bean thủ công |
| **Constructor injection** | Hàm constructor nhận param | Cách inject qua constructor |
| **Setter injection** | Setter method | Cách inject qua setter |
| **Field injection** | (Node không có) | Inject thẳng vào field |
| `@PostConstruct` | `onModuleInit()` của Nest | Chạy sau khi bean tạo xong |
| `@PreDestroy` | `onModuleDestroy()` của Nest | Chạy trước khi destroy |
| **Stereotype** | — | Tên gọi chung cho @Component, @Service... |

> **Tóm tắt 1 dòng**: Spring là **Nest.js của Java** — concept y hệt, chỉ là decorator khác tên.

---

## 1. IoC là gì — vì sao cần

### Node Express (bạn quen)

```javascript
// payment.service.js
class PaymentService {
    charge(amount) { /* ... */ }
}

// order.service.js
const PaymentService = require('./payment.service');
class OrderService {
    constructor() {
        this.payment = new PaymentService();   // ← tự new
    }
}

// controller
const OrderService = require('./order.service');
const orderSvc = new OrderService();           // ← tự new tiếp
```

Vấn đề khi app lớn:
- Khó test (phải mock thủ công, replace `require`).
- Khó replace impl (test → real impl rất phiền).
- Khó share single instance (mỗi `new` 1 cái).

### Spring (IoC + DI)

```java
@Service
public class PaymentService {
    public void charge(BigDecimal amount) { /* ... */ }
}

@Service
public class OrderService {
    private final PaymentService payment;

    public OrderService(PaymentService payment) {  // ← Spring tự tiêm vào
        this.payment = payment;
    }
}
```

Spring:
1. Scan class có `@Service`/`@Component`/`@Repository`.
2. Tạo instance (1 instance/class — singleton mặc định).
3. Xem constructor cần gì → tự đưa instance vào.
4. Bạn KHÔNG `new`. Bạn chỉ declare "tôi cần X".

→ "Inversion of Control" = control đã đảo ngược: framework gọi code bạn, không phải code bạn gọi framework.

### Tương đương NestJS

```typescript
@Injectable()
export class PaymentService { charge(amount: number) { ... } }

@Injectable()
export class OrderService {
    constructor(private payment: PaymentService) {}  // Nest auto inject
}
```

→ Spring + Nest = same pattern.

---

## 2. ApplicationContext — "container"

```
┌──────────────────────────────────────────┐
│  ApplicationContext (container)          │
│                                          │
│  ┌─────────────────┐  ┌────────────────┐ │
│  │ PaymentService  │  │ OrderService   │ │
│  │ (singleton)     │  │ (singleton)    │ │
│  └─────────────────┘  └────────────────┘ │
│  ┌─────────────────┐  ┌────────────────┐ │
│  │ UserRepository  │  │ ...            │ │
│  └─────────────────┘  └────────────────┘ │
└──────────────────────────────────────────┘
```

Khi app start, Spring boot scan classpath → tìm bean → khởi tạo → DI → app sẵn sàng.

---

## 3. Bean lifecycle (cycle đời 1 bean)

```
1. Instantiate          (Spring gọi constructor)
2. Populate properties  (inject các @Autowired)
3. *Aware callbacks     (BeanNameAware, ApplicationContextAware...)
4. @PostConstruct       ← method bạn muốn chạy sau init
5. InitializingBean.afterPropertiesSet()
6. Custom init-method
   ===== Bean READY, app dùng được =====
7. @PreDestroy          ← method chạy khi app shutdown
8. DisposableBean.destroy()
```

→ Bạn chủ yếu chỉ cần biết `@PostConstruct` và `@PreDestroy`.

---

## 4. Ba cách inject — Constructor là TỐT NHẤT

### 1. Constructor injection (RECOMMEND)

```java
@Service
public class OrderService {
    private final PaymentService payment;

    public OrderService(PaymentService payment) {
        this.payment = payment;
    }
}
```

Lợi:
- `final` → immutable, không bị mutate.
- **Dễ unit test** — không cần Spring, tự `new OrderService(mockPayment)`.
- Compile-time check missing dependency.
- Phát hiện circular dependency lúc start.

### 2. Setter injection

```java
@Service
public class OrderService {
    private PaymentService payment;
    
    @Autowired
    public void setPayment(PaymentService payment) {
        this.payment = payment;
    }
}
```

Dùng cho **optional dependency**. Hiếm khi cần.

### 3. Field injection (KHÔNG NÊN DÙNG)

```java
@Service
public class OrderService {
    @Autowired
    private PaymentService payment;
}
```

Hấp dẫn vì ít code, nhưng:
- KHÔNG `final` → mutable.
- KHÓ test không có Spring (phải reflection).
- Hide dependency — class trông như không có dep gì.

> Modern Spring với Lombok: `@RequiredArgsConstructor` tự sinh constructor cho mọi `private final` field → gọn như field injection nhưng vẫn constructor injection. Đây là pattern phổ biến hiện nay.

```java
@Service
@RequiredArgsConstructor
public class OrderService {
    private final PaymentService payment;
    private final UserRepository userRepo;
    // Lombok tự sinh constructor
}
```

---

## 5. Stereotype annotation — `@Component` vs `@Service` vs `@Repository`

Tất cả đều là **bean**. Khác biệt **semantic** + 1 chút technical:

| Annotation | Semantic | Bonus |
|---|---|---|
| `@Component` | Generic bean | Không bonus |
| `@Service` | Business logic layer | Không bonus |
| `@Repository` | Data access layer | **Exception translation** — SQLException → DataAccessException unchecked |
| `@Controller` | Web MVC controller | Bean + handler mapping |
| `@RestController` | REST controller | `@Controller` + `@ResponseBody` |

→ Code work giống nhau, chỉ là "ý đồ thiết kế".

---

## 6. Circular dependency — bug kinh điển

```java
@Service
class A {
    A(B b) { ... }   // A cần B
}

@Service
class B {
    B(A a) { ... }   // B cần A
}
```

Constructor injection → Spring start fail với `BeanCurrentlyInCreationException`. **Tốt** — phát hiện sớm.

Setter/field injection → có thể start OK (Spring tạo proxy), nhưng đây thường là **design smell**.

**Fix**: refactor — tách logic chung sang class thứ 3, hoặc đảo dependency.

---

## 7. Câu hỏi interview thường gặp

### Q1: Tại sao constructor injection là best practice?
> Final field → immutable, thread-safe. Dễ test không cần Spring (`new Foo(mock)`). Compile-time check thiếu dep. Phát hiện circular dep ở start time.

### Q2: `@Component` vs `@Service` vs `@Repository`?
> Cùng là stereotype (đánh dấu bean). `@Repository` thêm exception translation (SQLException → DataAccessException). `@Service` chỉ là semantic — không khác gì @Component về technical.

### Q3: Bean lifecycle có bao nhiêu phase?
> 8 phase chính: instantiate → populate properties → aware callbacks → @PostConstruct → InitializingBean → init method → READY → @PreDestroy → DisposableBean.

### Q4: `@PostConstruct` chạy khi nào?
> Sau khi tất cả dependency inject xong, trước khi bean được app sử dụng. Dùng để init data, validate config, warm cache.

### Q5: Spring xử lý circular dependency thế nào?
> Setter/field injection work được (proxy). Constructor injection throw `BeanCurrentlyInCreationException` — fail fast, dev biết để refactor.

### Q6: Singleton của Spring khác Singleton GoF pattern?
> Spring singleton = 1 instance **per ApplicationContext** (per app instance JVM). GoF singleton = 1 instance **per JVM** (toàn process).

---

## 8. Bài tập

### 8.1 — Setup project Spring + 3 service A → B → C
1. `spring init` (https://start.spring.io) với deps: web, lombok.
2. Tạo `ServiceA`, `ServiceB`, `ServiceC`. A inject B, B inject C.
3. Mỗi class có `@PostConstruct` log "init at <timestamp>".
4. `@Controller` endpoint `/test` → gọi `serviceA.doWork()` → log chain.
5. Quan sát thứ tự init.

### 8.2 — Circular dependency
1. Tạo `ServiceX` inject `ServiceY`, và `ServiceY` inject `ServiceX` qua constructor.
2. Start app → quan sát `BeanCurrentlyInCreationException`.
3. Fix bằng setter injection — work nhưng dirty.
4. Fix proper: tách shared logic sang `SharedService`.

### 8.3 — Constructor vs Field injection cho test
1. Viết `OrderService` 2 version: constructor inject vs field inject.
2. Viết JUnit test KHÔNG dùng Spring (just `new OrderService(...)`).
3. Quan sát: field injection version → cần reflection hoặc Spring test context.
