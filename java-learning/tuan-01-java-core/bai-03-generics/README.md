# Bài 3 — Generics, Wildcard, PECS

> Tin tốt: **nếu bạn dùng TypeScript thì hiểu cái này 80% rồi**. Java Generics rất giống TS Generics — `<T>`, `extends`, bounded type. Khác biệt chính: **type erasure** (xóa type lúc runtime).

---

## 📖 Bảng tra cứu Java ↔ TypeScript/Node

| Java | TypeScript tương đương | Nghĩa nôm na |
|---|---|---|
| `List<String>` | `Array<string>` hoặc `string[]` | List chỉ chứa String |
| `Map<K, V>` | `Map<K, V>` hoặc `Record<K, V>` | Map có 2 type parameter |
| `Box<T>` | `class Box<T>` | Generic class |
| `<T extends Number>` | `<T extends Number>` | Bounded type — T phải là Number hoặc subclass |
| `<? extends T>` | (gần như) `readonly T[]` | Wildcard: producer, chỉ ĐỌC |
| `<? super T>` | (không có direct) | Wildcard: consumer, chỉ GHI |
| `<?>` | `unknown[]` (tạm) | Wildcard không bound, không biết type cụ thể |
| **Type erasure** | (TypeScript cũng có) | Compile xong xóa type info, runtime không biết |
| **PECS** | — | Producer Extends, Consumer Super (quy tắc nhớ wildcard) |
| **Raw type** | `any[]` | List không có generic, type unsafe |
| **Covariance** | TS: `string[] extends object[]` | Subtype relationship của container |

> **Type erasure** Java và TS giống nhau: compile xong là tan biến — runtime không phân biệt `List<String>` vs `List<Integer>`, JS không phân biệt `string[]` vs `number[]`.

---

## 1. Vì sao có Generics

### Trước Java 5 (raw type)
```java
List list = new ArrayList();    // ← không nói chứa gì
list.add("hello");
String s = (String) list.get(0); // ← phải CAST, runtime mới biết lỗi
list.add(42);                    // ← OK, không ai chặn
```

→ Y hệt JS không có TypeScript: bạn add bất cứ thứ gì, type bug detect ở runtime.

### Sau Java 5 (generics)
```java
List<String> list = new ArrayList<>();
list.add("hello");
String s = list.get(0);   // ← không cần cast
list.add(42);             // ← COMPILE ERROR!
```

→ Y hệt TypeScript: type check tại compile time, lỗi xuất hiện ngay khi build.

---

## 2. Generic class & method

### Generic class

**Java:**
```java
public class Box<T> {
    private T value;
    public T get() { return value; }
    public void set(T value) { this.value = value; }
}

Box<String> b1 = new Box<>();
Box<Integer> b2 = new Box<>();
```

**TypeScript:**
```typescript
class Box<T> {
    private value: T;
    get(): T { return this.value; }
    set(value: T) { this.value = value; }
}

const b1 = new Box<string>();
const b2 = new Box<number>();
```

→ Cú pháp gần như identical.

### Generic method

**Java:**
```java
public static <T> List<T> repeat(T item, int n) {
    List<T> list = new ArrayList<>();
    for (int i = 0; i < n; i++) list.add(item);
    return list;
}

repeat("hi", 3);  // ← List<String>
```

**TypeScript:**
```typescript
function repeat<T>(item: T, n: number): T[] {
    const list: T[] = [];
    for (let i = 0; i < n; i++) list.push(item);
    return list;
}
```

---

## 3. Bounded type — `extends`

**Java:**
```java
public static <T extends Number> double sum(List<T> list) {
    double s = 0;
    for (T t : list) s += t.doubleValue();
    return s;
}

sum(List.of(1, 2, 3));       // OK, Integer extends Number
sum(List.of(1.0, 2.0));      // OK, Double extends Number
// sum(List.of("a", "b"));   // COMPILE ERROR
```

**TypeScript:**
```typescript
function sum<T extends number>(list: T[]): number {
    return list.reduce((a, b) => a + b, 0);
}
```

→ Cú pháp 1:1.

---

## 4. Wildcard `<?>`, `<? extends T>`, `<? super T>` — phần khó nhất

Đây là phần Java khác TypeScript NHIỀU. TypeScript không có concept `super`. Học PECS bằng cách suy luận.

### Quy tắc nhớ: PECS

> **P**roducer **E**xtends, **C**onsumer **S**uper

- `<? extends T>` — list này **SẢN XUẤT** ra T (producer). Bạn chỉ ĐỌC T ra, KHÔNG ADD vào.
- `<? super T>` — list này **TIÊU THỤ** T (consumer). Bạn chỉ ADD T vào, đọc ra thành `Object`.

### Ví dụ — `? extends T` (producer, read-only)

```java
public static double sum(List<? extends Number> list) {
    double s = 0;
    for (Number n : list) s += n.doubleValue();  // ✅ ĐỌC ra OK
    // list.add(1);   // ❌ COMPILE ERROR
    return s;
}

sum(new ArrayList<Integer>());  // ✅ Integer extends Number
sum(new ArrayList<Double>());   // ✅ Double extends Number
sum(new ArrayList<Number>());   // ✅
```

**Tại sao không add được?** Compiler không biết list là `List<Integer>` hay `List<Double>`. Nếu cho add `1` (Integer) vào list thật ra là `List<Double>` → bug.

### Ví dụ — `? super T` (consumer, write-only)

```java
public static void fillIntegers(List<? super Integer> list) {
    list.add(1);              // ✅ list chắc chắn chứa được Integer
    list.add(2);
    // Integer x = list.get(0);  // ❌ chỉ get ra Object
    Object x = list.get(0);      // ✅
}

fillIntegers(new ArrayList<Integer>());  // ✅
fillIntegers(new ArrayList<Number>());   // ✅ Number super Integer
fillIntegers(new ArrayList<Object>());   // ✅ Object super Integer
```

**Tại sao chỉ get ra Object?** List là `List<Integer | Number | Object>` — compiler không biết chính xác → chỉ guarantee là `Object`.

### Use case thực tế

`Collections.copy(dst, src)`:
```java
public static <T> void copy(List<? super T> dst, List<? extends T> src) {
    for (int i = 0; i < src.size(); i++)
        dst.set(i, src.get(i));
}

// dst là Consumer của T  → super
// src là Producer của T  → extends

List<Number> dst = new ArrayList<>();
List<Integer> src = ...;
copy(dst, src);  // ✅
```

---

## 5. Type Erasure — gotcha quan trọng nhất

Java generics chỉ tồn tại ở **compile time**. Runtime, JVM nhìn `List<String>` và `List<Integer>` là **giống nhau** (đều là `List`).

```java
List<String> a = new ArrayList<>();
List<Integer> b = new ArrayList<>();
System.out.println(a.getClass() == b.getClass());  // true!
```

### Hệ quả

#### 1. Không thể tạo array generic

```java
T[] arr = new T[10];  // COMPILE ERROR
// Workaround:
T[] arr = (T[]) new Object[10];  // unchecked warning
```

#### 2. Không thể kiểm tra `instanceof` với generic

```java
if (obj instanceof List<String>) { ... }  // COMPILE ERROR
if (obj instanceof List) { ... }           // OK nhưng không biết generic
```

#### 3. Không thể overload theo generic param

```java
void f(List<String> l) { ... }
void f(List<Integer> l) { ... }  // COMPILE ERROR — runtime cả 2 đều là f(List)
```

#### 4. Method `.class` của Class luôn raw

```java
List<String>.class  // SYNTAX ERROR — chỉ List.class
```

### So với TypeScript

TS cũng type erasure (lúc compile sang JS xóa hết type). Cả 2 ngôn ngữ chia sẻ pain này.

---

## 6. Câu hỏi interview thường gặp

### Q1: Generics hoạt động compile time hay runtime?
> Compile time. Runtime bị erase — JVM không phân biệt `List<String>` vs `List<Integer>`.

### Q2: PECS là gì? Giải thích kèm ví dụ.
> Producer Extends, Consumer Super. `<? extends T>` cho phép ĐỌC T (vd `sum` đọc Number); `<? super T>` cho phép GHI T (vd `fill` write Integer). Cho phép hàm linh hoạt nhận nhiều subtype.

### Q3: `List<? extends Number>` khác `List<Number>` ở điểm gì?
> `List<Number>`: cụ thể, ADD Number được. `List<? extends Number>`: là 1 subtype không xác định của Number — không ADD được vì compiler không biết chính xác type.

### Q4: Tại sao không tạo được `new T[]`?
> Vì erasure — runtime không biết T là gì để cấp phát array đúng type.

### Q5: `List<Object>` có nhận `List<String>` không?
> KHÔNG. Java generics **không covariant**. Khác với array — `Object[]` nhận `String[]` được (nhưng đó là design lỗi của Java, dễ runtime exception).

---

## 7. Bài tập

### 7.1 — Implement `Pair<K, V>` và `Stack<T>`
File: `src/Pair.java`, `src/Stack.java` (mình sẽ tạo)

1. `Pair<K, V>` với `getKey/getValue` immutable.
2. `Stack<T>` với `push/pop/peek`, giới hạn capacity, throw exception khi đầy/rỗng.

### 7.2 — Apply PECS với `copy` method
File: `src/PecsDemo.java` (đã có)

1. Implement `copy(List<? extends T> src, List<? super T> dst)`.
2. Test với `List<Integer>` → `List<Number>` và `List<Integer>` → `List<Object>`.

### 7.3 — Type erasure trap
File: `src/ErasureDemo.java` (mình sẽ tạo)

1. Viết 2 method overload `print(List<String>)` và `print(List<Integer>)` → quan sát compile error.
2. Đổi tên cho khác → OK.
3. Trong file viết comment giải thích.

---

## 8. Self-check

- [ ] Tôi giải thích được PECS không cần nhìn note.
- [ ] Tôi biết tại sao `new T[]` không hoạt động.
- [ ] Tôi viết được generic method bounded type.
- [ ] Tôi phân biệt được `List<?>` vs `List<Object>` vs `List<? extends Object>`.
- [ ] Tôi giải thích được type erasure ảnh hưởng gì.
