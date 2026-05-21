# Bài 3 — Saga Pattern

## 📖 Bảng tra

| Thuật ngữ | Nghĩa |
|---|---|
| **Saga** | Chuỗi local tx + compensation, không phải distributed tx |
| **Choreography** | Event-driven, không có coordinator |
| **Orchestration** | Central orchestrator điều phối |
| **Compensation** | Action reverse step trước (vd refund cho charge) |
| **2PC** | Two-Phase Commit — distributed tx truyền thống, không scale |

## 1. Vấn đề

Distributed transaction xuyên nhiều service (Order → Payment → Inventory → Shipping). 2PC không scale, service độc lập.

→ Saga: chia tx thành chuỗi local tx, mỗi step có compensation (rollback).

## 2. Choreography (event-driven)

```
OrderService → publish OrderCreated
PaymentService consume OrderCreated → process → publish PaymentCompleted / Failed
InventoryService consume PaymentCompleted → process → publish StockReserved / Failed
ShippingService consume StockReserved → ship → publish Shipped
```

Mỗi service subscribe + react.

✅ Decoupled, no SPOF.
❌ Khó trace flow toàn cục, dependency ngầm.

## 3. Orchestration (state machine)

```
Orchestrator:
  1. PaymentService.charge() → ok?
     yes → step 2
     no  → fail saga
  2. InventoryService.reserve() → ok?
     yes → step 3
     no  → compensate: Payment.refund()
  3. ShippingService.ship() → ok?
     no → compensate: inventory release + payment refund
```

Tool: Temporal, Camunda, AWS Step Functions, Spring Statemachine.

✅ Rõ flow, dễ trace, dễ thêm step.
❌ Orchestrator SPOF, logic tập trung.

## 4. Compensation

Mỗi step define compensation:
- Charge → Refund.
- Reserve stock → Release stock.
- Send notification → (không revoke, hoặc gửi correction).

**Compensation phải idempotent + retryable + có thể fail → DLQ.**

## 5. Saga vs 2PC

| | Saga | 2PC |
|---|---|---|
| Atomicity | Eventually consistent | ACID |
| Scalability | High | Low |
| Implementation | Complex (compensation) | Simple (XA) |
| Use case | Microservice | Single DB / legacy |

## 6. Câu hỏi interview

### Q1: Saga là gì?
> Chuỗi local tx + compensation cho cross-service operation.

### Q2: Choreography vs orchestration?
> Event-driven decoupled vs central coordinator.

### Q3: Compensation phải gì?
> Idempotent + retryable.

### Q4: Tại sao không 2PC?
> Block, không scale, single failure ngừng cả hệ.

### Q5: Tool hỗ trợ saga?
> Temporal, Camunda, Axon, Eventuate.

## 7. Bài tập

1. Booking flow choreography:
   - BookingCreated → reserve room → RoomReserved.
   - RoomReserved → process payment → PaymentCompleted/Failed.
   - PaymentFailed → release room (compensation).
2. Trigger fail payment → verify room released.
3. Refactor orchestration với BookingOrchestrator.
