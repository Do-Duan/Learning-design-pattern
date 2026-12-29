# Design Pattern: Singleton (Java)

Tài liệu học tập, soạn ngày 29/12/2026

**Singleton** là pattern khởi tạo đảm bảo một lớp chỉ có một đối tượng được truy cập qua điểm dùng chung trong phạm vi class loader.

## 1. Ví dụ thực tế, unit test và code sample

### Ví dụ đời thường

Trong một ứng dụng desktop, thanh công cụ và trang cài đặt cùng đọc chủ đề giao diện. Nếu mỗi nơi tự tạo một bộ cài đặt, đổi sang chế độ tối ở một nơi sẽ không cập nhật đối tượng ở nơi kia.

| Thành phần | Vai trò | Trong ví dụ |
| --- | --- | --- |
| Singleton | Quản lý đối tượng dùng chung | `AppSettings` |
| Constructor private | Hạn chế việc tạo đối tượng từ bên ngoài | `AppSettings()` |
| Accessor | Trả về đối tượng duy nhất | `getInstance()` |
| Holder | Khởi tạo đối tượng khi được truy cập lần đầu | `Holder.INSTANCE` |

### Vấn đề khi chưa dùng pattern

```java
AppSettings first = new AppSettings();
AppSettings second = new AppSettings();
first.setTheme("dark");
// second vẫn có theme là "light".
```

### Code sample

```java
public final class AppSettings {
    private String theme = "light";
    private AppSettings() {}

    private static class Holder {
        private static final AppSettings INSTANCE = new AppSettings();
    }

    public static AppSettings getInstance() {
        return Holder.INSTANCE;
    }

    public synchronized String getTheme() { return theme; }
    public synchronized void setTheme(String theme) { this.theme = theme; }
}
```

Java khởi tạo lớp Holder khi trường của nó được truy cập lần đầu. Cơ chế khởi tạo lớp đảm bảo các lời gọi đồng thời nhận cùng đối tượng. Các phương thức synchronized bảo vệ việc đọc và ghi theme.

### Cách dùng unit test

Ví dụ JUnit 5 sau kiểm tra hai lời gọi trả về cùng tham chiếu và trạng thái được chia sẻ:

```java
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AppSettingsTest {
    @Test
    void sharesInstanceAndTheme() {
        AppSettings first = AppSettings.getInstance();
        AppSettings second = AppSettings.getInstance();
        String previous = first.getTheme();
        try {
            assertSame(first, second);
            first.setTheme("dark");
            assertEquals("dark", second.getTheme());
        } finally {
            first.setTheme(previous);
        }
    }
}
```

Tránh chạy song song các test cùng thay đổi trạng thái Singleton nếu chưa có cơ chế cô lập.

### Khi nào nên và không nên dùng

- Nên cân nhắc khi ứng dụng cần một đối tượng dùng chung có vòng đời rõ ràng.
- Tránh dùng cho trạng thái theo người dùng hoặc phiên làm việc.
- Truyền phụ thuộc qua constructor khi cần thay thế đối tượng dễ dàng trong test.

## 2. Ví dụ trong Java và Spring

Trong Spring, bean mặc định có scope singleton: mỗi container quản lý một instance cho mỗi định nghĩa bean. Có thể dùng constructor injection để các lớp nhận cùng bean.

```java
import org.springframework.stereotype.Component;

@Component
public class DisplayPreferences {
    public String defaultTheme() { return "light"; }
}
```

Lớp sử dụng nhận `DisplayPreferences` qua constructor. Hai container độc lập có thể tạo hai instance riêng.

## 3. Bài tập nâng cao: bộ đếm lượt mở ứng dụng

### Đề bài

Tạo `LaunchCounter` dùng Singleton. Mỗi lần gọi `increment()` tăng số lượt lên một; `getCount()` trả về số hiện tại. Đảm bảo nhiều luồng có thể tăng bộ đếm mà không mất lượt.

### Khung code

```java
public final class LaunchCounter {
    private LaunchCounter() {}
    // TODO: lưu instance và trạng thái
    // TODO: getInstance(), increment(), getCount()
}
```

### Unit test cần vượt qua

- Hai lần gọi `getInstance()` trả về cùng tham chiếu.
- Sau hai lần tăng, bộ đếm tăng thêm 2 so với giá trị ban đầu.
- Khi nhiều luồng cùng tăng, tổng số lượt bằng số lần gọi.

### Thử thách thêm

So sánh `synchronized` với `AtomicInteger` cho bộ đếm.

### Lời giải tham khảo

```java
import java.util.concurrent.atomic.AtomicInteger;

public final class LaunchCounter {
    private final AtomicInteger count = new AtomicInteger();
    private LaunchCounter() {}

    private static class Holder {
        private static final LaunchCounter INSTANCE = new LaunchCounter();
    }

    public static LaunchCounter getInstance() { return Holder.INSTANCE; }
    public int increment() { return count.incrementAndGet(); }
    public int getCount() { return count.get(); }
}
```
