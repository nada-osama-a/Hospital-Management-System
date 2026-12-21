package gui;

import model.user.Role;
import model.user.User;
import service.UserService;

import exception.HospitalException;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import java.awt.*;
import java.util.List;

public class UserManagementPanel extends JPanel {

    private User loggedInUser;
    private UserService userService;

    private JTable userTable;
    private DefaultTableModel tableModel;

    private JButton addButton;
    private JButton activateButton;
    private JButton deactivateButton;
    private JButton refreshButton;

    public UserManagementPanel(User loggedInUser,
                               UserService userService) {

        this.loggedInUser = loggedInUser;
        this.userService = userService;

        setLayout(new BorderLayout(15, 15));

        setBackground(new Color(240, 243, 248));

        setBorder(
                BorderFactory.createEmptyBorder(20, 20, 20, 20)
        );

        initializeComponents();

        loadUsers();
    }

    // Initialize all GUI components
    private void initializeComponents() {

        // Title
        JLabel title = new JLabel("User Management");

        title.setFont(
                new Font("Arial", Font.BOLD, 26)
        );

        add(title, BorderLayout.NORTH);

        // Table
        String[] columns = {
                "ID",
                "Name",
                "Username",
                "Role",
                "Status"
        };

        tableModel = new DefaultTableModel(columns, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        userTable = new JTable(tableModel);

        userTable.setRowHeight(30);

        userTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        JScrollPane scrollPane = new JScrollPane(userTable);

        add(scrollPane, BorderLayout.CENTER);

        // Buttons
        JPanel buttonPanel = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 15, 10)
        );

        buttonPanel.setBackground(
                new Color(240, 243, 248)
        );

        addButton = new JButton("Add User");

        activateButton = new JButton("Activate");

        deactivateButton = new JButton("Deactivate");

        refreshButton = new JButton("Refresh");

        buttonPanel.add(addButton);
        buttonPanel.add(activateButton);
        buttonPanel.add(deactivateButton);
        buttonPanel.add(refreshButton);

        add(buttonPanel, BorderLayout.SOUTH);

        // Button actions
        addButton.addActionListener(e -> addUser());

        activateButton.addActionListener(e -> activateUser());

        deactivateButton.addActionListener(e -> deactivateUser());

        refreshButton.addActionListener(e -> loadUsers());
    }

    // Load users from UserService
    private void loadUsers() {

        tableModel.setRowCount(0);

        try {

            List<User> users = userService.getAllUsers();

            for (User user : users) {

                Object[] row = {
                        user.getId(),
                        user.getName(),
                        user.getUsername(),
                        user.getRole(),
                        user.isActive() ? "Active" : "Inactive"
                };

                tableModel.addRow(row);
            }

        } catch (HospitalException e) {

            showError(e.getMessage());
        }
    }

    // Add a new user
    private void addUser() {

        JTextField idField = new JTextField(15);

        JTextField nameField = new JTextField(15);

        JTextField usernameField = new JTextField(15);

        JPasswordField passwordField = new JPasswordField(15);

        JComboBox<Role> roleComboBox = new JComboBox<>();

        // Doctor is managed through DoctorService
        for (Role role : Role.values()) {

            if (role != Role.DOCTOR) {
                roleComboBox.addItem(role);
            }
        }

        JPanel formPanel = new JPanel(
                new GridLayout(5, 2, 10, 10)
        );

        formPanel.add(new JLabel("ID:"));

        formPanel.add(idField);

        formPanel.add(new JLabel("Name:"));

        formPanel.add(nameField);

        formPanel.add(new JLabel("Username:"));

        formPanel.add(usernameField);

        formPanel.add(new JLabel("Password:"));

        formPanel.add(passwordField);

        formPanel.add(new JLabel("Role:"));

        formPanel.add(roleComboBox);

        int result = JOptionPane.showConfirmDialog(
                this,
                formPanel,
                "Add New User",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {

            String id = idField.getText().trim();

            String name = nameField.getText().trim();

            String username = usernameField.getText().trim();

            String password = new String(
                    passwordField.getPassword()
            );

            Role role = (Role) roleComboBox.getSelectedItem();

            userService.addUser(
                    loggedInUser,
                    role,
                    id,
                    name,
                    username,
                    password
            );

            JOptionPane.showMessageDialog(
                    this,
                    "User added successfully."
            );

            loadUsers();

        } catch (HospitalException e) {

            showError(e.getMessage());
        }
    }

    // Activate selected user
    private void activateUser() {

        int selectedRow = userTable.getSelectedRow();

        if (selectedRow == -1) {

            showError("Please select a user first.");

            return;
        }

        String userId = tableModel.getValueAt(
                selectedRow, 0
        ).toString();

        try {

            userService.activateUser(
                    loggedInUser,
                    userId
            );

            JOptionPane.showMessageDialog(
                    this,
                    "User activated successfully."
            );

            loadUsers();

        } catch (HospitalException e) {

            showError(e.getMessage());
        }
    }

    // Deactivate selected user
    private void deactivateUser() {

        int selectedRow = userTable.getSelectedRow();

        if (selectedRow == -1) {

            showError("Please select a user first.");

            return;
        }

        String userId = tableModel.getValueAt(
                selectedRow, 0
        ).toString();

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to deactivate this user?",
                "Confirm Deactivation",
                JOptionPane.YES_NO_OPTION
        );

        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try {

            userService.deactivateUser(
                    loggedInUser,
                    userId
            );

            JOptionPane.showMessageDialog(
                    this,
                    "User deactivated successfully."
            );

            loadUsers();

        } catch (HospitalException e) {

            showError(e.getMessage());
        }
    }

    // Display error message
    private void showError(String message) {

        JOptionPane.showMessageDialog(
                this,
                message,
                "Error",
                JOptionPane.ERROR_MESSAGE
        );
    }
}