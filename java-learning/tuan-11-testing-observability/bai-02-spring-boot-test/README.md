# Bài 2 — Spring Boot Test Slices

> Node Express test có supertest + integration. Spring có **slice tests** — load 1 phần app cho nhanh.

## 📖 Bảng tra

| Spring | Tương đương Node |
|---|---|
| `@WebMvcTest` | supertest + mock service |
| `@DataJpaTest` | (gần) test repo + in-memory DB |
| `@SpringBootTest` | Full app test, request thật |
| `MockMvc` | supertest `request(app).get(...)` |
| `@MockBean` | jest mock at DI level |

## 1. Test pyramid

```
        ╱╲          E2E (slow, few)
       ╱  ╲
      ╱    ╲        Integration (medium)
     ╱──────╲
    ╱        ╲      Unit (fast, many)  ← bài 1
   ╱──────────╲
```

## 2. @WebMvcTest — test controller

```java
@WebMvcTest(BookingController.class)
class BookingControllerTest {
    @Autowired MockMvc mockMvc;
    @MockBean BookingService bookingService;
    
    @Test
    void shouldReturn400WhenInvalid() throws Exception {
        mockMvc.perform(post("/bookings").contentType(APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest());
    }
    
    @Test
    void shouldReturn201WhenCreated() throws Exception {
        when(bookingService.book(any())).thenReturn(new Booking(1L, ...));
        
        mockMvc.perform(post("/bookings").contentType(APPLICATION_JSON).content("""
                { "roomId": 1, "checkin": "2024-01-01", "checkout": "2024-01-05" }
            """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(1));
    }
}
```

→ Load **chỉ web layer**, service/repo bị mock.

→ Tương đương Node:
```javascript
const request = require('supertest');
const app = createApp({ bookingService: mockBookingService });

it('should return 400', async () => {
    const res = await request(app).post('/bookings').send({});
    expect(res.status).toBe(400);
});
```

## 3. @DataJpaTest — test repo

```java
@DataJpaTest
class BookingRepositoryTest {
    @Autowired BookingRepository repo;
    @Autowired TestEntityManager em;
    
    @Test
    void shouldFindByUserId() {
        em.persist(new Booking(...));
        em.flush();
        
        var result = repo.findByUserId(1L);
        assertThat(result).hasSize(1);
    }
}
```

→ Load JPA + H2 in-memory (hoặc Testcontainers). Tx rollback mỗi test.

## 4. @SpringBootTest — full context

```java
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class FullIntegrationTest {
    @Autowired MockMvc mockMvc;
    @Autowired BookingRepository repo;
    
    @Test
    void endToEnd() throws Exception {
        mockMvc.perform(post("/bookings")...).andExpect(status().isCreated());
        assertThat(repo.count()).isEqualTo(1);
    }
}
```

→ Load full context. **Chậm**. Dùng cho critical flow only.

## 5. Spring test slices

| Slice | Load gì |
|---|---|
| `@WebMvcTest` | Spring MVC, Jackson, validators |
| `@DataJpaTest` | JPA, DataSource, Hibernate |
| `@JsonTest` | Jackson serialization |
| `@RestClientTest` | RestTemplate + mock server |
| `@DataRedisTest` | Redis layer |

## 6. Câu hỏi interview

### Q1: Test pyramid là gì?
> Unit nhiều, integration ít, E2E rất ít.

### Q2: @WebMvcTest khác @SpringBootTest?
> Slice chỉ load web. Full load tất cả.

### Q3: @DataJpaTest tx behavior?
> Mỗi test trong tx, rollback cuối.

### Q4: Tại sao không E2E hết?
> Chậm, flaky, khó isolate.

## 7. Bài tập

1. `@WebMvcTest` cho BookingController: 200, 400, 404, 500.
2. `@DataJpaTest` cho BookingRepository: custom @Query.
3. `@SpringBootTest` happy path: POST booking → DB có row + outbox event.
4. So bench thời gian 3 loại test.
