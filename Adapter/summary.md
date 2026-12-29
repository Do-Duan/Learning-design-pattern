# Adapter Pattern

## Ý tưởng chính

Adapter là pattern cấu trúc giúp hai giao diện không tương thích có thể làm việc cùng nhau. Adapter nhận lời gọi từ client, chuyển đổi rồi gọi API hiện có.

## Các thành phần

| Thành phần | Vai trò | Ví dụ thanh toán |
| --- | --- | --- |
| Target | Giao diện client mong đợi | `PaymentGateway` |
| Adaptee | API có sẵn với cách gọi khác | `LegacyPaymentService` |
| Adapter | Cài đặt Target và chuyển lời gọi sang Adaptee | `LegacyPaymentAdapter` |
| Client | Sử dụng Target | `CheckoutService` |

## Trước và sau

- Trước khi dùng Adapter, `CheckoutService` gọi trực tiếp `createCharge()` và tự đổi đơn vị tiền.
- Sau khi dùng Adapter, `CheckoutService` gọi `PaymentGateway.pay()`. Adapter đổi đơn vị và gọi `createCharge()`.
- Khi đổi nhà cung cấp, có thể viết adapter mới và truyền vào `CheckoutService` qua constructor.

## Khi nào dùng

- Khi cần kết nối thư viện hoặc API cũ với giao diện ứng dụng đang dùng.
- Khi cần gom logic chuyển đổi tham số, định dạng hoặc kết quả vào một chỗ.
- Nếu hai giao diện đã tương thích thì thường không cần Adapter.

## File minh họa

- [Trước khi dùng pattern](Non_pattern/Payment.java)
- [Sau khi dùng pattern](Pattern/Payment.java)
