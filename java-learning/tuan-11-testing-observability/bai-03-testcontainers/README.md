# Bài 3 — Testcontainers

> Test với DB/Kafka/Redis **thật** trong test, KHÔNG mock. Có cho cả Node (`testcontainers-node`). Java rất phổ biến.

## 📖 Bảng tra

| Concept | Node tương đương |
|---|---|
| **Testcontainers** | `testcontainers-node` lib |
| `PostgreSQLContainer` | `new GenericContainer('postgres')` |
| `KafkaContainer` | Kafka container |
| `@DynamicPropertySource` | env var override |
| `withReuse(true)` | Container reuse strategy |

## 1. Tại sao không mock

- Mock không catch SQL syntax bug / migration / index.
- Mock Kafka không test serialization / partitioning / offset.
- H2 hành xử khác Postgres (vector ops, JSON, isolation).

→ Spin real container trong test.

## 2. Setup

```xml
<dependency>
  <groupId>org.testcontainers</groupId>
  <artifactId>postgresql</artifactId>
  <scope>test</scope>
</dependency>
<dependency>
  <groupId>org.testcontainers</groupId>
  <artifactId>kafka</artifactId>
  <scope>test</scope>
</dependency>
```

## 3. Postgres example

```java
@SpringBootTest
@Testcontainers
class BookingIntegrationTest {
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16")
        .withDatabaseName("test")
        .withUsername("test")
        .withPassword("test");
    
    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }
    
    @Test
    void shouldRunMigrationsAndCreateBooking() { ... }
}
```

## 4. Kafka & Redis

```java
@Container
static KafkaContainer kafka = new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.5.0"));

@Container
static GenericContainer<?> redis = new GenericContainer<>("redis:7").withExposedPorts(6379);

@DynamicPropertySource
static void props(DynamicPropertyRegistry r) {
    r.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
    r.add("spring.data.redis.host", redis::getHost);
    r.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
}
```

## 5. Reuse strategy

```java
.withReuse(true)  // không stop container giữa runs
```

```bash
# ~/.testcontainers.properties
testcontainers.reuse.enable=true
```

→ Tăng tốc dev rất nhiều. CI để mặc định (no reuse).

## 6. Compose nhiều container

```java
@Container
static DockerComposeContainer<?> stack = new DockerComposeContainer<>(new File("src/test/docker-compose.yml"))
    .withExposedService("postgres", 5432, Wait.forListeningPort())
    .withExposedService("kafka", 9092);
```

## 7. Câu hỏi interview

### Q1: Testcontainers vs H2?
> Real DB, catch SQL-specific bug.

### Q2: Test chậm vì spin Docker?
> Có. `withReuse(true)` + share container giữa test class → OK.

### Q3: CI có dùng Testcontainers?
> Có. GitHub Actions/GitLab support Docker. Hoặc Testcontainers Cloud.

### Q4: `@TestInstance(PER_CLASS)`?
> Share container giữa test trong class.

## 8. Bài tập

1. Full booking flow với Postgres container.
2. Kafka container: producer → consumer assert.
3. Redis container: distributed lock 2 thread compete.
4. Đo speedup với `withReuse(true)`.
5. GitHub Actions CI chạy Testcontainers.
