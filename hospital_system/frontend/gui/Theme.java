package gui;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.math.BigDecimal;

/**
 * One place for colors, fonts and small UI helpers so every screen
 * (ours and our teammates') looks the same.
 */
public final class Theme {

    private Theme() {
    }

    public static final Color PRIMARY = new Color(0x1E6FD9);
    public static final Color BG = new Color(0xF4F7FB);
    public static final Color CARD = Color.WHITE;
    public static final Color TEXT = new Color(0x1F2937);
    public static final Color MUTED = new Color(0x6B7280);
    public static final Color BORDER = new Color(0xE5E7EB);
    public static final Color SUCCESS = new Color(0x15803D);
    public static final Color WARNING = new Color(0xB45309);
    public static final Color DANGER = new Color(0xDC2626);

    public static final Font BASE = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font BOLD = BASE.deriveFont(Font.BOLD);
    public static final Font TITLE = BASE.deriveFont(Font.BOLD, 22f);
    public static final Font KPI = BASE.deriveFont(Font.BOLD, 26f);

    // ---------- labels, buttons, cards ----------

    public static JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(TITLE);
        l.setForeground(TEXT);
        return l;
    }

    public static JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setFont(BASE);
        l.setForeground(MUTED);
        return l;
    }

    public static JLabel sectionTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(BOLD.deriveFont(15f));
        l.setForeground(TEXT);
        return l;
    }

    public static JButton primaryButton(String text) {
        JButton b = new JButton(text);
        b.setFont(BOLD);
        b.setForeground(Color.WHITE);
        b.setBackground(PRIMARY);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(8, 16, 8, 16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.getAccessibleContext().setAccessibleName(text);
        return b;
    }

    public static JButton secondaryButton(String text) {
        JButton b = new JButton(text);
        b.setFont(BASE);
        b.setForeground(TEXT);
        b.setBackground(Color.WHITE);
        b.setOpaque(true);
        b.setFocusPainted(false);
        b.setBorder(new CompoundBorder(new LineBorder(BORDER),
                new EmptyBorder(7, 14, 7, 14)));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.getAccessibleContext().setAccessibleName(text);
        return b;
    }

    public static JPanel card(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setBackground(CARD);
        p.setBorder(new CompoundBorder(new LineBorder(BORDER),
                new EmptyBorder(12, 14, 12, 14)));
        return p;
    }

    public static JPanel transparent(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    // ---------- tables ----------

    /**
     * Read-only model. Column class follows the data, so numbers sort as numbers.
     */
    public static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int column) {
                for (int r = 0; r < getRowCount(); r++) {
                    Object v = getValueAt(r, column);
                    if (v != null) {
                        return v.getClass();
                    }
                }
                return Object.class;
            }
        };
    }

    public static void styleTable(JTable t) {
        t.setFont(BASE);
        t.setForeground(TEXT);
        t.setRowHeight(28);
        t.setShowVerticalLines(false);
        t.setGridColor(BORDER);
        t.setSelectionBackground(new Color(0xDBEAFE));
        t.setSelectionForeground(TEXT);
        t.setFillsViewportHeight(true);
        t.setDefaultRenderer(BigDecimal.class, new MoneyRenderer());

        JTableHeader h = t.getTableHeader();
        h.setFont(BOLD);
        h.setBackground(new Color(0xF3F4F6));
        h.setForeground(TEXT);
        h.setReorderingAllowed(false);
    }

    /**
     * Wraps a table in a scroll pane that shows a friendly message when it has no
     * rows.
     */
    public static JComponent withEmptyState(final JTable table, String message) {
        final CardLayout cl = new CardLayout();
        final JPanel p = new JPanel(cl);
        p.setBackground(CARD);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(new LineBorder(BORDER));
        p.add(scroll, "table");
        JLabel empty = new JLabel(message, SwingConstants.CENTER);
        empty.setFont(BASE);
        empty.setForeground(MUTED);
        p.add(empty, "empty");

        final Runnable update = () -> cl.show(p, table.getRowCount() == 0 ? "empty" : "table");
        table.getModel().addTableModelListener(e -> update.run());
        if (table.getRowSorter() != null) {
            table.getRowSorter().addRowSorterListener(e -> update.run());
        }
        update.run();
        return p;
    }

    public static void onTextChange(JTextField field, final Runnable action) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                action.run();
            }

            public void removeUpdate(DocumentEvent e) {
                action.run();
            }

            public void changedUpdate(DocumentEvent e) {
                action.run();
            }
        });
    }

    // ---------- formatting ----------

    public static String money(BigDecimal v) {
        return v == null ? "-" : String.format("%,.2f", v);
    }

    public static Color colorForStatus(String s) {
        if (s == null) {
            return TEXT;
        }
        switch (s) {
            case "IN_STOCK":
            case "PAID":
            case "COMPLETED":
            case "DISPENSED":
                return SUCCESS;
            case "LOW_STOCK":
            case "PARTIALLY_PAID":
            case "PARTIALLY_DISPENSED":
            case "PENDING":
            case "CHECKED_IN":
            case "IN_PROGRESS":
                return WARNING;
            case "OUT_OF_STOCK":
            case "UNPAID":
            case "CANCELLED":
            case "NO_SHOW":
            case "REJECTED":
                return DANGER;
            default:
                return TEXT;
        }
    }

    // ---------- renderers ----------

    public static class StatusRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected,
                    hasFocus, row, column);
            setHorizontalAlignment(CENTER);
            setFont(BOLD);
            setForeground(colorForStatus(String.valueOf(value)));
            return this;
        }
    }

    public static class MoneyRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        public MoneyRenderer() {
            setHorizontalAlignment(RIGHT);
        }

        @Override
        protected void setValue(Object v) {
            if (v instanceof BigDecimal) {
                setText(money((BigDecimal) v));
            } else {
                setText(v == null ? "" : v.toString());
            }
        }
    }

    // ---------- dialogs ----------

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Done",
                JOptionPane.INFORMATION_MESSAGE);
    }

    public static void warn(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Please check",
                JOptionPane.WARNING_MESSAGE);
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Something went wrong",
                JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Please confirm",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }
}