# Bài 5 — Refactor `mini-booking-platform` với Patterns

> Apply 4-5 pattern → có evidence để show interview.

## 5 refactor đề xuất

### Refactor 1 — Strategy cho Payment

Hiện tại (giả định): `if (type == "stripe") ... else if ("paypal") ...`.

→ Tách thành `PaymentProcessor` interface + impl. Spring inject map:

```java
public interface PaymentProcessor {
    String type();
    PaymentResult charge(ChargeRequest req);
}

@Service
@RequiredArgsConstructor
public class PaymentService {
    private final Map<String, PaymentProcessor> byType;
    
    public PaymentService(List<PaymentProcessor> all) {
        this.byType = all.stream().collect(toMap(PaymentProcessor::type, identity()));
    }
    
    public PaymentResult pay(String type, ChargeRequest req) {
        return byType.get(type).charge(req);
    }
}
```

### Refactor 2 — Decorator cho Logging + Metrics

```java
public class MetricsPaymentProcessor implements PaymentProcessor {
    private final PaymentProcessor inner;
    private final MeterRegistry registry;
    
    public PaymentResult charge(ChargeRequest req) {
        var timer = registry.timer("payment.charge", "type", inner.type());
        return timer.record(() -> inner.charge(req));
    }
}
```

Hoặc replace bằng AOP `@Timed` — production cleaner.

### Refactor 3 — Facade cho BookingFlow

```java
@Service
public class BookingFacade {
    private final RoomService rooms;
    private final PaymentService payment;
    private final OutboxService outbox;
    
    @Transactional
    public BookingResult book(BookingRequest req) {
        // 1. distributed lock
        // 2. check availability
        // 3. payment
        // 4. save booking + outbox event
        // 5. return
    }
}
```

### Refactor 4 — Observer (Spring Event) cho post-booking

```java
@EventListener
public void onBookingCreated(BookingCreatedEvent e) {
    notificationService.send(...);
}

@EventListener
public void onBookingCreatedForAudit(BookingCreatedEvent e) {
    auditService.log(...);
}
```

→ Decouple. Thêm listener mới không touch BookingFacade.

### Refactor 5 — CoR cho validation

```java
@Component
public class ValidationChain {
    private final List<BookingValidator> validators;
    
    public void validate(BookingRequest req) {
        for (var v : validators) v.validate(req);
    }
}

interface BookingValidator { void validate(BookingRequest req); }
class DateRangeValidator implements BookingValidator { ... }
class CapacityValidator implements BookingValidator { ... }
```

## Bài tập

1. Apply 5 refactor.
2. Mỗi 1 commit riêng:
   - `refactor(payment): introduce Strategy pattern`
   - `refactor(payment): add Metrics decorator`
3. Bench before/after:
   - Số class.
   - Test coverage.
   - Cyclomatic complexity (SonarQube hoặc IntelliJ inspector).
4. `REFACTOR_NOTES.md`:
   - Pattern đã dùng + where.
   - Cải thiện đo được.
   - Trade-off.

---

## 🎉 Hết tuần 10

PR refactor này = "show, don't tell" cho interview.
