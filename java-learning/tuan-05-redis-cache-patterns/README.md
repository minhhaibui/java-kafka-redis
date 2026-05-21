# Tuần 5 — Redis Cache Patterns

**Mục tiêu**: trả lời mượt 4 edge case Redis (stampede, avalanche, penetration, hot key) + distributed lock. **War story #1 và #2 build ở tuần này.**

## 6 bài

| Bài | Chủ đề |
|---|---|
| [01](bai-01-data-structures/) | String, Hash, List, Set, Sorted Set, Bitmap, HyperLogLog |
| [02](bai-02-cache-patterns/) | Cache-aside / Read-through / Write-through / Write-behind / Write-around |
| [03](bai-03-cache-stampede/) | Cache stampede — single-flight, mutex, stale-while-revalidate |
| [04](bai-04-cache-avalanche-penetration/) | Avalanche (TTL jitter), Penetration (bloom filter, null cache) |
| [05](bai-05-hot-key/) | Hot key — local cache, key sharding |
| [06](bai-06-distributed-lock/) | Redlock, fencing token, Redisson — **War story booking** |

## Setup

```yaml
# docker-compose.yml
services:
  redis:
    image: redis:7
    ports: ["6379:6379"]
```

## Project integration

Tích hợp Redis vào `mini-booking-platform` từ tuần 3:
- Cache room availability
- Distributed lock cho `POST /bookings`
