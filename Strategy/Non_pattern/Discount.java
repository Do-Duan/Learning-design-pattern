
import java.time.LocalDate;
import java.util.*;

public class Discount{
    public record Cart(long subtotal, boolean vip, LocalDate date) {}
    public record DiscountResult(String name, long amount) {}

    public static class DiscountEngine {
        DiscountResult dr = new DiscountResult();
        public DiscountResult best(Cart cart){
            if(cart.vip){
                dr.amount = cart.subtotal * 0.9;
            }if(cart.subtotal >= 500000){
                dr.amount = cart.subtotal - 50000;
            }
        }
    }
}