# Bài 4 — Stream API & Lambda

> **Tin vui**: Stream API rất giống `array.map().filter().reduce()` của JS. Bạn đã dùng quen Node + lodash → 80% là cùng tư duy. Phần khác biệt: Java có **type strict** + **lazy evaluation rõ ràng** + Functional Interface phức tạp hơn.

---

## 📖 Bảng tra cứu Java ↔ JavaScript

| Java | JavaScript tương đương | Nghĩa |
|---|---|---|
| `list.stream()` | `list` (array tự nhiên iterable) | Chuyển sang stream để chain operation |
| `.filter(x -> x > 0)` | `.filter(x => x > 0)` | Lọc |
| `.map(x -> x * 2)` | `.map(x => x * 2)` | Biến đổi 1→1 |
| `.flatMap(x -> stream)` | `.flatMap(x => array)` | Biến đổi 1→nhiều rồi flatten |
| `.reduce(0, Integer::sum)` | `.reduce((a, b) => a + b, 0)` | Tổng hợp |
| `.collect(Collectors.toList())` | (return từ chain) | Convert stream → List |
| `.toList()` (Java 16+) | `.filter(...).map(...)` | Cùng kiểu |
| `.forEach(System.out::println)` | `.forEach(console.log)` | Side effect |
| `.sorted(comparator)` | `.sort(compareFn)` | Sort |
| `.distinct()` | `[...new Set(arr)]` | Bỏ trùng |
| `.limit(n)` | `.slice(0, n)` | Lấy n đầu |
| `.skip(n)` | `.slice(n)` | Bỏ n đầu |
| `.anyMatch/.allMatch/.noneMatch` | `.some / .every / !.some` | Test predicate |
| `.count()` | `.length` (sau filter) | Đếm |
| **Lambda** `(x) -> x*2` | Arrow function `(x) => x*2` | Hàm anonymous |
| **Method reference** `String::toUpperCase` | (không direct, gần như `s => s.toUpperCase()`) | Tham chiếu method |
| **Functional Interface** | Function type | Interface có đúng 1 abstract method |
| **Lazy** | (Node array eager) | Chưa chạy đến khi gặp terminal op |
| **Terminal op** | Return value | Op kết thúc pipeline (forEach, collect, count, reduce) |
| **Intermediate op** | Chain trả array khác | Op trả Stream khác (filter, map, sorted) |
| **parallelStream** | Worker thread pool | Stream chạy song song trên thread pool |

---

## 1. Lambda — viết function gọn

### So với JS arrow function

**JavaScript:**
```javascript
const square = x => x * x;
list.forEach(x => console.log(x));
```

**Java:**
```java
Function<Integer, Integer> square = x -> x * x;
list.forEach(x -> System.out.println(x));
// hoặc method reference (gọn nhất):
list.forEach(System.out::println);
```

→ Cú pháp: JS dùng `=>`, Java dùng `->`. Lambda body 1 statement không cần `{}` ở cả 2 ngôn ngữ.

### Method reference — đặc sản Java

```java
list.forEach(System.out::println);   // tương đương x -> System.out.println(x)
list.stream().map(String::toUpperCase);  // tương đương s -> s.toUpperCase()
list.stream().map(User::getName);    // tương đương u -> u.getName()
```

→ Khi lambda chỉ gọi 1 method có sẵn, dùng `::` cho gọn. JS không có syntax này.

---

## 2. Functional Interface — "function type" của Java

JS có function type tự nhiên (`(x: number) => string` trong TS). Java không có — phải dùng **interface có đúng 1 abstract method**.

Java cung cấp sẵn trong `java.util.function`:

| Interface | Method | Tương đương TS |
|---|---|---|
| `Function<T, R>` | `R apply(T)` | `(t: T) => R` |
| `Predicate<T>` | `boolean test(T)` | `(t: T) => boolean` |
| `Consumer<T>` | `void accept(T)` | `(t: T) => void` |
| `Supplier<T>` | `T get()` | `() => T` |
| `BiFunction<T, U, R>` | `R apply(T, U)` | `(t: T, u: U) => R` |
| `UnaryOperator<T>` | `T apply(T)` | `(t: T) => T` |
| `Runnable` | `void run()` | `() => void` |

```java
Predicate<Integer> isEven = x -> x % 2 == 0;
isEven.test(4);  // true

Function<String, Integer> length = s -> s.length();
length.apply("hello");  // 5
```

---

## 3. Stream pipeline — y hệt JS chain nhưng có 1 điểm KHÁC

### JS — eager evaluation
```javascript
[1, 2, 3, 4, 5]
    .filter(x => x > 0)  // chạy ngay, tạo array trung gian
    .map(x => x * 2)     // chạy ngay
```

### Java — LAZY evaluation
```java
List.of(1, 2, 3, 4, 5).stream()
    .filter(x -> x > 0)  // CHƯA chạy, chỉ ghi nhớ
    .map(x -> x * 2)     // CHƯA chạy
    .collect(Collectors.toList());  // ← terminal op TRIGGER tất cả
```

**Lazy lợi gì?**
- Không tạo array trung gian → tiết kiệm memory.
- Tối ưu: filter + map fuse thành 1 pass.
- Short-circuit: `.findFirst()` dừng ngay khi gặp item đầu thỏa.

### Terminal vs Intermediate op

| Loại | Trả gì | Ví dụ |
|---|---|---|
| Intermediate (lazy) | Stream khác | `filter`, `map`, `flatMap`, `sorted`, `distinct`, `limit`, `skip` |
| Terminal (eager, trigger) | Non-stream | `collect`, `count`, `forEach`, `reduce`, `findFirst`, `anyMatch`, `toList` |

> Stream **chỉ dùng được 1 lần**. Sau terminal op, stream closed. Khác JS array — array có thể chain bao nhiêu lần.

---

## 4. Các operation chính — side-by-side

### Filter + Map + Collect

**JS:**
```javascript
const result = users
    .filter(u => u.age > 18)
    .map(u => u.name);
```

**Java:**
```java
List<String> result = users.stream()
    .filter(u -> u.age() > 18)
    .map(User::name)
    .toList();   // Java 16+, immutable list
// hoặc .collect(Collectors.toList()) — Java < 16
```

### flatMap (nested → flat)

**JS:**
```javascript
const allItems = orders.flatMap(o => o.items);
```

**Java:**
```java
List<Item> allItems = orders.stream()
    .flatMap(o -> o.items().stream())
    .toList();
```

### Reduce

**JS:**
```javascript
const sum = nums.reduce((a, b) => a + b, 0);
```

**Java:**
```java
int sum = nums.stream().reduce(0, Integer::sum);
// hoặc
int sum = nums.stream().mapToInt(Integer::intValue).sum();
```

### Group by — đẹp hơn JS

JS:
```javascript
const byDept = users.reduce((acc, u) => {
    (acc[u.dept] ??= []).push(u);
    return acc;
}, {});
```

Java:
```java
Map<String, List<User>> byDept = users.stream()
    .collect(Collectors.groupingBy(User::dept));
// gọn hơn nhiều!
```

### Partition by

```java
Map<Boolean, List<Integer>> partition = nums.stream()
    .collect(Collectors.partitioningBy(n -> n % 2 == 0));
// true → list even, false → list odd
```

### Sorted

**JS:**
```javascript
users.sort((a, b) => b.age - a.age);  // sort in-place
```

**Java:**
```java
List<User> sorted = users.stream()
    .sorted(Comparator.comparing(User::age).reversed())
    .toList();
// KHÔNG sort in-place — tạo list mới
```

---

## 5. Parallel Stream — đặc sản Java

Node single-thread → không có. Java multi-thread → có.

```java
list.parallelStream()
    .filter(...)
    .map(...)
    .count();
```

→ Stream tự chia thành chunk, chạy trên `ForkJoinPool.commonPool()` (default ~CPU cores).

**CẨN THẬN**:
- Chỉ nhanh hơn khi data **lớn** (> ~10k elements) + operation tốn **CPU**.
- KHÔNG dùng nếu có side-effect (thread race condition).
- KHÔNG dùng nếu cần thứ tự (parallel có thể đảo).
- Share `commonPool` với toàn JVM → nghẽn ở chỗ khác.

---

## 6. Stream vs List — bảng so sánh

| | List (Collection) | Stream |
|---|---|---|
| Storage | Có lưu data | Không, chỉ là pipeline |
| Reuse | Iter nhiều lần được | Chỉ dùng 1 lần |
| Lazy | Không | Có |
| Modify in-place | Có | Không (functional) |

---

## 7. Câu hỏi interview thường gặp

### Q1: Stream khác List/Iterator ở điểm gì?
> Stream lazy, không lưu data, single-use, functional. List eager, lưu data, iter nhiều lần được.

### Q2: `map` khác `flatMap` ra sao?
> `map`: 1→1, mỗi element trả 1 element. `flatMap`: 1→nhiều, mỗi element trả 1 stream, kết quả là tất cả flatten.

### Q3: Intermediate vs terminal op?
> Intermediate trả Stream (lazy, chưa chạy). Terminal trigger execute và trả non-stream.

### Q4: Khi nào dùng parallelStream?
> Data lớn (>10k), operation CPU-bound, không side-effect, không cần thứ tự.

### Q5: `Collectors.toList()` vs `Stream.toList()`?
> Java 16+: `Stream.toList()` ngắn gọn, trả immutable list. `Collectors.toList()` trả mutable ArrayList (kiểu cũ).

### Q6: `reduce(0, Integer::sum)` — số `0` là gì?
> Identity — giá trị khởi đầu, cũng là kết quả khi stream rỗng.

---

## 8. Bài tập

### 8.1 — Refactor for-loop sang Stream
File: `src/RefactorToStream.java` (đã có)

5 method imperative → refactor sang functional:
- Sum age of active people.
- Group by age.
- Max by score.
- Partition active/inactive.
- Top 3 by score.

### 8.2 — flatMap với data lồng
File: `src/FlatMapDemo.java` (mình sẽ tạo)

`List<Order>`, mỗi Order có `List<Item>`. Lấy distinct item names sorted alphabet.

### 8.3 — Word count (classic)
File: `src/WordCount.java` (mình sẽ tạo)

Đọc file text → đếm tần suất từ → `Map<String, Long>`. Dùng `Files.lines()` + `flatMap` + `groupingBy(... , counting())`.

### 8.4 — Parallel stream pitfall
File: `src/ParallelPitfall.java` (mình sẽ tạo)

Dùng `parallelStream` cộng vào ArrayList (không thread-safe) → quan sát size sai. Fix bằng `Collectors.toList()` hoặc `ConcurrentLinkedQueue`.

---

## 9. Self-check

- [ ] Tôi viết lambda + method reference không cần Google.
- [ ] Tôi giải thích được lazy evaluation.
- [ ] Tôi biết khi nào KHÔNG nên dùng parallelStream.
- [ ] Tôi refactor được 5 for-loop sang stream.
- [ ] Tôi map được mọi method JS array sang Java Stream.
