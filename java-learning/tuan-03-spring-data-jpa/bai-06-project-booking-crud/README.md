# Bài 6 — PROJECT: mini-booking-platform CRUD

> **Project xuyên suốt.** Đây là Express app của bạn nhưng viết bằng Spring Boot. Map từng layer cho dễ hiểu.

---

## 📖 Bảng map Spring Boot ↔ Express

| Spring Boot | Express + Node |
|---|---|
| `@RestController` | `app.use('/api', router)` |
| `@GetMapping("/users")` | `router.get('/users', handler)` |
| `@PostMapping("/bookings")` | `router.post('/bookings', handler)` |
| `@PathVariable Long id` | `req.params.id` |
| `@RequestParam String status` | `req.query.status` |
| `@RequestBody Dto dto` | `req.body` |
| `@Valid Dto dto` | `Joi.validate(req.body)` / Zod schema |
| `@Service` | `UserService` class trong service layer |
| `@Repository` extends `JpaRepository` | `UserModel` của Sequelize/Prisma |
| `@RestControllerAdvice` | Global error middleware `app.use((err, req, res) => ...)` |
| `application.yml` | `.env` + `config.js` |
| `pom.xml` / `build.gradle` | `package.json` |
| `mvn` / `gradle` | `npm` / `yarn` |

---

## 1. Phạm vi project tuần 3

CRUD đơn giản. **KHÔNG** xử lý race condition / cache / Kafka — sẽ add từng tuần.

## 2. Domain

```
User    (id, email, name, created_at)
Room    (id, name, price, status: AVAILABLE/BOOKED, version)
Booking (id, user_id, room_id, checkin, checkout, total, created_at)
```

## 3. Endpoints

```
POST   /users           tạo user
GET    /users/{id}

POST   /rooms           tạo room
GET    /rooms?status=AVAILABLE

POST   /bookings        đặt phòng (KHÔNG xử lý race ở đây, để tuần 5)
GET    /bookings/{id}
GET    /users/{id}/bookings
```

## 4. Stack

| Component | Java/Spring | Tương đương Node |
|---|---|---|
| Framework | Spring Boot 3.3 + Java 21 | Express / NestJS |
| DB | PostgreSQL 16 | (giống) |
| ORM | Spring Data JPA + Hibernate | Sequelize / Prisma |
| Migration | Flyway | Sequelize CLI / Prisma migrate |
| Validation | Bean Validation (`@Valid`, `@NotBlank`) | Joi / Zod |
| Mapper | MapStruct hoặc tự viết | manual / class-transformer |
| Build | Maven (recommend) hoặc Gradle | npm scripts |
| Boilerplate | Lombok (giảm getter/setter) | (không cần) |

## 5. Setup

```bash
# Tạo project qua Spring Initializr
curl https://start.spring.io/starter.zip \
  -d type=maven-project \
  -d language=java \
  -d javaVersion=21 \
  -d bootVersion=3.3.0 \
  -d dependencies=web,data-jpa,postgresql,flyway,validation,actuator,lombok \
  -d groupId=com.booking \
  -d artifactId=mini-booking-platform \
  -o mini-booking.zip
unzip mini-booking.zip -d mini-booking-platform
```

## 6. Cấu trúc folder

```
mini-booking-platform/
├── docker-compose.yml         ← Postgres container
├── pom.xml                    ← package.json
├── src/main/java/com/booking/
│   ├── BookingApplication.java          ← entry, giống index.js
│   ├── config/                          ← Spring config
│   ├── user/
│   │   ├── User.java                    ← Entity (model)
│   │   ├── UserRepository.java          ← Data layer
│   │   ├── UserService.java             ← Business
│   │   ├── UserController.java          ← Route handler
│   │   └── dto/UserDto.java             ← DTO (request/response)
│   ├── room/
│   ├── booking/
│   └── common/exception/                ← Global error handler
└── src/main/resources/
    ├── application.yml                  ← Config (env, datasource)
    └── db/migration/V1__init.sql        ← SQL migration (Flyway)
```

## 7. docker-compose.yml

```yaml
services:
  postgres:
    image: postgres:16
    environment:
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: postgres
      POSTGRES_DB: booking
    ports: ["5432:5432"]
    volumes: [pg_data:/var/lib/postgresql/data]
volumes:
  pg_data:
```

`docker compose up -d`.

## 8. application.yml

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/booking
    username: postgres
    password: postgres
  jpa:
    hibernate.ddl-auto: validate    # ← KHÔNG auto create — dùng Flyway
    show-sql: true
    properties.hibernate.format_sql: true
  flyway:
    enabled: true
    locations: classpath:db/migration

logging.level.org.hibernate.SQL: DEBUG
```

## 9. Sample Controller — so với Express

### Express version
```javascript
router.post('/bookings', async (req, res, next) => {
    try {
        const { roomId, checkin, checkout } = req.body;
        const booking = await bookingService.create(req.user.id, roomId, checkin, checkout);
        res.status(201).json(booking);
    } catch (e) { next(e); }
});
```

### Spring version
```java
@RestController
@RequestMapping("/bookings")
@RequiredArgsConstructor
public class BookingController {
    private final BookingService bookingService;

    @PostMapping
    public ResponseEntity<BookingDto> create(@Valid @RequestBody CreateBookingRequest req) {
        Booking booking = bookingService.create(req);
        return ResponseEntity.status(201).body(BookingDto.from(booking));
    }
}
```

→ Concept giống Express. Spring tự handle JSON serialize, response status, error wrapping.

## 10. Global error handling

```java
@RestControllerAdvice
public class GlobalExceptionHandler {
    
    @ExceptionHandler(BookingConflictException.class)
    public ResponseEntity<ErrorResponse> handleConflict(BookingConflictException e) {
        return ResponseEntity.status(409).body(new ErrorResponse(e.getMessage()));
    }
    
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException e) {
        return ResponseEntity.badRequest().body(new ErrorResponse("Validation failed"));
    }
}
```

→ Giống Express error middleware `app.use((err, req, res, next) => ...)`.

## 11. Bài tập

### Setup
1. Spring Initializr → download project.
2. `docker compose up -d` → Postgres ready.
3. `mvn spring-boot:run` → app start trên :8080.

### Entity + Migration
1. Code entity User, Room, Booking (theo bài 1).
2. Viết Flyway migration `V1__init.sql` tạo 3 bảng + indexes.
3. App start tự apply migration.

### Repository
1. `UserRepository`, `RoomRepository`, `BookingRepository` extends `JpaRepository<T, Long>`.
2. Custom method: `findAvailableRooms()`, `findByUserIdOrderByCheckinDesc()`.

### Service + DTO
1. `UserService.create(CreateUserRequest)`, `findById(id)`.
2. `RoomService`, `BookingService`.
3. DTO: `UserDto`, `RoomDto`, `CreateBookingRequest`, `BookingDto`.

### Controller + Validation
1. REST controller cho 3 resource.
2. `@Valid` + `@NotBlank`, `@Min`, `@Email` annotation.
3. `@RestControllerAdvice` cho global error.

### Integration test
1. `@DataJpaTest` cho repo.
2. `@WebMvcTest` cho controller.
3. End-to-end với `MockMvc` + H2 (tuần 11 sẽ thay bằng Testcontainers).

### Acceptance
- [ ] `mvn test` xanh.
- [ ] `curl -X POST localhost:8080/bookings -H "Content-Type: application/json" -d '{...}'` tạo được booking.
- [ ] Tạo booking trùng giờ → vẫn cho qua (BUG có chủ ý — tuần 5 fix).
- [ ] Push lên GitHub repo riêng — sẽ append qua các tuần.
