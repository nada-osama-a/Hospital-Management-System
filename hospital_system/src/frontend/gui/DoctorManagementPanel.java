package gui;

import model.Common.Department;
import model.Common.WorkSchedule;
import model.Staff.Doctor;
import model.User.User;
import service.DoctorService;
import service.system.DepartmentService;
import factory.UserFactory;

import exception.HospitalException;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Set;
import java.util.List;

import java.math.BigDecimal;

public class DoctorManagementPanel extends JPanel implements Refreshable {

        private User loggedInUser;

        private DoctorService doctorService;
        private DepartmentService departmentService;
        private UserFactory userFactory;

        private JTable doctorTable;
        private DefaultTableModel tableModel;

        public DoctorManagementPanel(
                        User loggedInUser,
                        DoctorService doctorService,
                        DepartmentService departmentService,
                        UserFactory userFactory) {

                this.loggedInUser = loggedInUser;
                this.doctorService = doctorService;
                this.departmentService = departmentService;
                this.userFactory = userFactory;

                setLayout(new BorderLayout(10, 10));
                setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

                initializeComponents();
                loadDoctors();
        }

        private void initializeComponents() {

                JLabel title = new JLabel("Doctor Management");
                title.setFont(new Font("Arial", Font.BOLD, 22));

                add(title, BorderLayout.NORTH);

                String[] columns = {
                                "ID",
                                "Name",
                                "Username",
                                "Specialty",
                                "Department",
                                "Consultation Fee",
                                "Status"
                };

                tableModel = new DefaultTableModel(columns, 0) {

                        @Override
                        public boolean isCellEditable(int row, int column) {
                                return false;
                        }
                };

                doctorTable = new JTable(tableModel);
                doctorTable.setRowHeight(25);

                JScrollPane scrollPane = new JScrollPane(doctorTable);

                add(scrollPane, BorderLayout.CENTER);

                JPanel buttonPanel = new JPanel(
                                new FlowLayout(FlowLayout.CENTER, 10, 10));

                JButton addButton = new JButton("Add Doctor");
                JButton editButton = new JButton("Edit Doctor");
                JButton deactivateButton = new JButton("Deactivate Doctor");
                JButton refreshButton = new JButton("Refresh");

                buttonPanel.add(addButton);
                buttonPanel.add(editButton);
                buttonPanel.add(deactivateButton);
                buttonPanel.add(refreshButton);

                add(buttonPanel, BorderLayout.SOUTH);

                addButton.addActionListener(e -> addDoctorDialog());
                editButton.addActionListener(e -> editDoctorDialog());
                deactivateButton.addActionListener(e -> deactivateDoctor());
                refreshButton.addActionListener(e -> loadDoctors());
        }

        private void loadDoctors() {

                tableModel.setRowCount(0);

                try {

                        List<Doctor> doctors = doctorService.getAllDoctors();

                        for (Doctor doctor : doctors) {

                                Department department = departmentService
                                                .findById(doctor.getDepartmentId());

                                String departmentName = department != null
                                                ? department.getName()
                                                : "Unknown";

                                tableModel.addRow(new Object[] {
                                                doctor.getId(),
                                                doctor.getName(),
                                                doctor.getUsername(),
                                                doctor.getSpecialty(),
                                                departmentName,
                                                doctor.getConsultationFee(),
                                                doctor.isActive() ? "Active" : "Inactive"
                                });
                        }

                } catch (Exception e) {

                        showError(e.getMessage());
                }
        }

        private void addDoctorDialog() {

                // ========== ACCOUNT INFORMATION ==========

                JTextField idField = new JTextField(18);
                JTextField nameField = new JTextField(18);
                JTextField usernameField = new JTextField(18);
                JPasswordField passwordField = new JPasswordField(18);

                JPanel accountPanel = createFormSection("Account Information");
                addFormRow(accountPanel, 0, "Doctor ID:", idField);
                addFormRow(accountPanel, 1, "Full Name:", nameField);
                addFormRow(accountPanel, 2, "Username:", usernameField);
                addFormRow(accountPanel, 3, "Password:", passwordField);

                // ========== PROFESSIONAL INFORMATION ==========

                JTextField specialtyField = new JTextField(18);
                JTextField feeField = new JTextField(18);
                JComboBox<Department> departmentCombo = new JComboBox<>();

                loadDepartmentsIntoCombo(departmentCombo);

                JPanel professionalPanel = createFormSection("Professional Information");
                addFormRow(professionalPanel, 0, "Specialty:", specialtyField);
                addFormRow(professionalPanel, 1, "Department:", departmentCombo);
                addFormRow(professionalPanel, 2, "Consultation Fee:", feeField);

                // ========== WORKING SCHEDULE ==========

                JCheckBox[] dayChecks = new JCheckBox[7];
                JPanel daysPanel = createDaysPanel(null, dayChecks);

                JTextField startTimeField = new JTextField("09:00", 10);
                JTextField endTimeField = new JTextField("17:00", 10);

                JPanel timePanel = new JPanel(new GridLayout(2, 2, 10, 8));
                timePanel.add(new JLabel("Start Time (HH:mm):"));
                timePanel.add(startTimeField);
                timePanel.add(new JLabel("End Time (HH:mm):"));
                timePanel.add(endTimeField);

                JPanel schedulePanel = createFormSection("Working Schedule");
                addFormRow(schedulePanel, 0, "Working Days:", daysPanel);
                addFormRow(schedulePanel, 1, "Working Hours:", timePanel);

                // ========== MAIN CONTENT ==========

                JPanel content = new JPanel();
                content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
                content.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

                content.add(accountPanel);
                content.add(Box.createVerticalStrut(15));
                content.add(professionalPanel);
                content.add(Box.createVerticalStrut(15));
                content.add(schedulePanel);

                JScrollPane scrollPane = new JScrollPane(content);
                scrollPane.setBorder(null);
                scrollPane.setPreferredSize(new Dimension(550, 550));
                scrollPane.setHorizontalScrollBarPolicy(
                                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

                // ========== DIALOG ==========

                JDialog dialog = new JDialog(
                                SwingUtilities.getWindowAncestor(this),
                                "Add New Doctor",
                                Dialog.ModalityType.APPLICATION_MODAL);

                dialog.setLayout(new BorderLayout(10, 10));
                dialog.add(scrollPane, BorderLayout.CENTER);

                // ========== SAVE AND CANCEL BUTTONS ==========

                JButton saveButton = new JButton("Save");
                JButton cancelButton = new JButton("Cancel");

                JPanel buttonPanel = new JPanel(
                                new FlowLayout(FlowLayout.RIGHT, 10, 10));
                buttonPanel.setBorder(
                                BorderFactory.createEmptyBorder(0, 10, 5, 15));
                buttonPanel.add(cancelButton);
                buttonPanel.add(saveButton);

                dialog.add(buttonPanel, BorderLayout.SOUTH);

                // ========== SAVE ACTION ==========

                saveButton.addActionListener(e -> {
                        try {
                                Set<DayOfWeek> selectedDays = getSelectedDays(dayChecks);

                                if (selectedDays.isEmpty()) {
                                        throw new IllegalArgumentException(
                                                        "Select at least one working day.");
                                }

                                LocalTime startTime = LocalTime.parse(startTimeField.getText().trim());
                                LocalTime endTime = LocalTime.parse(endTimeField.getText().trim());

                                WorkSchedule schedule = new WorkSchedule(
                                                selectedDays, startTime, endTime);

                                Department selectedDepartment = (Department) departmentCombo.getSelectedItem();

                                if (selectedDepartment == null) {
                                        throw new IllegalArgumentException(
                                                        "Please select a department.");
                                }

                                BigDecimal fee = new BigDecimal(
                                                feeField.getText().trim());

                                Doctor doctor = userFactory.createDoctor(
                                                idField.getText().trim(),
                                                nameField.getText().trim(),
                                                usernameField.getText().trim(),
                                                new String(passwordField.getPassword()),
                                                specialtyField.getText().trim(),
                                                selectedDepartment.getId(),
                                                schedule,
                                                fee);

                                doctorService.addDoctor(loggedInUser, doctor);

                                JOptionPane.showMessageDialog(
                                                dialog,
                                                "Doctor added successfully!",
                                                "Success",
                                                JOptionPane.INFORMATION_MESSAGE);

                                loadDoctors();
                                dialog.dispose();

                        } catch (Exception ex) {
                                JOptionPane.showMessageDialog(
                                                dialog,
                                                ex.getMessage() == null
                                                                ? "Could not add doctor."
                                                                : ex.getMessage(),
                                                "Error",
                                                JOptionPane.ERROR_MESSAGE);
                        }
                });

                // ========== CANCEL ACTION ==========

                cancelButton.addActionListener(e -> dialog.dispose());

                dialog.getRootPane().setDefaultButton(saveButton);
                dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
                dialog.pack();
                dialog.setSize(600, 680);
                dialog.setLocationRelativeTo(this);
                dialog.setVisible(true);
        }

        private JPanel createFormSection(String title) {

                JPanel panel = new JPanel(new GridBagLayout());
                panel.setBorder(BorderFactory.createCompoundBorder(
                                BorderFactory.createTitledBorder(title),
                                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
                panel.setAlignmentX(Component.LEFT_ALIGNMENT);

                return panel;
        }

        private void addFormRow(
                        JPanel panel,
                        int row,
                        String label,
                        Component component) {

                GridBagConstraints gbc = new GridBagConstraints();
                gbc.gridy = row;
                gbc.insets = new Insets(6, 5, 6, 10);
                gbc.anchor = GridBagConstraints.WEST;

                gbc.gridx = 0;
                gbc.weightx = 0;
                gbc.fill = GridBagConstraints.NONE;
                panel.add(new JLabel(label), gbc);

                gbc.gridx = 1;
                gbc.weightx = 1;
                gbc.fill = GridBagConstraints.HORIZONTAL;
                panel.add(component, gbc);
        }

        private void editDoctorDialog() {

                Doctor doctor = getSelectedDoctor();

                if (doctor == null) {
                        return;
                }

                JTextField nameField = new JTextField(doctor.getName());

                JTextField specialtyField = new JTextField(doctor.getSpecialty());

                JTextField feeField = new JTextField(
                                String.valueOf(doctor.getConsultationFee()));

                JComboBox<Department> departmentCombo = new JComboBox<>();

                loadDepartmentsIntoCombo(departmentCombo);

                for (int i = 0; i < departmentCombo.getItemCount(); i++) {

                        Department department = departmentCombo.getItemAt(i);

                        if (department.getId().equals(doctor.getDepartmentId())) {
                                departmentCombo.setSelectedIndex(i);
                                break;
                        }
                }

                Set<DayOfWeek> currentDays = doctor.getWorkSchedule().getWorkingDays();

                JCheckBox[] dayChecks = new JCheckBox[7];

                JPanel daysPanel = createDaysPanel(currentDays, dayChecks);

                JTextField startTimeField = new JTextField(
                                doctor.getWorkSchedule().getStartTime().toString());

                JTextField endTimeField = new JTextField(
                                doctor.getWorkSchedule().getEndTime().toString());

                JPanel timePanel = new JPanel(new GridLayout(2, 2, 5, 5));

                timePanel.add(new JLabel("Start Time:"));
                timePanel.add(startTimeField);

                timePanel.add(new JLabel("End Time:"));
                timePanel.add(endTimeField);

                JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));

                panel.add(new JLabel("Name:"));
                panel.add(nameField);

                panel.add(new JLabel("Specialty:"));
                panel.add(specialtyField);

                panel.add(new JLabel("Department:"));
                panel.add(departmentCombo);

                panel.add(new JLabel("Consultation Fee:"));
                panel.add(feeField);

                panel.add(new JLabel("Working Days:"));
                panel.add(daysPanel);

                panel.add(new JLabel("Working Hours:"));
                panel.add(timePanel);

                int result = JOptionPane.showConfirmDialog(
                                this,
                                panel,
                                "Edit Doctor",
                                JOptionPane.OK_CANCEL_OPTION,
                                JOptionPane.PLAIN_MESSAGE);

                if (result != JOptionPane.OK_OPTION) {
                        return;
                }

                try {

                        Set<DayOfWeek> selectedDays = getSelectedDays(dayChecks);

                        if (selectedDays.isEmpty()) {
                                throw new IllegalArgumentException(
                                                "Select at least one working day.");
                        }

                        LocalTime startTime = LocalTime.parse(startTimeField.getText().trim());

                        LocalTime endTime = LocalTime.parse(endTimeField.getText().trim());

                        WorkSchedule schedule = new WorkSchedule(
                                        selectedDays,
                                        startTime,
                                        endTime);

                        Department selectedDepartment = (Department) departmentCombo.getSelectedItem();

                        if (selectedDepartment == null) {
                                throw new IllegalArgumentException(
                                                "Please select a department.");
                        }

                        Doctor edited = new Doctor(doctor.getId(), doctor.getName(), doctor.getUsername(),
                                        doctor.getPasswordHash(), doctor.getSpecialty(), doctor.getDepartmentId(),
                                        doctor.getWorkSchedule(), doctor.getConsultationFee());
                        edited.setActive(doctor.isActive());
                        edited.setName(nameField.getText().trim());

                        edited.setSpecialty(
                                        specialtyField.getText().trim());

                        edited.setDepartmentId(
                                        selectedDepartment.getId());

                        edited.setConsultationFee(
                                        new BigDecimal(feeField.getText().trim()));

                        edited.setWorkSchedule(schedule);

                        doctorService.updateDoctor(loggedInUser, edited);

                        JOptionPane.showMessageDialog(
                                        this,
                                        "Doctor updated successfully!");

                        loadDoctors();

                } catch (Exception e) {

                        showError(e.getMessage());
                }
        }

        private void deactivateDoctor() {

                Doctor doctor = getSelectedDoctor();

                if (doctor == null) {
                        return;
                }

                int result = JOptionPane.showConfirmDialog(
                                this,
                                "Are you sure you want to deactivate this doctor?",
                                "Confirm Deactivation",
                                JOptionPane.YES_NO_OPTION);

                if (result != JOptionPane.YES_OPTION) {
                        return;
                }

                try {

                        doctorService.deactivateDoctor(
                                        loggedInUser,
                                        doctor.getId());

                        JOptionPane.showMessageDialog(
                                        this,
                                        "Doctor deactivated successfully!");

                        loadDoctors();

                } catch (Exception e) {

                        showError(e.getMessage());
                }
        }

        private Doctor getSelectedDoctor() {

                int selectedRow = doctorTable.getSelectedRow();

                if (selectedRow == -1) {

                        JOptionPane.showMessageDialog(
                                        this,
                                        "Please select a doctor first.");

                        return null;
                }

                String doctorId = tableModel
                                .getValueAt(selectedRow, 0)
                                .toString();

                try {

                        return doctorService.findDoctorById(doctorId);

                } catch (Exception e) {

                        showError(e.getMessage());

                        return null;
                }
        }

        private JPanel createDaysPanel(
                        Set<DayOfWeek> selectedDays,
                        JCheckBox[] dayChecks) {

                JPanel panel = new JPanel(new GridLayout(4, 2));

                DayOfWeek[] days = DayOfWeek.values();

                for (int i = 0; i < days.length; i++) {

                        dayChecks[i] = new JCheckBox(days[i].toString());

                        if (selectedDays != null) {

                                dayChecks[i].setSelected(
                                                selectedDays.contains(days[i]));
                        }

                        panel.add(dayChecks[i]);
                }

                return panel;
        }

        private Set<DayOfWeek> getSelectedDays(
                        JCheckBox[] dayChecks) {

                Set<DayOfWeek> selectedDays = EnumSet.noneOf(DayOfWeek.class);

                DayOfWeek[] days = DayOfWeek.values();

                for (int i = 0; i < days.length; i++) {

                        if (dayChecks[i].isSelected()) {
                                selectedDays.add(days[i]);
                        }
                }

                return selectedDays;
        }

        private void loadDepartmentsIntoCombo(
                        JComboBox<Department> departmentCombo) {

                try {

                        List<Department> departments = departmentService.getActiveDepartments();

                        for (Department department : departments) {
                                departmentCombo.addItem(department);
                        }

                        departmentCombo.setRenderer(
                                        new DefaultListCellRenderer() {

                                                @Override
                                                public Component getListCellRendererComponent(
                                                                JList<?> list,
                                                                Object value,
                                                                int index,
                                                                boolean isSelected,
                                                                boolean cellHasFocus) {

                                                        super.getListCellRendererComponent(
                                                                        list,
                                                                        value,
                                                                        index,
                                                                        isSelected,
                                                                        cellHasFocus);

                                                        if (value instanceof Department) {

                                                                setText(
                                                                                ((Department) value).getName());
                                                        }

                                                        return this;
                                                }
                                        });

                } catch (Exception e) {

                        showError(e.getMessage());
                }
        }

        private void showError(String message) {

                JOptionPane.showMessageDialog(
                                this,
                                message,
                                "Error",
                                JOptionPane.ERROR_MESSAGE);
        }

        @Override
        public void refresh() {
                loadDoctors();
        }
}
