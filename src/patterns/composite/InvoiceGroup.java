package patterns.composite;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class InvoiceGroup implements InvoiceComponent {

    private final String groupName;
    private final List<InvoiceComponent> components;

    public InvoiceGroup(String groupName,
                        List<InvoiceComponent> components) {

        if (groupName == null || groupName.trim().isEmpty())
            throw new IllegalArgumentException(
                "Group name cannot be empty.");

        if (components == null || components.isEmpty())
            throw new IllegalArgumentException(
                "Group must contain at least one component.");

        for (InvoiceComponent component : components) {
            if (component == null)
                throw new IllegalArgumentException(
                    "Component cannot be null.");
        }

        this.groupName = groupName;

        // Copy so the caller's list can't change this group later
        this.components =
            Collections.unmodifiableList(new ArrayList<>(components));
    }

    @Override
    public BigDecimal getTotal() {

        BigDecimal total = BigDecimal.ZERO;

        for (InvoiceComponent component : components) {
            total = total.add(component.getTotal());
        }

        return total;
    }

    public String getGroupName() {
        return groupName;
    }

    public List<InvoiceComponent> getComponents() {
        return components;
    }
}