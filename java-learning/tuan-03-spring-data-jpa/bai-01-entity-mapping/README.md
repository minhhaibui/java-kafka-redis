# Bài 1 — Entity Mapping

> Bạn quen Sequelize/Prisma/Mongoose. **Spring Data JPA (Hibernate) là ORM của Java** — concept giống nhau (model class = bảng, field = column, association = quan hệ). Bài này map cú pháp.

---

## 📖 Bảng tra cứu JPA ↔ Sequelize/Prisma

| JPA (Hibernate) | Sequelize | Prisma | Mongoose |
|---|---|---|---|
| `@Entity` | `sequelize.define()` / extends Model | `model User { }` | `mongoose.model()` |
| `@Table(name="users")` | `tableName: 'users'` | `@@map("users")` | `collection('users')` |
| `@Id` | `primaryKey: true` | `@id` | `_id` |
| `@GeneratedValue` | `autoIncrement: true` | `@default(autoincrement())` | auto `_id` |
| `@Column` | options trong field | column options | path options |
| `@ManyToOne` | `belongsTo` | relation single | `ref` |
| `@OneToMany` | `hasMany` | relation array | array of refs |
| `@ManyToMany` | `belongsToMany` | implicit/explicit | array of refs |
| `@JoinColumn(name="user_id")` | `foreignKey: 'user_id'` | `@relation(fields:[userId])` | — |
| `cascade=ALL` | `onDelete: 'CASCADE'` | `onDelete: Cascade` | manual |
| `fetch=LAZY` | not by default | not by default | `.populate()` opt-in |
| `orphanRemoval=true` | (manual) | manual | manual |
| `@Version` | `version: true` | `@updatedAt` (kiểu) | manual |

---

## 1. Entity cơ bản

### Java (JPA)
```java
@Entity
@Table(name = "users",
       indexes = @Index(columnList = "email", unique = true))
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false, length = 100)
    private String email;
    
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;
    
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Order> orders = new ArrayList<>();
    
    // getter/setter hoặc Lombok @Data
}
```

### Sequelize tương đương
```javascript
const User = sequelize.define('User', {
    id: { type: DataTypes.INTEGER, primaryKey: true, autoIncrement: true },
    email: { type: DataTypes.STRING(100), allowNull: false, unique: true },
    createdAt: { type: DataTypes.DATE, defaultValue: DataTypes.NOW }
}, { tableName: 'users' });
User.hasMany(Order, { foreignKey: 'userId', onDelete: 'CASCADE' });
```

→ Concept same, syntax khác.

---

## 2. Relationship — 4 loại

### @OneToOne (1-1)
```java
@OneToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "profile_id")
private Profile profile;
```

### @ManyToOne (n-1) — phổ biến nhất
```java
@Entity
public class Order {
    @ManyToOne(fetch = FetchType.LAZY)   // ← luôn LAZY
    @JoinColumn(name = "user_id")
    private User user;
}
```

→ Order có column `user_id` trỏ về `users.id`.

### @OneToMany (1-n)
```java
@OneToMany(mappedBy = "user")   // ← "user" là tên field trong Order
private List<Order> orders;
```

→ `mappedBy` nói: "Order side là OWNING side". Không tạo column ở users.

### @ManyToMany (n-n)
```java
@ManyToMany
@JoinTable(name = "user_role",
           joinColumns = @JoinColumn(name = "user_id"),
           inverseJoinColumns = @JoinColumn(name = "role_id"))
private Set<Role> roles;
```

→ Auto tạo bảng trung gian `user_role`. **Khuyến cáo**: tránh @ManyToMany, thay bằng entity trung gian tường minh (vd `UserRole` với thêm field `assignedAt`).

---

## 3. Fetch type — LAZY vs EAGER

| Annotation | Default fetch | Khuyến cáo |
|---|---|---|
| @OneToOne | EAGER | đổi sang LAZY |
| @ManyToOne | **EAGER** | **đổi sang LAZY** |
| @OneToMany | LAZY | OK |
| @ManyToMany | LAZY | OK |

> Default @ManyToOne EAGER là "design lỗi" của JPA. Luôn override sang LAZY trừ khi có lý do mạnh.

### LAZY là gì
```java
Order o = orderRepo.findById(1L).get();
// Lúc này User CHƯA query — `o.user` là PROXY.
String name = o.getUser().getName();  // ← QUERY TẠI ĐÂY (lazy load)
```

### EAGER là gì
```java
Order o = orderRepo.findById(1L).get();
// User được JOIN luôn — có thể chain qua User → Department → ... → load 10 bảng!
```

→ Bài 3 sẽ deep dive vấn đề **N+1** khi access lazy field trong loop.

---

## 4. ID generation strategy

```java
@Id
@GeneratedValue(strategy = GenerationType.???)
```

| Strategy | Đặc điểm | Khi nào dùng |
|---|---|---|
| `IDENTITY` | DB auto-increment | Đơn giản, **không batch insert được** |
| `SEQUENCE` | DB sequence (Postgres, Oracle) | Batch tốt, recommend Postgres |
| `AUTO` | JPA tự chọn | Tránh — không predictable |
| `UUID` | Java gen UUID (Java 8+) | Distributed, không cần DB |

### So với Node
- Sequelize/Prisma mặc định auto-increment, giống IDENTITY.
- MongoDB ObjectID giống UUID.

---

## 5. Cascade — domino effect

```java
@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
private List<Order> orders;
```

| Cascade | Hành động |
|---|---|
| `PERSIST` | save parent → save children mới |
| `MERGE` | merge parent → merge children |
| `REMOVE` | delete parent → delete children |
| `REFRESH` | refresh parent → refresh children |
| `DETACH` | detach parent → detach children |
| `ALL` | tất cả trên |

### orphanRemoval
```java
user.getOrders().remove(order1);   // gỡ khỏi list
// Với orphanRemoval=true → DELETE order1 khỏi DB
// Không có → chỉ unset user_id (orphan ở DB)
```

---

## 6. Lombok cho Entity (rất phổ biến)

```java
@Entity
@Getter @Setter @ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {
    @Id @GeneratedValue
    private Long id;
    
    private String email;
}
```

`@NoArgsConstructor` BẮT BUỘC cho JPA (Hibernate cần để tạo instance qua reflection).

**WARNING**: tránh `@Data` (auto generate `equals/hashCode` từ tất cả field, bao gồm collection → N+1 + stack overflow). Dùng `@EqualsAndHashCode(of = "id")` explicit.

---

## 7. Câu hỏi interview

### Q1: equals/hashCode trong Entity nên dùng gì?
> ID (sau khi persist) hoặc business key (vd email unique). KHÔNG dùng tất cả field (gây N+1, vô tận với collection).

### Q2: Tại sao @ManyToOne nên LAZY?
> Default EAGER có thể chain load 10 bảng. LAZY chỉ load khi access — control được.

### Q3: UUID vs auto-increment?
> UUID: distributed-friendly, không leak count, dài. Auto-increment: nhỏ gọn, sortable, leak count.

### Q4: Cascade REMOVE vs orphanRemoval?
> REMOVE: xóa parent → cascade xóa child. orphanRemoval: gỡ child khỏi collection của parent → tự động xóa child khỏi DB.

### Q5: `mappedBy` để làm gì?
> Chỉ định OWNING side trong quan hệ. Side `mappedBy` là "inverse" — không tạo column.

---

## 8. Bài tập

### 8.1 — Map User – Order – Item
1. 3 entity: User → Order (1-n), Order → Item (1-n).
2. Insert 1 User có 3 Order, mỗi Order 2 Item.
3. Bật `spring.jpa.show-sql=true` → quan sát SQL gen.

### 8.2 — Cascade test
1. `cascade = ALL`, `orphanRemoval = true` cho `user.orders`.
2. Remove 1 Order khỏi `user.getOrders()` → check DB → Order bị delete.

### 8.3 — Lazy vs Eager
1. @ManyToOne LAZY.
2. `orderRepo.findById(1L)` → quan sát SQL: chỉ query Order, không có User.
3. Access `order.getUser()` → quan sát query 2 chạy.
4. Đổi sang EAGER → quan sát JOIN ngay từ đầu.
