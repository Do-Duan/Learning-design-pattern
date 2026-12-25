# Design Pattern: Adapter (Java)

Tài liệu học tập, soạn ngày 25/12/2026

**Adapter** là một pattern cấu trúc giúp một lớp hoặc thư viện có giao diện không tương thích làm việc với code đang mong đợi một giao diện khác, bằng cách tạo một lớp cầu nối chuyển đổi cách gọi và dữ liệu.

## 1. Ví dụ thực tế, unit test và code sample

### Ví dụ đời thường

Một ổ cắm có dạng hai chân tròn, nhưng thiết bị của bạn có giắc ba chân. Đầu chuyển đổi không thay đổi điện lẫn thiết bị; nó chỉ kết nối hai giao diện không tương thích.

Trong phần mềm thanh toán, hệ thống đơn hàng của bạn sử dụng `PaymentGateway`, trong khi dịch vụ cũ chỉ cung cấp `LegacyPaymentService` nhận tài khoản và số tiền theo kiểu riêng.

| Thành phần | Vai trò | Trong ví dụ |
| --- | --- | --- |
| Target | Giao diện mà client mong đợi | `PaymentGateway` |
| Adaptee | Lớp/thư viện không tương thích | `LegacyPaymentService` |
| Adapter | Cầu nối, chuyển lời gọi sang adaptee | `LegacyPaymentAdapter` |
| Client | Nơi dùng giao diện target | `CheckoutService` |

*Diagram: Adapter chuyển giao diện thanh toán mới sang dịch vụ thanh toán cũ*

CheckoutService · Client: nơi thanh toán\
PaymentGateway · Target: giao diện chuẩn\
LegacyPaymentAdapter · Adapter: lớp cầu nối\
LegacyPaymentService · Adaptee: dịch vụ cũ\
CheckoutService → PaymentGateway: gọi\
PaymentGateway ← LegacyPaymentAdapter: cài đặt\
LegacyPaymentAdapter → LegacyPaymentService: chuyển đổi\
LegacyPaymentAdapter: nhận PaymentRequest, đổi sang createCharge

### Vấn đề khi chưa dùng pattern

```java
// CheckoutService phụ thuộc trực tiếp vào API cũ
var legacy = new LegacyPaymentService();
legacy.login("merchant", "secret");
legacy.createCharge(accountNumber, amountCents);
```

Mỗi nơi sử dụng dịch vụ cũ đều phải biết tên phương thức, thứ tự tham số và quy tắc chuyển đổi dữ liệu. Khi thay nhà cung cấp, code của ứng dụng buộc phải sửa ở nhiều chỗ.

### Code sample

```java
// src/main/java/adapter/Payments.java
package adapter;

import java.util.Objects;

public final class Payments {
    public record PaymentRequest(String accountNumber, long amountVnd) {}
    public record PaymentResult(String transactionId, boolean successful) {}

    public interface PaymentGateway {
        PaymentResult pay(PaymentRequest request);
    }

    public static class LegacyPaymentService {
        public String createCharge(String accountNumber, long amountCents) {
            Objects.requireNonNull(accountNumber);
            if (amountCents <= 0) {
                throw new IllegalArgumentException("amount must be positive");
            }
            return "LEGACY-" + accountNumber.hashCode();
        }
    }

    public static class LegacyPaymentAdapter implements PaymentGateway {
        private final LegacyPaymentService legacy;

        public LegacyPaymentAdapter(LegacyPaymentService legacy) {
            this.legacy = legacy;
        }

        @Override
        public PaymentResult pay(PaymentRequest request) {
            Objects.requireNonNull(request);
            if (request.accountNumber().isBlank()) {
                throw new IllegalArgumentException("accountNumber is required");
            }

            long amountCents = request.amountVnd() * 100;
            String id = legacy.createCharge(request.accountNumber(), amountCents);
            return new PaymentResult(id, true);
        }
    }

    public static class CheckoutService {
        private final PaymentGateway gateway;

        public CheckoutService(PaymentGateway gateway) {
            this.gateway = gateway;
        }

        public PaymentResult checkout(PaymentRequest request) {
            return gateway.pay(request);
        }
    }
}
```

`LegacyPaymentAdapter` chịu trách nhiệm chuyển `amountVnd` sang xu, kiểm tra dữ liệu nếu cần và ánh xạ kết quả cũ thành `PaymentResult`. `CheckoutService` chỉ làm việc với `PaymentGateway`.

Đăng ký adapter bằng Dependency Injection trong Spring:

```java
@Configuration
public class PaymentConfig {
    @Bean
    LegacyPaymentService legacyPaymentService() {
        return new LegacyPaymentService();
    }

    @Bean
    PaymentGateway paymentGateway(LegacyPaymentService legacy) {
        return new LegacyPaymentAdapter(legacy);
    }
}
```

Với nhà cung cấp mới, chỉ cần viết adapter khác hoặc thay bean đăng ký; `CheckoutService` không thay đổi.

### Cách dùng unit test

Tạo project Maven (Java 17 trở lên), dùng `pom.xml` sau rồi chạy `mvn test`:

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>demo</groupId>
  <artifactId>adapter</artifactId>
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

Nguyên tắc: test adapter bằng adaptee giả hoặc spy để kiểm tra dữ liệu chuyển đổi, đồng thời test client thông qua một implementation của target.

```java
// src/test/java/adapter/PaymentsTest.java
package adapter;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import adapter.Payments.*;

class PaymentsTest {
    static class RecordingLegacyService extends LegacyPaymentService {
        String account;
        long amountCents;

        @Override
        public String createCharge(String accountNumber, long amountCents) {
            this.account = accountNumber;
            this.amountCents = amountCents;
            return "TX-001";
        }
    }

    @Test
    void adapterChuyenDoiTienVaTraKetQua() {
        var legacy = new RecordingLegacyService();
        var gateway = new LegacyPaymentAdapter(legacy);

        var result = gateway.pay(new PaymentRequest("ACC-1", 125_000));

        assertEquals("ACC-1", legacy.account);
        assertEquals(12_500_000, legacy.amountCents);
        assertEquals(new PaymentResult("TX-001", true), result);
    }

    @Test
    void checkoutSuDungTargetKhongCanBietLegacy() {
        var gateway = new LegacyPaymentAdapter(new RecordingLegacyService());
        var checkout = new CheckoutService(gateway);

        assertTrue(checkout.checkout(
            new PaymentRequest("ACC-2", 50_000)).successful());
    }

    @Test
    void adapterTuChoiAccountTrong() {
        var gateway = new LegacyPaymentAdapter(new LegacyPaymentService());

        assertThrows(IllegalArgumentException.class,
            () -> gateway.pay(new PaymentRequest("  ", 10_000)));
    }
}
```

### Khi nào nên và không nên dùng

- Nên dùng khi cần kết nối code hiện có hoặc thư viện bên thứ ba với giao diện mới mà không thể hoặc không nên sửa chúng.
- Nên dùng để cô lập chuyển đổi dữ liệu, định dạng hoặc tên API tại một chỗ.
- Không dùng khi hai giao diện vốn đã tương thích; thêm adapter chỉ làm code dư thừa.
- Không dùng adapter để che các lỗi thiết kế sâu, thay đổi ngữ nghĩa hoặc kết hợp quá nhiều trách nhiệm trong một lớp.

## 2. Ví dụ trong Java và Spring

| Giao diện hiện đại | Adaptee/thư viện cũ | Adapter trong thực tế |
| --- | --- | --- |
| `java.util.Enumeration` | Iteration API cũ | `Collections.enumeration(...)` |
| `java.io.Reader` | Byte stream | `InputStreamReader` |
| `javax.servlet.Servlet` | Container/adaptor của framework | Servlet adapter/container bridge |
| `HandlerAdapter` | Các loại Spring handler | Spring MVC chọn handler khác nhau |

Ví dụ chuyển byte sang ký tự:

```java
import java.io.*;

var input = new ByteArrayInputStream("Xin chao".getBytes());
Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8);
```

`InputStreamReader` đóng vai trò adapter: cung cấp giao diện `Reader` và chuyển đổi dữ liệu byte từ `InputStream`.

Trong Spring MVC, `HandlerAdapter` cho framework gọi thống nhất nhiều dạng handler dù chúng không cùng một interface. Điểm chung là client chỉ quan tâm target, còn adapter xử lý API không tương thích.

## 3. Bài tập nâng cao: adapter cho dịch vụ gửi SMS

### Đề bài

Viết adapter kết nối hệ thống thông báo hiện tại với một thư viện SMS cũ.

1. Target: `NotificationService` với `send(Notification notification)`.
2. `Notification` gồm `phoneNumber`, `message` và `Locale locale`.
3. Adaptee: `LegacySmsClient` có `sendSms(String phoneWithCountryCode, String text, int languageCode)`.
4. `LegacySmsClient` nhận số theo định dạng `+84xxxxxxxxx`.
5. Nếu số bắt đầu bằng `0`, adapter phải đổi thành `+84` bằng cách bỏ số `0` đầu tiên.
6. `Locale("vi")` ánh xạ sang `1`, `Locale("en")` ánh xạ sang `2`, các locale khác dùng `0`.
7. Adapter trả về `NotificationResult` gồm `trackingId` và `delivered`.
8. `LegacySmsClient` nhận `-1` làm mã lỗi và trả về `null` thay cho tracking ID.

### Khung code

```java
// src/main/java/adapter/Notifications.java
package adapter;

import java.util.Locale;
import java.util.Objects;

public final class Notifications {
    public record Notification(String phoneNumber, String message, Locale locale) {}
    public record NotificationResult(String trackingId, boolean delivered) {}

    public interface NotificationService {
        NotificationResult send(Notification notification);
    }

    public static class LegacySmsClient {
        public String sendSms(String phoneWithCountryCode, String text, int languageCode) {
            if (phoneWithCountryCode == null || text == null || languageCode == -1) {
                return null;
            }
            return "SMS-" + phoneWithCountryCode.hashCode();
        }
    }

    // TODO: triển khai LegacySmsAdapter
}
```

### Unit test cần vượt qua

```java
// src/test/java/adapter/NotificationsTest.java
package adapter;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import adapter.Notifications.*;

class NotificationsTest {
    static class RecordingLegacySmsClient extends LegacySmsClient {
        String phone;
        String text;
        int languageCode;
        boolean called;

        @Override
        public String sendSms(String phone, String text, int languageCode) {
            this.phone = phone;
            this.text = text;
            this.languageCode = languageCode;
            this.called = true;
            return "SMS-123";
        }
    }

    @Test
    void adapterChuyenSo0ThanhMaQuocGia() {
        var legacy = new RecordingLegacySmsClient();
        var sut = new LegacySmsAdapter(legacy);

        sut.send(new Notification("0987654321", "Xin chao", Locale.forLanguageTag("vi")));

        assertEquals("+84987654321", legacy.phone);
        assertEquals("Xin chao", legacy.text);
        assertEquals(1, legacy.languageCode);
    }

    @ParameterizedTest
    @CsvSource({
        "vi, 1",
        "en, 2",
        "ja, 0"
    })
    void adapterChuyenLocale(String language, int expected) {
        var legacy = new RecordingLegacySmsClient();
        var sut = new LegacySmsAdapter(legacy);

        sut.send(new Notification("+84987654321", "Hello",
            Locale.forLanguageTag(language)));

        assertEquals(expected, legacy.languageCode);
    }

    @Test
    void traVeDeliveredFalseKhiLegacyKhongTraTrackingId() {
        var sut = new LegacySmsAdapter(new LegacySmsClient());
        var result = sut.send(new Notification("  ", "Hello", Locale.ENGLISH));

        assertEquals(new NotificationResult(null, false), result);
    }
}
```

### Thử thách thêm

- Thêm OTP SMS với cùng `NotificationService` nhưng adapter thêm tiền tố nội dung.
- Viết adapter cho email để client dùng chung danh sách `NotificationService`.
- Viết unit test để bảo đảm adapter không gọi adaptee khi số điện thoại trống.

### Lời giải tham khảo

Hãy tự làm trước khi xem.

Đặt lớp này vào trong `Notifications`, thay cho phần TODO:

```java
public static class LegacySmsAdapter implements NotificationService {
    private final LegacySmsClient legacy;

    public LegacySmsAdapter(LegacySmsClient legacy) {
        this.legacy = Objects.requireNonNull(legacy);
    }

    @Override
    public NotificationResult send(Notification notification) {
        Objects.requireNonNull(notification);

        if (notification.phoneNumber() == null
            || notification.phoneNumber().isBlank()) {
            return new NotificationResult(null, false);
        }

        String phone = notification.phoneNumber().trim();
        if (phone.startsWith("0")) {
            phone = "+84" + phone.substring(1);
        } else if (!phone.startsWith("+")) {
            phone = "+84" + phone;
        }

        int languageCode = switch (notification.locale().getLanguage()) {
            case "vi" -> 1;
            case "en" -> 2;
            default -> 0;
        };

        String trackingId = legacy.sendSms(
            phone, notification.message(), languageCode);
        return new NotificationResult(trackingId, trackingId != null);
    }
}
```
