# Bài 2 — Structural: Adapter, Decorator, Proxy, Facade

## 📖 Bảng tra

| Pattern | Tương đương Node | Use case |
|---|---|---|
| **Adapter** | Wrapper class với new interface | Convert interface không tương thích |
| **Decorator** | Wrap function với behavior thêm | Add behavior, giữ interface |
| **Proxy** | Wrap object, intercept call | Cache, lazy, security, AOP |
| **Facade** | Service tổng hợp | API đơn giản wrap subsystem |

## 1. Adapter

Convert interface không tương thích.

```java
// Legacy
class LegacyXmlService { String getXml(); }

// New code expect JSON
interface JsonService { String getJson(); }

class XmlToJsonAdapter implements JsonService {
    private final LegacyXmlService legacy;
    public String getJson() { return xmlToJson(legacy.getXml()); }
}
```

→ Tương đương Node: wrapper function chuyển lib API.

## 2. Decorator

Wrap thêm behavior, giữ interface.

```java
interface Logger { void log(String msg); }

class BaseLogger implements Logger {
    public void log(String msg) { System.out.println(msg); }
}

class TimestampDecorator implements Logger {
    private final Logger inner;
    public void log(String msg) { inner.log(Instant.now() + " " + msg); }
}

Logger l = new TimestampDecorator(new BaseLogger());
```

**Use case**: Java IO `BufferedReader(new FileReader(...))`, Spring `HandlerInterceptor`.

→ Tương đương Node: HOC pattern, middleware wrapper.

## 3. Proxy

Đại diện cho object thật. Variants:
- **Virtual proxy**: lazy load (Hibernate `getReference`).
- **Protection proxy**: kiểm tra access (Spring Security).
- **Remote proxy**: gọi remote (RMI, gRPC stub).
- **Cache proxy**: cache result.
- **AOP proxy**: cross-cutting (Spring AOP).

```java
class CachedRoomService implements RoomService {
    private final RoomService real;
    private final Cache cache;
    public Room find(long id) { return cache.computeIfAbsent(id, real::find); }
}
```

**Difference với Decorator**: Proxy KIỂM SOÁT access. Decorator thêm hành vi.

→ Tương đương Node: ES6 `Proxy` object.

## 4. Facade

Wrap nhiều subsystem thành 1 API đơn giản.

```java
class BookingFacade {
    private final RoomService rooms;
    private final PaymentService payments;
    private final NotificationService notif;
    
    public Booking book(Request req) {
        rooms.reserve(req.roomId);
        payments.charge(req.userId, req.amount);
        notif.send(req.userId, "Booked!");
        return ...;
    }
}
```

→ Tương đương Node: service hợp nhất multi-service.

## 5. Câu hỏi interview

### Q1: Adapter vs Decorator?
> Adapter convert interface. Decorator giữ interface, thêm hành vi.

### Q2: Proxy vs Decorator?
> Proxy control access (lazy, cache, security). Decorator add behavior.

### Q3: Spring AOP pattern gì?
> Proxy.

### Q4: Facade khi nào?
> Wrap nhiều subsystem cho client đơn giản.

## 6. Bài tập

1. Adapter cho 2 PaymentGateway API khác nhau.
2. Logger chain: Timestamp + Color decorator.
3. Cached proxy cho RoomService, đo hit rate.
4. Refactor booking: tạo `BookingFacade`.
