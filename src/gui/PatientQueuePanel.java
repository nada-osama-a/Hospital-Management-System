package gui;

import model.Doctor;
import model.Patient;
import model.PatientQueueStatus;
import model.PriorityLevel;
import model.QueueEntry;
import model.Role;
import model.User;

import service.PatientQueueService;
import service.DoctorService;

import patterns.observer.QueueObserver;

import exception.HospitalException;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import java.awt.*;
import java.awt.event.*;
import java.util.List;
import java.util.stream.Collectors;

public class PatientQueuePanel extends JPanel implements QueueObserver {

    private User loggedInUser;
    private PatientQueueService queueService;
    private DoctorService doctorService;

    private JTable queueTable;
    private DefaultTableModel tableModel;

    public PatientQueuePanel(User loggedInUser,
                             PatientQueueService queueService,
                             DoctorService doctorService) {

        this.loggedInUser = loggedInUser;
        this.queueService = queueService;
        this.doctorService = doctorService;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        initializeComponents();
        loadQueue();

        queueService.registerObserver(this);
    }

    private void initializeComponents() {

        JLabel title = new JLabel("Live Patient Queue");
        title.setFont(new Font("Arial", Font.BOLD, 22));
        add(title, BorderLayout.NORTH);

        String[] columns = {
                "Entry ID",
                "Token",
                "Patient ID",
                "Patient Name",
                "Doctor ID",
                "Priority",
                "Status",
                "Joined At"
        };

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        queueTable = new JTable(tableModel);
        queueTable.setRowHeight(25);
        queueTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JScrollPane scrollPane = new JScrollPane(queueTable);
        add(scrollPane, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));

        JButton addButton = new JButton("Add to Queue");
        JButton callNextButton = new JButton("Call Next");
        JButton completeButton = new JButton("Complete");
        JButton cancelButton = new JButton("Cancel");
        JButton noShowButton = new JButton("No Show");
        JButton refreshButton = new JButton("Refresh");

        buttonPanel.add(addButton);
        buttonPanel.add(callNextButton);
        buttonPanel.add(completeButton);
        buttonPanel.add(cancelButton);
        buttonPanel.add(noShowButton);
        buttonPanel.add(refreshButton);

        add(buttonPanel, BorderLayout.SOUTH);

        addButton.addActionListener(e -> addToQueueDialog());
        callNextButton.addActionListener(e -> callNext());
        completeButton.addActionListener(e -> completeEntry());
        cancelButton.addActionListener(e -> cancelEntry());
        noShowButton.addActionListener(e -> markNoShow());
        refreshButton.addActionListener(e -> loadQueue());
    }

    @Override
    public void onQueueUpdated(List<QueueEntry> queue) {
        loadQueue();
    }

    private void loadQueue() {

        tableModel.setRowCount(0);

        try {
            String doctorId = null;
            if (loggedInUser.getRole() == Role.DOCTOR) {
                doctorId = loggedInUser.getId();
            }

            List<QueueEntry> entries = queueService.getQueue(doctorId);

            for (QueueEntry entry : entries) {
                tableModel.addRow(new Object[]{
                        entry.getId(),
                        entry.getTokenNumber() != null
                                ? entry.getTokenNumber() : "",
                        entry.getPatient().getId(),
                        entry.getPatient().getName(),
                        entry.getDoctorId(),
                        entry.getPriority() != null
                                ? entry.getPriority().name() : "NORMAL",
                        entry.getStatus(),
                        entry.getJoinedAt() != null
                                ? entry.getJoinedAt().toString()
                                : ""
                });
            }
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private QueueEntry getSelectedEntry() {

        int selectedRow = queueTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(
                    this, "Please select a queue entry first.");
            return null;
        }

        String entryId = tableModel.getValueAt(selectedRow, 0).toString();

        try {
            return queueService.findEntryById(entryId);
        } catch (Exception e) {
            showError(e.getMessage());
            return null;
        }
    }

    private void addToQueueDialog() {

        JTextField idField = new JTextField();
        JTextField nameField = new JTextField();
        JTextField phoneField = new JTextField();
        JTextField genderField = new JTextField();

        JComboBox<Doctor> doctorCombo = new JComboBox<>();
        loadDoctors(doctorCombo);

        JComboBox<PriorityLevel> priorityCombo = new JComboBox<>();
        priorityCombo.addItem(PriorityLevel.NORMAL);
        priorityCombo.addItem(PriorityLevel.HIGH);
        priorityCombo.addItem(PriorityLevel.URGENT);

        JButton loadButton = new JButton("Load Existing Patient");
        loadButton.addActionListener(e -> {
            String pid = idField.getText().trim();
            if (pid.isEmpty()) {
                showError("Enter a Patient ID first.");
                return;
            }
            try {
                Patient patient = queueService.findPatientById(pid);
                nameField.setText(patient.getName());
                phoneField.setText(patient.getPhone());
                genderField.setText(patient.getGender() == null ? "" : patient.getGender());
            } catch (Exception ex) {
                showError(ex.getMessage());
            }
        });

        JPanel idPanel = new JPanel(new BorderLayout(5, 0));
        idPanel.add(idField, BorderLayout.CENTER);
        idPanel.add(loadButton, BorderLayout.EAST);

        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));
        panel.add(new JLabel("Patient ID:"));
        panel.add(idPanel);
        panel.add(new JLabel("Name:"));
        panel.add(nameField);
        panel.add(new JLabel("Phone:"));
        panel.add(phoneField);
        panel.add(new JLabel("Gender:"));
        panel.add(genderField);
        panel.add(new JLabel("Doctor:"));
        panel.add(doctorCombo);
        panel.add(new JLabel("Priority:"));
        panel.add(priorityCombo);

        int result = JOptionPane.showConfirmDialog(
                this, panel, "Add Patient to Queue",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            String patientId = idField.getText().trim();
            String name = nameField.getText().trim();
            String phone = phoneField.getText().trim();
            String gender = genderField.getText().trim();
            Doctor selectedDoctor = (Doctor) doctorCombo.getSelectedItem();

            if (selectedDoctor == null) {
                throw new IllegalArgumentException("Please select a doctor.");
            }

            QueueEntry entry;
            boolean existing;
            try {
                queueService.findPatientById(patientId);
                existing = true;
            } catch (Exception e) {
                existing = false;
            }

            if (existing) {
                entry = queueService.addToQueue(
                        loggedInUser, patientId, selectedDoctor.getId(),
                        (PriorityLevel) priorityCombo.getSelectedItem());
            } else {
                entry = queueService.registerAndQueue(
                        loggedInUser, patientId, name, phone, gender,
                        selectedDoctor.getId(),
                        (PriorityLevel) priorityCombo.getSelectedItem());
            }

            JOptionPane.showMessageDialog(
                    this, "Patient added to queue.");
            loadQueue();
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void callNext() {

        String doctorId;
        if (loggedInUser.getRole() == Role.DOCTOR) {
            doctorId = loggedInUser.getId();
        } else {
            QueueEntry entry = getSelectedEntry();
            if (entry == null) return;
            doctorId = entry.getDoctorId();
        }

        try {
            queueService.callNext(loggedInUser, doctorId);
            JOptionPane.showMessageDialog(this, "Next patient called.");
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void completeEntry() {

        QueueEntry entry = getSelectedEntry();
        if (entry == null) return;

        try {
            queueService.completeEntry(loggedInUser, entry.getId());
            JOptionPane.showMessageDialog(this, "Queue entry completed.");
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void cancelEntry() {

        QueueEntry entry = getSelectedEntry();
        if (entry == null) return;

        int choice = JOptionPane.showConfirmDialog(
                this, "Cancel this queue entry?",
                "Confirm Cancel", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) return;

        try {
            queueService.cancelEntry(loggedInUser, entry.getId());
            JOptionPane.showMessageDialog(this, "Queue entry cancelled.");
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void markNoShow() {

        QueueEntry entry = getSelectedEntry();
        if (entry == null) return;

        try {
            queueService.markNoShow(loggedInUser, entry.getId());
            JOptionPane.showMessageDialog(this, "Marked as no-show.");
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void loadDoctors(JComboBox<Doctor> doctorCombo) {

        try {
            for (Doctor doctor : doctorService.getActiveDoctors()) {
                doctorCombo.addItem(doctor);
            }
            doctorCombo.setRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(
                        JList<?> list, Object value, int index,
                        boolean isSelected, boolean cellHasFocus) {

                    super.getListCellRendererComponent(
                            list, value, index, isSelected, cellHasFocus);
                    if (value instanceof Doctor) {
                        setText(((Doctor) value).getName()
                                + " (" + ((Doctor) value).getSpecialty() + ")");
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
                this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
