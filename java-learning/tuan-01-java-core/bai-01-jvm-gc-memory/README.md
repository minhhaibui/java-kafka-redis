# Bài 1 — JVM, GC, Heap/Stack (giải thích từ A đến Z cho Node.js dev)

> **Tại sao bài này quan trọng?** Interviewer rất hay hỏi: "OutOfMemoryError là gì, debug như nào?", "GC hoạt động ra sao?", "Heap khác Stack ở điểm gì?". Là Node.js dev, bạn quen V8 chạy ngầm và GC tự lo — Java cũng có GC tự lo nhưng **interviewer sẽ đào sâu**.

---

## 📖 Bảng tra cứu thuật ngữ nhanh (đọc trước, không cần thuộc ngay)

| Viết tắt / Thuật ngữ | Đầy đủ | Nghĩa nôm na |
|---|---|---|
| **JVM** | Java Virtual Machine | Máy ảo chạy Java — tương đương V8 chạy JS |
| **JDK** | Java Development Kit | Bộ công cụ dev (compiler + JVM + tools) — như `node + npm` gộp |
| **JRE** | Java Runtime Environment | Chỉ runtime để chạy, không có compiler |
| **Bytecode** | — | File `.class` đã compile, JVM đọc cái này | 
| **`javac`** | Java Compiler | Compiler dịch `.java` → `.class` |
| **Heap** | — | Vùng nhớ chứa object — V8 cũng gọi là heap |
| **Stack** | — | Vùng nhớ chứa biến local, mỗi thread 1 cái |
| **GC** | Garbage Collector | Dọn rác — V8 cũng có |
| **OOM** | OutOfMemoryError | Hết heap, app crash |
| **STW** | Stop-The-World | Tạm dừng cả app để GC làm việc |
| **Young Gen** | Young Generation | Vùng heap chứa object MỚI |
| **Old Gen** | Old Generation (Tenured) | Vùng heap chứa object SỐNG LÂU |
| **Minor GC** | — | GC chỉ trên Young Gen (nhanh) |
| **Major GC / Full GC** | — | GC trên Old Gen (chậm) |
| **Eden** | — | Vùng con của Young Gen, nơi object ra đời |
| **Survivor (S0, S1)** | — | 2 vùng tạm trú trước khi promote sang Old Gen |
| **Metaspace** | — | Vùng chứa metadata class (Java 8+, thay Permgen cũ) |
| **G1, ZGC, Parallel, Serial** | — | Tên các thuật toán GC khác nhau |
| **`-Xmx`, `-Xms`, `-Xss`** | — | Tham số JVM (giải thích bên dưới) |
| **JNI** | Java Native Interface | Gọi code C/C++ từ Java |
| **`.hprof`** | Heap Profile | File dump heap để debug OOM |

---

## 1. JVM là gì — so với V8

### Node.js (bạn đã biết)

```
file.js  ──V8──▶  máy thực thi (V8 vừa parse vừa JIT compile vừa chạy)
```

### Java

```
file.java  ──javac──▶  file.class (bytecode)  ──JVM──▶  máy thực thi
```

Khác Node ở chỗ:
- Java có **bước compile trước** (`javac`) → ra `.class` (gọi là **bytecode**).
- JVM đọc bytecode và chạy. Bytecode là "ngôn ngữ trung gian" — không phải mã máy thật, không phải Java code nữa.
- Cùng 1 file `.class` chạy được trên Mac, Linux, Windows (vì JVM của mỗi OS riêng biệt) → khẩu hiệu **"write once, run anywhere"**.

> **JIT** (Just-In-Time): JVM "lười" compile bytecode → mã máy thật khi chạy đến chỗ "hot" (chạy nhiều lần). Cũng giống V8 JIT JS.

**Tóm tắt khác biệt**:
| | Node.js | Java |
|---|---|---|
| Source code | `.js` | `.java` |
| Bước compile trước | Không (V8 parse trực tiếp) | Có (`javac`) |
| File trung gian | Không | `.class` (bytecode) |
| Runtime | V8 | JVM |
| Đa nền tảng | Cần Node của OS đó | JVM của OS đó (nhưng `.class` giống nhau) |

---

## 2. Memory layout của JVM — vùng nhớ JVM chia ra như nào

Khi bạn chạy `java MyApp`, JVM xin OS 1 cục RAM lớn rồi chia thành nhiều vùng:

```
┌─────────────────────────────────────────┐
│  Metaspace                              │ ← class metadata (info về class, method)
│  (share giữa các thread)                │
├─────────────────────────────────────────┤
│  Heap                                   │ ← OBJECTS sống ở đây — GC dọn vùng này
│  ┌─ Young Generation ─┐                 │
│  │  ├ Eden            │ ← object mới sinh ra ở đây
│  │  ├ Survivor 0      │ ← tạm trú
│  │  └ Survivor 1      │ ← tạm trú
│  └────────────────────┘                 │
│  └─ Old Generation ─────                │ ← object đã sống lâu
├─────────────────────────────────────────┤
│  Stack (mỗi thread 1 stack)             │ ← local variables, method calls
├─────────────────────────────────────────┤
│  PC Register (mỗi thread 1 cái)         │ ← con trỏ "đang chạy lệnh nào"
├─────────────────────────────────────────┤
│  Native Method Stack                    │ ← cho gọi code C/C++ qua JNI
└─────────────────────────────────────────┘
```

### Heap là gì?
Cục bộ nhớ chính nơi mọi `new SomeObject()` được cấp phát. Tất cả thread share chung heap. V8 cũng có concept này — `node --max-old-space-size=4096` chính là chỉnh heap V8.

### Stack là gì?
Mỗi khi gọi 1 method, JVM push 1 "frame" lên stack chứa:
- Local variable (biến trong method).
- Tham số method.
- Địa chỉ return.

Khi method `return`, frame bị pop ra → biến local biến mất. **KHÔNG có GC ở stack** vì auto cleanup khi pop.

**Quan trọng**: mỗi thread có stack **riêng**. App có 100 thread → 100 stack độc lập. Node.js single-thread nên chỉ có 1 stack.

### Metaspace là gì?
Lưu metadata về class: tên class, list method, list field, bytecode method... **Không phải nơi lưu object**. Mỗi class load lên JVM chiếm chỗ ở đây.

> Trước Java 8 vùng này gọi là **PermGen** (Permanent Generation). Java 8 đổi tên thành Metaspace và auto-grow.

### PC Register (Program Counter Register)
Mỗi thread có 1 con trỏ ghi nhớ "đang chạy lệnh bytecode nào". Khi context switch, JVM dùng cái này để resume đúng chỗ.

### Native Method Stack
Khi Java gọi xuống code C/C++ qua **JNI** (Java Native Interface), stack riêng để chạy code native.

---

## 3. Heap vs Stack — câu hỏi cổ điển

```java
public void example() {
    int x = 10;                       // ← x ở STACK (primitive)
    String s = "hello";               // ← chuỗi "hello" ở Heap; tham chiếu s ở STACK
    User u = new User("Alice");       // ← object User ở Heap; tham chiếu u ở STACK
}
```

Hình dung:
```
STACK (frame của method example):
  x = 10
  s = ─────────┐
  u = ─────┐   │
           │   │
HEAP:      ▼   ▼
        User("Alice")   "hello"
```

| | Heap | Stack |
|---|---|---|
| **Chứa gì** | Object, array | Biến primitive (int, double…), reference (con trỏ) |
| **Share giữa thread?** | Có | Không, mỗi thread 1 stack |
| **GC dọn?** | Có | Không — auto pop khi method return |
| **Lỗi khi đầy** | `OutOfMemoryError` (OOM) | `StackOverflowError` |
| **Tốc độ truy cập** | Chậm hơn (cần qua reference) | Nhanh hơn (CPU cache friendly) |
| **Tham số JVM** | `-Xms` (min), `-Xmx` (max) | `-Xss` (per thread) |

> **Reference** trong Java giống "địa chỉ" trỏ tới object trên heap, tương đương với việc 1 biến JS giữ 1 object — bạn gán biến cho biến khác là copy reference (không copy object).

---

## 4. Garbage Collection — JVM dọn rác thế nào

> **Tại sao có 2 generation?** Hầu hết object ra đời rồi chết rất nhanh (vd: string trong vòng lặp). Chia thành Young + Old để GC dọn nhanh chỉ phần Young, ít đụng Old. Đây gọi là **generational hypothesis**.

### Vòng đời 1 object

```
1. new MyObject()
       ↓
   ┌─────────────────────────┐
   │  Eden                   │ ← sinh ra ở đây
   └─────────────────────────┘
       ↓ (Eden đầy → Minor GC)
   ┌─────────────────────────┐
   │  Survivor 0 hoặc 1      │ ← sống sót → di cư
   └─────────────────────────┘
       ↓ (sống qua nhiều Minor GC, vd 15 lần)
   ┌─────────────────────────┐
   │  Old Generation         │ ← "promoted" — tay già làng
   └─────────────────────────┘
       ↓ (Old Gen đầy → Major GC / Full GC)
   garbage collected
```

### Tại sao có 2 Survivor (S0 và S1)?

Đây là câu interview hay hỏi. Lý do: dùng **copy collection**.

- Lúc đầu: object ở Eden + S0. S1 trống.
- Minor GC chạy → tất cả object **còn sống** copy sang S1.
- Eden + S0 giờ trống hoàn toàn → reset.
- Lần sau ngược lại: copy từ S1 → S0.

→ Vùng đích **luôn trống** trước khi copy → không bị **fragmentation** (chia mảnh).

### Các loại GC trong Java

Java có nhiều thuật toán GC khác nhau, mỗi cái đánh đổi giữa **throughput** (tổng hiệu suất) vs **latency** (thời gian pause).

| Tên GC | Java version | Đặc điểm 1 dòng |
|---|---|---|
| **Serial GC** | Từ rất sớm | Chỉ 1 thread chạy GC. Dùng cho app nhỏ, < 100MB heap. |
| **Parallel GC** | Default trước Java 9 | Nhiều thread GC song song. Throughput cao nhưng pause lâu. |
| **CMS** (Concurrent Mark Sweep) | Deprecated | Pause ngắn, nhưng đã bỏ ở Java 14. |
| **G1** (Garbage First) | Default từ Java 9 | Chia heap thành ~2MB regions, GC theo region. Predictable pause. |
| **ZGC** (Z Garbage Collector) | Java 11+ | Pause < 10ms ngay cả khi heap nhiều TB. |
| **Shenandoah** | Java 12+ | Tương tự ZGC, do RedHat. |

> 99% production app modern dùng **G1** hoặc **ZGC**. Bạn chỉ cần nhớ tên + 1 đặc điểm.

### STW (Stop-The-World) là gì?

Khi GC chạy, JVM phải **dừng tất cả app thread** để duyệt graph object an toàn. Vài ms với G1, có thể vài giây với Parallel GC trên heap lớn.

→ Hậu quả: app "đơ" mất X ms. API response trễ. **Latency-sensitive app phải tune GC**.

**ZGC/Shenandoah** giảm STW xuống gần như 0 — đổi lại throughput hơi giảm.

So sánh với Node.js: V8 cũng có STW (vài ms cho minor GC, vài chục ms cho major). Khái niệm giống nhau.

---

## 5. Hai lỗi kinh điển

### 5.1. `OutOfMemoryError` (OOM) — Heap đầy

```java
List<byte[]> list = new ArrayList<>();
while (true) list.add(new byte[1024 * 1024]);  // mỗi vòng add 1MB
```

→ Đến lúc heap không còn chỗ để cấp phát. JVM throw `OutOfMemoryError: Java heap space`. App crash.

Tương đương Node.js: `FATAL ERROR: ... heap out of memory`.

**3 loại OOM phổ biến**:
- `Java heap space` — heap đầy (case phổ biến nhất).
- `Metaspace` — load quá nhiều class (memory leak class).
- `GC overhead limit exceeded` — GC chạy > 98% time nhưng giải phóng < 2% → cho thua.

### 5.2. `StackOverflowError` — Stack đầy

```java
void recurse() { recurse(); }   // gọi đệ quy không base case
```

Mỗi lần gọi method push 1 frame lên stack. Đệ quy vô hạn → stack overflow.

Mặc định stack 1 thread khoảng 512KB-1MB → bug đệ quy crash sau vài nghìn lần gọi.

---

## 6. Tham số JVM hay dùng — giải thích từng cái

```bash
java -Xms512m -Xmx2g -XX:+UseG1GC -XX:MaxGCPauseMillis=200 \
     -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=./dump.hprof \
     MyApp
```

| Flag | Đầy đủ | Nghĩa |
|---|---|---|
| `-Xms512m` | Heap **min**imum **s**ize | Heap khởi đầu 512 MB. JVM xin OS lúc start. |
| `-Xmx2g` | Heap **m**a**x**imum | Heap tối đa 2 GB. Vượt → OOM. |
| `-Xss1m` | **S**tack **s**ize per thread | Stack mỗi thread 1MB. |
| `-XX:+UseG1GC` | — | Dùng G1 GC. `+` = enable. |
| `-XX:MaxGCPauseMillis=200` | — | Mục tiêu pause max 200ms (G1 cố gắng). |
| `-XX:+HeapDumpOnOutOfMemoryError` | — | Khi OOM, dump heap ra file để debug. |
| `-XX:HeapDumpPath=./dump.hprof` | — | File dump tên gì, ở đâu. |
| `-Xlog:gc*` | — | In log GC ra console (Java 9+). |

> `-XX:` prefix là "extended options" — không bảo đảm cross-version stable nhưng vẫn dùng rất phổ biến.

> `+` enable, `-` disable: `-XX:+UseG1GC` vs `-XX:-UseG1GC`.

### Tương đương Node.js

| Java | Node.js |
|---|---|
| `-Xmx2g` | `--max-old-space-size=2048` |
| `-Xms512m` | (không direct equivalent) |
| `-XX:+HeapDumpOnOutOfMemoryError` | `--heap-prof` hoặc gọi `v8.writeHeapSnapshot()` |

---

## 7. Debug OOM — workflow thực tế

```
1. App crash với OutOfMemoryError → tạo file dump.hprof (vài MB tới GB).
2. Mở dump bằng tool:
   - VisualVM (free, có sẵn trong JDK)
   - Eclipse MAT (Memory Analyzer Tool) — recommend, mạnh hơn
3. Trong tool, mở "Leak Suspects" report:
   - Tool list các candidate "ai đang giữ nhiều memory nhất".
4. Drill down: object nào, thuộc class nào, ai retain (giữ reference) nó.
5. Sửa code: thường là static collection bị append vô hạn, hoặc cache không bound.
```

`.hprof` viết tắt **HEAP PROFile**.

---

## 8. Object Java size — câu trivia nhưng hay hỏi

```java
new Integer(42);
```

Object trên heap có:
- **Header** ~12-16 bytes:
  - Mark word (lock state, hash code, GC info): 8 bytes.
  - Class pointer (trỏ tới class metadata): 4-8 bytes.
- **Field** thực: 4 bytes cho `int value`.
- **Padding** để align 8 bytes.

→ Tổng ~16 bytes cho 1 Integer wrap 1 số.

→ Bài học: dùng `int[]` (primitive array) tiết kiệm memory hơn `Integer[]` rất nhiều.

---

## 9. Câu hỏi interview thường gặp + cách trả lời

### Q1: Heap khác Stack ở điểm gì?

> Heap chứa object, share giữa thread, GC dọn. Stack chứa biến primitive + reference của method, mỗi thread 1 stack, auto cleanup khi method return. Heap đầy → OOM, stack đầy → StackOverflowError.

### Q2: OutOfMemoryError xảy ra khi nào? Debug ra sao?

> Khi heap không còn chỗ cấp phát. Debug: chạy với `-XX:+HeapDumpOnOutOfMemoryError`, JVM dump heap thành file `.hprof` khi crash. Mở file đó bằng Eclipse MAT, xem "Leak Suspects" report để tìm object retain nhiều memory nhất, drill down xem ai giữ reference. Thường là static collection hoặc cache không bound.

### Q3: G1 GC khác Parallel GC như thế nào?

> Parallel GC dọn cả heap một lượt, đa thread → throughput cao nhưng pause lâu (vài trăm ms với heap GB). G1 chia heap thành nhiều region nhỏ ~2MB, GC ưu tiên region nhiều rác nhất (Garbage First), mỗi GC cycle chỉ dọn 1 phần → pause predictable, thường dưới 200ms. G1 mặc định từ Java 9.

### Q4: Stop-the-world là gì?

> JVM tạm dừng tất cả application thread để GC chạy an toàn (vì GC cần graph object ổn định, không bị thay đổi giữa chừng). Pause này tính từ vài ms (ZGC) đến vài giây (Parallel GC, heap lớn). Latency-sensitive app phải chọn GC pause ngắn như G1 hoặc ZGC.

### Q5: Tại sao Young Gen có 2 Survivor?

> Để dùng thuật toán copy collection: object còn sống được copy từ Eden + Survivor "from" sang Survivor "to", sau đó vùng "from" + Eden trống hoàn toàn → reset không fragmentation. Nếu chỉ 1 Survivor không làm được pattern này.

### Q6: Object Java chiếm bao nhiêu byte?

> Mỗi object có header ~12-16 bytes (mark word + class pointer), field thực, padding align 8 bytes. Một Integer wrap 1 int chiếm ~16 bytes — đắt hơn 4x so với primitive `int`. Đó là lý do code performance-critical nên dùng primitive array `int[]` thay `Integer[]`.

---

## 10. Bài tập (làm theo thứ tự)

### 10.1 — Trigger OutOfMemoryError có chủ đích
File: `src/OomDemo.java` (đã có sẵn)

1. Compile: `javac src/OomDemo.java`
2. Chạy với heap nhỏ + bật heap dump:
   ```bash
   java -Xmx64m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=./dump.hprof OomDemo
   ```
3. Quan sát: in ra "Allocated 1 MB", "Allocated 2 MB"... đến khoảng 50-60 → crash với `OutOfMemoryError`.
4. Sau crash, file `dump.hprof` xuất hiện.
5. Mở `jvisualvm` (gõ trong terminal, có sẵn trong JDK), File → Load → chọn `dump.hprof`.
6. Tab "Classes" → sort theo Bytes → tìm class chiếm nhiều memory nhất.
7. **Viết note** vào `OOM_NOTES.md`: leak ở class nào, ai retain (trong demo này là `ArrayList<byte[]>`).

### 10.2 — So sánh tốc độ các GC
File: `src/GcCompare.java`

```bash
javac src/GcCompare.java

# Chạy lần lượt với 4 GC, ghi lại số "Total time" và pause log:
java -Xlog:gc -XX:+UseSerialGC   GcCompare
java -Xlog:gc -XX:+UseParallelGC GcCompare
java -Xlog:gc -XX:+UseG1GC       GcCompare
java -Xlog:gc -XX:+UseZGC        GcCompare   # cần Java 15+
```

Lập bảng vào `GC_COMPARE.md`:

| GC | Total time | Số lần GC | Tổng pause time |
|---|---|---|---|
| Serial | ? | ? | ? |
| Parallel | ? | ? | ? |
| G1 | ? | ? | ? |
| ZGC | ? | ? | ? |

→ Tự nhận xét: GC nào throughput cao nhất, GC nào pause ngắn nhất.

### 10.3 — Trigger StackOverflowError
File: `src/StackOverflowDemo.java`

```bash
javac src/StackOverflowDemo.java
java StackOverflowDemo
# In ra: "StackOverflow at depth: 17234" (số depth tùy máy)

# Tăng stack size lên 2MB:
java -Xss2m StackOverflowDemo
# Depth tăng lên gấp X lần?
```

→ Viết note depth tăng tỷ lệ với stack size như nào.

---

## 11. Self-check (đánh dấu xong)

- [ ] Tôi giải thích được JVM khác V8 thế nào (có bytecode trung gian).
- [ ] Tôi vẽ được sơ đồ memory JVM ra giấy không nhìn note (Metaspace + Heap + Stack + PC + Native).
- [ ] Tôi biết Eden, Survivor, Old Gen là gì và object di chuyển ra sao.
- [ ] Tôi giải thích được tại sao Young Gen có 2 Survivor.
- [ ] Tôi đã tự trigger OOM và mở heap dump xem.
- [ ] Tôi biết khác biệt G1 vs Parallel trong 2 câu.
- [ ] Tôi biết Stop-The-World nghĩa là gì.
- [ ] Tôi biết tham số `-Xms`, `-Xmx`, `-Xss`, `-XX:+UseG1GC`.
- [ ] Tôi biết file `.hprof` là gì và mở bằng tool nào.

---

## 12. Đọc thêm khi rảnh

- Oracle GC tuning guide — https://docs.oracle.com/en/java/javase/21/gctuning/
- Baeldung "JVM Memory Model" — search Google
- Bài hay: Aleksey Shipilev's blog about Java GC (advanced)
- VisualVM tutorial — https://visualvm.github.io
