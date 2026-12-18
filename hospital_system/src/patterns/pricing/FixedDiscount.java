package patterns.pricing;

import java.math.BigDecimal;

public class FixedDiscount implements DiscountStrategy {

    private final BigDecimal discountAmount;

    public FixedDiscount(BigDecimal discountAmount) {

        if (discountAmount == null ||
                discountAmount.compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException("Invalid discount amount.");
        }

        this.discountAmount = discountAmount;
    }

    @Override
    public BigDecimal calculateDiscount(BigDecimal subtotal) {

        if (subtotal == null || subtotal.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Invalid subtotal.");
        }

        // Discount cannot exceed the subtotal
        return discountAmount.min(subtotal);
    }
}
