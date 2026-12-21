package patterns.composite;

import java.io.Serializable;
import java.math.BigDecimal;

public interface InvoiceComponent extends Serializable {
    BigDecimal getTotal();
}
