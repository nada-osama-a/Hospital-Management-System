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

public final class AppTheme {

    private AppTheme() {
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
    public static final Color SIDEBAR = new Color(0x111827);
    public static final Color SIDEBAR_TEXT = new Color(0xE5E7EB);
    public static final Color SIDEBAR_MUTED = new Color(0x9CA3AF);
    public static final Color SIDEBAR_BUTTON = new Color(0x1F2937);

    public static final Font BASE = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font BOLD = BASE.deriveFont(Font.BOLD);
    public static final Font TITLE = BASE.deriveFont(Font.BOLD, 22f);
    public static final Font KPI = BASE.deriveFont(Font.BOLD, 26f);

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

    public static int confirmDialog(Component parent, Object message, String title, int optionType) {
        if (message instanceof Component) {
            dress((Component) message);
        }
        return JOptionPane.showConfirmDialog(parent, message, title, optionType);
    }

    public static int confirmDialog(Component parent, Object message, String title,
            int optionType, int messageType) {
        if (message instanceof Component) {
            dress((Component) message);
        }
        return JOptionPane.showConfirmDialog(parent, message, title, optionType, messageType);
    }

    public static void installLookAndFeelDefaults() {
        Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
            if (event.getID() == java.awt.event.WindowEvent.WINDOW_OPENED
                    && event.getSource() instanceof JDialog) {
                JDialog dialog = (JDialog) event.getSource();
                dress(dialog.getContentPane());
                dialog.pack();
                dialog.setLocationRelativeTo(dialog.getOwner());
            }
        }, AWTEvent.WINDOW_EVENT_MASK);
        for (String key : new String[] {"TextArea", "Spinner", "Tree", "RadioButton",
                "ToolTip", "Menu", "MenuItem", "FormattedTextField"}) {
            UIManager.put(key + ".font", BASE);
        }
        for (String key : new String[] {"Button", "ComboBox", "CheckBox", "TabbedPane"}) {
            UIManager.put(key + ".background", CARD);
            UIManager.put(key + ".foreground", TEXT);
        }
        UIManager.put("TabbedPane.selected", BG);
        UIManager.put("CheckBox.background", BG);
        UIManager.put("Table.gridColor", BORDER);
        UIManager.put("Table.rowHeight", 28);
        UIManager.put("Panel.background", BG);
        UIManager.put("OptionPane.background", CARD);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("OptionPane.messageFont", BASE);
        UIManager.put("Button.font", BOLD);
        UIManager.put("Label.font", BASE);
        UIManager.put("TextField.font", BASE);
        UIManager.put("PasswordField.font", BASE);
        UIManager.put("ComboBox.font", BASE);
        UIManager.put("Table.font", BASE);
        UIManager.put("TableHeader.font", BOLD);
        UIManager.put("TitledBorder.font", BOLD);
        UIManager.put("TabbedPane.font", BOLD);
        UIManager.put("List.font", BASE);
        UIManager.put("CheckBox.font", BASE);
    }

    public static JButton navButton(String text) {
        JButton button = new JButton(text);
        button.setFont(BASE);
        button.setForeground(SIDEBAR_TEXT);
        button.setBackground(SIDEBAR_BUTTON);
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setBorder(new EmptyBorder(10, 12, 10, 12));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.getAccessibleContext().setAccessibleName(text);
        return button;
    }

    public static void styleInput(JComponent component) {
        component.setFont(BASE);
        component.setForeground(TEXT);
        if (component instanceof JTextField) {
            JTextField field = (JTextField) component;
            field.setBackground(Color.WHITE);
            field.setCaretColor(TEXT);
            field.setBorder(new CompoundBorder(new LineBorder(BORDER), new EmptyBorder(6, 8, 6, 8)));
        }
        if (component instanceof JTextArea) {
            component.setBackground(Color.WHITE);
        }
    }

    public static void dress(Component component) {
        applyTheme(component);
        if (component instanceof JScrollPane) {
            Component view = ((JScrollPane) component).getViewport().getView();
            if (view != null) {
                dress(view);
            }
        }
        if (component instanceof Container && !(component instanceof JComboBox
                || component instanceof JSpinner || component instanceof JScrollBar)) {
            for (Component child : ((Container) component).getComponents()) {
                if (child != null) {
                    dress(child);
                }
            }
        }
    }

    private static void applyTheme(Component component) {
        component.setFont(component.getFont() == null ? BASE : mapFont(component.getFont()));
        if (component instanceof JPanel) {
            JPanel panel = (JPanel) component;
            if (panel.isOpaque() && isPlainBackground(panel.getBackground())) {
                panel.setBackground(BG);
            }
        } else if (component instanceof JLabel) {
            JLabel label = (JLabel) component;
            label.setFont(mapFont(label.getFont() == null ? BASE : label.getFont()));
            if (isPlainForeground(label.getForeground())) {
                label.setForeground(TEXT);
            }
        } else if (component instanceof JButton) {
            JButton button = (JButton) component;
            if (!PRIMARY.equals(button.getBackground())) {
                button.setFont(isPrimaryLabel(button.getText()) ? BOLD : BASE);
                button.setForeground(isPrimaryLabel(button.getText()) ? Color.WHITE : TEXT);
                button.setBackground(isPrimaryLabel(button.getText()) ? PRIMARY : Color.WHITE);
                button.setOpaque(true);
                button.setFocusPainted(false);
                button.setBorderPainted(!isPrimaryLabel(button.getText()));
                button.setBorder(isPrimaryLabel(button.getText())
                        ? new EmptyBorder(8, 16, 8, 16)
                        : new CompoundBorder(new LineBorder(BORDER), new EmptyBorder(7, 14, 7, 14)));
                button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            }
        } else if (component instanceof JTextField || component instanceof JTextArea) {
            styleInput((JComponent) component);
        } else if (component instanceof JComboBox || component instanceof JCheckBox
                || component instanceof JSpinner || component instanceof JList) {
            component.setFont(BASE);
            component.setForeground(TEXT);
        } else if (component instanceof JTable) {
            styleTable((JTable) component);
        } else if (component instanceof JScrollPane) {
            JScrollPane scroll = (JScrollPane) component;
            scroll.setBorder(new LineBorder(BORDER));
            scroll.getViewport().setBackground(CARD);
        } else if (component instanceof JTabbedPane) {
            component.setFont(BOLD);
            component.setBackground(BG);
        }
    }

    private static boolean isPrimaryLabel(String text) {
        if (text == null) {
            return false;
        }
        String value = text.toLowerCase();
        return value.contains("add") || value.contains("save") || value.contains("book")
                || value.contains("login") || value.contains("dispense") || value.contains("pay")
                || value.contains("start") || value.contains("complete") || value.contains("create")
                || value.startsWith("+");
    }

    private static Font mapFont(Font font) {
        if (font == null) {
            return BASE;
        }
        if (font.isBold() && font.getSize() >= 20) {
            return TITLE.deriveFont((float) Math.min(font.getSize(), 28));
        }
        if (font.isBold()) {
            return BOLD.deriveFont((float) font.getSize());
        }
        return BASE.deriveFont((float) Math.max(12, Math.min(font.getSize(), 16)));
    }

    private static boolean isPlainBackground(Color color) {
        if (color == null) {
            return true;
        }
        return color.equals(UIManager.getColor("Panel.background"))
                || color.equals(new Color(240, 245, 250))
                || color.equals(new Color(240, 243, 248))
                || color.equals(new Color(238, 238, 238));
    }

    private static boolean isPlainForeground(Color color) {
        if (color == null) {
            return true;
        }
        return color.equals(Color.BLACK)
                || color.equals(Color.DARK_GRAY)
                || color.equals(Color.GRAY)
                || color.equals(Color.LIGHT_GRAY)
                || color.equals(new Color(51, 51, 51));
    }
}