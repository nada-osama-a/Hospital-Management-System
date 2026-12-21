package gui;

import model.Common.Department;
import model.User.User;
import service.system.DepartmentService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import java.awt.*;
import java.util.List;

public class DepartmentManagementPanel extends JPanel implements Refreshable  {

    private User loggedInUser;
    private DepartmentService departmentService;

    private JTable departmentTable;
    private DefaultTableModel tableModel;

    public DepartmentManagementPanel(
            User loggedInUser,
            DepartmentService departmentService) {

        this.loggedInUser = loggedInUser;
        this.departmentService = departmentService;

        setLayout(new BorderLayout(10, 10));

        setBorder(
                BorderFactory.createEmptyBorder(15, 15, 15, 15)
        );

        initializeComponents();

        loadDepartments();
    }

    private void initializeComponents() {

        JLabel title = new JLabel("Department Management");

        title.setFont(
                new Font("Arial", Font.BOLD, 22)
        );

        add(title, BorderLayout.NORTH);

        String[] columns = {
                "Department ID",
                "Department Name",
                "Description",
                "Status"
        };

        tableModel = new DefaultTableModel(columns, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        departmentTable = new JTable(tableModel);

        departmentTable.setRowHeight(25);

        JScrollPane scrollPane =
                new JScrollPane(departmentTable);

        add(scrollPane, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 10, 10)
        );

        JButton addButton = new JButton("Add Department");

        JButton editButton = new JButton("Edit Department");

        JButton deactivateButton =
                new JButton("Deactivate Department");

        JButton refreshButton = new JButton("Refresh");

        buttonPanel.add(addButton);
        buttonPanel.add(editButton);
        buttonPanel.add(deactivateButton);
        buttonPanel.add(refreshButton);

        add(buttonPanel, BorderLayout.SOUTH);

        addButton.addActionListener(
                e -> addDepartmentDialog()
        );

        editButton.addActionListener(
                e -> editDepartmentDialog()
        );

        deactivateButton.addActionListener(
                e -> deactivateDepartment()
        );

        refreshButton.addActionListener(
                e -> loadDepartments()
        );
    }

    private void loadDepartments() {

        tableModel.setRowCount(0);

        try {

            List<Department> departments =
                    departmentService.getAllDepartments();

            for (Department department : departments) {

                tableModel.addRow(new Object[]{

                        department.getId(),

                        department.getName(),

                        department.getDescription(),

                        department.isActive()
                                ? "Active"
                                : "Inactive"
                });
            }

        } catch (Exception e) {

            showError(e.getMessage());
        }
    }

    private void addDepartmentDialog() {

        JTextField idField = new JTextField();

        JTextField nameField = new JTextField();

        JTextArea descriptionArea = new JTextArea(4, 20);

        descriptionArea.setLineWrap(true);

        descriptionArea.setWrapStyleWord(true);

        JScrollPane descriptionScroll =
                new JScrollPane(descriptionArea);

        JPanel panel = new JPanel(
                new GridLayout(0, 2, 8, 8)
        );

        panel.add(new JLabel("Department ID:"));

        panel.add(idField);

        panel.add(new JLabel("Department Name:"));

        panel.add(nameField);

        panel.add(new JLabel("Description:"));

        panel.add(descriptionScroll);

        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Add Department",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {

            String id = idField.getText().trim();

            String name = nameField.getText().trim();

            String description =
                    descriptionArea.getText().trim();

            Department department = new Department(
                    id,
                    name,
                    description
            );

            departmentService.addDepartment(
                    loggedInUser,
                    department
            );

            JOptionPane.showMessageDialog(
                    this,
                    "Department added successfully!"
            );

            loadDepartments();

        } catch (Exception e) {

            showError(e.getMessage());
        }
    }

    private void editDepartmentDialog() {

        Department department = getSelectedDepartment();

        if (department == null) {
            return;
        }

        JTextField nameField =
                new JTextField(department.getName());

        JTextArea descriptionArea =
                new JTextArea(department.getDescription(), 4, 20);

        descriptionArea.setLineWrap(true);

        descriptionArea.setWrapStyleWord(true);

        JScrollPane descriptionScroll =
                new JScrollPane(descriptionArea);

        JPanel panel = new JPanel(
                new GridLayout(0, 2, 8, 8)
        );

        panel.add(new JLabel("Department Name:"));

        panel.add(nameField);

        panel.add(new JLabel("Description:"));

        panel.add(descriptionScroll);

        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Edit Department",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {

            Department edited = new Department(department.getId(),
                    department.getName(), department.getDescription());
            edited.setActive(department.isActive());
            edited.setName(
                    nameField.getText().trim()
            );

            edited.setDescription(
                    descriptionArea.getText().trim()
            );

            departmentService.updateDepartment(
                    loggedInUser,
                    edited
            );

            JOptionPane.showMessageDialog(
                    this,
                    "Department updated successfully!"
            );

            loadDepartments();

        } catch (Exception e) {

            showError(e.getMessage());
        }
    }

    private void deactivateDepartment() {

        Department department = getSelectedDepartment();

        if (department == null) {
            return;
        }

        if (!department.isActive()) {

            JOptionPane.showMessageDialog(
                    this,
                    "This department is already inactive."
            );

            return;
        }

        int result = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to deactivate this department?",
                "Confirm Deactivation",
                JOptionPane.YES_NO_OPTION
        );

        if (result != JOptionPane.YES_OPTION) {
            return;
        }

        try {

            departmentService.deactivateDepartment(
                    loggedInUser,
                    department.getId()
            );

            JOptionPane.showMessageDialog(
                    this,
                    "Department deactivated successfully!"
            );

            loadDepartments();

        } catch (Exception e) {

            showError(e.getMessage());
        }
    }

    private Department getSelectedDepartment() {

        int selectedRow =
                departmentTable.getSelectedRow();

        if (selectedRow == -1) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please select a department first."
            );

            return null;
        }

        String departmentId = tableModel
                .getValueAt(selectedRow, 0)
                .toString();

        try {

            return departmentService.findById(departmentId);

        } catch (Exception e) {

            showError(e.getMessage());

            return null;
        }
    }

    private void showError(String message) {

        JOptionPane.showMessageDialog(
                this,
                message,
                "Error",
                JOptionPane.ERROR_MESSAGE
        );
    }

    @Override
    public void refresh() {
        loadDepartments();
    }
}
