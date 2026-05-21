# Bài 1 — Creational: Builder, Factory, Singleton

## 📖 Bảng tra

| Pattern | Tương đương Node | Use case |
|---|---|---|
| **Builder** | `class.build()` chained | Object nhiều field, optional, immutable |
| **Factory Method** | `function create(type)` | Tạo instance dynamic theo type |
| **Abstract Factory** | (rare) | Family of related object |
| **Singleton** | `module.exports = new X()` | 1 instance toàn app |

## 1. Builder — cho object nhiều field

### Vấn đề: telescoping constructor
```java
new Pizza("M", true, false, true, true, false, "thin");  // không đọc nổi
```

### Builder
```java
Pizza p = Pizza.builder()
    .size("M")
    .cheese(true)
    .pepperoni(false)
    .crust("thin")
    .build();
```

Lombok `@Builder` tự sinh.

→ Tương đương Node: chained method, hoặc destructured options object `new Pizza({ size: 'M', cheese: true })`.

**Khi dùng**: > 4 field, nhiều optional, cần immutable.

## 2. Factory Method

```java
public interface Payment {
    void charge(BigDecimal amount);
}

public class PaymentFactory {
    public Payment create(String type) {
        return switch (type) {
            case "stripe" -> new StripePayment();
            case "paypal" -> new PaypalPayment();
            default -> throw new IllegalArgumentException();
        };
    }
}
```

### Spring style: map injection
```java
@Service
public class PaymentService {
    private final Map<String, Payment> processors;
    
    public PaymentService(List<Payment> all) {
        this.processors = all.stream()
            .collect(toMap(Payment::type, identity()));
    }
}
```

→ Tương đương Node: `const processors = { stripe, paypal }; const processor = processors[type]`.

## 3. Singleton

### Cách viết Java tốt nhất: Enum
```java
public enum Config {
    INSTANCE;
    public String getUrl() { ... }
}

Config.INSTANCE.getUrl();
```

→ Thread-safe + serialization-safe + reflection-safe.

### Spring: `@Component` (default singleton scope) thay
→ Tương đương Node: `module.exports = new X()` (Node module cache → singleton).

**Anti-pattern**: singleton bừa bãi → hidden dependency, hard to test.

## 4. Câu hỏi interview

### Q1: Khi nào dùng Builder?
> > 4 field, immutable.

### Q2: Spring đã có DI, sao còn Factory?
> Factory dynamic runtime decide. DI compile time. Combo: factory wrap DI map.

### Q3: Singleton Spring khác GoF?
> Spring per-container. GoF per-JVM.

### Q4: Singleton thread-safe sao?
> Enum (recommend) hoặc double-checked locking với volatile.

## 5. Bài tập

1. `Pizza` Builder Lombok + tự viết.
2. PaymentFactory 3 processor + Spring map injection.
3. Double-checked locking singleton vs enum.
4. Booking: NotificationSender factory (Email/SMS/Push).
