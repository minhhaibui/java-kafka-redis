# Bài 2 — Collections: HashMap, ConcurrentHashMap, TreeMap, LinkedHashMap

> Bạn quen Node với `Object {}`, `Array []`, `Map`, `Set` — Java có **rất nhiều** collection khác nhau với trade-off khác nhau. Bài này map từng cái sang Node tương đương để dễ hiểu.

---

## 📖 Bảng tra cứu Java ↔ Node.js

| Java | Node.js tương đương | Nghĩa nôm na |
|---|---|---|
| `List<T>` | `Array<T>` (TS) hoặc `[]` | List có thứ tự, index 0..N |
| `ArrayList` | `[]` (array built-in) | Array động backed by array |
| `LinkedList` | (không có sẵn) | Doubly linked list |
| `Set<T>` | `Set` (ES6) | Tập hợp không trùng |
| `HashSet` | `new Set()` | Tập hợp dựa trên hash |
| `Map<K,V>` | `Map` (ES6) | Key-value store |
| `HashMap` | `new Map()` | Map dựa trên hash table |
| `LinkedHashMap` | `new Map()` của ES6 (giữ insert order) | Map giữ thứ tự insert |
| `TreeMap` | (không có sẵn) | Map sorted theo key |
| `ConcurrentHashMap` | (Node single-thread nên không cần) | HashMap thread-safe |
| `Hashtable` | — | Legacy, lock toàn map, đừng dùng |
| `Queue` | `[]` + shift/push | Hàng đợi FIFO |
| `Deque` | `[]` + shift/unshift/push/pop | Double-ended queue |
| `PriorityQueue` | (không có sẵn) | Heap-based priority queue |
| **Collision** | — | 2 key hash về cùng bucket |
| **Bucket** | — | Slot trong array nội bộ của HashMap |
| **Load factor** | — | Tỷ lệ "đầy" trước khi resize (default 0.75) |
| **Resize / Rehash** | — | Gấp đôi capacity, tính lại bucket mỗi key |
| **Treeify** | — | Bucket > 8 items → chuyển thành Red-Black Tree |
| **Red-Black Tree** | — | Cây tự cân bằng, O(log n) operations |
| **CAS** | Atomics (Web Worker) | Compare-And-Swap, instruction CPU atomic |

---

## 1. Cây kế thừa — bức tranh tổng

Trong Node, bạn chỉ có vài lựa chọn (`[]`, `{}`, `Map`, `Set`). Java có cả 1 cây phân loại:

```
Collection (interface — "thứ chứa được nhiều phần tử")
├── List (có thứ tự, có index)
│   ├── ArrayList         ← giống JS Array, backed by array động
│   ├── LinkedList        ← doubly linked list (Node không có sẵn)
│   └── Vector            ← thread-safe legacy, BỎ QUA
├── Set (không trùng)
│   ├── HashSet           ← giống new Set() của ES6
│   ├── LinkedHashSet     ← Set giữ thứ tự insert
│   └── TreeSet           ← Set sorted theo natural order
└── Queue (FIFO)
    ├── ArrayDeque        ← double-ended queue
    ├── PriorityQueue     ← priority queue (heap)
    └── LinkedList        ← cũng là Queue!

Map (interface RIÊNG, KHÔNG extends Collection)
├── HashMap               ← giống new Map() của ES6 (KHÔNG thread-safe)
├── LinkedHashMap         ← Map giữ thứ tự insert / access (cho LRU)
├── TreeMap               ← Map sorted theo key
├── Hashtable             ← legacy thread-safe, BỎ QUA
└── ConcurrentHashMap     ← Map thread-safe modern
```

> **Lưu ý**: trong Node, `Map` của ES6 giữ thứ tự insert MẶC ĐỊNH. Trong Java, `HashMap` **không** giữ thứ tự — muốn giữ phải dùng `LinkedHashMap`.

---

## 2. HashMap — cách hoạt động (BẮT BUỘC NẮM)

### So với Node Map

Trong Node:
```javascript
const m = new Map();
m.set("a", 1);
m.set("b", 2);
m.get("a");  // 1
```

V8 cài Map dưới capot khá phức tạp (mix hash + tree). Java HashMap đơn giản hơn:

### Cấu trúc nội bộ Java HashMap

```
Mảng bucket (default size 16)
[0] → null
[1] → (key="a", val=1, hash) → (key="x", val=99, hash)  ← COLLISION: linked list
[2] → null
[3] → (key="b", val=2, hash)
...
```

- **Bucket** = "slot" trong mảng. Mảng có 16 bucket khi khởi tạo.
- **Hash** = `key.hashCode()` rồi `& (n-1)` để tìm bucket index.
- **Collision** = 2 key khác nhau hash về cùng bucket → đặt vào linked list cùng bucket.

### Quy trình `put(key, value)` step-by-step

1. Tính `hash(key)` → vd hash = 12345.
2. Tính bucket index = `hash & (n-1)` → vd `12345 & 15` = bucket 9.
3. Bucket trống → đặt entry vào → done.
4. Bucket có item → so từng item:
   - Cùng key (theo `equals()`) → **update** value.
   - Khác key → **append** vào cuối linked list của bucket.
5. **Java 8+**: nếu list trong bucket > 8 phần tử → chuyển thành **Red-Black Tree** (tree O(log n) thay vì list O(n)). Gọi là **treeify**.
6. Khi `size > capacity * loadFactor` (default `16 * 0.75 = 12`) → **resize**:
   - Tạo mảng gấp đôi (16 → 32).
   - Tính lại bucket cho TẤT CẢ key cũ (**rehash**).
   - Tốn 1 cú O(n).

### Complexity

| Operation | Avg (no collision) | Worst Java 7 | Worst Java 8+ |
|---|---|---|---|
| `get` / `put` | O(1) | O(n) — full list | O(log n) — tree |

> **Tại sao default capacity 16 và load factor 0.75?**
> - 16 = power of 2 → `hash & (n-1)` chạy thay vì `% n` (nhanh hơn, AND bitwise).
> - 0.75 = trade-off: cao hơn thì collision nhiều, thấp hơn thì tốn memory.

---

## 3. HashMap KHÔNG thread-safe — đây là điểm Node dev hay quên

Node là single-thread → bạn KHÔNG BAO GIỜ gặp race condition với `new Map()`. Java multi-thread → **2 thread cùng `put` HashMap** có thể:
- Mất update (lost write).
- Java 7: **infinite loop** lúc resize (bug nổi tiếng, đã fix ở Java 8 nhờ tree).
- Size bị sai.

### Cách fix

**Cách 1** — wrap synchronized (chậm):
```java
Map<String, Integer> m = Collections.synchronizedMap(new HashMap<>());
// Mỗi method auto lock toàn map.
```

**Cách 2** — dùng `ConcurrentHashMap` (recommend):
```java
Map<String, Integer> m = new ConcurrentHashMap<>();
m.put("a", 1);  // thread-safe
```

### ConcurrentHashMap nội bộ

- Java 8+: dùng **CAS** (Compare-And-Swap, instruction CPU atomic) cho put không collision.
- Khi có collision → `synchronized` chỉ trên head node của bucket đó (không lock toàn map).
- → **Throughput cao** vì các bucket khác vẫn ghi song song.

So với `Hashtable` (legacy): Hashtable lock TOÀN map mỗi operation → siêu chậm. Đừng dùng.

### Cấm null trong ConcurrentHashMap

```java
new ConcurrentHashMap<>().put(null, 1);  // throws NullPointerException
new HashMap<>().put(null, 1);             // OK (1 null key cho phép)
```

> Lý do: trong context concurrent, không phân biệt được "key không có" vs "key=null" qua method `get()`.

---

## 4. TreeMap — Map sorted theo key

Node không có cái này — bạn phải `Array.from(map.entries()).sort()` mỗi lần.

```java
TreeMap<Integer, String> m = new TreeMap<>();
m.put(3, "c");
m.put(1, "a");
m.put(2, "b");
// Iterate → 1, 2, 3 (sorted theo key)

// Range query — siêu mạnh:
m.subMap(1, 3);          // entries có key ∈ [1, 3)
m.headMap(2);            // entries có key < 2
m.firstKey();            // 1
m.floorKey(5);           // 3 (key lớn nhất ≤ 5)
```

- Cài trên **Red-Black Tree** → operations O(log n).
- Giữ key sorted theo natural order hoặc `Comparator` tự định nghĩa.

**Use case**: range query (vd: timestamp → event), leaderboard, ordered set.

---

## 5. LinkedHashMap — Map giữ thứ tự

Giống Node `Map` ES6 (giữ insert order mặc định).

```java
Map<String, Integer> m = new LinkedHashMap<>();
m.put("c", 3);
m.put("a", 1);
m.put("b", 2);
// Iterate → c, a, b (insert order)
```

**Use case nổi tiếng**: LRU cache. Constructor có flag `accessOrder=true`:

```java
new LinkedHashMap<K, V>(16, 0.75f, true) {  // accessOrder = true
    @Override
    protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
        return size() > MAX_ENTRIES;  // evict khi vượt capacity
    }
};
```

Mỗi `get(key)` → key đó "thăng cấp" lên cuối linked list. Khi cần evict → bỏ entry đầu (least recently used).

> Tương đương Node: `lru-cache` npm package.

---

## 6. Bảng so sánh nhanh

| Map | Order | Null key | Thread-safe | Complexity |
|---|---|---|---|---|
| `HashMap` | random | 1 cái | ❌ | O(1) avg |
| `LinkedHashMap` | insert / access | 1 cái | ❌ | O(1) avg |
| `TreeMap` | sorted key | ❌ | ❌ | O(log n) |
| `ConcurrentHashMap` | random | ❌ | ✅ | O(1) avg |
| `Hashtable` | random | ❌ | ✅ (full lock) | O(1) avg (chậm) |

---

## 7. Câu hỏi interview thường gặp + câu trả lời mẫu

### Q1: HashMap hoạt động như nào?
> Backed by array các bucket (default 16). Put: hash key → bucket index. Collision → linked list trong bucket, Java 8 trở lên khi > 8 phần tử chuyển sang Red-Black Tree. Khi size vượt 75% capacity → resize gấp đôi và rehash tất cả.

### Q2: Tại sao HashMap default capacity 16, load factor 0.75?
> 16 = power of 2 → `hash & (n-1)` thay vì `% n`, nhanh hơn. 0.75 = trade-off space vs collision.

### Q3: Tại sao HashMap không thread-safe? Hậu quả là gì?
> 2 thread cùng `put` lúc resize → có thể tạo cycle trong linked list (Java 7) gây infinite loop, hoặc lost update, hoặc size sai. Fix: `ConcurrentHashMap`.

### Q4: ConcurrentHashMap khác Hashtable ở điểm gì?
> Hashtable lock toàn map mỗi operation → throughput thấp. ConcurrentHashMap dùng CAS cho ghi không collision + synchronized chỉ trên node có collision → các bucket khác vẫn ghi song song.

### Q5: Khi nào dùng TreeMap thay HashMap?
> Khi cần sorted keys hoặc range query (`headMap`, `tailMap`, `subMap`, `floorKey`...).

### Q6: LinkedHashMap dùng làm LRU cache như nào?
> Constructor với `accessOrder=true` → mỗi `get` move key lên cuối. Override `removeEldestEntry` return `size() > MAX` để auto evict.

### Q7: HashMap có cho null key không?
> 1 null key. ConcurrentHashMap thì không (vì không phân biệt "không có key" vs "key=null" trong concurrent context).

### Q8: Tại sao key của HashMap nên immutable?
> Nếu mutate field tham gia `hashCode()` sau khi put → key vẫn ở bucket cũ (theo hash cũ) nhưng `hashCode()` mới khác → `get(key)` tính bucket mới → tìm không thấy. Object "lost" trong map.

---

## 8. Bài tập

### 8.1 — Trigger infinite loop / size sai của HashMap
File: `src/HashMapRaceCondition.java`

1. Tạo HashMap, 10 thread cùng put 10000 keys.
2. So với expected `100000` — size có khớp không?
3. Đổi sang `ConcurrentHashMap` → chạy lại → size đúng 100000.

→ Quan sát: Java multi-thread + HashMap = data corruption.

### 8.2 — Implement LRU cache bằng LinkedHashMap
File: `src/LruCache.java`

1. Extend `LinkedHashMap` với `accessOrder=true`.
2. Override `removeEldestEntry` → return true khi `size() > capacity`.
3. Test: capacity = 3, put A=1, B=2, C=3, `get(A)`, put D=4 → expected map = `{C, A, D}` (B kicked).

### 8.3 — Range query với TreeMap
File: `src/TreeMapRange.java` (mình sẽ tạo)

1. Tạo `TreeMap<Integer, String>` với 100 entry.
2. Lấy tất cả key trong khoảng [30, 70] bằng `subMap(30, 71)`.
3. So với cách filter `HashMap.entrySet().stream().filter(...)` — Java tự convert đẹp hơn nhiều.

### 8.4 — Mutable key bug
File: `src/MutableKeyBug.java` (mình sẽ tạo)

1. Tạo class `MutableKey { int id; }` override `hashCode/equals` theo `id`.
2. Put vào HashMap với id=1.
3. Mutate `key.id = 2`.
4. `map.get(key)` → null mặc dù entry vẫn trong map. Giải thích trong comment.

---

## 9. Self-check

- [ ] Tôi vẽ được sơ đồ HashMap nội bộ (bucket + collision linked list + treeify).
- [ ] Tôi giải thích được tại sao capacity là power of 2.
- [ ] Tôi biết khi nào dùng TreeMap, LinkedHashMap, ConcurrentHashMap.
- [ ] Tôi đã code LRU cache 1 lần.
- [ ] Tôi giải thích được tại sao ConcurrentHashMap nhanh hơn Hashtable.
- [ ] Tôi map được 5 collection Java sang Node tương đương.
