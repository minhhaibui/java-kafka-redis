# Bài 2 — Load Balancing & Consistent Hashing

## 📖 Bảng tra

| Thuật ngữ | Nghĩa |
|---|---|
| **L4 LB** | Transport layer (TCP/UDP), nhanh |
| **L7 LB** | Application layer (HTTP), routing theo content |
| **Round-robin** | Vòng tròn |
| **Least connections** | Route tới server ít connection nhất |
| **Sticky session** | Cùng user → cùng server |
| **Consistent hashing** | Hash trên ring, thêm node chỉ remap K/N key |
| **Virtual node (vnode)** | Mỗi physical server có N vnode trên ring |

## 1. L4 vs L7

| | L4 (Transport) | L7 (Application) |
|---|---|---|
| Hiểu | TCP/UDP packet | HTTP, gRPC content |
| Tốc độ | Cực nhanh | Chậm hơn |
| Routing | IP/port | Path, header, cookie |
| Ví dụ | AWS NLB, HAProxy L4 | Nginx, AWS ALB, Traefik |

## 2. Algorithm

- **Round-Robin**: vòng tròn. Đơn giản, không quan tâm load.
- **Weighted Round-Robin**: server mạnh weight cao hơn.
- **Least Connections**: route tới server ít active connection.
- **IP/Session Hash**: hash IP → cùng server (sticky).
- **Consistent Hashing**: critical cho cache/sharding.

## 3. Consistent Hashing

**Vấn đề** hash thường (`hash % N`):
- Thêm/xóa server → tất cả key remap → cache massive miss → DB melt.

**Consistent hashing**:
1. Hash server và key vào ring `[0, 2^32]`.
2. Key đi clockwise đến server gần nhất.
3. Thêm/xóa server → chỉ **K/N** key remap.

```
                 Server B
                    ●
               ╱       ╲
              ╱  KEY 1  ╲
   Server A ●           ● Server C
              ╲         ╱
               ╲       ╱
                ╲     ╱
                Server D
```

### Virtual node
Mỗi physical server có 150 vnode trải đều ring → load đều hơn.

**Use case**:
- Memcached/Redis client sharding.
- Cassandra partitioning.
- CDN routing.

## 4. Câu hỏi interview

### Q1: L4 vs L7?
> Transport vs application layer.

### Q2: Consistent hashing là gì?
> Ring hash, thêm node chỉ remap K/N.

### Q3: Tại sao cần virtual node?
> Load skew khi few server.

### Q4: Sticky session pros/cons?
> Giữ state local, nhưng fail nếu server crash, scale khó.

### Q5: Khi nào "least connections"?
> Request time variance cao.

## 5. Bài tập

1. Implement consistent hashing Java (`TreeMap<Long, Server>`).
2. 100 server, 1M key → đo phân bố. Thêm 1 server → đo % key remap (~1%).
3. Thêm vnode 150/server → đo distribution skew.
4. Compare với `hash % N`: thêm 1 server → ~99% remap.
