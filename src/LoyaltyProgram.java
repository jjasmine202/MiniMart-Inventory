import java.util.Arrays;
import java.util.List;

public class LoyaltyProgram {

    private static final List<String> VALID_IDS = Arrays.asList("LC-001", "LC-002", "LC-003", "LC-004", "LC-005");
    private static final int DISCOUNT_PERCENT = 5;

    public static boolean isValid(String id) {
        if(id == null) {
            return false;
        }
        for(String validId : VALID_IDS) {
            if(validId.equalsIgnoreCase(id.trim())) {
                return true;
            }
        } return false;
    }

    //discount in pesos, rounded to centavos
    public static double discountFor(double subtotal) {
        return Math.round(subtotal * DISCOUNT_PERCENT) / 100.0;
    }
}