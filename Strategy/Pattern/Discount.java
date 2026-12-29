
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

    public static class VipDiscount implements DiscountStrategy{
        @Override
        public String name(){
            return "VIP Discount";
        }
        
        public long discount(Cart cart){
            if(cart.vip){
                return cart.subtotal * 0.9;
            }
            return 0;
        }
    }

    public static class BigOrderDiscount implements DiscountStrategy{
        @Override
        public String name(){
            return "Big Order Discount";
        }
        
        public long discount(Cart cart){
            if(cart.subtotal >= 500000){
                return cart.subtotal - 50000;
            }
            return 0;
        }
    }

    public static class DoubleDayDiscount implements DiscountStrategy{
        @Override
        public String name(){
            return "Double Day Discount";
        }
        
        public long discount(Cart cart){
            if(cart.date.getDayOfMonth() == 2 && cart.date.getMonthValue() == 2){
                return cart.subtotal * 0.8;
            }
            return 0;
        }
    }


 
    public static class DiscountEngine {
        private final List<DiscountStrategy> strategies;

        public DiscountEngine(List<DiscountStrategy> strategies) {
            this.strategies = strategies;
        }

        public DiscountResult best(Cart cart) {
            DiscountStrategy bestStrategy = null;
            long bestDiscount = 0;

            for (DiscountStrategy strategy : strategies) {
                long discount = strategy.discount(cart);
                if (discount > bestDiscount) {
                    bestDiscount = discount;
                    bestStrategy = strategy;
                }
            }

            if (bestStrategy == null) {
                throw new UnsupportedOperationException("No discount strategy applicable for the given cart.");
            }

            return new DiscountResult(bestStrategy.name(), bestDiscount);
        }
    }
}