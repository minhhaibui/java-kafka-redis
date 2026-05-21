# Bài 2 — Persistence Context & 1st Level Cache

> **Concept Node ORM không có rõ ràng.** Sequelize/Prisma mỗi `.save()` là 1 SQL ngay. JPA có "persistence context" — vùng nhớ trong tx track tất cả entity. Bài này giải thích vì sao quan trọng.

---

## 📖 Bảng tra cứu

| JPA | Node tương đương | Nghĩa |
|---|---|---|
| **Persistence Context** | (không có) | Vùng nhớ track entity trong 1 tx |
| **EntityManager** | (gần) Sequelize/Prisma client | API tương tác DB |
| **1st level cache** | (không có) | Cache trong persistence context |
| **2nd level cache** | Lib riêng | Cache cross-transaction |
| **Dirty checking** | (Sequelize có với instance.changed()) | JPA tự detect change → gen UPDATE |
| **Managed entity** | (không có) | Entity được PC track |
| **Detached entity** | (không có) | Entity không còn track |
| **Transient** | New object chưa save | |
| `em.persist(x)` | `x.save()` (insert) | Save entity mới |
| `em.merge(x)` | `x.save()` (update detached) | Reattach + save |
| `em.flush()` | (auto trong Sequelize) | Push pending SQL xuống DB |
| `em.detach(x)` | (không có) | Bỏ track |

---

## 1. Persistence Context là gì

Trong **1 transaction**, JPA giữ 1 map `id → entity instance`. Mọi entity load từ DB hoặc save mới được "track" ở đây.

```java
@Transactional
public void demo() {
    User u  = em.find(User.class, 1L);   // ① query DB, put vào PC
    User u2 = em.find(User.class, 1L);   // ② KHÔNG query, lấy từ PC!
    System.out.println(u == u2);          // true — cùng instance
}
```

→ **1st level cache** = chính map này. Lookup theo ID trong cùng tx KHÔNG query DB.

### Tương đương Node
Sequelize/Prisma không có. Mỗi `findByPk(1)` = 1 query. Bạn phải tự cache.

---

## 2. Lifecycle của entity

```
new                         (transient)
   │ em.persist()
   ▼
managed   ◄───── em.merge()
   │  ▲
   │  │ em.find() reload
   │  │
   │ em.remove()
   ▼
removed                    (sẽ DELETE khi commit)

managed ── em.detach() / em.clear() / close() ──► detached
```

| State | Nghĩa |
|---|---|
| **Transient** | `new User()` mới, chưa save, JPA chưa biết |
| **Managed** | Trong PC, JPA track |
| **Removed** | Đã `em.remove()`, sẽ delete khi commit |
| **Detached** | Đã từng managed nhưng tx end / clear |

---

## 3. Dirty Checking — "phép màu"

```java
@Transactional
public void updateName(Long id, String newName) {
    User u = userRepo.findById(id).orElseThrow();
    u.setName(newName);
    // KHÔNG cần userRepo.save(u) !
}
// Khi tx commit:
//   JPA so sánh state hiện tại vs state lúc load
//   → Field name khác → gen UPDATE users SET name=? WHERE id=?
```

JPA snapshot entity lúc load, so với lúc commit → auto gen UPDATE.

### Tương đương Node
Sequelize có `instance.changed()` nhưng vẫn phải gọi `.save()`. Prisma không có dirty checking.

→ JPA dirty checking tiết kiệm code nhưng phải hiểu — không thì confused "sao chưa save mà đã update DB?".

---

## 4. flush() vs commit()

- **`flush()`**: đẩy SQL xuống DB nhưng CHƯA commit transaction. Có thể flush nhiều lần trong 1 tx.
- **`commit()`**: cuối cùng commit tx → DB lưu vĩnh viễn.

Hibernate auto-flush trước:
- Mỗi query (để query thấy data uncommitted của chính tx này).
- Trước commit.

→ Bạn hiếm khi cần gọi flush thủ công.

---

## 5. find() vs getReference() — quan trọng

```java
User u1 = em.find(User.class, 1L);          // ← QUERY DB ngay
User u2 = em.getReference(User.class, 1L);  // ← TRẢ PROXY, chưa query
```

`getReference` return proxy "hứa hẹn" — chỉ khi bạn access field (vd `u2.getName()`) mới query DB.

**Use case**: chỉ cần set FK, không cần load full data:
```java
Order o = new Order();
o.setUser(em.getReference(User.class, userId));   // KHÔNG cần load full user
orderRepo.save(o);
```

→ Tránh waste query khi chỉ cần ID.

---

## 6. 2nd Level Cache

Cross-transaction cache, share giữa các tx + thread. Cần config:
```yaml
spring.jpa.properties.hibernate.cache.use_second_level_cache: true
```

Provider: EhCache, Hazelcast, Infinispan, Redis (via Hibernate-Redis).

Use case: read-heavy reference data (country list, config, role).

→ Trong project thực, dùng Redis cache trong code thường rõ ràng hơn 2nd level cache "magic".

---

## 7. Câu hỏi interview

### Q1: 1st level cache là gì?
> Cache theo persistence context — 1 tx, lookup theo ID không query DB. Bị clear khi tx end.

### Q2: 2nd level cache?
> Cross-transaction, cache cấp SessionFactory. Cho read-heavy reference data.

### Q3: Tại sao không cần `update()` sau khi modify managed entity?
> Dirty checking — JPA snapshot lúc load, so lúc commit, auto gen UPDATE.

### Q4: `getReference()` vs `find()`?
> `find` query luôn, trả full entity. `getReference` trả proxy, chỉ query khi access field (lazy).

### Q5: Khi nào entity bị "detached"?
> Tx end, `em.clear()`, `em.detach()`, hoặc session close. Detached → modify không trigger UPDATE.

---

## 8. Bài tập

### 8.1 — Verify 1st level cache
1. `@Transactional` method: `find(User, 1L)` 2 lần.
2. Bật log SQL → quan sát chỉ 1 query.

### 8.2 — Dirty checking
1. Find user, modify field, KHÔNG gọi save.
2. Quan sát log: UPDATE chạy khi tx commit.

### 8.3 — Detach test
1. Find user, `em.detach(user)`, modify.
2. Quan sát: KHÔNG có UPDATE gen.

### 8.4 — getReference vs find
1. `getReference(User, 1)` rồi truy field → quan sát query 2 chạy ở access.
2. `find(User, 1)` → quan sát query ngay tại find.
