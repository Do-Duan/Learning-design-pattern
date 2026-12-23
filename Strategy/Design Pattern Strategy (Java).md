# Design Pattern: Strategy (Java)

Tài liệu học tập, soạn ngày 23/12/2026

**Strategy** định nghĩa một nhóm thuật toán, đóng gói mỗi thuật toán vào một lớp riêng và cho phép thay thế chúng cho nhau mà không phải sửa nơi sử dụng.

## 1. Ví dụ thực tế, unit test và code sample

### Ví dụ đời thường

Bạn cần ra sân bay. Mục tiêu không đổi, nhưng cách đi có thể là xe buýt (rẻ, chậm), taxi (đắt, tiện) hoặc xe máy công nghệ (nhanh, ít hành lý). Bạn chọn cách đi tùy tình huống.

Trong phần mềm bán hàng, bài toán tương tự là tính phí vận chuyển.

| Thành phần | Vai trò | Trong ví dụ |
| --- | --- | --- |
| Strategy | Giao diện chung | `ShippingStrategy` |
| Concrete Strategy | Một thuật toán cụ thể | `StandardShipping`, `ExpressShipping`, `StorePickup` |
| Context | Nơi sử dụng thuật toán | `ShippingCalculator` |

*Diagram: Đổi cách tính phí mà không sửa nơi sử dụng (Strategy pattern · tính phí vận chuyển)*

ShippingCalculator · Context: người đi sân bay\
ShippingStrategy · Strategy: một cách đi\
StandardShipping · như xe buýt: rẻ\
ExpressShipping · như taxi: đắt hơn\
StorePickup · như tự đi: không mất phí\
gọi\
cài đặt interface

### Vấn đề khi chưa dùng pattern

```java
if (type.equals("standard")) { /* công thức A */ }
else if (type.equals("express")) { /* công thức B */ }
else if (type.equals("pickup")) { /* công thức C */ }
// Thêm hình thức mới là phải sửa hàm này và test lại tất cả
```

### Code sample

```java
// src/main/java/strategy/Shipping.java
package strategy;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class Shipping {
    public record Order(double weightKg) {}

    public interface ShippingStrategy {
        String code();
        long calculate(Order order); // đơn vị: đồng
    }

    public static class StandardShipping implements ShippingStrategy {
        public String code() { return "standard"; }
        // 15.000đ cho kg đầu, mỗi kg thêm 5.000đ (tính theo tỷ lệ)
        public long calculate(Order order) {
            return 15_000 + Math.round(Math.max(0, order.weightKg() - 1) * 5_000);
        }
    }

    public static class ExpressShipping implements ShippingStrategy {
        public String code() { return "express"; }
        public long calculate(Order order) {
            return 30_000 + Math.round(order.weightKg() * 8_000);
        }
    }

    public static class StorePickup implements ShippingStrategy {
        public String code() { return "pickup"; }
        public long calculate(Order order) { return 0; }
    }

    public static class ShippingCalculator {
        private final Map<String, ShippingStrategy> strategies;

        public ShippingCalculator(List<ShippingStrategy> list) {
            strategies = list.stream()
                .collect(Collectors.toMap(ShippingStrategy::code, Function.identity()));
        }

        public long calculate(String code, Order order) {
            var strategy = strategies.get(code.toLowerCase(Locale.ROOT));
            if (strategy == null) {
                throw new IllegalArgumentException("Không hỗ trợ: " + code);
            }
            return strategy.calculate(order);
        }
    }
}
```

Đăng ký với Dependency Injection trong Spring:

```java
@Configuration
public class ShippingConfig {
    @Bean ShippingStrategy standard() { return new StandardShipping(); }
    @Bean ShippingStrategy express() { return new ExpressShipping(); }
    @Bean ShippingStrategy pickup() { return new StorePickup(); }

    @Bean ShippingCalculator calculator(List<ShippingStrategy> all) {
        return new ShippingCalculator(all);
    }
}
```

Thêm hình thức giao hàng mới chỉ cần viết một lớp và một dòng đăng ký, `ShippingCalculator` giữ nguyên (nguyên tắc Open/Closed).

### Cách dùng unit test

Tạo project Maven (Java 17 trở lên), dùng pom.xml dưới đây rồi chạy mvn test:

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>demo</groupId>
  <artifactId>strategy</artifactId>
  <version>1.0</version>
  <properties>
    <maven.compiler.release>17</maven.compiler.release>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
  </properties>
  <dependencies>
    <dependency>
      <groupId>org.junit.jupiter</groupId>
      <artifactId>junit-jupiter</artifactId>
      <version>5.10.2</version>
      <scope>test</scope>
    </dependency>
  </dependencies>
  <build>
    <plugins>
      <plugin>
        <artifactId>maven-surefire-plugin</artifactId>
        <version>3.2.5</version>
      </plugin>
    </plugins>
  </build>
</project>
```

Nguyên tắc: test **từng strategy** để kiểm tra công thức, và test **context** bằng một strategy giả để kiểm tra việc chọn đúng thuật toán.

```java
// src/test/java/strategy/ShippingTest.java
package strategy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import strategy.Shipping.*;

class ShippingTest {
    @ParameterizedTest
    @CsvSource({"0.5, 15000", "1, 15000", "3, 25000"})
    void standardTinhDungPhi(double kg, long expected) {
        assertEquals(expected, new StandardShipping().calculate(new Order(kg)));
    }

    @Test
    void expressTinhDungPhi() {
        assertEquals(46_000, new ExpressShipping().calculate(new Order(2)));
    }

    static class FakeShipping implements ShippingStrategy {
        public String code() { return "fake"; }
        public long calculate(Order order) { return 123; }
    }

    @Test
    void calculatorChonDungStrategy() {
        var sut = new ShippingCalculator(List.of(new StorePickup(), new FakeShipping()));
        assertEquals(123, sut.calculate("FAKE", new Order(1)));
    }

    @Test
    void calculatorBaoLoiKhiMaKhongTonTai() {
        var sut = new ShippingCalculator(List.of());
        assertThrows(IllegalArgumentException.class,
            () -> sut.calculate("drone", new Order(1)));
    }
}
```

### Khi nào nên và không nên dùng

- Nên dùng khi có nhiều cách làm cùng một việc, cần đổi lúc chạy, hoặc chuỗi `if/switch` cứ dài thêm.
- Không cần dùng khi chỉ có một, hai trường hợp đơn giản và ít thay đổi. Một `Function<Order, Long>` đôi khi cũng đủ thay cho cả interface.

## 2. Ví dụ trong Java và Spring

| Strategy interface | Context | Thuật toán thay được |
| --- | --- | --- |
| `Comparator<T>` | `List.sort`, `TreeSet` | Cách so sánh thứ tự |
| `RejectedExecutionHandler` | `ThreadPoolExecutor` | Cách xử lý khi pool và hàng đợi đầy |
| `LayoutManager` | `Container` (AWT/Swing) | Cách sắp xếp thành phần giao diện |
| `PasswordEncoder` | Spring Security | Cách băm mật khẩu |

```java
import java.util.*;
import java.util.concurrent.*;

var names = new ArrayList<>(List.of("an", "Bình", "An"));

// Đổi cách sắp xếp bằng cách đổi strategy
names.sort(Comparator.naturalOrder());
names.sort(String.CASE_INSENSITIVE_ORDER);

// TreeSet dùng Comparator để quyết định phần tử trùng
var set = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
set.add("an");
set.add("AN"); // set.size() == 1

// Đổi cách xử lý task bị từ chối
var pool = new ThreadPoolExecutor(
    1, 1, 0, TimeUnit.SECONDS,
    new ArrayBlockingQueue<>(1),
    new ThreadPoolExecutor.CallerRunsPolicy());
pool.shutdown();
```

Điểm chung: lớp của framework không đổi, bạn đưa vào đối tượng quyết định *cách làm*.

## 3. Bài tập nâng cao: bộ máy khuyến mãi

### Đề bài

Viết `DiscountEngine` nhận nhiều strategy và chọn **một** khuyến mãi có lợi nhất cho khách.

1. Khách VIP được giảm 10% giá trị giỏ hàng.
2. Giỏ từ 500.000đ được giảm 50.000đ.
3. Ngày đôi (1/1, 2/2, ..., 12/12) giảm 15%, tối đa 100.000đ.
4. Số tiền giảm không vượt quá giá trị giỏ hàng.
5. Nếu hai khuyến mãi bằng nhau, chọn cái đăng ký trước.
6. Không có khuyến mãi phù hợp thì trả về `None` với số tiền 0.

### Khung code

```java
// src/main/java/strategy/Discounts.java
package strategy;

import java.time.LocalDate;
import java.util.*;

public final class Discounts {
    public record Cart(long subtotal, boolean vip, LocalDate date) {}
    public record DiscountResult(String name, long amount) {}

    public interface DiscountStrategy {
        String name();
        long discount(Cart cart);
    }

    // TODO: VipDiscount, BigOrderDiscount, DoubleDayDiscount

    public static class DiscountEngine {
        public DiscountEngine(List<DiscountStrategy> strategies) {}

        public DiscountResult best(Cart cart) {
            throw new UnsupportedOperationException("TODO");
        }
    }
}
```

### Unit test cần vượt qua

```java
// src/test/java/strategy/DiscountTest.java
package strategy;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import strategy.Discounts.*;

class DiscountTest {
    private final DiscountEngine engine = new DiscountEngine(
        List.of(new VipDiscount(), new BigOrderDiscount(), new DoubleDayDiscount()));

    @ParameterizedTest
    @CsvSource({
        "1000000, true,  3,  5,  Vip,       100000",
        "600000,  false, 3,  5,  BigOrder,  50000",
        "1000000, false, 12, 12, DoubleDay, 100000",
        "1000000, true,  12, 12, Vip,       100000",
        "100000,  false, 3,  5,  None,      0"
    })
    void chonKhuyenMaiTotNhat(long subtotal, boolean vip, int month, int day,
                              String name, long amount) {
        var cart = new Cart(subtotal, vip, LocalDate.of(2026, month, day));
        assertEquals(new DiscountResult(name, amount), engine.best(cart));
    }

    static class Huge implements DiscountStrategy {
        public String name() { return "Huge"; }
        public long discount(Cart cart) { return 999_999; }
    }

    @Test
    void khongGiamQuaGiaTriGio() {
        var cart = new Cart(10_000, false, LocalDate.of(2026, 3, 5));
        var sut = new DiscountEngine(List.of(new Huge()));
        assertEquals(10_000, sut.best(cart).amount());
    }
}
```

### Thử thách thêm

- Thêm mã giảm giá theo voucher mà không sửa `DiscountEngine`, kèm test.
- Cho phép cộng dồn khuyến mãi: tách quy tắc “chọn tốt nhất” và “cộng dồn” thành một strategy thứ hai.

### Lời giải tham khảo

Hãy tự làm trước khi xem.

Đặt các lớp này vào trong `Discounts`, thay cho phần khung tương ứng.

```java
public static class VipDiscount implements DiscountStrategy {
    public String name() { return "Vip"; }
    public long discount(Cart c) { return c.vip() ? c.subtotal() * 10 / 100 : 0; }
}

public static class BigOrderDiscount implements DiscountStrategy {
    public String name() { return "BigOrder"; }
    public long discount(Cart c) { return c.subtotal() >= 500_000 ? 50_000 : 0; }
}

public static class DoubleDayDiscount implements DiscountStrategy {
    public String name() { return "DoubleDay"; }
    public long discount(Cart c) {
        boolean doubleDay = c.date().getDayOfMonth() == c.date().getMonthValue();
        return doubleDay ? Math.min(c.subtotal() * 15 / 100, 100_000) : 0;
    }
}

public static class DiscountEngine {
    private final List<DiscountStrategy> strategies;

    public DiscountEngine(List<DiscountStrategy> strategies) {
        this.strategies = List.copyOf(strategies);
    }

    public DiscountResult best(Cart cart) {
        var best = new DiscountResult("None", 0);
        for (var s : strategies) {
            long amount = Math.min(s.discount(cart), cart.subtotal());
            if (amount > best.amount()) { // bằng nhau thì giữ cái đăng ký trước
                best = new DiscountResult(s.name(), amount);
            }
        }
        return best;
    }
}
```
