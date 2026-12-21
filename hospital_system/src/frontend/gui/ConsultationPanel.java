
package gui;

import model.Clinical.Consultation;
import model.Clinical.MedicalTestRequest;
import model.Patient.Patient;
import model.Patient.PatientQueueStatus;
import model.Patient.QueueEntry;
import model.Pharmacy.Medication;
import model.Pharmacy.Prescription;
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
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class ConsultationPanel extends JPanel implements Refreshable {

    private User loggedInUser;

    private ConsultationService consultationService;
    private PatientQueueService queueService;
    private DoctorService doctorService;
    private PharmacyService pharmacyService;

    private ConsultationFacade facade;

    // Main components
    private JTabbedPane tabbedPane;

    // Patient information
    private JLabel patientNameLabel;
    private JLabel patientIdLabel;
    private JTable historyTable;
    private DefaultTableModel historyModel;

    // Consultation information
    private JLabel currentEntryLabel;
    private JLabel consultationIdLabel;

    private JTextField diagnosisField;
    private JTextField notesField;
    private JTextField feeField;

    private JButton startButton;
    private JButton completeVisitButton;
    private JButton refreshButton;

    // Vitals
    private JTextField tempField;
    private JTextField systolicField;
    private JTextField diastolicField;
    private JTextField heartRateField;
    private JTextField respiratoryField;
    private JTextField oxygenField;
    private JTextField weightField;
    private JTextField recordedAtField;

    private JButton saveVitalsButton;

    // Prescriptions
    private JComboBox<Medication> medicationCombo;

    private JTextField dosageField;
    private JTextField instructionsField;
    private JTextField quantityField;

    private JButton addPrescriptionButton;

    private JTable prescriptionTable;
    private DefaultTableModel prescriptionModel;

    // Medical tests
    private JTextField testNameField;
    private JTextField testNotesField;

    private JButton requestTestButton;

    private JTable testTable;
    private DefaultTableModel testModel;

    // Waiting queue
    private JTable waitingTable;
    private DefaultTableModel waitingModel;

    private JButton callNextButton;

    // Current selection
    private String currentDoctorId;
    private String currentEntryId;
    private String currentConsultationId;
    private String currentPatientId;

    // ================= CONSTRUCTOR =================

    public ConsultationPanel(
            User loggedInUser,
            ConsultationService consultationService,
            PatientQueueService queueService,
            DoctorService doctorService,
            PharmacyService pharmacyService) {

        this.loggedInUser = loggedInUser;
        this.consultationService = consultationService;
        this.queueService = queueService;
        this.doctorService = doctorService;
        this.pharmacyService = pharmacyService;

        this.facade = new ConsultationFacade(
                consultationService,
                queueService);

        this.currentDoctorId = resolveDoctorId();

        setLayout(new BorderLayout(12, 12));
        setBackground(new Color(245, 247, 250));

        setBorder(BorderFactory.createEmptyBorder(
                15, 15, 15, 15));

        initializeComponents();

        refreshAll();
    }

    // ================= INITIALIZATION =================

    private String resolveDoctorId() {

        if (loggedInUser.getRole() == Role.DOCTOR || loggedInUser.getRole() == Role.ADMIN) {
            return loggedInUser.getId();
        }

        return null;
    }

    private void initializeComponents() {

        // Header
        JPanel header = createHeader();

        add(header, BorderLayout.NORTH);

        // Main content
        JPanel center = new JPanel(new BorderLayout(12, 12));
        center.setOpaque(false);

        // Waiting queue
        center.add(createWaitingSection(), BorderLayout.NORTH);

        // Consultation tabs
        tabbedPane = createTabbedPane();
        tabbedPane.setEnabled(false);

        center.add(tabbedPane, BorderLayout.CENTER);

        // Patient information
        JPanel patientPanel = createPatientInfoPanel();

        // Split main content and patient information
        JSplitPane splitPane = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                center,
                patientPanel);

        splitPane.setResizeWeight(0.75);
        splitPane.setDividerSize(8);
        splitPane.setBorder(null);

        add(splitPane, BorderLayout.CENTER);

        // Bottom action buttons
        startButton = new JButton("Start Consultation");
        completeVisitButton = new JButton("Complete Visit");
        refreshButton = new JButton("Refresh");

        startButton.addActionListener(e -> startConsultation());

        completeVisitButton.addActionListener(e -> completeVisit());

        refreshButton.addActionListener(e -> refreshAll());

        JPanel actionPanel = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 10, 5));

        actionPanel.setOpaque(false);

        actionPanel.add(refreshButton);
        actionPanel.add(startButton);
        actionPanel.add(completeVisitButton);

        add(actionPanel, BorderLayout.SOUTH);

        // Waiting queue button
        callNextButton.addActionListener(e -> callNext());

        updateButtonStates();
    }

    private JPanel createHeader() {

        JPanel panel = new JPanel(new BorderLayout());

        panel.setOpaque(false);

        JLabel title = new JLabel("Medical Consultations");

        title.setFont(new Font(
                "Arial",
                Font.BOLD,
                24));

        JLabel subtitle = new JLabel(
                "Manage patient consultations and medical records");

        subtitle.setFont(new Font(
                "Arial",
                Font.PLAIN,
                13));

        subtitle.setForeground(Color.GRAY);

        JPanel titlePanel = new JPanel();

        titlePanel.setLayout(new BoxLayout(
                titlePanel,
                BoxLayout.Y_AXIS));

        titlePanel.setOpaque(false);

        titlePanel.add(title);

        titlePanel.add(Box.createVerticalStrut(5));

        titlePanel.add(subtitle);

        panel.add(titlePanel, BorderLayout.WEST);

        return panel;
    }

    // ================= WAITING QUEUE =================

    private JPanel createWaitingSection() {

        JPanel panel = new JPanel(new BorderLayout(8, 8));

        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(),
                "Waiting Queue"));

        String[] columns = {
                "Entry ID",
                "Patient",
                "Doctor",
                "Priority",
                "Status",
                "Joined At"
        };

        waitingModel = new DefaultTableModel(columns, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        waitingTable = new JTable(waitingModel);

        waitingTable.setRowHeight(25);

        waitingTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        waitingTable.getTableHeader().setReorderingAllowed(false);

        JScrollPane scrollPane = new JScrollPane(waitingTable);

        scrollPane.setPreferredSize(new Dimension(0, 120));

        panel.add(scrollPane, BorderLayout.CENTER);

        callNextButton = new JButton("Call Next Patient");

        panel.add(callNextButton, BorderLayout.SOUTH);

        return panel;
    }

    // ================= TABS =================

    private JTabbedPane createTabbedPane() {

        JTabbedPane tabs = new JTabbedPane();

        tabs.addTab("Vitals", createVitalsTab());

        tabs.addTab("Diagnosis and Notes", createDiagnosisTab());

        tabs.addTab("Prescription", createPrescriptionTab());

        tabs.addTab("Medical Tests", createTestsTab());

        return tabs;
    }

    // ================= VITALS TAB =================

    private JPanel createVitalsTab() {

        JPanel panel = new JPanel(new BorderLayout(10, 15));

        panel.setBorder(BorderFactory.createEmptyBorder(
                15, 15, 15, 15));

        JPanel form = new JPanel(
                new GridLayout(0, 2, 12, 12));

        tempField = new JTextField();

        systolicField = new JTextField();

        diastolicField = new JTextField();

        heartRateField = new JTextField();

        respiratoryField = new JTextField();

        oxygenField = new JTextField();

        weightField = new JTextField();

        recordedAtField = new JTextField(
                LocalDateTime.now().toString());

        addFormField(form, "Temperature:", tempField);

        addFormField(form, "Systolic BP:", systolicField);

        addFormField(form, "Diastolic BP:", diastolicField);

        addFormField(form, "Heart Rate:", heartRateField);

        addFormField(form, "Respiratory Rate:", respiratoryField);

        addFormField(form, "Oxygen Saturation:", oxygenField);

        addFormField(form, "Weight:", weightField);

        addFormField(form, "Recorded At:", recordedAtField);

        saveVitalsButton = new JButton("Save Vital Signs");

        saveVitalsButton.addActionListener(e -> saveVitals());

        JPanel buttonPanel = new JPanel(
                new FlowLayout(FlowLayout.RIGHT));

        buttonPanel.add(saveVitalsButton);

        panel.add(form, BorderLayout.CENTER);

        panel.add(buttonPanel, BorderLayout.SOUTH);

        return panel;
    }

    // ================= DIAGNOSIS TAB =================

    private JPanel createDiagnosisTab() {

        JPanel panel = new JPanel(new BorderLayout(10, 15));

        panel.setBorder(BorderFactory.createEmptyBorder(
                15, 15, 15, 15));

        currentEntryLabel = new JLabel(
                "No patient in consultation.");

        currentEntryLabel.setFont(new Font(
                "Arial",
                Font.BOLD,
                15));

        JPanel form = new JPanel(
                new GridLayout(0, 2, 12, 15));

        diagnosisField = new JTextField();

        notesField = new JTextField();

        feeField = new JTextField();

        addFormField(form, "Diagnosis:", diagnosisField);

        addFormField(form, "Notes:", notesField);

        addFormField(form, "Consultation Fee:", feeField);

        consultationIdLabel = new JLabel(
                "Consultation ID: -");

        consultationIdLabel.setForeground(Color.GRAY);

        panel.add(currentEntryLabel, BorderLayout.NORTH);

        panel.add(form, BorderLayout.CENTER);

        panel.add(consultationIdLabel, BorderLayout.SOUTH);

        return panel;
    }

    // ================= PRESCRIPTION TAB =================

    private JPanel createPrescriptionTab() {

        JPanel panel = new JPanel(new BorderLayout(10, 15));

        panel.setBorder(BorderFactory.createEmptyBorder(
                15, 15, 15, 15));

        medicationCombo = new JComboBox<>();

        loadMedications();

        dosageField = new JTextField();

        instructionsField = new JTextField();

        quantityField = new JTextField("1");

        JPanel form = new JPanel(
                new GridLayout(0, 2, 12, 12));

        addFormField(form, "Medication:", medicationCombo);

        addFormField(form, "Dosage:", dosageField);

        addFormField(form, "Instructions:", instructionsField);

        addFormField(form, "Quantity:", quantityField);

        addPrescriptionButton = new JButton("Add Prescription");

        addPrescriptionButton.addActionListener(
                e -> addPrescription());

        JPanel top = new JPanel(new BorderLayout(10, 10));

        top.add(form, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(
                new FlowLayout(FlowLayout.RIGHT));

        buttonPanel.add(addPrescriptionButton);

        top.add(buttonPanel, BorderLayout.SOUTH);

        String[] columns = {
                "Prescription ID",
                "Medication",
                "Dosage",
                "Quantity"
        };

        prescriptionModel = new DefaultTableModel(columns, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        prescriptionTable = new JTable(prescriptionModel);

        prescriptionTable.setRowHeight(25);

        prescriptionTable.getTableHeader().setReorderingAllowed(false);

        panel.add(top, BorderLayout.NORTH);

        panel.add(
                new JScrollPane(prescriptionTable),
                BorderLayout.CENTER);

        return panel;
    }

    // ================= MEDICAL TESTS TAB =================

    private JPanel createTestsTab() {

        JPanel panel = new JPanel(new BorderLayout(10, 15));

        panel.setBorder(BorderFactory.createEmptyBorder(
                15, 15, 15, 15));

        testNameField = new JTextField();

        testNotesField = new JTextField();

        JPanel form = new JPanel(
                new GridLayout(0, 2, 12, 12));

        addFormField(form, "Test Name:", testNameField);

        addFormField(form, "Notes:", testNotesField);

        requestTestButton = new JButton("Request Test");

        requestTestButton.addActionListener(
                e -> requestTest());

        JPanel top = new JPanel(new BorderLayout(10, 10));

        top.add(form, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(
                new FlowLayout(FlowLayout.RIGHT));

        buttonPanel.add(requestTestButton);

        top.add(buttonPanel, BorderLayout.SOUTH);

        String[] columns = {
                "Test ID",
                "Test Name",
                "Status",
                "Requested At"
        };

        testModel = new DefaultTableModel(columns, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        testTable = new JTable(testModel);

        testTable.setRowHeight(25);

        testTable.getTableHeader().setReorderingAllowed(false);

        panel.add(top, BorderLayout.NORTH);

        panel.add(
                new JScrollPane(testTable),
                BorderLayout.CENTER);

        return panel;
    }

    // ================= PATIENT INFORMATION =================

    private JPanel createPatientInfoPanel() {

        JPanel panel = new JPanel(new BorderLayout(10, 15));

        panel.setPreferredSize(new Dimension(280, 0));

        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(
                        BorderFactory.createEtchedBorder(),
                        "Current Patient"),
                BorderFactory.createEmptyBorder(
                        10, 10, 10, 10)));

        // Patient details
        JPanel infoPanel = new JPanel();

        infoPanel.setLayout(new BoxLayout(
                infoPanel,
                BoxLayout.Y_AXIS));

        patientNameLabel = new JLabel("Patient: -");

        patientNameLabel.setFont(new Font(
                "Arial",
                Font.BOLD,
                16));

        patientIdLabel = new JLabel("ID: -");

        patientIdLabel.setForeground(Color.GRAY);

        infoPanel.add(patientNameLabel);

        infoPanel.add(Box.createVerticalStrut(8));

        infoPanel.add(patientIdLabel);

        // History
        JLabel historyLabel = new JLabel(
                "Consultation History");

        historyLabel.setFont(new Font(
                "Arial",
                Font.BOLD,
                14));

        String[] columns = {
                "Consultation ID",
                "Diagnosis",
                "Fee",
                "Created At"
        };

        historyModel = new DefaultTableModel(columns, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        historyTable = new JTable(historyModel);

        historyTable.setRowHeight(25);

        historyTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        historyTable.setAutoResizeMode(
                JTable.AUTO_RESIZE_OFF);

        historyTable.getTableHeader().setReorderingAllowed(false);

        JScrollPane historyScroll = new JScrollPane(
                historyTable);

        JPanel historyPanel = new JPanel(
                new BorderLayout(5, 10));

        historyPanel.add(
                historyLabel,
                BorderLayout.NORTH);

        historyPanel.add(
                historyScroll,
                BorderLayout.CENTER);

        panel.add(infoPanel, BorderLayout.NORTH);

        panel.add(historyPanel, BorderLayout.CENTER);

        return panel;
    }

    // ================= FORM HELPER =================

    private void addFormField(
            JPanel panel,
            String label,
            Component field) {

        JLabel jLabel = new JLabel(label);

        jLabel.setFont(new Font(
                "Arial",
                Font.PLAIN,
                13));

        panel.add(jLabel);

        panel.add(field);
    }

    // ================= REFRESH =================

    private void refreshAll() {

        loadWaitingQueue();

        loadInConsultationEntry();

        loadPatientInfo();

        loadMedications();

        loadPrescriptions();

        loadTests();

        updateButtonStates();
    }

    // ================= LOAD WAITING QUEUE =================

    private void loadWaitingQueue() {

    waitingModel.setRowCount(0);

    try {

        // Doctor sees their own queue.
        // Admin sees all doctors' queues.
        String doctorFilter =
                loggedInUser.getRole() == Role.DOCTOR
                        ? currentDoctorId
                        : null;

        List<QueueEntry> entries =
                queueService.getQueue(doctorFilter);

        for (QueueEntry entry : entries) {

            String doctorName = "Unknown";

            try {
                doctorName = doctorService
                        .findDoctorById(entry.getDoctorId())
                        .getName();
            } catch (Exception ignored) {
            }

            waitingModel.addRow(new Object[] {

                entry.getId(),

                entry.getPatient().getName(),

                doctorName,

                entry.getPriority() != null
                        ? entry.getPriority().name()
                        : "NORMAL",

                entry.getStatus().name(),

                entry.getJoinedAt() != null
                        ? entry.getJoinedAt().toString()
                        : ""
            });
        }

    } catch (Exception e) {

        showError(e.getMessage());
    }
}

    // ================= LOAD PATIENT INFORMATION =================

    private void loadPatientInfo() {

        if (currentPatientId == null) {

            patientNameLabel.setText("Patient: -");

            patientIdLabel.setText("ID: -");

            historyModel.setRowCount(0);

            return;
        }

        try {

            Patient patient = queueService.findPatientById(
                    currentPatientId);

            patientNameLabel.setText(
                    "Patient: " + patient.getName());

            patientIdLabel.setText(
                    "ID: " + patient.getId());

            historyModel.setRowCount(0);

            List<Consultation> history = facade.getPatientHistory(currentPatientId);

            for (Consultation c : history) {

                historyModel.addRow(new Object[] {

                        c.getId(),

                        c.getDiagnosis(),

                        c.getConsultationFee(),

                        c.getCreatedAt() != null
                                ? c.getCreatedAt().toString()
                                : ""
                });
            }

        } catch (Exception e) {

            showError(e.getMessage());
        }
    }

    // ================= LOAD MEDICATIONS =================

    private void loadMedications() {

        if (medicationCombo == null) {
            return;
        }

        medicationCombo.removeAllItems();

        try {

            for (Medication medication : pharmacyService.getAllMedications()) {

                medicationCombo.addItem(medication);
            }

            medicationCombo.setRenderer(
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

                            if (value instanceof Medication) {

                                Medication m = (Medication) value;

                                setText(
                                        m.getName()
                                                + " ("
                                                + m.getStockStatus()
                                                + ")");
                            }

                            return this;
                        }
                    });

        } catch (Exception e) {

            showError(e.getMessage());
        }
    }

    // ================= LOAD PRESCRIPTIONS =================

    private void loadPrescriptions() {

        prescriptionModel.setRowCount(0);

        if (currentConsultationId == null) {
            return;
        }

        try {

            List<Prescription> prescriptions = consultationService.getPrescriptionsByConsultation(
                    currentConsultationId);

            for (Prescription p : prescriptions) {

                prescriptionModel.addRow(new Object[] {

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

    // ================= LOAD MEDICAL TESTS =================

    private void loadTests() {

        testModel.setRowCount(0);

        if (currentConsultationId == null) {
            return;
        }

        try {

            Consultation consultation = consultationService.findConsultationById(
                    currentConsultationId);

            for (MedicalTestRequest tr : consultation.getMedicalTestRequests()) {

                testModel.addRow(new Object[] {

                        tr.getId(),

                        tr.getTestName(),

                        tr.getStatus(),

                        tr.getRequestedAt() != null
                                ? tr.getRequestedAt().toString()
                                : ""
                });
            }

        } catch (Exception e) {

            showError(e.getMessage());
        }
    }

    // ================= CALL NEXT PATIENT =================

    private void callNext() {

        if (loggedInUser.getRole() != Role.DOCTOR) {

            try {

                Object[] doctors = doctorService.getActiveDoctors().toArray();

                if (doctors.length == 0) {

                    showError("No active doctors available.");

                    return;
                }

                Object chosen = JOptionPane.showInputDialog(
                        this,
                        "Select a doctor:",
                        "Call Next Patient",
                        JOptionPane.PLAIN_MESSAGE,
                        null,
                        doctors,
                        doctors[0]);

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

            queueService.callNext(
                    loggedInUser,
                    currentDoctorId);

            loadWaitingQueue();

            loadInConsultationEntry();

            updateButtonStates();

            JOptionPane.showMessageDialog(
                    this,
                    "Next patient called successfully.");

        } catch (Exception e) {

            showError(e.getMessage());
        }
    }

    // ================= LOAD CURRENT CONSULTATION ENTRY =================

    private void loadInConsultationEntry() {

        if (currentDoctorId == null) {

            clearCurrentPatient();

            return;
        }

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

                clearCurrentPatient();

                return;
            }

            if (!inConsultation.getId().equals(currentEntryId)) {

                currentConsultationId = null;

                consultationIdLabel.setText(
                        "Consultation ID: -");
            }

            currentEntryId = inConsultation.getId();

            // Find an existing consultation for this appointment
            if (currentConsultationId == null
                    && inConsultation.getAppointmentId() != null) {

                for (Consultation past : facade.getPatientHistory(
                        inConsultation.getPatient().getId())) {

                    if (inConsultation.getAppointmentId()
                            .equals(past.getAppointmentId())) {

                        currentConsultationId = past.getId();

                        consultationIdLabel.setText(
                                "Consultation ID: "
                                        + currentConsultationId);

                        break;
                    }
                }
            }

            currentPatientId = inConsultation.getPatient().getId();

            currentEntryLabel.setText(
                    "In consultation: "
                            + inConsultation.getPatient().getName()
                            + " (Patient "
                            + currentPatientId
                            + ")");

            loadPatientInfo();

            tabbedPane.setEnabled(true);

        } catch (Exception e) {

            showError(e.getMessage());
        }
    }

    // ================= CLEAR CURRENT PATIENT =================

    private void clearCurrentPatient() {

        currentEntryId = null;

        currentConsultationId = null;

        currentPatientId = null;

        currentEntryLabel.setText(
                "No patient in consultation.");

        consultationIdLabel.setText(
                "Consultation ID: -");

        patientNameLabel.setText("Patient: -");

        patientIdLabel.setText("ID: -");

        historyModel.setRowCount(0);

        prescriptionModel.setRowCount(0);

        testModel.setRowCount(0);

        tabbedPane.setEnabled(false);

        updateButtonStates();
    }

    // ================= START CONSULTATION =================

    private void startConsultation() {

        if (currentEntryId == null) {

            showError(
                    "No patient in consultation. Call next first.");

            return;
        }

        String diagnosis = diagnosisField.getText().trim();

        String notes = notesField.getText().trim();

        BigDecimal fee;

        try {

            fee = new BigDecimal(
                    feeField.getText().trim());

        } catch (NumberFormatException e) {

            showError("Enter a valid consultation fee.");

            return;
        }

        try {

            Consultation consultation = facade.startConsultation(
                    loggedInUser,
                    currentEntryId,
                    diagnosis,
                    notes,
                    fee);

            currentConsultationId = consultation.getId();

            consultationIdLabel.setText(
                    "Consultation ID: "
                            + currentConsultationId);

            diagnosisField.setText("");

            notesField.setText("");

            feeField.setText("");

            loadPrescriptions();

            loadTests();

            updateButtonStates();

            JOptionPane.showMessageDialog(
                    this,
                    "Consultation started successfully.");

        } catch (ValidationException e) {

            showError(
                    "Validation error: " + e.getMessage());

        } catch (HospitalException e) {

            showError(
                    "Failed to start consultation: "
                            + e.getMessage());

        } catch (Exception e) {

            showError(e.getMessage());
        }
    }

    // ================= SAVE VITALS =================

    private void saveVitals() {

        if (currentConsultationId == null) {

            showError("Start a consultation first.");

            return;
        }

        try {

            double temperature = Double.parseDouble(
                    tempField.getText().trim());

            int systolicBP = Integer.parseInt(
                    systolicField.getText().trim());

            int diastolicBP = Integer.parseInt(
                    diastolicField.getText().trim());

            int heartRate = Integer.parseInt(
                    heartRateField.getText().trim());

            int respiratoryRate = Integer.parseInt(
                    respiratoryField.getText().trim());

            int oxygenSaturation = Integer.parseInt(
                    oxygenField.getText().trim());

            double weight = Double.parseDouble(
                    weightField.getText().trim());

            LocalDateTime recordedAt = LocalDateTime.parse(
                    recordedAtField.getText().trim());

            facade.saveVitals(
                    loggedInUser,
                    currentConsultationId,
                    temperature,
                    systolicBP,
                    diastolicBP,
                    heartRate,
                    respiratoryRate,
                    oxygenSaturation,
                    weight,
                    recordedAt);

            tempField.setText("");

            systolicField.setText("");

            diastolicField.setText("");

            heartRateField.setText("");

            respiratoryField.setText("");

            oxygenField.setText("");

            weightField.setText("");

            recordedAtField.setText(
                    LocalDateTime.now().toString());

            JOptionPane.showMessageDialog(
                    this,
                    "Vital signs saved successfully.");

        } catch (NumberFormatException e) {

            showError(
                    "Enter valid numeric values for vital signs.");

        } catch (ValidationException e) {

            showError(
                    "Validation error: " + e.getMessage());

        } catch (HospitalException e) {

            showError(
                    "Failed to save vitals: " + e.getMessage());

        } catch (Exception e) {

            showError(e.getMessage());
        }
    }

    // ================= ADD PRESCRIPTION =================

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

            int quantity = Integer.parseInt(
                    quantityField.getText().trim());

            facade.addPrescription(
                    loggedInUser,
                    currentConsultationId,
                    medication.getMedicationId(),
                    medication.getName(),
                    dosage,
                    instructions,
                    quantity);

            dosageField.setText("");

            instructionsField.setText("");

            quantityField.setText("1");

            loadPrescriptions();

            JOptionPane.showMessageDialog(
                    this,
                    "Prescription added successfully.");

        } catch (NumberFormatException e) {

            showError("Enter a valid quantity.");

        } catch (ValidationException e) {

            showError(
                    "Validation error: " + e.getMessage());

        } catch (HospitalException e) {

            showError(
                    "Failed to add prescription: "
                            + e.getMessage());

        } catch (Exception e) {

            showError(e.getMessage());
        }
    }

    // ================= REQUEST MEDICAL TEST =================

    private void requestTest() {

        if (currentConsultationId == null) {

            showError("Start a consultation first.");

            return;
        }

        String testName = testNameField.getText().trim();

        String notes = testNotesField.getText().trim();

        try {

            MedicalTestRequest request = facade.requestTest(
                    loggedInUser,
                    currentConsultationId,
                    testName,
                    notes);

            testNameField.setText("");

            testNotesField.setText("");

            loadTests();

            JOptionPane.showMessageDialog(
                    this,
                    "Test requested successfully: "
                            + request.getId());

        } catch (ValidationException e) {

            showError(
                    "Validation error: " + e.getMessage());

        } catch (HospitalException e) {

            showError(
                    "Failed to request test: "
                            + e.getMessage());

        } catch (Exception e) {

            showError(e.getMessage());
        }
    }

    // ================= COMPLETE VISIT =================

    private void completeVisit() {

        if (currentEntryId == null) {

            showError("No patient in consultation.");

            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to complete this visit?",
                "Complete Visit",
                JOptionPane.YES_NO_OPTION);

        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try {

            facade.completeVisit(
                    loggedInUser,
                    currentEntryId);

            clearCurrentPatient();

            loadWaitingQueue();

            loadInConsultationEntry();

            updateButtonStates();

            JOptionPane.showMessageDialog(
                    this,
                    "Visit completed successfully.");

        } catch (ValidationException e) {

            showError(
                    "Validation error: " + e.getMessage());

        } catch (HospitalException e) {

            showError(
                    "Failed to complete visit: "
                            + e.getMessage());

        } catch (Exception e) {

            showError(e.getMessage());
        }
    }

    // ================= BUTTON STATES =================

    private void updateButtonStates() {

        boolean hasEntry = currentEntryId != null;

        boolean hasConsultation = currentConsultationId != null;

        if (startButton != null) {

            startButton.setEnabled(
                    hasEntry && !hasConsultation);
        }

        if (completeVisitButton != null) {

            completeVisitButton.setEnabled(
                    hasEntry && hasConsultation);
        }

        if (saveVitalsButton != null) {

            saveVitalsButton.setEnabled(
                    hasConsultation);
        }

        if (addPrescriptionButton != null) {

            addPrescriptionButton.setEnabled(
                    hasConsultation);
        }

        if (requestTestButton != null) {

            requestTestButton.setEnabled(
                    hasConsultation);
        }
    }

    // ================= ERROR MESSAGE =================

    private void showError(String message) {

        JOptionPane.showMessageDialog(
                this,
                message != null ? message : "An unexpected error occurred.",
                "Error",
                JOptionPane.ERROR_MESSAGE);
    }

    // ================= REFRESHABLE =================

    @Override
    public void refresh() {

        refreshAll();
    }
}