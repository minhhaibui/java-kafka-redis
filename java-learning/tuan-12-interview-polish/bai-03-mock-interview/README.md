# Bài 3 — Mock Interview: 30 Câu Phổ Biến

> Tự trả lời bằng lời (record video), xem lại, sửa.

## 📖 Tip cho candidate Node→Java

Khi gặp câu Java mà bạn không tự tin → **frame như "concept tương đương em đã làm ở Node"**:
- "Trong Node em đã dùng X, học Java thì equivalent là Y..."
- "Cùng vấn đề bên Node bằng Z, Java có approach khác là..."

→ Show transferable thinking. Interviewer thích candidate biết liên kết cross-stack.

## Java Core (8 câu)

1. **HashMap hoạt động sao?** [tuần 1 bài 2]
2. **Tại sao HashMap không thread-safe?** ConcurrentHashMap khác gì? [tuần 1 bài 2]
3. **synchronized vs volatile?** [tuần 1 bài 5]
4. **ConcurrentHashMap dùng CAS hay lock?** [tuần 1 bài 2]
5. **Stream API có lazy không? `map` vs `flatMap`?** [tuần 1 bài 4]
6. **CompletableFuture vs Future?** [tuần 1 bài 6]
7. **JVM Heap vs Stack? OOM vs StackOverflow?** [tuần 1 bài 1]
8. **Generics PECS — explain?** [tuần 1 bài 3]

## Spring (5 câu)

9. **@Transactional hoạt động sao? Self-invocation là gì?** [tuần 2 bài 4]
10. **AOP là gì? JDK proxy vs CGLIB?** [tuần 2 bài 3]
11. **Bean scope, prototype-in-singleton bug?** [tuần 2 bài 2]
12. **@Async + @Transactional có propagate tx?** [tuần 2 bài 5]
13. **Spring vs Spring Boot khác?**

## Database (5 câu)

14. **B+Tree vs B-Tree?** [tuần 4 bài 1]
15. **Clustered vs Secondary index InnoDB?** [tuần 4 bài 2]
16. **Covering index là gì, khi nào tối ưu?** [tuần 4 bài 3]
17. **N+1 problem, fix?** [tuần 3 bài 3, tuần 6 bài 2]
18. **Optimistic vs Pessimistic lock?** [tuần 3 bài 5]

## Redis (4 câu)

19. **Cache stampede, avalanche, penetration — fix?** [tuần 5]
20. **Distributed lock — Redlock vấn đề?** [tuần 5 bài 6]
21. **Update DB, invalidate cache hay update cache?** [tuần 5 bài 2]
22. **Hot key — detect & fix?** [tuần 5 bài 5]

## Kafka (4 câu)

23. **Đảm bảo message tuân thủ thứ tự?** [tuần 7 bài 2]
24. **Tính số partition + consumer trong group?** [tuần 7 bài 2]
25. **Idempotent producer + consumer?** [tuần 7 bài 3,4]
26. **Kafka transactions exactly-once?** [tuần 7 bài 5] ← câu ông anh không trả lời

## Distributed (4 câu)

27. **Outbox pattern, tại sao cần?** [tuần 8 bài 1]
28. **Saga choreography vs orchestration?** [tuần 8 bài 3]
29. **2 user cùng đặt 1 phòng — em xử lý sao?** (war story #2)
30. **CAP theorem, Cassandra CAP gì?** [tuần 9 bài 1]

---

## Cách practice

### Round 1 — Test bản thân
1. Đọc câu hỏi.
2. **Đóng laptop**.
3. Nói to + record.
4. Mở lesson đối chiếu.
5. Note: phần nào quên, lúng túng.

### Round 2 — Mock với người
1. Pair 1 dev cùng level.
2. Họ hỏi → bạn trả lời live.
3. Feedback.
4. Đổi role.

### Round 3 — Live mock
- **Pramp** (free): random match candidate.
- **interviewing.io**: engineer FAANG (paid).
- **Senior** trong team / network.

## Format câu trả lời chuẩn

```
1. Khái niệm 1 câu.
2. Tại sao cần / khi nào dùng.
3. Trade-off / caveat.
4. (Nếu hợp) Liên kết war story.
```

Ví dụ câu 17 N+1:
> "N+1: query list gen thêm N query cho lazy field — total N+1. Fix: JOIN FETCH JPQL cho simple, @EntityGraph cho reusable, @BatchSize giảm thành N/k, DTO projection cho read-only. Em từng fix 51 query → 1 query trong project booking bằng combo DTO projection + covering index — p99 từ 2.3s xuống 95ms."

→ Gọn, có technique, gắn war story.
