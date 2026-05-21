# Bài 1 — CAP, PACELC, Consistency Models

> Concept không Java/Node specific — design distributed system chung. Bài này gọi tên các khái niệm.

## 📖 Bảng tra

| Thuật ngữ | Nghĩa |
|---|---|
| **CAP theorem** | Consistency, Availability, Partition tolerance — chỉ chọn 2 khi có network partition |
| **PACELC** | Mở rộng CAP: cả khi không partition |
| **Partition** | Network bị chia 2, server không liên lạc |
| **Linearizable / Strong** | Write mới nhất luôn thấy ngay |
| **Eventual consistency** | Cuối cùng converge |
| **Causal consistency** | Cause → effect order |
| **Quorum (NWR)** | N replica, W ack write, R query read; W+R>N = strong |

## 1. CAP Theorem

Distributed system **không thể** đạt cả 3 cùng lúc khi có **network partition**:

- **C** (Consistency): mọi read trả giá trị mới nhất hoặc error.
- **A** (Availability): mọi request có response (không error).
- **P** (Partition tolerance): hệ thống tiếp tục hoạt động khi network split.

Thực tế **P bắt buộc** (network sẽ partition) → chọn giữa **CP** hoặc **AP**.

| Loại | DB ví dụ | Khi partition |
|---|---|---|
| CP | MongoDB (default), HBase, ZooKeeper, etcd | Giữ consistency, return error |
| AP | Cassandra, DynamoDB, CouchDB | Vẫn response, có thể stale |

## 2. PACELC

CAP chỉ nói "khi partition". PACELC mở rộng:
- **P**artition: chọn **A** vs **C**.
- **E**lse: chọn **L**atency vs **C**onsistency.

→ Cassandra = **PA/EL** (chấp nhận stale để low latency).
→ MongoDB primary read = **PC/EC**.

## 3. Consistency Models

```
Strong   ←─────────────────────────────────────────→  Eventual
Linearizable
   Sequential
       Causal
           Read-your-writes
               Monotonic reads
                   Eventual
```

### 1. Strong / Linearizable
Read luôn thấy write mới nhất. Đắt (consensus).

### 2. Sequential
Tất cả client thấy thứ tự write giống nhau. Không real-time.

### 3. Causal
Nếu A "cause" B (vd reply tin nhắn), tất cả thấy A trước B.

### 4. Read-your-writes
User vừa write thì các read tiếp theo của user đó phải thấy write đó.

### 5. Monotonic reads
Nếu đã thấy version V, không bao giờ thấy version cũ hơn.

### 6. Eventual
Cuối cùng converge — không guarantee thời điểm.

## 4. Quorum (NWR)

DynamoDB / Cassandra:
- **N**: số replica.
- **W**: write phải ACK từ W replica.
- **R**: read query R replica, take giá trị mới nhất.

→ `W + R > N` ⇒ strong consistency.

Ví dụ N=3:
- W=1, R=1: AP, có thể stale.
- W=3, R=1: write chậm, read nhanh, strong.
- W=2, R=2: balanced quorum.

## 5. Câu hỏi interview

### Q1: CAP theorem là gì?
> C, A, P; có partition → chọn C hoặc A.

### Q2: PACELC mở rộng CAP thế nào?
> Thêm L vs C khi không partition.

### Q3: Cassandra CAP nào?
> AP (PA/EL).

### Q4: Strong vs eventual consistency?
> Strong: write mới nhất luôn. Eventual: cuối cùng converge.

### Q5: Read-your-writes ứng dụng đâu?
> User vừa post, muốn thấy ngay → sticky session hoặc read master.

### Q6: Quorum NWR?
> DynamoDB style. W+R>N → strong.

## 6. Bài tập

1. Vẽ 3 AP system + 3 CP system + trade-off.
2. Đọc Postgres `synchronous_commit` setting → CAP nào?
3. Cassandra: thử CL=ONE vs ALL write/read.
4. Booking project: cache thêm → đảm bảo "read your own writes" sau khi book?
