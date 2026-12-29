public class Payment {
    // API cũ: nhận số tiền theo đơn vị nhỏ (1 VND = 100 đơn vị trong ví dụ).
    static class LegacyPaymentService {
        void createCharge(String account, long amountInMinorUnits) {
            System.out.println("Charged " + amountInMinorUnits + " to " + account);
        }
    }

    static class CheckoutService {
        private final LegacyPaymentService legacy = new LegacyPaymentService();

        void checkout(String account, long amountVnd) {
            // Checkout phải biết cách gọi API cũ và đổi đơn vị.
            legacy.createCharge(account, amountVnd * 100);
        }
    }

    public static void main(String[] args) {
        new CheckoutService().checkout("ACC-1", 50_000);
    }
}
