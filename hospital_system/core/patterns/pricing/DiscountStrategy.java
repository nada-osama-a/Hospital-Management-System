package patterns.pricing;

import java.io.Serializable;
import java.math.BigDecimal;

public interface DiscountStrategy extends Serializable{
    BigDecimal calculateDiscount(BigDecimal subtotal);
}
