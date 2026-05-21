# Bài 2 — 4 War Stories

> Mỗi câu chuyện ≤ 2 phút khi kể. Practice cho đến khi flow tự nhiên.

## 📖 Tip cho Node→Java candidate

War stories có thể **mix** Node experience + Java project tự học. Nguyên tắc:
- Nếu Node prod đã gặp problem → kể experience đó, **chuyển kỹ thuật fix sang Java terms**.
- Nếu chỉ Java project tự học → khung thành "trong project học, em encounter X và..."

KHÔNG bịa hoàn toàn — interviewer sẽ đào sâu, sẽ lộ.

## 📖 Cấu trúc kể 1 war story

```
1. Context (15s)        — system, scale, role
2. Problem (20s)        — bug/incident cụ thể, có số liệu
3. Investigation (30s)  — đi đến root cause sao
4. Solution (40s)       — approach + trade-off đã cân nhắc
5. Impact (15s)         — số sau fix, lesson learned
```

## 4 war stories đã build

| File | Topic | Source |
|---|---|---|
| [war-story-1-cache-stampede.md](war-story-1-cache-stampede.md) | Cache stampede + single-flight | Tuần 5 Bài 3 |
| [war-story-2-distributed-lock.md](war-story-2-distributed-lock.md) | Booking race condition | Tuần 5 Bài 6 |
| [war-story-3-outbox-pattern.md](war-story-3-outbox-pattern.md) | Lost event sau dual-write | Tuần 8 Bài 1 |
| [war-story-4-query-tuning.md](war-story-4-query-tuning.md) | N+1 + covering index | Tuần 6 Bài 2 + Tuần 4 Bài 3 |

## Quy tắc kể

1. **KHÔNG bịa khi bị hỏi sâu**. Nói "context là project học của em" thay vì bịa số liệu specific.
2. **90% từ project thực** — 10% có thể từ lab/personal.
3. **Practice → record → review**. Bạn nói nhanh/chậm? Vấp chỗ nào? Cấu trúc rõ?
4. **Mỗi war story chuẩn bị 3 follow-up có thể bị hỏi**.

## Cách đào tạo bản thân

1 tuần, mỗi tối:
- Pick 1 war story.
- Đọc → đóng laptop → kể to (record phone).
- Nghe lại → note vấp.
- Sửa script → kể lại.
- Lặp đến khi 2 phút mượt.

## Bài tập

1. Fill chi tiết 4 file war story (số liệu của bạn).
2. Practice mỗi cái ≥ 5 lần record.
3. Show cho 1 dev cùng level → feedback.
4. Iterate.
