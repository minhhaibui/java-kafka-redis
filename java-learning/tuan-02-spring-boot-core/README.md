# Tuần 2 — Spring Boot Core: IoC, DI, AOP, @Transactional

**Mục tiêu**: trả lời mượt mà câu @Transactional + AOP mà ông anh bị hỏi.

## 6 bài

| Bài | Chủ đề | Output |
|---|---|---|
| [01](bai-01-ioc-di-bean-lifecycle/) | IoC, DI, Bean lifecycle | Demo 3 cách inject (constructor/setter/field), giải thích tại sao constructor injection tốt nhất |
| [02](bai-02-bean-scope/) | Singleton, prototype, request, session | Demo bug "inject prototype vào singleton" |
| [03](bai-03-aop-proxy/) | AOP, proxy CGLIB vs JDK | Tự viết `@Loggable` aspect |
| [04](bai-04-transactional-deep-dive/) | @Transactional, propagation, isolation, self-invocation bug | **War story material** |
| [05](bai-05-async-task-executor/) | @Async, custom TaskExecutor | Trả lời câu "method chạy luồng khác" |
| [06](bai-06-config-profiles/) | application.yml, @ConfigurationProperties, profiles | Setup dev/prod config |

## Setup project

```bash
# Tạo project qua Spring Initializr
curl https://start.spring.io/starter.zip \
  -d type=maven-project \
  -d language=java \
  -d javaVersion=21 \
  -d bootVersion=3.3.0 \
  -d dependencies=web,actuator,lombok \
  -d groupId=com.learning \
  -d artifactId=spring-core \
  -o spring-core.zip
unzip spring-core.zip -d spring-core
```

## Tài liệu

- Spring docs — "Core Technologies" (free, official)
- Baeldung — search từng topic
- "Spring in Action" — Craig Walls
