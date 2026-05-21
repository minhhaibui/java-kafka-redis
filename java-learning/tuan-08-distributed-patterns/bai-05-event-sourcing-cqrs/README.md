# Bài 5 — Event Sourcing & CQRS

## 📖 Bảng tra

| Thuật ngữ | Nghĩa |
|---|---|
| **Event Sourcing** | Lưu chuỗi event thay state hiện tại |
| **State** | Trạng thái = replay events |
| **Snapshot** | State pre-computed tại 1 point để giảm replay |
| **CQRS** | Command Query Responsibility Segregation — tách read/write model |
| **Projection** | Read model build từ events |
| **Aggregate** | Object emit events trong DDD |
| **Replay** | Reconstitute state bằng cách apply tất cả events |

## 1. Event Sourcing

Thay vì lưu state hiện tại, lưu **chuỗi event**. State = replay events.

```
Traditional:
  users → { id: 1, name: "Bob", balance: 100 }

Event Sourcing:
  events:
    UserCreated  { id: 1, name: "Alice" }
    NameChanged  { id: 1, newName: "Bob" }
    Deposited    { id: 1, amount: 150 }
    Withdrawn    { id: 1, amount: 50 }
  
  current state = replay → balance 100
```

### Pros
- **Audit toàn bộ** miễn phí.
- **Time travel**: state tại bất kỳ thời điểm.
- **Rebuild projection**: thêm view mới → replay events.

### Cons
- Phức tạp hơn CRUD.
- Schema evolution event khó.
- Read kém → cần CQRS.

### Snapshot
Tránh replay 10000 event mỗi query:
```
Event 1-100 → Snapshot A
Event 101-200 → Snapshot B (= A + replay 101-200)
Query: load Snapshot B + replay events sau B.
```

## 2. CQRS — Command Query Responsibility Segregation

Tách model **read** vs **write**:

```
Command side: Service → Aggregate → Events → Event Store (write)
                                          ↓
                                       Project to read DB

Query side: Service → Read DB (denormalized, optimized)
```

### Lợi
- Read model optimized cho query (denormalized).
- Write model optimized cho consistency.
- Scale độc lập.

### Combo: ES + CQRS
Phổ biến trong DDD. Aggregate emit event → projector update read DB (Elasticsearch, materialized view).

## 3. Khi nào dùng

✅ Banking, audit-heavy, complex business, collaboration tool (Figma).
❌ CRUD đơn giản — overkill.

## 4. Tool

- **Axon Framework** (Java, mature).
- **EventStoreDB**.
- **Kafka** (làm event store tạm được, không idiomatic).

## 5. Câu hỏi interview

### Q1: Event Sourcing là gì?
> Lưu chuỗi event thay state.

### Q2: CQRS?
> Tách read/write model.

### Q3: Snapshot cần để làm gì?
> Tránh replay quá nhiều event mỗi query.

### Q4: Đánh đổi ES?
> Complexity, schema evolution, eventual consistency.

### Q5: CQRS có cần ES không?
> KHÔNG. Có thể CQRS riêng với 2 DB.

## 6. Bài tập

1. Mini event store: `events (aggregate_id, version, type, payload, ts)`.
2. Account aggregate: Deposit, Withdraw events. Apply → balance.
3. CQRS: write side ghi event, projector update `account_view` denormalized.
4. Replay: rebuild account_view từ event store.
5. Snapshot mỗi 100 event.

---

## 🎉 Hết tuần 8

War story #3 (outbox) ready để kể.
