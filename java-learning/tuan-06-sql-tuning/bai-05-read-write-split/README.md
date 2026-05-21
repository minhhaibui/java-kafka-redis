# Bài 5 — Read Replica & Read-Write Split

## 📖 Bảng tra

| Thuật ngữ | Nghĩa |
|---|---|
| **Master** | DB chính, write goes here |
| **Replica** | DB read-only, replicate từ master |
| **Replication lag** | Delay từ master sang replica (ms → s) |
| **Read-your-writes** | User vừa write phải thấy ngay |
| **Sticky session** | Cùng user → cùng instance/DB |
| `AbstractRoutingDataSource` | Spring class route DataSource động |
| **ProxySQL / PgBouncer** | DB proxy ngoài app, route transparent |

## 1. Architecture

```
                   Write             Read
        ┌──────────────────────────────────────┐
App ──→ │ master ──(async replicate)──→ replica 1/2/3 │
        └──────────────────────────────────────┘
```

→ Scale read horizontal. Master bottleneck write.

## 2. Spring `AbstractRoutingDataSource`

```java
public class RoutingDataSource extends AbstractRoutingDataSource {
    @Override
    protected Object determineCurrentLookupKey() {
        return TransactionSynchronizationManager.isCurrentTransactionReadOnly()
            ? "replica" : "master";
    }
}

@Bean
public DataSource routingDataSource(DataSource master, DataSource replica) {
    var r = new RoutingDataSource();
    r.setTargetDataSources(Map.of("master", master, "replica", replica));
    r.setDefaultTargetDataSource(master);
    return r;
}
```

Usage:
```java
@Transactional(readOnly = true)
public List<Room> findAvailable() { ... }   // → replica

@Transactional
public Booking book(...) { ... }            // → master
```

## 3. Replication lag pitfall

```
T1: POST /booking → write master → return success
T1: GET /booking/{id} → read replica → 404 (lag chưa replicate)
```

### Fix
- **Read-your-writes**: cờ trong session, force read master sau write trong N giây.
- **Sticky session by user**.
- **Synchronous replication** (chậm hơn).

## 4. DB proxy (production-grade)

Thay vì app routing, dùng proxy:
- **ProxySQL** (MySQL)
- **PgBouncer + custom routing** (Postgres)
- **AWS RDS Proxy**

→ App connect 1 endpoint, proxy auto route + retry failover.

## 5. Câu hỏi interview

### Q1: Tại sao tách read/write?
> Scale read horizontal, master không bottleneck.

### Q2: Replication lag là gì, fix ra sao?
> Delay async replicate. Fix: read-your-writes pattern, sync replica, sticky session.

### Q3: `@Transactional(readOnly = true)` effect gì?
> Hibernate skip dirty checking + có thể route replica.

### Q4: Proxy vs app-side routing?
> Proxy: app đơn giản, central control. App-side: flex hơn.

## 6. Bài tập

1. Setup 1 master + 1 replica Postgres docker-compose.
2. Implement `RoutingDataSource`.
3. Test: `@Transactional readOnly` query đi vào replica.
4. Reproduce lag: stop replica replication 1s.
5. Fix bằng read-your-writes pattern.

---

## 🎉 Hết tuần 6
