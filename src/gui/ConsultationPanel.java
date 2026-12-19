package gui;

import model.Consultation;
import model.Doctor;
import model.Medication;
import model.PatientQueueStatus;
import model.Prescription;
import model.QueueEntry;
import model.Role;
import model.User;

import service.ConsultationService;
import service.DoctorService;
import service.PatientQueueService;
import service.PharmacyService;

import exception.HospitalException;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import java.awt.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

public class ConsultationPanel extends JPanel {

    private User loggedInUser;
    private ConsultationService consultationService;
    private PatientQueueService queueService;
    private DoctorService doctorService;
    private PharmacyService pharmacyService;

    private JTable waitingTable;
    private DefaultTableModel waitingModel;

    private JLabel selectedEntryLabel;
    private JTextField diagnosisField;
    private JTextField notesField;
    private JTextField feeField;
    private JLabel consultationIdLabel;

    private JComboBox<Medication> medicationCombo;
    private JTextField dosageField;
    private JTextField instructionsField;
    private JTextField quantityField;

    private JTable prescriptionTable;
    private DefaultTableModel prescriptionModel;

    private String currentDoctorId;
    private String currentConsultationId;

    public ConsultationPanel(User loggedInUser,
                             ConsultationService consultationService,
                             PatientQueueService queueService,
                             DoctorService doctorService,
                             PharmacyService pharmacyService) {

        this.loggedInUser = loggedInUser;
        this.consultationService = consultationService;
        this.queueService = queueService;
        this.doctorService = doctorService;
        this.pharmacyService = pharmacyService;

        this.currentDoctorId = resolveDoctorId();

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        initializeComponents();
        refreshAll();
    }

    private String resolveDoctorId() {
        if (loggedInUser.getRole() == Role.DOCTOR) {
            return loggedInUser.getId();
        }
        return null;
    }

    private void initializeComponents() {

        JLabel title = new JLabel("Medical Consultations");
        title.setFont(new Font("Arial", Font.BOLD, 22));
        add(title, BorderLayout.NORTH);

        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        center.add(createQueueSection());
        center.add(Box.createVerticalStrut(12));
        center.add(createConsultationSection());
        center.add(Box.createVerticalStrut(12));
        center.add(createPrescriptionSection());

        add(new JScrollPane(center), BorderLayout.CENTER);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));

        JButton completeButton = new JButton("Complete Consultation");
        JButton invoiceButton = new JButton("Generate Invoice");
        JButton refreshButton = new JButton("Refresh");

        actionPanel.add(completeButton);
        actionPanel.add(invoiceButton);
        actionPanel.add(refreshButton);

        add(actionPanel, BorderLayout.SOUTH);

        completeButton.addActionListener(e -> completeConsultation());
        invoiceButton.addActionListener(e -> generateInvoice());
        refreshButton.addActionListener(e -> refreshAll());
    }

    // ---- Waiting queue section ----

    private JPanel createQueueSection() {

        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Waiting Queue"));

        String[] columns = {"Entry ID", "Patient", "Doctor", "Joined At"};
        waitingModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        waitingTable = new JTable(waitingModel);
        waitingTable.setRowHeight(24);
        waitingTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        panel.add(new JScrollPane(waitingTable), BorderLayout.CENTER);

        JButton callNext = new JButton("Call Next to Consultation");
        callNext.addActionListener(e -> callNext());
        panel.add(callNext, BorderLayout.SOUTH);

        return panel;
    }

    private void loadWaitingQueue() {

        waitingModel.setRowCount(0);
        try {
            List<QueueEntry> waiting = queueService.getWaitingQueue(currentDoctorId);
            for (QueueEntry entry : waiting) {
                waitingModel.addRow(new Object[]{
                        entry.getId(),
                        entry.getPatient().getName(),
                        entry.getDoctorId(),
                        entry.getJoinedAt() != null
                                ? entry.getJoinedAt().toString() : ""
                });
            }
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void callNext() {

        if (currentDoctorId == null) {
            showError("Please select a doctor.");
            return;
        }
        try {
            queueService.callNext(loggedInUser, currentDoctorId);
            loadWaitingQueue();
            loadInConsultation();
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    // ---- Consultation section ----

    private JPanel createConsultationSection() {

        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Conduct Consultation"));

        selectedEntryLabel = new JLabel("No patient in consultation.");
        selectedEntryLabel.setFont(new Font("Arial", Font.BOLD, 14));

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        diagnosisField = new JTextField();
        notesField = new JTextField();
        feeField = new JTextField();

        form.add(new JLabel("Diagnosis:"));
        form.add(diagnosisField);
        form.add(new JLabel("Notes:"));
        form.add(notesField);
        form.add(new JLabel("Consultation Fee:"));
        form.add(feeField);

        JButton conductButton = new JButton("Conduct Consultation");
        conductButton.addActionListener(e -> conductConsultation());

        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.add(selectedEntryLabel, BorderLayout.WEST);
        top.add(conductButton, BorderLayout.EAST);

        panel.add(top, BorderLayout.NORTH);
        panel.add(form, BorderLayout.CENTER);

        consultationIdLabel = new JLabel("Consultation ID: -");
        panel.add(consultationIdLabel, BorderLayout.SOUTH);

        return panel;
    }

    private void loadInConsultation() {

        try {
            List<QueueEntry> inConsultation = queueService.getQueue(currentDoctorId).stream()
                    .filter(entry -> entry.getStatus() == PatientQueueStatus.IN_CONSULTATION)
                    .collect(Collectors.toList());

            if (inConsultation.isEmpty()) {
                selectedEntryLabel.setText("No patient in consultation.");
                consultationIdLabel.setText("Consultation ID: -");
                currentConsultationId = null;
                return;
            }

            QueueEntry entry = inConsultation.get(0);
            selectedEntryLabel.setText(
                    "In consultation: " + entry.getPatient().getName()
                            + " (Patient " + entry.getPatient().getId() + ")");
            currentConsultationId = null;
            consultationIdLabel.setText("Consultation ID: -");
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void conductConsultation() {

        if (currentDoctorId == null) {
            showError("Please select a doctor.");
            return;
        }

        try {
            List<QueueEntry> inConsultation = queueService.getQueue(currentDoctorId).stream()
                    .filter(entry -> entry.getStatus() == PatientQueueStatus.IN_CONSULTATION)
                    .collect(Collectors.toList());

            if (inConsultation.isEmpty()) {
                showError("No patient is currently in consultation for this doctor.");
                return;
            }

            QueueEntry entry = inConsultation.get(0);
            String diagnosis = diagnosisField.getText().trim();
            String notes = notesField.getText().trim();
            double fee = Double.parseDouble(feeField.getText().trim());

            Consultation consultation = consultationService.conductConsultation(
                    loggedInUser, entry.getId(), diagnosis, notes, fee);

            currentConsultationId = consultation.getId();
            consultationIdLabel.setText("Consultation ID: " + currentConsultationId);

            diagnosisField.setText("");
            notesField.setText("");
            feeField.setText("");

            loadPrescriptions();
            JOptionPane.showMessageDialog(this, "Consultation recorded.");
        } catch (NumberFormatException e) {
            showError("Enter a valid consultation fee.");
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    // ---- Prescription section ----

    private JPanel createPrescriptionSection() {

        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Prescriptions"));

        medicationCombo = new JComboBox<>();
        loadMedications();

        dosageField = new JTextField();
        instructionsField = new JTextField();
        quantityField = new JTextField("1");

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Medication:"));
        form.add(medicationCombo);
        form.add(new JLabel("Dosage:"));
        form.add(dosageField);
        form.add(new JLabel("Instructions:"));
        form.add(instructionsField);
        form.add(new JLabel("Quantity:"));
        form.add(quantityField);

        JButton issueButton = new JButton("Issue Prescription");
        issueButton.addActionListener(e -> issuePrescription());

        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.add(form, BorderLayout.CENTER);
        top.add(issueButton, BorderLayout.EAST);

        String[] columns = {"Prescription ID", "Medication", "Dosage", "Quantity"};
        prescriptionModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        prescriptionTable = new JTable(prescriptionModel);
        prescriptionTable.setRowHeight(24);

        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(prescriptionTable), BorderLayout.CENTER);

        return panel;
    }

    private void loadMedications() {

        medicationCombo.removeAllItems();
        try {
            for (Medication medication : pharmacyService.getAllMedications()) {
                medicationCombo.addItem(medication);
            }
            medicationCombo.setRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(
                        JList<?> list, Object value, int index,
                        boolean isSelected, boolean cellHasFocus) {

                    super.getListCellRendererComponent(
                            list, value, index, isSelected, cellHasFocus);
                    if (value instanceof Medication) {
                        Medication m = (Medication) value;
                        setText(m.getName() + " (" + m.getStockStatus() + ")");
                    }
                    return this;
                }
            });
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void loadPrescriptions() {

        prescriptionModel.setRowCount(0);
        if (currentConsultationId == null) return;

        try {
            List<Prescription> prescriptions =
                    consultationService.getPrescriptionsByConsultation(currentConsultationId);
            for (Prescription p : prescriptions) {
                prescriptionModel.addRow(new Object[]{
                        p.getId(),
                        p.getMedicationName(),
                        p.getDosage(),
                        p.getQuantity()
                });
            }
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void issuePrescription() {

        if (currentConsultationId == null) {
            showError("Conduct a consultation first.");
            return;
        }

        Medication medication = (Medication) medicationCombo.getSelectedItem();
        if (medication == null) {
            showError("Please select a medication.");
            return;
        }

        try {
            String dosage = dosageField.getText().trim();
            String instructions = instructionsField.getText().trim();
            int quantity = Integer.parseInt(quantityField.getText().trim());

            consultationService.issuePrescription(
                    loggedInUser, currentConsultationId,
                    medication.getMedicationId(), medication.getName(),
                    dosage, instructions, quantity);

            dosageField.setText("");
            instructionsField.setText("");
            quantityField.setText("1");

            loadPrescriptions();
            JOptionPane.showMessageDialog(this, "Prescription issued.");
        } catch (NumberFormatException e) {
            showError("Enter a valid quantity.");
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    // ---- Actions ----

    private void completeConsultation() {

        if (currentDoctorId == null) {
            showError("Please select a doctor.");
            return;
        }

        try {
            List<QueueEntry> inConsultation = queueService.getQueue(currentDoctorId).stream()
                    .filter(entry -> entry.getStatus() == PatientQueueStatus.IN_CONSULTATION)
                    .collect(Collectors.toList());

            if (inConsultation.isEmpty()) {
                showError("No patient is currently in consultation.");
                return;
            }

            QueueEntry entry = inConsultation.get(0);
            consultationService.completeConsultation(loggedInUser, entry.getId());

            loadWaitingQueue();
            loadInConsultation();
            loadPrescriptions();
            JOptionPane.showMessageDialog(this, "Consultation completed.");
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void generateInvoice() {

        if (currentConsultationId == null) {
            showError("No consultation to invoice.");
            return;
        }

        try {
            int invoiceId = consultationService.generateInvoice(
                    loggedInUser, currentConsultationId);
            JOptionPane.showMessageDialog(
                    this, "Invoice generated: " + invoiceId);
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void refreshAll() {

        loadWaitingQueue();
        loadInConsultation();
        loadPrescriptions();
        loadMedications();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
