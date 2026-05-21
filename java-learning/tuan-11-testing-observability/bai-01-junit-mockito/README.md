# Bài 1 — JUnit 5 + Mockito + AssertJ

> Node bạn dùng Jest/Mocha + Sinon. Java tương đương: JUnit + Mockito + AssertJ. Concept identical, API khác.

## 📖 Bảng tra

| Java | Node tương đương |
|---|---|
| **JUnit 5** | Jest / Mocha (test framework) |
| **Mockito** | Sinon (mock lib) |
| **AssertJ** | Chai / Jest matchers (assertion fluent) |
| `@BeforeEach` | `beforeEach()` |
| `@AfterEach` | `afterEach()` |
| `@Test` | `it()` / `test()` |
| `@ParameterizedTest` | `test.each(...)` (Jest) |
| `@Mock` | `jest.mock(...)` / `sinon.stub(...)` |
| `@InjectMocks` | manual `new SUT(mock1, mock2)` |
| `verify(mock).method()` | `expect(mock.method).toHaveBeenCalled()` |
| `ArgumentCaptor` | `expect(mock.method).toHaveBeenCalledWith(matcher)` |
| `assertThat(x).hasSize(3)` | `expect(x).toHaveLength(3)` |

## 1. JUnit 5 basics

```java
class CalculatorTest {
    @BeforeAll static void setUpAll() { ... }   // 1 lần đầu class
    @BeforeEach void setUp() { ... }             // trước mỗi test
    @AfterEach void tearDown() { ... }
    
    @Test
    @DisplayName("should add positive numbers")
    void add() {
        assertEquals(5, new Calculator().add(2, 3));
    }
    
    @ParameterizedTest
    @CsvSource({"1,2,3", "5,5,10", "-1,1,0"})
    void parametrized(int a, int b, int expected) {
        assertEquals(expected, new Calculator().add(a, b));
    }
    
    @Test
    void shouldThrow() {
        assertThrows(IllegalArgumentException.class, () -> divide(1, 0));
    }
}
```

→ Tương đương Jest:
```javascript
describe('Calculator', () => {
    beforeEach(() => { ... });
    
    it('should add positive numbers', () => {
        expect(new Calculator().add(2, 3)).toBe(5);
    });
    
    test.each([[1,2,3], [5,5,10]])('%i + %i = %i', (a, b, expected) => {
        expect(new Calculator().add(a, b)).toBe(expected);
    });
});
```

## 2. Mockito

```java
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    @Mock PaymentClient payment;
    @Mock InventoryClient inventory;
    @InjectMocks OrderService orderService;
    
    @Test
    void shouldCreateOrder() {
        when(payment.charge(any())).thenReturn(new ChargeResult(true, "tx-123"));
        when(inventory.reserve(anyLong(), anyInt())).thenReturn(true);
        
        var result = orderService.create(req);
        
        assertTrue(result.success());
        verify(payment).charge(any());
        verify(inventory, times(1)).reserve(eq(1L), eq(2));
    }
}
```

### Common stubs
- `when(mock.method()).thenReturn(x)` — default.
- `.thenAnswer(inv -> ...)` — dynamic.
- `.thenThrow(ex)` — error.

### Verify
- `verify(mock).method()` — đã gọi.
- `verify(mock, times(2))` — đúng 2 lần.
- `verify(mock, never())` — chưa bao giờ.
- `verifyNoInteractions(mock)`.

### Argument capture
```java
ArgumentCaptor<ChargeRequest> captor = ArgumentCaptor.forClass(ChargeRequest.class);
verify(payment).charge(captor.capture());
assertEquals(100, captor.getValue().amount());
```

## 3. AssertJ — fluent

```java
assertThat(list).hasSize(3).contains("a", "b").doesNotContain("z");
assertThat(map).containsEntry("key", "value");
assertThat(user).hasFieldOrPropertyWithValue("name", "Alice");
assertThat(date).isBetween(start, end);
assertThat(future).succeedsWithin(Duration.ofSeconds(1));
```

→ Đẹp hơn JUnit assertions, error message rõ.

## 4. Best practices

1. Tên test: `shouldReturn404WhenUserNotFound()` thay vì `test1()`.
2. AAA pattern: Arrange, Act, Assert.
3. 1 assert chính/test.
4. KHÔNG mock value object.
5. Test edge case: null, empty, boundary.

## 5. Câu hỏi interview

### Q1: `@Mock` vs `@Spy`?
> Mock: fake từ đầu. Spy: wrap real, override 1 vài method.

### Q2: `verify` để làm gì?
> Assert interaction xảy ra.

### Q3: Tại sao không mock value object?
> Không có behavior, mock vô nghĩa.

### Q4: AssertJ vs JUnit assertions?
> AssertJ fluent, error message tốt.

## 6. Bài tập

1. Test BookingService.book() với Mockito mock dependency.
2. ParameterizedTest cho validator: 10 case.
3. ArgumentCaptor capture payment request.
4. Test exception path: payment throw → verify rollback.
