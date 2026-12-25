
Strategy đóng gói nhiều thuật toán hoặc cách thực hiện cùng một nhiệm vụ thành các lớp có giao diện chung, giúp Context thay đổi linh hoạt trong lúc chạy.  
Các thuật toán cụ thể có thể được chọn, thay thế hoặc đăng ký độc lập mà không cần sửa code sử dụng, nhờ đó tuân thủ nguyên tắc mở rộng mà không sửa.  
Pattern phù hợp cho các chuỗi `if/switch` nhiều lựa chọn và cần kiểm thử riêng từng thuật toán, nhưng không cần thiết với trường hợp quá đơn giản.