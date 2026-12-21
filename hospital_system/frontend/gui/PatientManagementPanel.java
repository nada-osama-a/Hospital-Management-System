package gui;

import model.Common.Gender;
import model.Patient.Patient;
import model.User.User;
import service.patient.PatientService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public class PatientManagementPanel extends JPanel {

    private User loggedInUser;

    private PatientService patientService;

    private JTable patientTable;
    private DefaultTableModel tableModel;

    private JTextField searchNameField;
    private JTextField searchPhoneField;
    private JCheckBox activeOnlyCheck;

    public PatientManagementPanel(
            User loggedInUser,
            PatientService patientService) {

        this.loggedInUser = loggedInUser;
        this.patientService = patientService;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        initializeComponents();
        loadPatients();
    }

    // Initialize GUI components
    private void initializeComponents() {

        JLabel title = new JLabel("Patient Directory");
        title.setFont(new Font("Arial", Font.BOLD, 22));

        // Search bar
        searchNameField = new JTextField(14);
        searchPhoneField = new JTextField(12);
        activeOnlyCheck = new JCheckBox("Active only");

        JButton searchButton = new JButton("Search");
        JButton clearButton = new JButton("Clear");

        JPanel searchPanel = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 8, 5)
        );

        searchPanel.add(new JLabel("Name:"));
        searchPanel.add(searchNameField);
        searchPanel.add(new JLabel("Phone:"));
        searchPanel.add(searchPhoneField);
        searchPanel.add(activeOnlyCheck);
        searchPanel.add(searchButton);
        searchPanel.add(clearButton);

        JPanel northPanel = new JPanel(new BorderLayout());
        northPanel.add(title, BorderLayout.NORTH);
        northPanel.add(searchPanel, BorderLayout.CENTER);

        add(northPanel, BorderLayout.NORTH);

        String[] columns = {
                "ID",
                "Name",
                "Date of Birth",
                "Gender",
                "Phone",
                "Address",
                "Status"
        };

        tableModel = new DefaultTableModel(columns, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        patientTable = new JTable(tableModel);
        patientTable.setRowHeight(25);

        add(new JScrollPane(patientTable), BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 10, 10)
        );

        JButton addButton = new JButton("Add Patient");
        JButton editButton = new JButton("Edit Patient");
        JButton deactivateButton = new JButton("Deactivate Patient");
        JButton refreshButton = new JButton("Refresh");

        buttonPanel.add(addButton);
        buttonPanel.add(editButton);
        buttonPanel.add(deactivateButton);
        buttonPanel.add(refreshButton);

        add(buttonPanel, BorderLayout.SOUTH);

        searchButton.addActionListener(e -> loadPatients());
        searchNameField.addActionListener(e -> loadPatients());
        searchPhoneField.addActionListener(e -> loadPatients());
        activeOnlyCheck.addActionListener(e -> loadPatients());

        clearButton.addActionListener(e -> {
            searchNameField.setText("");
            searchPhoneField.setText("");
            activeOnlyCheck.setSelected(false);
            loadPatients();
        });

        addButton.addActionListener(e -> addPatientDialog());
        editButton.addActionListener(e -> editPatientDialog());
        deactivateButton.addActionListener(e -> deactivatePatient());
        refreshButton.addActionListener(e -> loadPatients());
    }

    // Load patients into table (uses the search fields)
    private void loadPatients() {

        tableModel.setRowCount(0);

        try {

            List<Patient> patients = patientService.searchPatients(
                    searchNameField.getText(),
                    searchPhoneField.getText(),
                    activeOnlyCheck.isSelected()
            );

            for (Patient patient : patients) {

                tableModel.addRow(new Object[]{
                        patient.getId(),
                        patient.getName(),
                        patient.getDateOfBirth(),
                        patient.getGender(),
                        patient.getPhone(),
                        patient.getAddress(),
                        patient.isActive() ? "Active" : "Inactive"
                });
            }

        } catch (Exception e) {

            showError(e.getMessage());
        }
    }

    // Add patient dialog
    // Add patient dialog
    private void addPatientDialog() {

        JTextField idField = new JTextField();
        JTextField nameField = new JTextField();
        JTextField birthField = new JTextField("2000-01-01");
        JComboBox<Gender> genderCombo = new JComboBox<>(Gender.values());
        JTextField phoneField = new JTextField();
        JTextField addressField = new JTextField();
        JTextField emergencyContactField = new JTextField();

        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));

        panel.add(new JLabel("Patient ID:"));
        panel.add(idField);

        panel.add(new JLabel("Name:"));
        panel.add(nameField);

        panel.add(new JLabel("Date of Birth (yyyy-MM-dd):"));
        panel.add(birthField);

        panel.add(new JLabel("Gender:"));
        panel.add(genderCombo);

        panel.add(new JLabel("Phone:"));
        panel.add(phoneField);

        panel.add(new JLabel("Address:"));
        panel.add(addressField);

        panel.add(new JLabel("Emergency Contact:"));
        panel.add(emergencyContactField);

        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Add Patient",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            Patient patient = new Patient(
                    idField.getText().trim(),
                    nameField.getText().trim(),
                    parseDate(birthField.getText()),
                    (Gender) genderCombo.getSelectedItem(),
                    phoneField.getText().trim(),
                    addressField.getText().trim(),
                    emergencyContactField.getText().trim());

            patientService.addPatient(loggedInUser, patient);

            JOptionPane.showMessageDialog(
                    this,
                    "Patient added successfully!");

            loadPatients();

        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    // Edit patient dialog
    private void editPatientDialog() {

        Patient patient = getSelectedPatient();

        if (patient == null) {
            return;
        }

        JTextField birthField = new JTextField(
                patient.getDateOfBirth() != null ? patient.getDateOfBirth().toString() : "");
        JTextField emergencyContactField = new JTextField(
                patient.getEmergencyContact() != null ? patient.getEmergencyContact() : "");

        JTextField nameField = new JTextField(patient.getName());
        JComboBox<Gender> genderCombo = new JComboBox<>(Gender.values());
        genderCombo.setSelectedItem(patient.getGender());
        JTextField phoneField = new JTextField(patient.getPhone());
        JTextField addressField = new JTextField(patient.getAddress());

        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));

        panel.add(new JLabel("Name:"));
        panel.add(nameField);

        panel.add(new JLabel("Date of Birth (yyyy-MM-dd):"));
        panel.add(birthField);

        panel.add(new JLabel("Gender:"));
        panel.add(genderCombo);

        panel.add(new JLabel("Phone:"));
        panel.add(phoneField);

        panel.add(new JLabel("Address:"));
        panel.add(addressField);

        panel.add(new JLabel("Emergency Contact:"));
        panel.add(emergencyContactField);

        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Edit Patient " + patient.getId(),
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            Patient updated = new Patient(
                    patient.getId(),
                    nameField.getText().trim(),
                    parseDate(birthField.getText()),
                    (Gender) genderCombo.getSelectedItem(),
                    phoneField.getText().trim(),
                    addressField.getText().trim(),
                    emergencyContactField.getText().trim());
            updated.setActive(patient.isActive());

            patientService.updatePatient(loggedInUser, updated);

            JOptionPane.showMessageDialog(
                    this,
                    "Patient updated successfully!");

            loadPatients();

        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    // Deactivate selected patient
    private void deactivatePatient() {

        Patient patient = getSelectedPatient();

        if (patient == null) {
            return;
        }

        int result = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to deactivate this patient?",
                "Confirm Deactivation",
                JOptionPane.YES_NO_OPTION
        );

        if (result != JOptionPane.YES_OPTION) {
            return;
        }

        try {

            patientService.deactivatePatient(
                    loggedInUser,
                    patient.getId()
            );

            JOptionPane.showMessageDialog(
                    this,
                    "Patient deactivated successfully!"
            );

            loadPatients();

        } catch (Exception e) {

            showError(e.getMessage());
        }
    }

    // Get selected patient from table
    private Patient getSelectedPatient() {

        int selectedRow = patientTable.getSelectedRow();

        if (selectedRow == -1) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please select a patient first."
            );

            return null;
        }

        String patientId = tableModel
                .getValueAt(selectedRow, 0)
                .toString();

        try {

            return patientService.findPatientById(patientId);

        } catch (Exception e) {

            showError(e.getMessage());

            return null;
        }
    }

    // Read a date typed by the user
    private LocalDate parseDate(String text) {

        try {

            return LocalDate.parse(text.trim());

        } catch (DateTimeParseException e) {

            throw new IllegalArgumentException(
                    "Date of birth must be in the format yyyy-MM-dd."
            );
        }
    }

    // Show error message
    private void showError(String message) {

        JOptionPane.showMessageDialog(
                this,
                message,
                "Error",
                JOptionPane.ERROR_MESSAGE
        );
    }
}
