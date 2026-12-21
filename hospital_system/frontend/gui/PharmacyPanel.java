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

/**
 * Pharmacy and Inventory screen: medication stock table with reorder
 * indicators, "Add stock" dialog, and a panel to dispense pending
 * prescriptions (full or partial).
 *
 * It only talks to PharmacyService, never to repositories.
 *
 * Methods this screen expects on PharmacyService:
 * List<Medication> getAllMedications()
 * List<Prescription> getPendingPrescriptions()
 * void addStock(User actor, String medicationId, int amount)
 * void dispense(User actor, String prescriptionId, int quantity)
 */
public class PharmacyPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private final User actor;
    private final PharmacyService pharmacy;
    private final boolean canEdit;

    private final DefaultTableModel stockModel = Theme.readOnlyModel(
            "ID", "Medication", "Price", "In stock", "Reorder at", "Status", "Expiry");
    private final JTable stockTable = new JTable(stockModel);
    private final TableRowSorter<DefaultTableModel> stockSorter = new TableRowSorter<>(stockModel);

    private final DefaultTableModel rxModel = Theme.readOnlyModel(
            "Prescription", "Medication", "Dosage", "Prescribed",
            "Dispensed", "Remaining", "Status");
    private final JTable rxTable = new JTable(rxModel);

    private final JTextField search = new JTextField(16);
    private final JCheckBox lowOnly = new JCheckBox("Low / out of stock only");
    private final JLabel banner = new JLabel(" ");
    private final JButton addStockBtn = Theme.primaryButton("+ Add stock");
    private final JButton dispenseBtn = Theme.primaryButton("Dispense...");

    private List<Medication> medications = new ArrayList<>();
    private List<Prescription> pending = new ArrayList<>();

    public PharmacyPanel(User actor, PharmacyService pharmacy) {
        this.actor = actor;
        this.pharmacy = pharmacy;
        this.canEdit = actor != null
                && (actor.getRole() == Role.ADMIN
                        || actor.getRole() == Role.PHARMACIST);

        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG);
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

    // ---------------------------------------------------------------- layout

    private JComponent buildHeader() {
        JPanel header = Theme.transparent(new BorderLayout(12, 0));

        JPanel left = Theme.transparent(new GridLayout(0, 1, 0, 4));
        left.add(Theme.title("Pharmacy & Inventory"));
        banner.setFont(Theme.BOLD);
        left.add(banner);
        header.add(left, BorderLayout.WEST);

        JPanel right = Theme.transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        search.setToolTipText("Search by medication ID or name");
        search.getAccessibleContext().setAccessibleName("Search medications");
        lowOnly.setOpaque(false);
        lowOnly.setFont(Theme.BASE);
        JButton refreshBtn = Theme.secondaryButton("Refresh");

        right.add(new JLabel("Search:"));
        right.add(search);
        right.add(lowOnly);
        right.add(addStockBtn);
        right.add(refreshBtn);
        header.add(right, BorderLayout.EAST);

        Theme.onTextChange(search, this::applyFilter);
        lowOnly.addActionListener(e -> applyFilter());
        addStockBtn.addActionListener(e -> addStock());
        refreshBtn.addActionListener(e -> refresh());

        return header;
    }

    private JComponent buildBody() {
        Theme.styleTable(stockTable);
        stockTable.setRowSorter(stockSorter);
        stockTable.getColumnModel().getColumn(5)
                .setCellRenderer(new Theme.StatusRenderer());

        Theme.styleTable(rxTable);
        rxTable.setAutoCreateRowSorter(true);
        rxTable.getColumnModel().getColumn(6)
                .setCellRenderer(new Theme.StatusRenderer());

        JPanel stockCard = Theme.card(new BorderLayout(0, 8));
        stockCard.add(Theme.sectionTitle("Medication stock"), BorderLayout.NORTH);
        stockCard.add(Theme.withEmptyState(stockTable,
                "No medications match. Try clearing the search."), BorderLayout.CENTER);

        JPanel rxCard = Theme.card(new BorderLayout(0, 8));
        JPanel rxHeader = Theme.transparent(new BorderLayout());
        rxHeader.add(Theme.sectionTitle("Pending prescriptions"), BorderLayout.WEST);
        rxHeader.add(dispenseBtn, BorderLayout.EAST);
        rxCard.add(rxHeader, BorderLayout.NORTH);
        rxCard.add(Theme.withEmptyState(rxTable,
                "No pending prescriptions. Nothing to dispense right now."),
                BorderLayout.CENTER);

        dispenseBtn.addActionListener(e -> dispense());

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, stockCard, rxCard);
        split.setResizeWeight(0.55);
        split.setBorder(null);
        split.setOpaque(false);
        return split;
    }

    // ---------------------------------------------------------------- data

    @Override
    public void refresh() {
        try {
            medications = new ArrayList<>(pharmacy.getAllMedications());
            pending = new ArrayList<>(pharmacy.getPendingPrescriptions());
        } catch (Exception e) {
            Theme.error(this, "Could not load pharmacy data: " + e.getMessage());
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
            banner.setForeground(Theme.SUCCESS);
            banner.setText("All medications are above their reorder level.");
        } else {
            banner.setForeground(Theme.DANGER);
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

    // ---------------------------------------------------------------- actions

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
            Theme.warn(this, "Select a medication in the stock table first.");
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
            Theme.info(this, "Added " + qty + " unit(s) of " + med.getName() + ".");
        } catch (Exception e) {
            Theme.error(this, "Could not add stock: " + e.getMessage());
        }
    }

    private void dispense() {
        Prescription rx = selectedPrescription();
        if (rx == null) {
            Theme.warn(this, "Select a prescription to dispense first.");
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
            Theme.error(this, "This medication is not in the inventory.");
            return;
        }
        if (med.isExpired()) {
            Theme.error(this, med.getName() + " is expired and cannot be dispensed.");
            return;
        }
        if (med.getQuantity() == 0) {
            Theme.error(this, med.getName() + " is out of stock. "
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
            note.setForeground(Theme.WARNING);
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
            Theme.info(this, "Dispensed " + amount + " x " + rx.getMedicationName() + ".");
        } catch (Exception e) {
            // Stock may have changed since this screen was loaded
            refresh();
            Theme.error(this, "Could not dispense: " + e.getMessage());
        }
    }
}