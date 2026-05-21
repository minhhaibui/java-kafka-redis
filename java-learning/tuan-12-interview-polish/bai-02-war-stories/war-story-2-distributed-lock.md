# War Story #2 — Distributed Lock cho Booking Race Condition

## Script gốc

### Context (15s)
"Project booking em build cho phép user đặt phòng. Mỗi phòng tại 1 khoảng thời gian chỉ có 1 booking — nhưng nếu 2 user gửi POST đồng thời, có thể cả 2 cùng được nhận booking nếu không xử lý concurrency."

### Problem (20s)
"Em reproduce: 100 concurrent thread cùng `POST /bookings` cho cùng roomId, cùng checkin date. Kết quả: 87 booking được tạo cho cùng room — race condition rõ ràng vì check-and-insert không atomic."

### Investigation (30s)
"Em cân nhắc 3 approach:
1. Optimistic lock với @Version: conflict thường hiếm nhưng booking hot room sẽ conflict nhiều → retry storm.
2. Pessimistic lock SELECT FOR UPDATE: simple, work, nhưng giữ DB row lock — nếu service B sau này cũng cần lock, phải coordinate qua DB.
3. Distributed lock với Redis (Redisson): scale tốt hơn, cross-service được.

Em chọn approach 3 vì hệ thống đã có Redis sẵn và có plan tách payment service riêng."

### Solution (40s)
"Code: `RLock lock = redisson.getLock('lock:room:' + roomId); lock.tryLock(2s, 30s)`. Inside lock: check `SELECT * FROM bookings WHERE room_id=? AND date_range OVERLAP ?`; nếu empty thì INSERT; release lock.

Trade-off em document:
- Lock leak risk khi GC pause → mitigated bởi Redisson watchdog.
- Single Redis = SPOF → cho production cần Redis Sentinel/Cluster.
- Strict correctness yêu cầu fencing token + DB-side check, em chuẩn bị enable nếu scale > X.

Test: cùng load 100 concurrent → đúng 1 booking, 99 fail với 'lock busy' rồi 'room not available'."

### Impact (15s)
"Race condition triệt tiêu hoàn toàn. Học được: distributed lock cần kết hợp ít nhất 2 phòng tuyến (lock + DB unique constraint hoặc fencing) — không tin tưởng 1 component. Cũng học được rằng đôi khi DB pessimistic lock đơn giản hơn và đủ — chỉ chọn distributed khi cross-service."

## 3 follow-up

### Q1: "Sao không dùng SELECT FOR UPDATE thẳng?"
A: "Có thể, đó là approach đơn giản hơn. Em chọn Redis vì plan tách payment service ra — cả booking và payment đều cần lock cùng resource, nên dùng Redis để cross-service. Nếu chỉ 1 service đơn lẻ em sẽ chọn pessimistic DB."

### Q2: "Redlock có an toàn không?"
A: "Có tranh cãi. Martin Kleppmann viết paper chỉ ra Redlock không safe với GC pause + clock skew. Antirez phản biện rằng business context có thể chấp nhận. Em chọn Redisson single-master (không phải full Redlock) vì simpler; nếu cần absolute correctness em sẽ thêm fencing token với DB version check."

### Q3: "Có gì xảy ra nếu Redis down giữa lúc đang giữ lock?"
A: "Lock state ở Redis → mất. Thread đang process: nếu nó vẫn ghi DB → có thể conflict với booking khác sau khi Redis recovery. Đây là lý do em đề xuất fencing token + DB-level last_token check để defense-in-depth."
