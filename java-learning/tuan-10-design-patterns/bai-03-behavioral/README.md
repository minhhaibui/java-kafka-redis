# Bài 3 — Behavioral: Strategy, Template, Observer, CoR

## 📖 Bảng tra

| Pattern | Tương đương Node |
|---|---|
| **Strategy** | Object literal `{ strategies: { x: fn } }` |
| **Template Method** | Abstract class + override |
| **Observer** | EventEmitter, RxJS |
| **Chain of Responsibility** | Express middleware chain |

## 1. Strategy

Algorithm nhiều variant, chọn runtime.

```java
interface DiscountStrategy {
    BigDecimal apply(BigDecimal price);
}

class NoDiscount implements DiscountStrategy { ... }
class PercentDiscount implements DiscountStrategy { ... }

class Cart {
    DiscountStrategy strategy;
    BigDecimal total() { return strategy.apply(subtotal); }
}
```

Spring: inject `List<DiscountStrategy>` + chọn theo type.

→ Tương đương Node:
```javascript
const strategies = { none: ..., percent: ..., blackFriday: ... };
const total = strategies[type](subtotal);
```

**Use case**: payment processor, sort, retry policy.

## 2. Template Method

Skeleton algorithm trong abstract class, con override step.

```java
abstract class ReportGenerator {
    public final byte[] generate() {
        var data = fetchData();
        var processed = process(data);
        return format(processed);
    }
    abstract Data fetchData();
    abstract Processed process(Data d);
    abstract byte[] format(Processed p);
}

class PdfReport extends ReportGenerator { ... }
class CsvReport extends ReportGenerator { ... }
```

**Pitfall**: inheritance chặt. Có thể prefer Strategy + composition.

## 3. Observer

Pub-sub trong app.

```java
interface Listener { void onEvent(Event e); }

class EventBus {
    private final List<Listener> listeners = new ArrayList<>();
    public void subscribe(Listener l) { listeners.add(l); }
    public void publish(Event e) { listeners.forEach(l -> l.onEvent(e)); }
}
```

Spring: `ApplicationEventPublisher` + `@EventListener`:
```java
@EventListener
public void onBookingCreated(BookingCreatedEvent e) { ... }
```

→ Tương đương Node: `EventEmitter`:
```javascript
emitter.on('bookingCreated', (event) => { ... });
emitter.emit('bookingCreated', event);
```

## 4. Chain of Responsibility

Chuỗi handler, mỗi cái xử lý hoặc pass tiếp.

```java
abstract class Handler {
    Handler next;
    abstract void handle(Request r);
}

class AuthHandler extends Handler {
    void handle(Request r) {
        if (!authenticate(r)) throw new Unauthorized();
        if (next != null) next.handle(r);
    }
}

class RateLimitHandler extends Handler { ... }
class LogHandler extends Handler { ... }
```

→ Tương đương Node: Express middleware chain `app.use(...)`.

**Spring**: Servlet `Filter` chain, `HandlerInterceptor`.

## 5. Câu hỏi interview

### Q1: Strategy vs Template Method?
> Strategy composition (runtime). Template inheritance (compile time).

### Q2: Observer trong Spring?
> ApplicationEvent + @EventListener.

### Q3: CoR ví dụ thực?
> Servlet filter, Express middleware, validation pipeline.

### Q4: Strategy nhược điểm?
> Nhiều class nhỏ. Chỉ 2-3 variant + ít thay đổi → switch case OK.

## 6. Bài tập

1. Discount strategy (No / Percent / FixedAmount). Inject `Map<String, DiscountStrategy>`.
2. Template Method: ReportGenerator PDF + CSV.
3. Spring Event: `BookingCreatedEvent`, 2 listener (email, audit).
4. CoR: validation pipeline (Auth → RateLimit → Validate → Process).
