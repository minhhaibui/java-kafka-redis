# Bài 6 — Config, Profiles, @ConfigurationProperties

> Node dùng `process.env` + `dotenv` + lib `config`. Spring có hệ thống tích hợp đẹp hơn: YAML + profile + type-safe binding.

---

## 📖 Bảng tra cứu

| Spring | Node | Nghĩa |
|---|---|---|
| `application.yml` | `.env` + `config/{env}.json` | File config chính |
| `application-{profile}.yml` | `.env.production` | Config theo profile |
| `${ENV_VAR:default}` | `process.env.X \|\| default` | Đọc env với default |
| `@Value("${app.x}")` | `process.env.APP_X` | Inject 1 value |
| `@ConfigurationProperties` | (gần) `config.get('app')` | Type-safe bind nguyên block |
| `spring.profiles.active=prod` | `NODE_ENV=production` | Chọn profile active |
| `@Profile("prod")` | `if (process.env.NODE_ENV === 'prod')` | Bean chỉ load khi profile match |

---

## 1. application.yml

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/app
    username: ${DB_USER:postgres}     # ← lấy env DB_USER, default 'postgres'
    password: ${DB_PASS}              # ← bắt buộc set qua env

app:
  payment:
    timeout-ms: 3000
    retry-count: 3
```

→ Tương đương `.env` + `dotenv`:
```bash
DB_USER=postgres
DB_PASS=secret
```

Java parse YAML tự động, hỗ trợ nested, list, map.

---

## 2. @Value — inject 1 value

```java
@Service
public class PaymentService {
    @Value("${app.payment.timeout-ms}")
    private int timeoutMs;
    
    @Value("${app.payment.retry-count:3}")  // default 3 nếu không có
    private int retryCount;
}
```

Đơn giản nhưng nhược: scatter config xuyên class, hard typo, không validate.

---

## 3. @ConfigurationProperties — RECOMMEND (type-safe)

```java
@ConfigurationProperties(prefix = "app.payment")
public record PaymentProps(int timeoutMs, int retryCount) {}

@SpringBootApplication
@EnableConfigurationProperties(PaymentProps.class)
public class App {}

// Sử dụng:
@Service
@RequiredArgsConstructor
public class PaymentService {
    private final PaymentProps props;
    
    public void charge() {
        System.out.println(props.timeoutMs());
    }
}
```

Lợi:
- Type-safe.
- IDE autocomplete + refactor.
- Validate được (Bean Validation `@Min`, `@NotBlank`...).
- Gom config 1 chỗ.

---

## 4. Profile

```yaml
# application.yml — chung
app:
  name: myapp

---
# application-dev.yml
spring:
  datasource:
    url: jdbc:h2:mem:testdb

---
# application-prod.yml
spring:
  datasource:
    url: jdbc:postgresql://prod-db/app
```

Activate:
```bash
java -Dspring.profiles.active=prod -jar app.jar

# Hoặc env var:
SPRING_PROFILES_ACTIVE=prod java -jar app.jar
```

### @Profile annotation

```java
@Bean
@Profile("prod")
public PaymentGateway realGateway() { return new StripeGateway(...); }

@Bean
@Profile("dev | test")
public PaymentGateway mockGateway() { return new MockGateway(); }
```

→ Khi `dev` active, chỉ `mockGateway` được tạo. Khi `prod` → `realGateway`.

---

## 5. Thứ tự ưu tiên config (cao → thấp)

1. Command line: `java -jar app.jar --app.x=1`
2. Env variable: `APP_X=1 java -jar app.jar`
3. `application-{profile}.yml`
4. `application.yml`
5. Default trong code (`@Value(":default")`)

---

## 6. Secret — KHÔNG commit vào yml

```yaml
# ❌ BAD
spring.datasource.password: hardcoded-secret

# ✅ GOOD — đọc từ env
spring.datasource.password: ${DB_PASSWORD}
```

→ Set env qua: K8s Secret, AWS Parameter Store, Vault, GitHub Actions secret.

---

## 7. Câu hỏi interview

### Q1: @Value vs @ConfigurationProperties?
> @ConfigurationProperties type-safe, validation, IDE refactor — RECOMMEND. @Value scatter + dễ typo.

### Q2: Profile dùng để làm gì?
> Switch config theo môi trường (dev/staging/prod), switch bean implement (mock vs real).

### Q3: Secret nên để đâu?
> Env variable, secret manager (Vault, AWS Secret Manager, K8s Secret). KHÔNG hardcode trong yml.

### Q4: Thứ tự load config?
> Command line > env > application-{profile}.yml > application.yml > default.

---

## 8. Bài tập

### 8.1 — Setup 3 file YAML
1. `application.yml` chung.
2. `application-dev.yml` H2 in-memory.
3. `application-prod.yml` Postgres.
4. Run với `-Dspring.profiles.active=dev` vs `prod` → quan sát log datasource URL khác.

### 8.2 — @ConfigurationProperties
1. Record `PaymentProps(int timeoutMs, int retryCount)`.
2. Bind từ `app.payment`.
3. Thêm `@Validated` + `@Min(1)`. Set retryCount=0 → quan sát app start fail.

### 8.3 — @Profile bean
1. Interface `PaymentGateway` với 2 impl: Real + Mock.
2. Annotate `@Profile("prod")` và `@Profile("dev")`.
3. Inject `PaymentGateway` vào controller → quan sát which one được inject tùy profile.

---

## 🎉 Hết tuần 2

Bạn giờ có nền Spring vững. Tuần 3 sẽ apply vào project booking thực sự.
