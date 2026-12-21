package gui;
import model.Billing.*;
import model.User.*;
import patterns.composite.InvoiceComponent;
import patterns.composite.InvoiceGroup;
import patterns.pricing.DiscountStrategy;
import patterns.pricing.FixedDiscount;
import patterns.pricing.NoDiscount;
import patterns.pricing.PercentageDiscount;
import service.BillingService;
import service.ConsultationService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Billing and Payments screen: invoice list (left), itemized invoice with
 * summary and payment history (right), Process Payment and Apply Discount
 * dialogs.
 */
public class BillingPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final User actor;
    private final BillingService billing;
    private final ConsultationService consultations;
    private final boolean canEdit;

    // invoice list
    private final DefaultTableModel invoiceModel = Theme.readOnlyModel(
            "Invoice", "Patient", "Total", "Paid", "Remaining", "Status");
    private final JTable invoiceTable = new JTable(invoiceModel);
    private final TableRowSorter<DefaultTableModel> invoiceSorter = new TableRowSorter<>(invoiceModel);
    private final JTextField search = new JTextField(12);
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[] { "All", "UNPAID", "PARTIALLY_PAID", "PAID" });

    // details
    private final DefaultTableModel itemsModel = Theme.readOnlyModel(
            "Item", "Qty", "Unit price", "Line total");
    private final JTable itemsTable = new JTable(itemsModel);
    private final DefaultTableModel paymentsModel = Theme.readOnlyModel(
            "Payment", "Date", "Method", "Amount");
    private final JTable paymentsTable = new JTable(paymentsModel);

    private final JLabel detailTitle = Theme.sectionTitle("Select an invoice");
    private final JLabel detailStatus = new JLabel(" ");
    private final JLabel subtotalLbl = new JLabel("-");
    private final JLabel discountLbl = new JLabel("-");
    private final JLabel totalLbl = new JLabel("-");
    private final JLabel paidLbl = new JLabel("-");
    private final JLabel remainingLbl = new JLabel("-");

    private final JButton payBtn = Theme.primaryButton("Process payment...");
    private final JButton discountBtn = Theme.secondaryButton("Apply discount...");
    private final JButton newInvoiceBtn = Theme.secondaryButton("+ Invoice from consultation");

    private Integer selectedId = null;

    public BillingPanel(User actor, BillingService billing,
            ConsultationService consultations) {
        this.actor = actor;
        this.billing = billing;
        this.consultations = consultations;
        this.canEdit = actor != null
                && (actor.getRole() == Role.ADMIN
                        || actor.getRole() == Role.ACCOUNTANT);

        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(16, 16, 16, 16));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);

        newInvoiceBtn.setEnabled(canEdit);
        if (!canEdit) {
            payBtn.setToolTipText("Only accountants and admins can record payments.");
            discountBtn.setToolTipText("Only accountants and admins can change discounts.");
        }

        refresh();
    }

    // ---------------------------------------------------------------- layout

    private JComponent buildHeader() {
        JPanel header = Theme.transparent(new BorderLayout(12, 0));
        header.add(Theme.title("Billing & Payments"), BorderLayout.WEST);

        JPanel right = Theme.transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        search.setToolTipText("Search by invoice number or patient ID");
        search.getAccessibleContext().setAccessibleName("Search invoices");
        statusFilter.getAccessibleContext().setAccessibleName("Filter by status");
        JButton refreshBtn = Theme.secondaryButton("Refresh");

        right.add(new JLabel("Search:"));
        right.add(search);
        right.add(new JLabel("Status:"));
        right.add(statusFilter);
        right.add(newInvoiceBtn);
        right.add(refreshBtn);
        header.add(right, BorderLayout.EAST);

        Theme.onTextChange(search, this::applyFilter);
        statusFilter.addActionListener(e -> applyFilter());
        refreshBtn.addActionListener(e -> refresh());
        newInvoiceBtn.addActionListener(e -> createInvoiceFromConsultation());

        return header;
    }

    private JComponent buildBody() {
        // ----- left: invoice list
        Theme.styleTable(invoiceTable);
        invoiceTable.setRowSorter(invoiceSorter);
        invoiceTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        invoiceTable.getColumnModel().getColumn(5)
                .setCellRenderer(new Theme.StatusRenderer());
        invoiceTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelectedInvoice();
            }
        });

        JPanel left = Theme.card(new BorderLayout(0, 8));
        left.add(Theme.sectionTitle("Invoices"), BorderLayout.NORTH);
        left.add(Theme.withEmptyState(invoiceTable,
                "No invoices found."), BorderLayout.CENTER);

        // ----- right: details
        Theme.styleTable(itemsTable);
        Theme.styleTable(paymentsTable);
        paymentsTable.setAutoCreateRowSorter(true);

        JPanel top = Theme.transparent(new BorderLayout(8, 0));
        top.add(detailTitle, BorderLayout.WEST);
        detailStatus.setFont(Theme.BOLD);
        top.add(detailStatus, BorderLayout.EAST);

        JPanel summary = new JPanel(new GridLayout(0, 2, 8, 4));
        summary.setOpaque(false);
        addSummaryRow(summary, "Subtotal", subtotalLbl, false);
        addSummaryRow(summary, "Discount", discountLbl, false);
        addSummaryRow(summary, "Total", totalLbl, true);
        addSummaryRow(summary, "Paid", paidLbl, false);
        addSummaryRow(summary, "Remaining balance", remainingLbl, true);

        JPanel actions = Theme.transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(discountBtn);
        actions.add(payBtn);
        payBtn.addActionListener(e -> processPayment());
        discountBtn.addActionListener(e -> applyDiscount());

        JPanel summaryBox = Theme.transparent(new BorderLayout(0, 8));
        summaryBox.add(summary, BorderLayout.CENTER);
        summaryBox.add(actions, BorderLayout.SOUTH);

        JPanel itemsBox = Theme.transparent(new BorderLayout(0, 6));
        itemsBox.add(Theme.sectionTitle("Invoice items"), BorderLayout.NORTH);
        itemsBox.add(Theme.withEmptyState(itemsTable, "This invoice has no items yet."),
                BorderLayout.CENTER);
        itemsBox.add(summaryBox, BorderLayout.SOUTH);

        JPanel historyBox = Theme.transparent(new BorderLayout(0, 6));
        historyBox.add(Theme.sectionTitle("Payment history"), BorderLayout.NORTH);
        historyBox.add(Theme.withEmptyState(paymentsTable, "No payments recorded."),
                BorderLayout.CENTER);

        JSplitPane rightSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, itemsBox, historyBox);
        rightSplit.setResizeWeight(0.65);
        rightSplit.setBorder(null);
        rightSplit.setOpaque(false);

        JPanel right = Theme.card(new BorderLayout(0, 8));
        right.add(top, BorderLayout.NORTH);
        right.add(rightSplit, BorderLayout.CENTER);

        JSplitPane main = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        main.setResizeWeight(0.38);
        main.setBorder(null);
        main.setOpaque(false);
        return main;
    }

    private void addSummaryRow(JPanel p, String name, JLabel value, boolean strong) {
        JLabel n = new JLabel(name);
        n.setFont(strong ? Theme.BOLD : Theme.BASE);
        n.setForeground(strong ? Theme.TEXT : Theme.MUTED);
        value.setFont(strong ? Theme.BOLD.deriveFont(15f) : Theme.BASE);
        value.setHorizontalAlignment(SwingConstants.RIGHT);
        p.add(n);
        p.add(value);
    }

    // ---------------------------------------------------------------- data

    @Override
    public void refresh() {
        Integer keep = selectedId;
        List<Invoice> invoices;
        try {
            invoices = new ArrayList<>(billing.getAllInvoices());
        } catch (Exception e) {
            Theme.error(this, "Could not load invoices: " + e.getMessage());
            return;
        }

        invoiceModel.setRowCount(0);
        for (Invoice inv : invoices) {
            invoiceModel.addRow(new Object[] {
                    inv.getInvoiceId(), inv.getPatientId(), inv.getTotal(),
                    inv.getPaidAmount(), inv.getRemainingBalance(),
                    inv.getStatus().name() });
        }
        applyFilter();

        if (keep != null) {
            selectInvoice(keep);
        } else {
            showSelectedInvoice();
        }
    }

    private void applyFilter() {
        final String text = search.getText().trim().toLowerCase();
        final String status = (String) statusFilter.getSelectedItem();

        invoiceSorter.setRowFilter(new RowFilter<Object, Object>() {
            @Override
            public boolean include(Entry<?, ?> entry) {
                if (!"All".equals(status) && !status.equals(entry.getStringValue(5))) {
                    return false;
                }
                if (text.isEmpty()) {
                    return true;
                }
                return entry.getStringValue(0).contains(text)
                        || entry.getStringValue(1).toLowerCase().contains(text);
            }
        });
    }

    private void selectInvoice(int invoiceId) {
        for (int viewRow = 0; viewRow < invoiceTable.getRowCount(); viewRow++) {
            int modelRow = invoiceTable.convertRowIndexToModel(viewRow);
            if (((Integer) invoiceModel.getValueAt(modelRow, 0)) == invoiceId) {
                invoiceTable.setRowSelectionInterval(viewRow, viewRow);
                return;
            }
        }
        invoiceTable.clearSelection();
        showSelectedInvoice();
    }

    private Invoice currentInvoice() {
        int row = invoiceTable.getSelectedRow();
        if (row < 0) {
            return null;
        }
        int id = (Integer) invoiceModel.getValueAt(
                invoiceTable.convertRowIndexToModel(row), 0);
        try {
            return billing.findInvoiceById(id);
        } catch (Exception e) {
            Theme.error(this, "Could not load the invoice: " + e.getMessage());
            return null;
        }
    }

    private void showSelectedInvoice() {
        itemsModel.setRowCount(0);
        paymentsModel.setRowCount(0);

        Invoice inv = currentInvoice();
        if (inv == null) {
            selectedId = null;
            detailTitle.setText("Select an invoice");
            detailStatus.setText(" ");
            subtotalLbl.setText("-");
            discountLbl.setText("-");
            totalLbl.setText("-");
            paidLbl.setText("-");
            remainingLbl.setText("-");
            payBtn.setEnabled(false);
            discountBtn.setEnabled(false);
            return;
        }

        selectedId = inv.getInvoiceId();
        detailTitle.setText("Invoice #" + inv.getInvoiceId()
                + "  -  patient " + inv.getPatientId());
        detailStatus.setText(inv.getStatus().name());
        detailStatus.setForeground(Theme.colorForStatus(inv.getStatus().name()));

        for (InvoiceComponent c : inv.getItems()) {
            addItemRows(c, 0);
        }

        subtotalLbl.setText(Theme.money(inv.getSubtotal()));
        discountLbl.setText("- " + Theme.money(inv.getDiscount()));
        totalLbl.setText(Theme.money(inv.getTotal()));
        paidLbl.setText(Theme.money(inv.getPaidAmount()));
        remainingLbl.setText(Theme.money(inv.getRemainingBalance()));
        remainingLbl.setForeground(inv.getRemainingBalance().signum() > 0
                ? Theme.DANGER
                : Theme.SUCCESS);

        try {
            for (Payment p : billing.getPaymentHistory(inv.getInvoiceId())) {
                paymentsModel.addRow(new Object[] {
                        p.getPaymentId(), p.getDate().format(DATE_FMT),
                        p.getPaymentMethod(), p.getAmount() });
            }
        } catch (Exception e) {
            Theme.error(this, "Could not load payment history: " + e.getMessage());
        }

        payBtn.setEnabled(canEdit && inv.getStatus() != InvoiceStatus.PAID);
        discountBtn.setEnabled(canEdit
                && inv.getPaidAmount().signum() == 0);
    }

    /**
     * Items and groups are shown the same way (Composite): groups list their
     * children indented.
     */
    private void addItemRows(InvoiceComponent c, int depth) {
        StringBuilder pad = new StringBuilder();
        for (int i = 0; i < depth; i++) {
            pad.append("      ");
        }

        if (c instanceof InvoiceItem) {
            InvoiceItem item = (InvoiceItem) c;
            itemsModel.addRow(new Object[] {
                    pad + item.getDescription(), item.getQuantity(),
                    item.getUnitPrice(), item.getTotal() });

        } else if (c instanceof InvoiceGroup) {
            InvoiceGroup group = (InvoiceGroup) c;
            itemsModel.addRow(new Object[] {
                    pad + group.getGroupName() + " (group)", null, null, group.getTotal() });
            for (InvoiceComponent child : group.getComponents()) {
                addItemRows(child, depth + 1);
            }

        } else {
            itemsModel.addRow(new Object[] { pad + c.toString(), null, null, c.getTotal() });
        }
    }

    // ---------------------------------------------------------------- actions

    private static BigDecimal parseMoney(String text) {
        try {
            BigDecimal v = new BigDecimal(text.trim().replace(",", ""));
            return v;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void processPayment() {
        Invoice inv = currentInvoice();
        if (inv == null) {
            Theme.warn(this, "Select an invoice first.");
            return;
        }

        int id = inv.getInvoiceId();
        JTextField amount = new JTextField(inv.getRemainingBalance().toPlainString(), 12);
        amount.getAccessibleContext().setAccessibleName("Payment amount");
        JComboBox<String> method = new JComboBox<>(
                new String[] { "Cash", "Card", "Bank transfer", "Insurance" });
        JLabel error = new JLabel(" ");
        error.setForeground(Theme.DANGER);

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.add(new JLabel("Remaining balance: " + Theme.money(inv.getRemainingBalance())));
        form.add(new JLabel("Amount to pay (up to 2 decimals):"));
        form.add(amount);
        form.add(new JLabel("Payment method:"));
        form.add(method);
        form.add(error);

        while (true) {
            int choice = JOptionPane.showConfirmDialog(this, form,
                    "Process payment - Invoice #" + id,
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) {
                return;
            }

            BigDecimal value = parseMoney(amount.getText());
            if (value == null) {
                error.setText("Enter a valid number, for example 150.00");
                continue;
            }
            if (value.scale() > 2) {
                error.setText("Use at most 2 decimal places.");
                continue;
            }

            try {
                // Ordinary validation first: no exception needed for a typo
                String problem = billing.validatePayment(id, value);
                if (problem != null) {
                    error.setText(problem);
                    continue;
                }

                billing.recordPayment(id, value, (String) method.getSelectedItem());
                selectedId = id;
                refresh();
                Theme.info(this, "Payment of " + Theme.money(value) + " recorded.");
                return;

            } catch (Exception e) {
                // e.g. the file could not be saved; billing rolls the payment back
                refresh();
                Theme.error(this, "The payment was not saved: " + e.getMessage());
                return;
            }
        }
    }

    private void applyDiscount() {
        Invoice inv = currentInvoice();
        if (inv == null) {
            Theme.warn(this, "Select an invoice first.");
            return;
        }

        int id = inv.getInvoiceId();
        JComboBox<String> type = new JComboBox<>(new String[] {
                "No discount", "Percentage (%)", "Fixed amount" });
        JTextField value = new JTextField("0", 10);
        value.getAccessibleContext().setAccessibleName("Discount value");
        JLabel error = new JLabel(" ");
        error.setForeground(Theme.DANGER);

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.add(new JLabel("Subtotal: " + Theme.money(inv.getSubtotal())));
        form.add(new JLabel("Discount type:"));
        form.add(type);
        form.add(new JLabel("Value:"));
        form.add(value);
        form.add(error);

        while (true) {
            int choice = JOptionPane.showConfirmDialog(this, form,
                    "Apply discount - Invoice #" + id,
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) {
                return;
            }

            DiscountStrategy strategy;
            int kind = type.getSelectedIndex();

            if (kind == 0) {
                strategy = new NoDiscount();

            } else {
                BigDecimal v = parseMoney(value.getText());
                if (v == null || v.signum() < 0) {
                    error.setText("Enter a number that is 0 or more.");
                    continue;
                }
                if (kind == 1) {
                    if (v.compareTo(new BigDecimal("100")) > 0) {
                        error.setText("A percentage cannot be more than 100.");
                        continue;
                    }
                    strategy = new PercentageDiscount(v.doubleValue());
                } else {
                    if (v.compareTo(inv.getSubtotal()) > 0) {
                        error.setText("The discount cannot be more than the subtotal.");
                        continue;
                    }
                    strategy = new FixedDiscount(v);
                }
            }

            try {
                billing.applyDiscount(id, strategy);
                selectedId = id;
                refresh();
                Theme.info(this, "Discount applied.");
                return;
            } catch (Exception e) {
                Theme.error(this, "Could not apply the discount: " + e.getMessage());
                return;
            }
        }
    }

    private void createInvoiceFromConsultation() {
        String consultationId = JOptionPane.showInputDialog(this,
                "Consultation ID to bill:", "Invoice from consultation",
                JOptionPane.PLAIN_MESSAGE);

        if (consultationId == null) {
            return;
        }
        if (consultationId.trim().isEmpty()) {
            Theme.warn(this, "Please enter a consultation ID.");
            return;
        }

        try {
            int newId = consultations.generateInvoice(actor, consultationId.trim());
            selectedId = newId;
            refresh();
            Theme.info(this, "Invoice #" + newId + " created.");
        } catch (Exception e) {
            Theme.error(this, "Could not create the invoice: " + e.getMessage());
        }
    }
}