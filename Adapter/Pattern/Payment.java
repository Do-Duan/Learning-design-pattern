public class Payment {
    // Target: giao diện mà CheckoutService muốn dùng.
    interface PaymentGateway {
        void pay(String account, long amountVnd);
    }

    // Adaptee: API cũ.
    static class LegacyPaymentService {
        void createCharge(String account, long amountInMinorUnits) {
            System.out.println("Charged " + amountInMinorUnits + " to " + account);
        }
    }

    // Adapter: chuyển lời gọi mới sang API cũ.
    static class LegacyPaymentAdapter implements PaymentGateway {
        private final LegacyPaymentService legacy;

        LegacyPaymentAdapter(LegacyPaymentService legacy) {
            this.legacy = legacy;
        }

        @Override
        public void pay(String account, long amountVnd) {
            legacy.createCharge(account, amountVnd * 100);
        }
    }

    static class CheckoutService {
        private final PaymentGateway gateway;

        CheckoutService(PaymentGateway gateway) {
            this.gateway = gateway;
        }

        void checkout(String account, long amountVnd) {
            gateway.pay(account, amountVnd);
        }
    }

    public static void main(String[] args) {
        PaymentGateway gateway = new LegacyPaymentAdapter(new LegacyPaymentService());
        new CheckoutService(gateway).checkout("ACC-1", 50_000);
    }
}
