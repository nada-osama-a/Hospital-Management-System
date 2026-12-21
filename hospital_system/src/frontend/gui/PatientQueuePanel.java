package gui;

import model.Common.Gender;
import model.Common.PriorityLevel;
import model.Patient.Patient;

import model.Patient.QueueEntry;
import model.Staff.Doctor;
import model.User.Role;
import model.User.User;
import service.DoctorService;
import service.patient.PatientQueueService;
import patterns.observer.QueueObserver;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import java.awt.*;

import java.util.List;

public class PatientQueuePanel extends JPanel implements Refreshable, QueueObserver {

    private User loggedInUser;
    private PatientQueueService queueService;
    private DoctorService doctorService;
    private JTable queueTable;
    private DefaultTableModel tableModel;
    private JLabel waitingLabel;
    private JLabel inConsultationLabel;
    private JLabel completedLabel;
    private JLabel avgWaitLabel;
    private JLabel emptyLabel;

    private final service.ConsultationService consultationService;

    public PatientQueuePanel(User loggedInUser,
            PatientQueueService queueService,
            DoctorService doctorService,
            service.ConsultationService consultationService) {
        this.consultationService = consultationService;

        this.loggedInUser = loggedInUser;
        this.queueService = queueService;
        this.doctorService = doctorService;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        initializeComponents();
        refresh();

        queueService.registerObserver(this);
    }

    private void initializeComponents() {

        JLabel title = new JLabel("Live Patient Queue");
        title.setFont(new Font("Arial", Font.BOLD, 22));
        add(title, BorderLayout.NORTH);

        JPanel summaryPanel = new JPanel(new GridLayout(1, 4, 10, 10));
        summaryPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Queue Summary"));

        waitingLabel = new JLabel("Waiting: 0");
        inConsultationLabel = new JLabel("In Consultation: 0");
        completedLabel = new JLabel("Completed Today: 0");
        avgWaitLabel = new JLabel("Avg Wait: 0 min");

        summaryPanel.add(waitingLabel);
        summaryPanel.add(inConsultationLabel);
        summaryPanel.add(completedLabel);
        summaryPanel.add(avgWaitLabel);

        add(summaryPanel, BorderLayout.NORTH);

        emptyLabel = new JLabel("No patients in queue.", SwingConstants.CENTER);
        emptyLabel.setFont(new Font("Arial", Font.ITALIC, 16));
        emptyLabel.setVisible(false);

        String[] columns = {
                "Entry ID", "Token", "Patient ID", "Patient Name",
                "Doctor ID", "Priority", "Status", "Joined At"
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
        queueTable.setDefaultRenderer(Object.class, new PriorityRowRenderer());

        JScrollPane scrollPane = new JScrollPane(queueTable);

        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.add(scrollPane, BorderLayout.CENTER);
        centerPanel.add(emptyLabel, BorderLayout.SOUTH);

        add(centerPanel, BorderLayout.CENTER);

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
        refreshButton.addActionListener(e -> refresh());
    }

    @Override
    public void onQueueUpdated(List<QueueEntry> queue) {
        refresh();
    }

    public void refresh() {

        try {
            String doctorId = null;
            if (loggedInUser.getRole() == Role.DOCTOR) {
                doctorId = loggedInUser.getId();
            }

            waitingLabel.setText("Waiting: " + queueService.getWaitingCount(doctorId));
            inConsultationLabel.setText("In Consultation: " + queueService.getInConsultationCount());
            completedLabel.setText("Completed Today: " + queueService.getCompletedTodayCount());
            avgWaitLabel.setText("Avg Wait: " + String.format("%.1f", queueService.getAverageWaitMinutes()) + " min");

            tableModel.setRowCount(0);

            List<QueueEntry> entries = queueService.getQueue(doctorId);

            boolean hasEntries = false;
            for (QueueEntry entry : entries) {
                tableModel.addRow(new Object[] {
                        entry.getId(),
                        entry.getTokenNumber() != null ? entry.getTokenNumber() : "",
                        entry.getPatient().getId(),
                        entry.getPatient().getName(),
                        entry.getDoctorId(),
                        entry.getPriority() != null ? entry.getPriority().name() : "NORMAL",
                        entry.getStatus(),
                        entry.getJoinedAt() != null ? entry.getJoinedAt().toString() : ""
                });
                hasEntries = true;
            }

            queueTable.setVisible(hasEntries);
            emptyLabel.setVisible(!hasEntries);

        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private QueueEntry getSelectedEntry() {

        int selectedRow = queueTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a queue entry first.");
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

        JTextField idField = new JTextField(18);
        JTextField nameField = new JTextField(18);
        JTextField phoneField = new JTextField(18);
        JComboBox<Gender> genderCombo = new JComboBox<>(Gender.values());

        JButton loadButton = new JButton("Load Existing Patient");
        JPanel idPanel = new JPanel(new BorderLayout(8, 0));
        idPanel.add(idField, BorderLayout.CENTER);
        idPanel.add(loadButton, BorderLayout.EAST);

        JPanel patientPanel = createQueueFormSection("Patient Information");
        addQueueFormRow(patientPanel, 0, "Patient ID:", idPanel);
        addQueueFormRow(patientPanel, 1, "Full Name:", nameField);
        addQueueFormRow(patientPanel, 2, "Phone:", phoneField);
        addQueueFormRow(patientPanel, 3, "Gender:", genderCombo);

        JComboBox<Doctor> doctorCombo = new JComboBox<>();
        loadDoctors(doctorCombo);

        JComboBox<PriorityLevel> priorityCombo = new JComboBox<>();
        priorityCombo.addItem(PriorityLevel.NORMAL);
        priorityCombo.addItem(PriorityLevel.HIGH);
        priorityCombo.addItem(PriorityLevel.URGENT);

        JPanel queuePanel = createQueueFormSection("Queue Details");
        addQueueFormRow(queuePanel, 0, "Assigned Doctor:", doctorCombo);
        addQueueFormRow(queuePanel, 1, "Priority:", priorityCombo);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(15, 18, 15, 18));
        patientPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        queuePanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(patientPanel);
        content.add(Box.createVerticalStrut(15));
        content.add(queuePanel);

        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.setBorder(null);
        scrollPane.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setPreferredSize(new Dimension(540, 350));

        JDialog dialog = new JDialog(
                SwingUtilities.getWindowAncestor(this),
                "Add Patient to Queue",
                Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout(10, 10));
        dialog.add(scrollPane, BorderLayout.CENTER);

        JButton saveButton = new JButton("Add to Queue");
        JButton cancelButton = new JButton("Cancel");

        JPanel buttonPanel = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 10, 10));
        buttonPanel.setBorder(
                BorderFactory.createEmptyBorder(0, 10, 5, 15));
        buttonPanel.add(cancelButton);
        buttonPanel.add(saveButton);
        dialog.add(buttonPanel, BorderLayout.SOUTH);

        loadButton.setToolTipText(
                "Enter a patient ID to retrieve their saved information.");

        loadButton.addActionListener(e -> {
            String patientId = idField.getText().trim();

            if (patientId.isEmpty()) {
                showError("Enter a Patient ID first.");
                idField.requestFocusInWindow();
                return;
            }

            try {
                Patient patient = queueService.findPatientById(patientId);
                nameField.setText(patient.getName());
                phoneField.setText(patient.getPhone());
                genderCombo.setSelectedItem(patient.getGender());

                JOptionPane.showMessageDialog(
                        dialog,
                        "Existing patient loaded successfully.",
                        "Patient Found",
                        JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                showError(ex.getMessage());
            }
        });

        saveButton.addActionListener(e -> {
            try {
                String patientId = idField.getText().trim();
                String name = nameField.getText().trim();
                String phone = phoneField.getText().trim();

                Gender selectedGender = (Gender) genderCombo.getSelectedItem();
                Doctor selectedDoctor = (Doctor) doctorCombo.getSelectedItem();
                PriorityLevel selectedPriority = (PriorityLevel) priorityCombo.getSelectedItem();

                if (patientId.isEmpty()) {
                    throw new IllegalArgumentException(
                            "Patient ID is required.");
                }
                if (selectedDoctor == null) {
                    throw new IllegalArgumentException(
                            "Please select a doctor.");
                }
                if (selectedPriority == null) {
                    throw new IllegalArgumentException(
                            "Please select a priority level.");
                }

                boolean existingPatient;
                try {
                    queueService.findPatientById(patientId);
                    existingPatient = true;
                } catch (Exception ex) {
                    existingPatient = false;
                }

                if (existingPatient) {
                    queueService.addToQueue(
                            loggedInUser,
                            patientId,
                            selectedDoctor.getId(),
                            selectedPriority);
                } else {
                    if (name.isEmpty()) {
                        throw new IllegalArgumentException(
                                "Patient name is required.");
                    }
                    if (phone.isEmpty()) {
                        throw new IllegalArgumentException(
                                "Patient phone is required.");
                    }
                    if (selectedGender == null) {
                        throw new IllegalArgumentException(
                                "Please select a gender.");
                    }

                    queueService.registerAndQueue(
                            loggedInUser,
                            patientId,
                            name,
                            phone,
                            selectedGender,
                            selectedDoctor.getId(),
                            selectedPriority);
                }

                JOptionPane.showMessageDialog(
                        dialog,
                        "Patient added to queue successfully!",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);

                dialog.dispose();
                refresh();

            } catch (Exception ex) {
                JOptionPane.showMessageDialog(
                        dialog,
                        ex.getMessage(),
                        "Unable to Add Patient",
                        JOptionPane.ERROR_MESSAGE);
            }
        });

        cancelButton.addActionListener(e -> dialog.dispose());

        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.getRootPane().setDefaultButton(saveButton);
        dialog.pack();
        dialog.setSize(590, 470);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private JPanel createQueueFormSection(String title) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createTitledBorder(title),
                        BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        return panel;
    }

    private void addQueueFormRow(
            JPanel panel, int row, String label, Component component) {

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = row;
        gbc.insets = new Insets(7, 5, 7, 10);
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

    private void callNext() {

        String doctorId;
        if (loggedInUser.getRole() == Role.DOCTOR) {
            doctorId = loggedInUser.getId();
        } else {
            QueueEntry entry = getSelectedEntry();
            if (entry == null)
                return;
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
        if (entry == null)
            return;

        try {
            consultationService.completeConsultation(loggedInUser, entry.getId());
            JOptionPane.showMessageDialog(this, "Queue entry completed.");
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void cancelEntry() {

        QueueEntry entry = getSelectedEntry();
        if (entry == null)
            return;

        int choice = JOptionPane.showConfirmDialog(
                this, "Cancel this queue entry?",
                "Confirm Cancel", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION)
            return;

        try {
            queueService.cancelEntry(loggedInUser, entry.getId());
            JOptionPane.showMessageDialog(this, "Queue entry cancelled.");
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void markNoShow() {

        QueueEntry entry = getSelectedEntry();
        if (entry == null)
            return;

        int choice = JOptionPane.showConfirmDialog(
                this, "Mark this patient as no-show?",
                "Confirm No Show", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION)
            return;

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

    private static class PriorityRowRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean rowSelected, int row, int column) {

            Component c = super.getTableCellRendererComponent(
                    table, value, isSelected, rowSelected, row, column);

            if (!isSelected && !rowSelected) {
                Object priorityValue = table.getValueAt(row, 5);
                if (priorityValue != null) {
                    String priority = priorityValue.toString();
                    if ("URGENT".equals(priority)) {
                        c.setBackground(new Color(255, 200, 200));
                        c.setForeground(Color.RED);
                    } else if ("HIGH".equals(priority)) {
                        c.setBackground(new Color(255, 230, 150));
                        c.setForeground(new Color(150, 100, 0));
                    } else {
                        c.setBackground(Color.WHITE);
                        c.setForeground(Color.BLACK);
                    }
                }
            }

            return c;
        }
    }
}
