package gui;

import model.Clinical.Consultation;
import model.Clinical.MedicalTestRequest;
import model.Patient.Patient;
import model.Patient.PatientQueueStatus;
import model.Patient.QueueEntry;
import model.Patient.VitalSigns;
import model.Pharmacy.Medication;
import model.Pharmacy.Prescription;
import model.Staff.Doctor;
import model.User.Role;
import model.User.User;
import patterns.facade.ConsultationFacade;

import service.ConsultationService;
import service.DoctorService;
import service.PharmacyService;
import service.patient.PatientQueueService;
import exception.HospitalException;
import exception.ValidationException;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import java.awt.*;
import java.awt.event.*;
import java.time.LocalDateTime;
import java.util.List;

import java.math.BigDecimal;

public class ConsultationPanel extends JPanel implements Refreshable  {

    private User loggedInUser;
    private ConsultationService consultationService;
    private PatientQueueService queueService;
    private DoctorService doctorService;
    private PharmacyService pharmacyService;
    private ConsultationFacade facade;

    private JTabbedPane tabbedPane;
    private JLabel patientNameLabel;
    private JLabel patientIdLabel;
    private JTable historyTable;
    private DefaultTableModel historyModel;

    private JLabel currentEntryLabel;
    private JTextField diagnosisField;
    private JTextField notesField;
    private JTextField feeField;
    private JLabel consultationIdLabel;
    private JButton startButton;

    private JTextField tempField;
    private JTextField systolicField;
    private JTextField diastolicField;
    private JTextField heartRateField;
    private JTextField respiratoryField;
    private JTextField oxygenField;
    private JTextField weightField;
    private JTextField recordedAtField;
    private JButton saveVitalsButton;

    private JComboBox<Medication> medicationCombo;
    private JTextField dosageField;
    private JTextField instructionsField;
    private JTextField quantityField;
    private JButton addPrescriptionButton;
    private JTable prescriptionTable;
    private DefaultTableModel prescriptionModel;

    private JTextField testNameField;
    private JTextField testNotesField;
    private JButton requestTestButton;
    private JTable testTable;
    private DefaultTableModel testModel;

    private JTable waitingTable;
    private DefaultTableModel waitingModel;
    private JButton callNextButton;

    private JButton completeVisitButton;
    private JButton refreshButton;

    private String currentDoctorId;
    private String currentEntryId;
    private String currentConsultationId;
    private String currentPatientId;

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
        this.facade = new ConsultationFacade(consultationService, queueService);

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

        startButton = new JButton("Start Consultation");
        completeVisitButton = new JButton("Complete Visit");
        refreshButton = new JButton("Refresh");

        startButton.addActionListener(e -> startConsultation());
        completeVisitButton.addActionListener(e -> completeVisit());
        refreshButton.addActionListener(e -> refreshAll());

        JPanel center = new JPanel(new BorderLayout(8, 8));

        JPanel waitingSection = createWaitingSection();
        center.add(waitingSection, BorderLayout.NORTH);

        tabbedPane = createTabbedPane();
        tabbedPane.setEnabled(false);
        center.add(tabbedPane, BorderLayout.CENTER);

        add(center, BorderLayout.CENTER);

        JPanel patientPanel = createPatientInfoPanel();
        add(patientPanel, BorderLayout.EAST);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));

        actionPanel.add(startButton);
        actionPanel.add(completeVisitButton);
        actionPanel.add(refreshButton);

        add(actionPanel, BorderLayout.SOUTH);

        callNextButton.addActionListener(e -> callNext());

        loadInConsultationEntry();
        updateButtonStates();
    }

    private JPanel createWaitingSection() {

        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Waiting Queue"));

        String[] columns = {"Entry ID", "Patient", "Priority", "Joined At"};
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

        callNextButton = new JButton("Call Next to Consultation");
        panel.add(callNextButton, BorderLayout.SOUTH);

        return panel;
    }

    private JTabbedPane createTabbedPane() {

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Vitals", createVitalsTab());
        tabs.addTab("Diagnosis and Notes", createDiagnosisTab());
        tabs.addTab("Prescription", createPrescriptionTab());
        tabs.addTab("Tests", createTestsTab());
        return tabs;
    }

    private JPanel createVitalsTab() {

        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));

        tempField = new JTextField();
        systolicField = new JTextField();
        diastolicField = new JTextField();
        heartRateField = new JTextField();
        respiratoryField = new JTextField();
        oxygenField = new JTextField();
        weightField = new JTextField();
        recordedAtField = new JTextField(LocalDateTime.now().toString());

        panel.add(new JLabel("Temperature:"));
        panel.add(tempField);
        panel.add(new JLabel("Systolic BP:"));
        panel.add(systolicField);
        panel.add(new JLabel("Diastolic BP:"));
        panel.add(diastolicField);
        panel.add(new JLabel("Heart Rate:"));
        panel.add(heartRateField);
        panel.add(new JLabel("Respiratory Rate:"));
        panel.add(respiratoryField);
        panel.add(new JLabel("Oxygen Saturation:"));
        panel.add(oxygenField);
        panel.add(new JLabel("Weight:"));
        panel.add(weightField);
        panel.add(new JLabel("Recorded At (YYYY-MM-DDTHH:MM):"));
        panel.add(recordedAtField);

        saveVitalsButton = new JButton("Save Vitals");
        saveVitalsButton.addActionListener(e -> saveVitals());

        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.add(panel, BorderLayout.CENTER);
        top.add(saveVitalsButton, BorderLayout.SOUTH);

        return top;
    }

    private JPanel createDiagnosisTab() {

        JPanel panel = new JPanel(new BorderLayout(8, 8));

        currentEntryLabel = new JLabel("No patient in consultation.");
        currentEntryLabel.setFont(new Font("Arial", Font.BOLD, 14));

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

        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.add(currentEntryLabel, BorderLayout.WEST);
        top.add(startButton, BorderLayout.EAST);

        panel.add(top, BorderLayout.NORTH);
        panel.add(form, BorderLayout.CENTER);

        consultationIdLabel = new JLabel("Consultation ID: -");
        panel.add(consultationIdLabel, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createPrescriptionTab() {

        JPanel panel = new JPanel(new BorderLayout(8, 8));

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

        addPrescriptionButton = new JButton("Add Prescription");
        addPrescriptionButton.addActionListener(e -> addPrescription());

        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.add(form, BorderLayout.CENTER);
        top.add(addPrescriptionButton, BorderLayout.EAST);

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

    private JPanel createTestsTab() {

        JPanel panel = new JPanel(new BorderLayout(8, 8));

        testNameField = new JTextField();
        testNotesField = new JTextField();

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Test Name:"));
        form.add(testNameField);
        form.add(new JLabel("Notes:"));
        form.add(testNotesField);

        requestTestButton = new JButton("Request Test");
        requestTestButton.addActionListener(e -> requestTest());

        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.add(form, BorderLayout.CENTER);
        top.add(requestTestButton, BorderLayout.EAST);

        String[] columns = {"Test ID", "Test Name", "Status", "Requested At"};
        testModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        testTable = new JTable(testModel);
        testTable.setRowHeight(24);

        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(testTable), BorderLayout.CENTER);

        return panel;
    }

    private JPanel createPatientInfoPanel() {

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Current Patient"));

        patientNameLabel = new JLabel("Patient: -");
        patientNameLabel.setFont(new Font("Arial", Font.BOLD, 14));

        patientIdLabel = new JLabel("ID: -");

        JLabel historyLabel = new JLabel("Consultation History:");
        historyLabel.setFont(new Font("Arial", Font.BOLD, 12));

        String[] columns = {"Consultation ID", "Diagnosis", "Fee", "Created At"};
        historyModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        historyTable = new JTable(historyModel);
        historyTable.setRowHeight(22);

        panel.add(patientNameLabel);
        panel.add(Box.createVerticalStrut(5));
        panel.add(patientIdLabel);
        panel.add(Box.createVerticalStrut(15));
        panel.add(historyLabel);
        panel.add(Box.createVerticalStrut(5));
        panel.add(new JScrollPane(historyTable));

        return panel;
    }

    private void refreshAll() {

        loadWaitingQueue();
        loadInConsultationEntry();
        loadPatientInfo();
        loadMedications();
        loadPrescriptions();
        loadTests();
        updateButtonStates();
    }

    private void loadWaitingQueue() {

        waitingModel.setRowCount(0);
        try {
            List<QueueEntry> waiting = queueService.getWaitingEntriesForDoctor(currentDoctorId);
            for (QueueEntry entry : waiting) {
                waitingModel.addRow(new Object[]{
                        entry.getId(),
                        entry.getPatient().getName(),
                        entry.getPriority() != null ? entry.getPriority().name() : "NORMAL",
                        entry.getJoinedAt() != null ? entry.getJoinedAt().toString() : ""
                });
            }
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void loadPatientInfo() {

        if (currentPatientId == null) {
            patientNameLabel.setText("Patient: -");
            patientIdLabel.setText("ID: -");
            historyModel.setRowCount(0);
            return;
        }

        try {
            Patient patient = queueService.findPatientById(currentPatientId);
            patientNameLabel.setText("Patient: " + patient.getName());
            patientIdLabel.setText("ID: " + patient.getId());

            historyModel.setRowCount(0);
            List<Consultation> history = facade.getPatientHistory(currentPatientId);
            for (Consultation c : history) {
                historyModel.addRow(new Object[]{
                        c.getId(),
                        c.getDiagnosis(),
                        c.getConsultationFee(),
                        c.getCreatedAt() != null ? c.getCreatedAt().toString() : ""
                });
            }
        } catch (Exception e) {
            showError(e.getMessage());
        }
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

    private void loadTests() {

        testModel.setRowCount(0);
        if (currentConsultationId == null) return;

        try {
            Consultation consultation = consultationService.findConsultationById(currentConsultationId);
            for (MedicalTestRequest tr : consultation.getMedicalTestRequests()) {
                testModel.addRow(new Object[]{
                        tr.getId(),
                        tr.getTestName(),
                        tr.getStatus(),
                        tr.getRequestedAt() != null ? tr.getRequestedAt().toString() : ""
                });
            }
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void callNext() {

        if (loggedInUser.getRole() != Role.DOCTOR) {
            try {
                Object[] doctors = doctorService.getActiveDoctors().toArray();
                Object chosen = doctors.length == 0 ? null : JOptionPane.showInputDialog(this,
                        "Doctor:", "Call next patient", JOptionPane.PLAIN_MESSAGE, null, doctors, doctors[0]);
                if (chosen == null) {
                    return;
                }
                currentDoctorId = ((model.Staff.Doctor) chosen).getId();
            } catch (Exception e) {
                showError(e.getMessage());
                return;
            }
        }

        try {
            queueService.callNext(loggedInUser, currentDoctorId);
            loadWaitingQueue();
            loadInConsultationEntry();
            updateButtonStates();
            JOptionPane.showMessageDialog(this, "Next patient called.");
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void loadInConsultationEntry() {

        try {
            List<QueueEntry> all = queueService.getQueue(currentDoctorId);
            QueueEntry inConsultation = null;
            for (QueueEntry entry : all) {
                if (entry.getStatus() == PatientQueueStatus.IN_CONSULTATION) {
                    inConsultation = entry;
                    break;
                }
            }

            if (inConsultation == null) {
                currentEntryLabel.setText("No patient in consultation.");
                consultationIdLabel.setText("Consultation ID: -");
                currentEntryId = null;
                currentConsultationId = null;
                currentPatientId = null;
                patientNameLabel.setText("Patient: -");
                patientIdLabel.setText("ID: -");
                historyModel.setRowCount(0);
                tabbedPane.setEnabled(false);
                return;
            }

            if (!inConsultation.getId().equals(currentEntryId)) {
                currentConsultationId = null;
                consultationIdLabel.setText("Consultation ID: -");
            }
            currentEntryId = inConsultation.getId();
            if (currentConsultationId == null && inConsultation.getAppointmentId() != null) {
                for (Consultation past : facade.getPatientHistory(inConsultation.getPatient().getId())) {
                    if (inConsultation.getAppointmentId().equals(past.getAppointmentId())) {
                        currentConsultationId = past.getId();
                        consultationIdLabel.setText("Consultation ID: " + currentConsultationId);
                    }
                }
            }
            currentPatientId = inConsultation.getPatient().getId();

            currentEntryLabel.setText(
                    "In consultation: " + inConsultation.getPatient().getName()
                            + " (Patient " + currentPatientId + ")");

            loadPatientInfo();
            tabbedPane.setEnabled(true);

        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void startConsultation() {

        if (currentEntryId == null) {
            showError("No patient in consultation. Call next first.");
            return;
        }

        String diagnosis = diagnosisField.getText().trim();
        String notes = notesField.getText().trim();
        BigDecimal fee;
        try {
            fee = new BigDecimal(feeField.getText().trim());
        } catch (NumberFormatException e) {
            showError("Enter a valid consultation fee.");
            return;
        }

        try {
            Consultation consultation = facade.startConsultation(
                    loggedInUser, currentEntryId, diagnosis, notes, fee);

            currentConsultationId = consultation.getId();
            consultationIdLabel.setText("Consultation ID: " + currentConsultationId);

            diagnosisField.setText("");
            notesField.setText("");
            feeField.setText("");

            loadPrescriptions();
            loadTests();
            updateButtonStates();
            JOptionPane.showMessageDialog(this, "Consultation started.");

        } catch (ValidationException e) {
            showError("Validation error: " + e.getMessage());
        } catch (HospitalException e) {
            showError("Failed to start consultation: " + e.getMessage());
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void saveVitals() {

        if (currentConsultationId == null) {
            showError("Start a consultation first.");
            return;
        }

        try {
            double temperature = Double.parseDouble(tempField.getText().trim());
            int systolicBP = Integer.parseInt(systolicField.getText().trim());
            int diastolicBP = Integer.parseInt(diastolicField.getText().trim());
            int heartRate = Integer.parseInt(heartRateField.getText().trim());
            int respiratoryRate = Integer.parseInt(respiratoryField.getText().trim());
            int oxygenSaturation = Integer.parseInt(oxygenField.getText().trim());
            double weight = Double.parseDouble(weightField.getText().trim());
            LocalDateTime recordedAt = LocalDateTime.parse(recordedAtField.getText().trim());

            facade.saveVitals(loggedInUser, currentConsultationId,
                    temperature, systolicBP, diastolicBP,
                    heartRate, respiratoryRate, oxygenSaturation,
                    weight, recordedAt);

            tempField.setText("");
            systolicField.setText("");
            diastolicField.setText("");
            heartRateField.setText("");
            respiratoryField.setText("");
            oxygenField.setText("");
            weightField.setText("");

            JOptionPane.showMessageDialog(this, "Vital signs saved.");

        } catch (NumberFormatException e) {
            showError("Enter valid numeric values for vital signs.");
        } catch (ValidationException e) {
            showError("Validation error: " + e.getMessage());
        } catch (HospitalException e) {
            showError("Failed to save vitals: " + e.getMessage());
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void addPrescription() {

        if (currentConsultationId == null) {
            showError("Start a consultation first.");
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

            facade.addPrescription(loggedInUser, currentConsultationId,
                    medication.getMedicationId(), medication.getName(),
                    dosage, instructions, quantity);

            dosageField.setText("");
            instructionsField.setText("");
            quantityField.setText("1");

            loadPrescriptions();
            JOptionPane.showMessageDialog(this, "Prescription added.");

        } catch (NumberFormatException e) {
            showError("Enter a valid quantity.");
        } catch (ValidationException e) {
            showError("Validation error: " + e.getMessage());
        } catch (HospitalException e) {
            showError("Failed to add prescription: " + e.getMessage());
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void requestTest() {

        if (currentConsultationId == null) {
            showError("Start a consultation first.");
            return;
        }

        String testName = testNameField.getText().trim();
        String notes = testNotesField.getText().trim();

        try {
            MedicalTestRequest request = facade.requestTest(
                    loggedInUser, currentConsultationId, testName, notes);

            testNameField.setText("");
            testNotesField.setText("");

            loadTests();
            JOptionPane.showMessageDialog(this, "Test requested: " + request.getId());

        } catch (ValidationException e) {
            showError("Validation error: " + e.getMessage());
        } catch (HospitalException e) {
            showError("Failed to request test: " + e.getMessage());
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void completeVisit() {

        if (currentEntryId == null) {
            showError("No patient in consultation.");
            return;
        }

        try {
            facade.completeVisit(loggedInUser, currentEntryId);

            currentEntryId = null;
            currentConsultationId = null;
            currentPatientId = null;
            consultationIdLabel.setText("Consultation ID: -");
            currentEntryLabel.setText("No patient in consultation.");
            patientNameLabel.setText("Patient: -");
            patientIdLabel.setText("ID: -");
            historyModel.setRowCount(0);
            prescriptionModel.setRowCount(0);
            testModel.setRowCount(0);
            tabbedPane.setEnabled(false);

            loadWaitingQueue();
            loadInConsultationEntry();
            updateButtonStates();
            JOptionPane.showMessageDialog(this, "Visit completed.");

        } catch (ValidationException e) {
            showError("Validation error: " + e.getMessage());
        } catch (HospitalException e) {
            showError("Failed to complete visit: " + e.getMessage());
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void updateButtonStates() {

        boolean hasEntry = currentEntryId != null;
        boolean hasConsultation = currentConsultationId != null;

        startButton.setEnabled(hasEntry && !hasConsultation);
        completeVisitButton.setEnabled(hasConsultation);
        saveVitalsButton.setEnabled(hasConsultation);
        addPrescriptionButton.setEnabled(hasConsultation);
        requestTestButton.setEnabled(hasConsultation);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    @Override
    public void refresh() {
        refreshAll();
    }
}
