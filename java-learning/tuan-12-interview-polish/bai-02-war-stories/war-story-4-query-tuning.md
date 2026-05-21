# War Story #4 — Query Tuning (N+1 + Covering Index)

## Script gốc

### Context (15s)
"Endpoint `GET /users/{id}/bookings` trả về list booking của user kèm thông tin room. Trên dev data 1000 row OK, deploy lên test environment có 5 triệu booking thì API latency p99 vọt lên 2.3 giây."

### Problem (20s)
"Em enable Hibernate statistics + `spring.jpa.show-sql=true`. Mỗi request `/users/1/bookings` (50 booking) generates **51 query**: 1 query lấy danh sách + 50 query lấy thông tin Room cho từng booking. Classic **N+1 problem**."

### Investigation (30s)
"Root cause: `Booking.room` mapped `@ManyToOne(fetch=LAZY)` → mỗi lần access `booking.getRoom().getName()` trong response serialization, Hibernate trigger query.

Em cân nhắc 4 fix:
1. JOIN FETCH JPQL: gọn nhưng inline trong @Query.
2. @EntityGraph: declarative, reusable.
3. @BatchSize: vẫn N/50 query.
4. DTO projection: best for read-only endpoint."

### Solution (40s)
"Em chọn **DTO projection** vì API read-only:

```java
@Query('SELECT new BookingDto(b.id, b.checkin, b.checkout, r.name, r.price) ' +
       'FROM Booking b JOIN b.room r WHERE b.user.id = :uid')
List<BookingDto> findDtoByUserId(Long uid);
```

→ 1 query duy nhất với INNER JOIN. EXPLAIN: dùng index trên `bookings(user_id)`.

Sau đó em vẫn thấy chậm 200ms. EXPLAIN sâu hơn: query phải lookup từng row từ secondary index sang clustered index để lấy `checkin`, `checkout`. Em tạo **covering index** `idx_user_dates ON bookings(user_id, checkin, checkout)`. EXPLAIN giờ hiện `Using index` — không cần table lookup."

### Impact (15s)
"Result: 51 query → 1 query (98% reduction). p99 latency từ 2.3s → 95ms (-96%). Em assert luôn trong test:

```java
assertThat(statistics.getPrepareStatementCount()).isLessThanOrEqualTo(2);
```

→ CI fail nếu future dev introduce N+1.

Học được: N+1 và missing index là 2 vấn đề số 1 của Spring Data app — phải có tooling detect tự động."

## 3 follow-up

### Q1: "Tại sao chọn DTO projection thay vì JOIN FETCH?"
A: "JOIN FETCH load full entity vào persistence context — tốn memory + Hibernate dirty checking. DTO projection chỉ select column cần, không track changes. Cho endpoint read-only API trả JSON, DTO là đúng. JOIN FETCH em dùng khi cần load entity để xử lý business logic (update, traverse relations)."

### Q2: "Covering index có nhược điểm gì?"
A: "Index lớn hơn (chứa thêm column) → tốn disk + chậm INSERT/UPDATE chút. Nhưng cho hot read endpoint thì lợi nhiều hơn hại. Phải cân nhắc cardinality + selectivity — không add column vào index nếu không thực sự được query đụng."

### Q3: "Em detect N+1 ở môi trường production thế nào?"
A: "Em add Hibernate stat metric `queries.per.transaction` → Prometheus → alert nếu p95 > 5. Cũng có lib `datasource-proxy` log mỗi SQL với thread → ELK phân tích. Trong test em assert query count via `Statistics.getPrepareStatementCount()`."
