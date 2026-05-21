# Bài 4 — Behavioral Questions

> Tech tốt mà behavioral kém → fail. Senior càng cao càng quan trọng.

## 📖 Tip cho candidate transitioning

Behavioral phỏng vấn Java/Spring — có thể kể từ Node experience. Concept teamwork, conflict, mistake xuyên ngôn ngữ.

## Framework: STAR

- **S**ituation
- **T**ask
- **A**ction
- **R**esult

## 10 câu kinh điển

### 1. "Tell me about yourself"
30-45s.

> "Em đang là backend dev tại X, 1.5 năm Node.js production. Trước đó học Y. Em đang tìm vị trí Java backend vì muốn deep dive distributed systems — đã tự học 12 tuần và build mini-booking-platform với Spring Boot + Postgres + Redis + Kafka demo các pattern (distributed lock, outbox, exactly-once)..."

### 2. "Tell me about a difficult bug"
→ Dùng 1 trong 4 war stories.

### 3. "Tell me about a conflict with a teammate"
- KHÔNG đổ lỗi.
- Show empathy + cách resolve.
- Result: relationship cải thiện / team learn.

> "Em và senior bất đồng về approach X. Em prefer A vì A1, A2; anh ấy prefer B vì B1, B2. Thay vì tranh cãi, em đề xuất prototype cả 2 trên branch riêng + đo benchmark. Kết quả B win về Y, A win về Z. Cuối cùng team chọn hybrid. Bài học: bring data thay vì argue opinion."

### 4. "Tell me about a mistake"
- ADMIT cụ thể.
- Ownership.
- Lesson + action không lặp lại.

Anti-pattern: "Em không có mistake" / "Mistake là làm việc quá chăm" → fail.

> "Em từng deploy migration thiếu rollback plan. Index migration lock table 30 phút, app downtime. Em chịu trách nhiệm: pause release, communicate on-call, document root cause. Propose policy: mọi migration > 1 phút phải dry-run staging với prod-like data + rollback script."

### 5. "Why leave current job?"
- KHÔNG nói xấu.
- "Tìm growth", không "chạy trốn".

> "Em học rất nhiều ở job hiện tại — Node.js production, làm việc với product. Tuy nhiên em muốn deepen vào backend distributed systems, stack hiện tại không match. Em research company A và thấy stack Java + Kafka + đúng challenge em muốn."

### 6. "Why this company?"
- Cụ thể.
- KHÔNG "vì lớn / lương cao".
- Research product, tech blog, team.

### 7. "Where in 5 years?"
- Ambition + realistic.

> "Senior backend với deep expertise X + mentor junior" (không phải CTO).

### 8. "Learn something quickly"
→ Roadmap 12 tuần Java của bạn = perfect.

### 9. "Disagreement with manager"
- Speak up nhưng professional.
- Result: execute decision + capture learning.

### 10. "Your weakness"
- KHÔNG "perfectionist" / "work too hard".
- Mistake thật + đang cải thiện.

> "Em từng nghĩ phải hiểu hết tech stack trước khi đụng code → procrastinate. Giờ em 'just enough to start' — đọc đủ để prototype, học sâu khi gặp problem. Vd Kafka, em build pipeline producer-consumer tuần đầu, thêm partition/idempotency/transaction theo nhu cầu."

## Reverse interview

Cuối phỏng vấn: "Em có câu hỏi gì không?" → **KHÔNG trả lời "Không"**.

Câu tốt:
- "Team đang gặp challenge gì nhất?"
- "Onboarding cho người mới?"
- "Anh đo success role này sau 6 tháng?"
- "Điều anh thích nhất ở đây? Improve gì?"
- "Roadmap technical 12 tháng?"

KHÔNG hỏi (cho đến offer):
- Lương, benefit, WFH.

## Bài tập

1. Viết script ngắn cho 10 câu.
2. Practice ≥ 3 lần record mỗi câu.
3. Soạn ≥ 5 reverse interview.

---

## 🎉 HẾT 12 TUẦN

Bạn đã hoàn thành lộ trình. Nếu thực sự code lab + practice nói, bạn đã hơn 80% candidate Java junior–mid ngoài kia.

**Next steps**:
1. Apply target companies.
2. Iteration: feedback mỗi interview → improve.
3. Maintain `mini-booking-platform` repo — CV sống.
4. Stay current: High Scalability, ByteByteGo, engineering blogs.

Good luck! 🚀
