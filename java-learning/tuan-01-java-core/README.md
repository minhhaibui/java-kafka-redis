# Tuần 1 — Java Core cho Node.js dev

**Mục tiêu**: nắm những điểm Java khác hẳn Node.js. Sau tuần này bạn viết được Java như viết JS (tốc độ tư duy gần ngang nhau).

## Mindset switching từ Node.js sang Java

| Node.js | Java |
|---|---|
| Single-thread event loop | Multi-thread, mỗi request 1 thread (servlet model) hoặc reactive |
| Dynamic typing | Static typing — compiler bắt lỗi sớm |
| `npm install` → `node_modules` | Maven/Gradle → `~/.m2/repository` (shared cache) |
| `async/await` mặc định | Phải dùng `CompletableFuture` / `@Async` |
| GC tự động, ít nghĩ | GC vẫn tự động nhưng INTERVIEWER SẼ HỎI |
| Object literal `{a: 1}` | Phải có class hoặc dùng `record` (Java 14+) |

## 7 bài học

| Bài | Chủ đề | Thời gian estimate |
|---|---|---|
| [01](bai-01-jvm-gc-memory/) | JVM, GC, heap/stack — cho người sắp bị hỏi `OutOfMemoryError` | 3h |
| [02](bai-02-collections/) | HashMap, ConcurrentHashMap, TreeMap, LinkedHashMap | 3h |
| [03](bai-03-generics/) | Generics, wildcard, PECS | 2h |
| [04](bai-04-stream-lambda/) | Stream API, lambda — "xử lý data luồng" | 3h |
| [05](bai-05-concurrency-basics/) | Thread, synchronized, volatile, Atomic — race condition | 4h |
| [06](bai-06-completablefuture-executor/) | CompletableFuture, ExecutorService — async Java | 3h |
| [07](bai-07-exception-handling/) | Checked vs unchecked, try-with-resources | 2h |

**Tổng**: ~20h. Trải đều 5-7 ngày.

## Output cuối tuần

- File `Concurrency.java` demo race condition + 4 cách fix (synchronized / ReentrantLock / Atomic / ConcurrentHashMap).
- File `WEEKLY_NOTES.md` ghi lại "10 điều ngạc nhiên nhất khi học Java từ Node".

## Tài liệu

- "Effective Java" — Joshua Bloch (Item 1, 5, 7, 11, 78, 79, 80, 81)
- Baeldung (search bất cứ chủ đề nào)
- "Java Concurrency in Practice" — Brian Goetz (advanced, nên đọc sau bài 5)
