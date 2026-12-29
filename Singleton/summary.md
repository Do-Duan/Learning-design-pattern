# Singleton Pattern

## Ý tưởng chính

Singleton là pattern khởi tạo giúp một lớp có một đối tượng dùng chung trong phạm vi một class loader và cung cấp điểm truy cập đến đối tượng đó.

## Các thành phần

| Thành phần | Vai trò | Ví dụ |
| --- | --- | --- |
| Singleton | Lớp quản lý đối tượng duy nhất | `AppSettings` |
| Constructor private | Hạn chế tạo đối tượng từ bên ngoài | `AppSettings()` |
| Instance | Đối tượng dùng chung | `Holder.INSTANCE` |
| Accessor | Trả về đối tượng dùng chung | `getInstance()` |

## Trước và sau

- Trước khi dùng Singleton, mỗi lần `new AppSettings()` tạo một đối tượng riêng; giao diện có thể đọc các chủ đề khác nhau.
- Sau khi dùng Singleton, các nơi gọi `getInstance()` nhận cùng một đối tượng và cùng đọc chủ đề đã cập nhật.

## Khi nào dùng

- Khi ứng dụng thực sự cần một đối tượng dùng chung trong cùng phạm vi chạy.
- Cân nhắc truyền đối tượng qua constructor nếu cần thay thế cấu hình độc lập khi kiểm thử.
- Tránh dùng Singleton cho dữ liệu riêng của từng người dùng hoặc từng phiên.

## File minh họa

- [Trước khi dùng pattern](Non_pattern/AppSettings.java)
- [Sau khi dùng pattern](Pattern/AppSettings.java)
