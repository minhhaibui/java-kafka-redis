# War Story #1 — Cache Stampede

## Script gốc (fill chi tiết của bạn)

### Context (15s)
"Trong project `mini-booking-platform` em build, có endpoint `GET /rooms/{id}` được cache với Redis TTL 5 phút. Traffic test simulate 1000 concurrent user xem cùng 1 hot room."

### Problem (20s)
"Em phát hiện qua dashboard Grafana: mỗi lần TTL hết, DB query count spike từ <10/s lên 1000/s trong 1-2 giây, đôi khi DB connection pool exhaust. Đây là **cache stampede** — 1000 request cùng miss cache + cùng query DB."

### Investigation (30s)
"Em đo bằng cách bật Prometheus counter `cache.miss.count` và Hibernate statistics. Confirm: trong window 1s ngay sau TTL expire, có ~950 query DB cho cùng 1 record. Em đọc thêm về pattern Mark Russinovich gọi là 'thundering herd', và thấy có 3 cách fix: single-flight lock, probabilistic early expiration, stale-while-revalidate."

### Solution (40s)
"Em chọn **single-flight với Redisson RLock** vì:
1. Đơn giản nhất, ít moving parts.
2. Redisson đã có sẵn watchdog auto-renew TTL — tránh lock leak khi GC pause.
3. Có cơ chế tryLock với timeout — không block request mãi.

Code flow: check cache → miss → tryLock(roomId, wait=2s, lease=30s) → nếu lock được thì query DB + populate cache + unlock; nếu không lock được (thread khác đang load) thì sleep 50ms + retry get cache.

Em cân nhắc cả stale-while-revalidate nhưng pattern đó yêu cầu lưu thêm metadata `refresh_at` trong cache, phức tạp hơn cho lần đầu."

### Impact (15s)
"Sau khi deploy: cache miss tại expire giảm từ ~1000 xuống 1, p99 latency endpoint từ 800ms xuống 50ms ổn định. Bài học rút ra: khi có cache trong hệ thống, ngay từ ngày 1 phải nghĩ tới stampede + avalanche + penetration."

## 3 follow-up có thể bị hỏi

### Q1: "Tại sao không dùng probabilistic early expiration?"
A: "Em có cân nhắc — algorithm dùng `-age * beta * log(random)` để random refresh trước TTL. Nó trải đều load nhưng phức tạp hơn cho engineer khác đọc; với scale của project này thì single-flight đủ. Nếu sau này cần scale cao hơn em sẽ thử."

### Q2: "Lock leak khi GC pause thì sao?"
A: "Redisson có watchdog mặc định renew TTL mỗi 1/3 leaseTime — nếu thread vẫn alive thì lock auto-extend. Nếu thread chết hẳn thì watchdog dừng, lock TTL hết sau 30s, release tự động. Trường hợp tệ nhất với fencing token — nếu cần absolute correctness em sẽ thêm cột `last_lock_token` vào DB + INCR token mỗi acquire."

### Q3: "Cache stampede và cache avalanche khác nhau ở đâu?"
A: "Stampede: 1 key — nhiều request cùng miss. Avalanche: nhiều key cùng expire tại 1 thời điểm (vd bulk populate cùng giờ). Fix avalanche bằng TTL jitter — base TTL + random 0-3 phút để spread expire time."
