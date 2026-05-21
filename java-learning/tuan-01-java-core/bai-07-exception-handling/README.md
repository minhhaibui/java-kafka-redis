# Bài 7 — Exception Handling: Checked vs Unchecked, try-with-resources

> **Checked exception là khái niệm Node KHÔNG CÓ.** Đây là 1 trong những "surprise" lớn nhất khi switch sang Java. Bài này giải thích lý do tồn tại + best practice modern (chủ yếu prefer unchecked).

---

## 📖 Bảng tra cứu Java ↔ Node.js

| Java | Node.js tương đương | Nghĩa |
|---|---|---|
| `Throwable` | (mọi `throw` value) | Class cha của mọi thứ "throw được" |
| `Error` | (system error) | Lỗi JVM-level, đừng catch (OOM, StackOverflow) |
| `Exception` | `Error` của Node | Class cha của exception thường |
| `RuntimeException` | Mọi `Error` Node | **Unchecked** — không cần declare |
| `Checked Exception` | (Node không có) | Phải `throws` hoặc `try-catch` ở compile time |
| `throws` (declaration) | (không tương đương) | Method declare có thể throw checked |
| `throw new X` | `throw new X()` | Throw |
| `try { } catch (E e) { } finally { }` | giống y hệt | Try-catch-finally |
| `try-with-resources` | (gần) `using` của C# / context manager Python | Auto close resource |
| `AutoCloseable` | — | Interface để dùng trong try-with-resources |
| `e.printStackTrace()` | `console.error(e.stack)` | In stack trace |
| `e.getCause()` | `e.cause` (Node 16+) | Exception gây ra exception này |
| `@SneakyThrows` (Lombok) | (Node không cần) | Bypass checked exception |

> **Tóm tắt 1 dòng**: Java có 2 loại exception. **Unchecked** giống hệt Node — bạn không phải tuyên bố. **Checked** là Java-special — phải declare ở method signature, compiler ép catch.

---

## 1. Cây kế thừa exception

```
Throwable
├── Error               ← JVM-level, KHÔNG catch
│   ├── OutOfMemoryError
│   ├── StackOverflowError
│   └── ...
└── Exception
    ├── RuntimeException ← UNCHECKED (giống Node Error)
    │   ├── NullPointerException
    │   ├── IllegalArgumentException
    │   ├── IllegalStateException
    │   ├── ClassCastException
    │   └── ...
    └── Other            ← CHECKED (đặc sản Java)
        ├── IOException
        ├── SQLException
        ├── InterruptedException
        └── ...
```

---

## 2. Checked vs Unchecked — khác biệt cốt lõi

### Unchecked — giống Node, dễ chịu

```java
public void parse(String s) {
    Integer.parseInt(s);   // có thể throw NumberFormatException (unchecked)
}
// KHÔNG cần declare. Caller cũng KHÔNG cần catch.
```

### Checked — Java-special, gây bất ngờ cho Node dev

```java
public void readFile() throws IOException {   // ← PHẢI declare!
    Files.readString(Path.of("a.txt"));        // có thể throw IOException (checked)
}

// Caller PHẢI:
//   1. Catch:
//      try { readFile(); } catch (IOException e) { ... }
//   2. HOẶC re-throw:
//      public void caller() throws IOException { readFile(); }
```

**Nếu không declare hoặc catch → compile error**.

### So sánh bằng bảng

| | Checked | Unchecked |
|---|---|---|
| Phải declare / catch? | ✅ | ❌ |
| Đại diện | Lỗi recoverable từ environment | Bug từ programmer |
| Ví dụ | `IOException`, `SQLException` | `NPE`, `IllegalArgumentException` |
| Bắt buộc handle? | Compiler ép | Không |
| Tương đương Node | (không có) | Mọi `throw` của Node |

---

## 3. Tại sao có Checked exception — và tại sao modern Java prefer Unchecked

### Ý tưởng gốc của Java

Designer Java muốn force programmer **nghĩ về error**:
- Đọc file có thể fail → buộc handle.
- Query DB có thể fail → buộc handle.

### Vấn đề thực tế

1. **Stream API + Lambda không hợp tác với checked** → mọi nơi phải wrap:
   ```java
   list.stream().map(x -> readFile(x));  // ← COMPILE ERROR nếu readFile checked
   ```

2. **Boilerplate xuyên layer**:
   ```java
   void layer1() throws SQLException, IOException, ParseException, ... { ... }
   void layer2() throws SQLException, IOException, ... { layer1(); }
   void layer3() throws SQLException, IOException, ... { layer2(); }
   ```

3. **Encourage exception swallowing**:
   ```java
   try { ... } catch (Exception e) { /* TODO */ }  // dev lười nuốt
   ```

### Triết lý modern

- **Spring framework** biến tất cả checked `SQLException` thành unchecked `DataAccessException`.
- **Lombok** có `@SneakyThrows` bypass.
- **Hầu hết code modern dùng unchecked**.

**Quy tắc thực tế**:
- Custom exception → `extends RuntimeException` (unchecked) trừ khi có lý do mạnh dùng checked.
- Checked: chỉ khi caller thực sự có thể recover (vd file không tồn tại → hỏi user upload lại).

---

## 4. try-with-resources — auto close

Tương đương Python `with`, C# `using`. Tự gọi `.close()` khi exit block, KỂ CẢ khi throw.

### Cũ (Java 6) — verbose
```java
BufferedReader br = null;
try {
    br = new BufferedReader(new FileReader("a.txt"));
    // ...
} finally {
    if (br != null) br.close();  // có thể null pointer, phải check
}
```

### Mới (Java 7+) — gọn
```java
try (BufferedReader br = new BufferedReader(new FileReader("a.txt"))) {
    return br.readLine();
}
// br tự close khi exit block
```

### Multi-resource (close ngược thứ tự)
```java
try (var in = Files.newInputStream(p); var out = Files.newOutputStream(q)) {
    in.transferTo(out);
}
// out close trước, in close sau
```

Object cần implement `AutoCloseable` (interface có 1 method `close()`).

> Tương đương Node: Node prefer callback pattern hoặc Promise chain. Modern Node có "Explicit Resource Management" proposal `using` từ ES 2024, syntax tương tự.

---

## 5. Multi-catch

```java
try {
    parse();
} catch (IOException | SQLException e) {       // 1 catch cho 2 type
    log.error("io or sql", e);
}
```

Node có thể làm bằng `if (err instanceof ...)`.

---

## 6. Custom exception

```java
public class BookingConflictException extends RuntimeException {
    private final long roomId;

    public BookingConflictException(long roomId) {
        super("Room " + roomId + " already booked");
        this.roomId = roomId;
    }

    public long roomId() { return roomId; }
}

// Sử dụng:
throw new BookingConflictException(123);
```

**Tip**: extend `RuntimeException` (unchecked) trừ khi có lý do dùng checked.

---

## 7. Exception trong Lambda — gotcha quan trọng

```java
list.stream().map(x -> readFile(x));   // ❌ COMPILE ERROR nếu readFile throws IOException
```

Vì `Function.apply` không declare throws.

### 3 cách fix

#### A. Wrap thành RuntimeException
```java
list.stream().map(x -> {
    try { return readFile(x); }
    catch (IOException e) { throw new UncheckedIOException(e); }
});
```

#### B. Lombok `@SneakyThrows`
```java
list.stream().map(x -> readFileSneaky(x));

@SneakyThrows
String readFileSneaky(String x) { return readFile(x); }
```

#### C. Tự viết FunctionalInterface có throws
```java
@FunctionalInterface
interface ThrowingFunction<T, R, E extends Exception> {
    R apply(T t) throws E;
}
```

---

## 8. Anti-patterns

```java
// ❌ Nuốt exception
try { ... } catch (Exception e) { }

// ❌ Catch rồi throw lại không thêm gì
try { ... } catch (Exception e) { throw e; }

// ❌ Mất stack trace
try { ... } catch (Exception e) { throw new RuntimeException(); }

// ✅ Wrap, chain cause
try { ... } catch (Exception e) {
    throw new RuntimeException("when processing X", e);
}
```

---

## 9. Câu hỏi interview thường gặp

### Q1: Checked vs Unchecked khác nhau ở đâu?
> Checked: compiler ép catch hoặc declare ở signature. Unchecked: như Node, không ép. Java có cả hai; modern code prefer unchecked vì checked không hợp tác với Lambda + tạo boilerplate xuyên layer.

### Q2: `Error` là gì? Có nên catch không?
> JVM-level lỗi nghiêm trọng (OOM, StackOverflow). KHÔNG nên catch vì app thường không recover được.

### Q3: try-with-resources hoạt động ra sao?
> Compiler sinh `finally` block tự gọi `close()`. Object cần implement `AutoCloseable`. Multi-resource close ngược thứ tự declare.

### Q4: `throws` và `throw` khác nhau?
> `throws` trong method signature — declare có thể throw checked. `throw` trong code — actual fire exception.

### Q5: Tại sao Spring rebrand SQLException thành unchecked?
> Để dev không phải `throws SQLException` xuyên controller-service-repo. Dễ test, dễ refactor, hợp tác với Lambda.

### Q6: `finally` có chạy nếu return trong try?
> Có. Và nếu finally cũng return → override return của try (anti-pattern, đừng làm).

---

## 10. Bài tập

### 10.1 — Custom exception cho domain
File: `src/CustomException.java` (mình sẽ tạo)

1. `BookingConflictException extends RuntimeException` với `roomId`.
2. `InsufficientFundsException` với `balance`, `required`.
3. Throw + catch + log có context.

### 10.2 — try-with-resources
File: `src/TryWithResources.java` (mình sẽ tạo)

1. Mở file, đọc tất cả dòng, count.
2. Implement `AutoCloseable` custom (`MockConnection`), test close order khi multi-resource.

### 10.3 — Exception trong Lambda
File: `src/CheckedInLambda.java` (mình sẽ tạo)

1. `Files.readAllLines(path)` throws `IOException`.
2. Dùng trong `stream().map(...)` → quan sát compile error.
3. Fix 3 cách: wrap, `@SneakyThrows`, `ThrowingFunction` interface.

---

## 11. Self-check

- [ ] Tôi giải thích được khi nào throw checked vs unchecked.
- [ ] Tôi biết tại sao Spring biến SQLException thành unchecked.
- [ ] Tôi viết được custom exception kèm context.
- [ ] Tôi biết cách dùng checked exception trong Stream.

---

## 🎉 Hết tuần 1

Trước khi sang tuần 2, viết `tuan-01-java-core/WEEKLY_NOTES.md`:
- 10 điều ngạc nhiên nhất khi học Java từ Node.
- 3 điểm dễ quên nhất → ghi để ôn lại.
- 5 câu interview tự trả lời được sau tuần này.
