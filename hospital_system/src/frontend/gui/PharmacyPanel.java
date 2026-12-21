package gui;
import model.Common.*;
import model.Patient.*;
import model.Pharmacy.*;
import model.User.*;
import service.PharmacyService;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class PharmacyPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final User actor;
    private final PharmacyService pharmacy;
    private final boolean canEdit;

    private final DefaultTableModel stockModel = AppTheme.readOnlyModel(
            "ID", "Medication", "Price", "In stock", "Reorder at", "Status", "Expiry");
    private final JTable stockTable = new JTable(stockModel);
    private final TableRowSorter<DefaultTableModel> stockSorter = new TableRowSorter<>(stockModel);

    private final DefaultTableModel rxModel = AppTheme.readOnlyModel(
            "Prescription", "Medication", "Dosage", "Prescribed",
            "Dispensed", "Remaining", "Status");
    private final JTable rxTable = new JTable(rxModel);

    private final JTextField search = new JTextField(16);
    private final JCheckBox lowOnly = new JCheckBox("Low / out of stock only");
    private final JLabel banner = new JLabel(" ");
    private final JButton addStockBtn = AppTheme.primaryButton("+ Add stock");
    private final JButton dispenseBtn = AppTheme.primaryButton("Dispense...");

    private List<Medication> medications = new ArrayList<>();
    private List<Prescription> pending = new ArrayList<>();

    public PharmacyPanel(User actor, PharmacyService pharmacy) {
        this.actor = actor;
        this.pharmacy = pharmacy;
        this.canEdit = actor != null
                && (actor.getRole() == Role.ADMIN
                        || actor.getRole() == Role.PHARMACIST);

        setLayout(new BorderLayout(0, 12));
        setBackground(AppTheme.BG);
        setBorder(new EmptyBorder(16, 16, 16, 16));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);

        addStockBtn.setEnabled(canEdit);
        dispenseBtn.setEnabled(canEdit);
        if (!canEdit) {
            addStockBtn.setToolTipText("Only pharmacists and admins can change stock.");
            dispenseBtn.setToolTipText("Only pharmacists and admins can dispense.");
        }

        refresh();
    }

    private JComponent buildHeader() {
        JPanel header = AppTheme.transparent(new BorderLayout(12, 0));

        JPanel left = AppTheme.transparent(new GridLayout(0, 1, 0, 4));
        left.add(AppTheme.title("Pharmacy & Inventory"));
        banner.setFont(AppTheme.BOLD);
        left.add(banner);
        header.add(left, BorderLayout.WEST);

        JPanel right = AppTheme.transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        search.setToolTipText("Search by medication ID or name");
        search.getAccessibleContext().setAccessibleName("Search medications");
        lowOnly.setOpaque(false);
        lowOnly.setFont(AppTheme.BASE);
        JButton refreshBtn = AppTheme.secondaryButton("Refresh");

        right.add(new JLabel("Search:"));
        right.add(search);
        right.add(lowOnly);
        right.add(addStockBtn);
        if (canEdit) {
            JButton addMedicationBtn = AppTheme.primaryButton("Add medication");
            addMedicationBtn.addActionListener(e -> addMedication());
            right.add(addMedicationBtn);
        }
        right.add(refreshBtn);
        header.add(right, BorderLayout.EAST);

        AppTheme.onTextChange(search, this::applyFilter);
        lowOnly.addActionListener(e -> applyFilter());
        addStockBtn.addActionListener(e -> addStock());
        refreshBtn.addActionListener(e -> refresh());

        return header;
    }

    private JComponent buildBody() {
        AppTheme.styleTable(stockTable);
        stockTable.setRowSorter(stockSorter);
        stockTable.getColumnModel().getColumn(5)
                .setCellRenderer(new AppTheme.StatusRenderer());

        AppTheme.styleTable(rxTable);
        rxTable.setAutoCreateRowSorter(true);
        rxTable.getColumnModel().getColumn(6)
                .setCellRenderer(new AppTheme.StatusRenderer());

        JPanel stockCard = AppTheme.card(new BorderLayout(0, 8));
        stockCard.add(AppTheme.sectionTitle("Medication stock"), BorderLayout.NORTH);
        stockCard.add(AppTheme.withEmptyState(stockTable,
                "No medications match. Try clearing the search."), BorderLayout.CENTER);

        JPanel rxCard = AppTheme.card(new BorderLayout(0, 8));
        JPanel rxHeader = AppTheme.transparent(new BorderLayout());
        rxHeader.add(AppTheme.sectionTitle("Pending prescriptions"), BorderLayout.WEST);
        JPanel rxActions = AppTheme.transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        if (canEdit) {
            JButton rejectBtn = AppTheme.secondaryButton("Reject");
            rejectBtn.addActionListener(e -> reject());
            rxActions.add(rejectBtn);
        }
        rxActions.add(dispenseBtn);
        rxHeader.add(rxActions, BorderLayout.EAST);
        rxCard.add(rxHeader, BorderLayout.NORTH);
        rxCard.add(AppTheme.withEmptyState(rxTable,
                "No pending prescriptions. Nothing to dispense right now."),
                BorderLayout.CENTER);

        dispenseBtn.addActionListener(e -> dispense());

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, stockCard, rxCard);
        split.setResizeWeight(0.55);
        split.setBorder(null);
        split.setOpaque(false);
        return split;
    }

    @Override
    public void refresh() {
        try {
            medications = new ArrayList<>(pharmacy.getAllMedications());
            pending = new ArrayList<>(pharmacy.getPendingPrescriptions());
        } catch (Exception e) {
            AppTheme.error(this, "Could not load pharmacy data: " + e.getMessage());
            return;
        }

        stockModel.setRowCount(0);
        int low = 0;
        int out = 0;

        for (Medication m : medications) {
            String status = m.getStockStatus().name();
            if ("LOW_STOCK".equals(status)) {
                low++;
            } else if ("OUT_OF_STOCK".equals(status)) {
                out++;
            }

            String expiry = m.getExpiryDate() == null ? "-"
                    : m.getExpiryDate() + (m.isExpired() ? " (expired)" : "");

            stockModel.addRow(new Object[] {
                    m.getMedicationId(), m.getName(), m.getPrice(),
                    m.getQuantity(), m.getReorderLevel(), status, expiry });
        }

        rxModel.setRowCount(0);
        for (Prescription p : pending) {
            rxModel.addRow(new Object[] {
                    p.getId(), p.getMedicationName(), p.getDosage(),
                    p.getQuantity(), p.getDispensedQuantity(),
                    p.getRemainingQuantity(), p.getStatus().name() });
        }

        if (low + out == 0) {
            banner.setForeground(AppTheme.SUCCESS);
            banner.setText("All medications are above their reorder level.");
        } else {
            banner.setForeground(AppTheme.DANGER);
            banner.setText("Attention: " + low + " low-stock and " + out
                    + " out-of-stock medication(s). Please reorder.");
        }

        applyFilter();
    }

    private void applyFilter() {
        final String text = search.getText().trim().toLowerCase();
        final boolean lowOnlyOn = lowOnly.isSelected();

        stockSorter.setRowFilter(new RowFilter<Object, Object>() {
            @Override
            public boolean include(Entry<?, ?> entry) {
                if (lowOnlyOn && "IN_STOCK".equals(entry.getStringValue(5))) {
                    return false;
                }
                if (text.isEmpty()) {
                    return true;
                }
                return entry.getStringValue(0).toLowerCase().contains(text)
                        || entry.getStringValue(1).toLowerCase().contains(text);
            }
        });
    }

    private Medication selectedMedication() {
        int row = stockTable.getSelectedRow();
        if (row < 0) {
            return null;
        }
        return medications.get(stockTable.convertRowIndexToModel(row));
    }

    private Prescription selectedPrescription() {
        int row = rxTable.getSelectedRow();
        if (row < 0) {
            return null;
        }
        return pending.get(rxTable.convertRowIndexToModel(row));
    }

    private void addStock() {
        Medication med = selectedMedication();
        if (med == null) {
            AppTheme.warn(this, "Select a medication in the stock table first.");
            return;
        }

        JSpinner amount = new JSpinner(new SpinnerNumberModel(10, 1, 100000, 1));
        amount.getAccessibleContext().setAccessibleName("Quantity to add");

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.add(new JLabel(med.getName() + " (current stock: "
                + med.getQuantity() + ")"));
        form.add(new JLabel("Quantity to add:"));
        form.add(amount);

        int choice = JOptionPane.showConfirmDialog(this, form, "Add stock",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        int qty = (Integer) amount.getValue();
        try {
            pharmacy.addStock(actor, med.getMedicationId(), qty);
            refresh();
            AppTheme.info(this, "Added " + qty + " unit(s) of " + med.getName() + ".");
        } catch (Exception e) {
            AppTheme.error(this, "Could not add stock: " + e.getMessage());
        }
    }

    private void dispense() {
        Prescription rx = selectedPrescription();
        if (rx == null) {
            AppTheme.warn(this, "Select a prescription to dispense first.");
            return;
        }

        Medication med = null;
        for (Medication m : medications) {
            if (m.getMedicationId().equals(rx.getMedicationId())) {
                med = m;
                break;
            }
        }

        if (med == null) {
            AppTheme.error(this, "This medication is not in the inventory.");
            return;
        }
        if (med.isExpired()) {
            AppTheme.error(this, med.getName() + " is expired and cannot be dispensed.");
            return;
        }
        if (med.getQuantity() == 0) {
            AppTheme.error(this, med.getName() + " is out of stock. "
                    + "The prescription stays pending until stock is added.");
            return;
        }

        int remaining = rx.getRemainingQuantity();
        int max = Math.min(remaining, med.getQuantity());

        JSpinner qty = new JSpinner(new SpinnerNumberModel(max, 1, max, 1));
        qty.getAccessibleContext().setAccessibleName("Quantity to dispense");

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.add(new JLabel(rx.getMedicationName() + " - " + rx.getDosage()));
        form.add(new JLabel("Still to dispense: " + remaining
                + "   |   In stock: " + med.getQuantity()));
        if (max < remaining) {
            JLabel note = new JLabel("Not enough stock for the full amount: "
                    + "this will be a partial fulfilment.");
            note.setForeground(AppTheme.WARNING);
            form.add(note);
        }
        form.add(new JLabel("Quantity to dispense now:"));
        form.add(qty);

        int choice = JOptionPane.showConfirmDialog(this, form, "Dispense medication",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        int amount = (Integer) qty.getValue();
        try {
            pharmacy.dispense(actor, rx.getId(), amount);
            refresh();
            AppTheme.info(this, "Dispensed " + amount + " x " + rx.getMedicationName() + ".");
        } catch (Exception e) {
            refresh();
            AppTheme.error(this, "Could not dispense: " + e.getMessage());
        }
    }

    private void addMedication() {
        JTextField id = new JTextField();
        JTextField name = new JTextField();
        JTextField price = new JTextField();
        JTextField quantity = new JTextField("0");
        JTextField reorder = new JTextField("10");
        JTextField expiry = new JTextField(java.time.LocalDate.now().plusYears(1).toString());
        Object[] form = {"ID:", id, "Name:", name, "Price:", price, "Quantity:", quantity,
            "Reorder level:", reorder, "Expiry (YYYY-MM-DD):", expiry};
        if (JOptionPane.showConfirmDialog(this, form, "Add medication",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            pharmacy.addMedication(actor, new Medication(id.getText().trim(), name.getText().trim(),
                    new java.math.BigDecimal(price.getText().trim()),
                    Integer.parseInt(quantity.getText().trim()),
                    Integer.parseInt(reorder.getText().trim()),
                    java.time.LocalDate.parse(expiry.getText().trim())));
            refresh();
        } catch (NumberFormatException e) {
            AppTheme.warn(this, "Price, quantity and reorder level must be numbers.");
        } catch (Exception e) {
            AppTheme.error(this, "Could not add the medication: " + e.getMessage());
        }
    }

    private void reject() {
        Prescription rx = selectedPrescription();
        if (rx == null) {
            AppTheme.warn(this, "Select a prescription to reject first.");
            return;
        }
        if (!AppTheme.confirm(this, "Reject the prescription for " + rx.getMedicationName() + "?")) {
            return;
        }
        try {
            pharmacy.reject(actor, rx.getId());
            refresh();
        } catch (Exception e) {
            AppTheme.error(this, "Could not reject: " + e.getMessage());
        }
    }
}
