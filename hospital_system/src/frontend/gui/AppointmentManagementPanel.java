package gui;

import model.Appointment.Appointment;
import model.Appointment.AppointmentStatus;
import model.Patient.Patient;
import model.Staff.Doctor;
import model.User.Role;
import model.User.User;
import service.AppointmentService;
import service.ConsultationService;
import service.DoctorService;
import service.patient.PatientService;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

public class AppointmentManagementPanel extends JPanel implements Refreshable {

    private final User loggedInUser;
    private final AppointmentService appointmentService;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final ConsultationService consultationService;

    private JTable appointmentTable;
    private DefaultTableModel tableModel;
    private JComboBox<Object> statusFilter;

    public AppointmentManagementPanel(
            User loggedInUser,
            AppointmentService appointmentService,
            PatientService patientService,
            DoctorService doctorService,
            ConsultationService consultationService) {
        this.loggedInUser = loggedInUser;
        this.appointmentService = appointmentService;
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.consultationService = consultationService;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        initializeComponents();
        loadAppointments();
    }

    private void initializeComponents() {
        JLabel title = new JLabel("Appointments");
        title.setFont(new Font("Arial", Font.BOLD, 22));

        statusFilter = new JComboBox<>();
        statusFilter.addItem("ALL");
        for (AppointmentStatus status : AppointmentStatus.values()) {
            statusFilter.addItem(status);
        }

        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        filterPanel.add(new JLabel("Status:"));
        filterPanel.add(statusFilter);

        JPanel northPanel = new JPanel(new BorderLayout());
        northPanel.add(title, BorderLayout.NORTH);
        northPanel.add(filterPanel, BorderLayout.CENTER);
        add(northPanel, BorderLayout.NORTH);

        String[] columns = {
                "ID",
                "Patient",
                "Doctor",
                "Date",
                "Time",
                "Status",
                "Reason"
        };

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        appointmentTable = new JTable(tableModel);
        appointmentTable.setRowHeight(25);
        add(new JScrollPane(appointmentTable), BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));

        JButton bookButton = new JButton("Book Appointment");
        JButton checkInButton = new JButton("Check In");
        JButton startButton = new JButton("Start");
        JButton completeButton = new JButton("Complete");
        JButton cancelButton = new JButton("Cancel");
        JButton noShowButton = new JButton("No-Show");
        JButton refreshButton = new JButton("Refresh");

        boolean isDoctor = loggedInUser.getRole() == Role.DOCTOR;

        if (!isDoctor) {
            buttonPanel.add(bookButton);
            JButton rescheduleButton = new JButton("Reschedule");
            rescheduleButton.addActionListener(e -> reschedule());
            buttonPanel.add(rescheduleButton);
            buttonPanel.add(checkInButton);
        }

        if (isDoctor || loggedInUser.getRole() == Role.ADMIN) {
            buttonPanel.add(startButton);
            buttonPanel.add(completeButton);
        }

        if (!isDoctor) {
            buttonPanel.add(cancelButton);
            buttonPanel.add(noShowButton);
        }

        buttonPanel.add(refreshButton);
        add(buttonPanel, BorderLayout.SOUTH);

        statusFilter.addActionListener(e -> loadAppointments());
        bookButton.addActionListener(e -> bookAppointmentDialog());
        checkInButton.addActionListener(e -> changeStatus("Check In",
                id -> consultationService.checkIn(loggedInUser, id)));
        startButton.addActionListener(e -> changeStatus("Start",
                id -> appointmentService.startAppointment(loggedInUser, id)));
        completeButton.addActionListener(e -> changeStatus("Complete",
                id -> appointmentService.completeAppointment(loggedInUser, id)));
        cancelButton.addActionListener(e -> changeStatus("Cancel",
                id -> appointmentService.cancelAppointment(loggedInUser, id)));
        noShowButton.addActionListener(e -> changeStatus("No-Show",
                id -> appointmentService.markNoShow(loggedInUser, id)));
        refreshButton.addActionListener(e -> loadAppointments());
    }

    private interface StatusAction {
        void run(String appointmentId) throws Exception;
    }

    private void loadAppointments() {
        tableModel.setRowCount(0);

        try {
            List<Appointment> appointments = loggedInUser.getRole() == Role.DOCTOR
                    ? appointmentService.getAppointmentsByDoctor(loggedInUser.getId())
                    : appointmentService.getAllAppointments();

            Object filter = statusFilter.getSelectedItem();

            for (Appointment appointment : appointments) {
                if (filter instanceof AppointmentStatus
                        && appointment.getStatus() != filter) {
                    continue;
                }

                tableModel.addRow(new Object[] {
                        appointment.getId(),
                        patientName(appointment.getPatientId()),
                        doctorName(appointment.getDoctorId()),
                        appointment.getDate(),
                        appointment.getStartTime() + " - " + appointment.getEndTime(),
                        appointment.getStatus(),
                        appointment.getReason()
                });
            }
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private String patientName(String patientId) {
        try {
            return patientService.findPatientById(patientId).getName();
        } catch (Exception e) {
            return patientId;
        }
    }

    private String doctorName(String doctorId) {
        try {
            return doctorService.findDoctorById(doctorId).getName();
        } catch (Exception e) {
            return doctorId;
        }
    }

    private void bookAppointmentDialog() {
        JComboBox<Patient> patientCombo = new JComboBox<>();
        JComboBox<Doctor> doctorCombo = new JComboBox<>();

        try {
            for (Patient patient : patientService.getActivePatients()) {
                patientCombo.addItem(patient);
            }
            for (Doctor doctor : doctorService.getActiveDoctors()) {
                doctorCombo.addItem(doctor);
            }
        } catch (Exception e) {
            showError(e.getMessage());
            return;
        }

        patientCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);
                if (value instanceof Patient patient) {
                    setText(patient.getId() + " - " + patient.getName());
                }
                return this;
            }
        });

        doctorCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);
                if (value instanceof Doctor doctor) {
                    setText(doctor.getName() + " (" + doctor.getSpecialty() + ")");
                }
                return this;
            }
        });

        JTextField dateField = new JTextField();
        dateField.setToolTipText("Enter date as yyyy-MM-dd");

        JComboBox<LocalTime> slotCombo = new JComboBox<>();
        JTextField reasonField = new JTextField();

        Runnable refreshSlots = () -> {
            slotCombo.removeAllItems();

            Doctor doctor = (Doctor) doctorCombo.getSelectedItem();
            String dateText = dateField.getText().trim();
            if (doctor == null || dateText.isEmpty()) {
                return;
            }

            try {
                LocalDate date = LocalDate.parse(dateText);
                for (LocalTime slot : appointmentService.getAvailableSlots(doctor.getId(), date)) {
                    slotCombo.addItem(slot);
                }
            } catch (DateTimeParseException ignored) {
                // Wait until the user finishes typing yyyy-MM-dd
            } catch (Exception e) {
                showError(e.getMessage());
            }
        };

        doctorCombo.addActionListener(e -> refreshSlots.run());
        dateField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                refreshSlots.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                refreshSlots.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                refreshSlots.run();
            }
        });

        refreshSlots.run();

        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));
        panel.add(new JLabel("Patient:"));
        panel.add(patientCombo);
        panel.add(new JLabel("Doctor:"));
        panel.add(doctorCombo);
        panel.add(new JLabel("Date (yyyy-MM-dd):"));
        panel.add(dateField);
        panel.add(new JLabel("Free Slot:"));
        panel.add(slotCombo);
        panel.add(new JLabel("Reason:"));
        panel.add(reasonField);

        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Book Appointment",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            Patient patient = (Patient) patientCombo.getSelectedItem();
            Doctor doctor = (Doctor) doctorCombo.getSelectedItem();
            LocalTime slot = (LocalTime) slotCombo.getSelectedItem();

            if (patient == null) {
                throw new IllegalArgumentException("Please select a patient.");
            }
            if (doctor == null) {
                throw new IllegalArgumentException("Please select a doctor.");
            }

            String dateText = dateField.getText().trim();
            if (dateText.isEmpty()) {
                throw new IllegalArgumentException("Please enter a date (yyyy-MM-dd).");
            }
            LocalDate date = LocalDate.parse(dateText);

            if (slot == null) {
                throw new IllegalArgumentException("Please select a free slot.");
            }

            Appointment appointment = appointmentService.bookAppointment(
                    loggedInUser,
                    patient.getId(),
                    doctor.getId(),
                    date,
                    slot,
                    reasonField.getText());

            JOptionPane.showMessageDialog(
                    this,
                    "Appointment booked successfully!\nID: " + appointment.getId());

            loadAppointments();
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void changeStatus(String actionName, StatusAction action) {
        String appointmentId = getSelectedAppointmentId();
        if (appointmentId == null) {
            return;
        }

        int result = JOptionPane.showConfirmDialog(
                this,
                actionName + " appointment " + appointmentId + "?",
                "Confirm " + actionName,
                JOptionPane.YES_NO_OPTION);

        if (result != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            action.run(appointmentId);
            loadAppointments();
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private String getSelectedAppointmentId() {
        int selectedRow = appointmentTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select an appointment first.");
            return null;
        }
        return tableModel.getValueAt(selectedRow, 0).toString();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "Error",
                JOptionPane.ERROR_MESSAGE);
    }

    private void reschedule() {
        String id = getSelectedAppointmentId();
        if (id == null) {
            return;
        }

        String doctorId = null;
        try {
            for (Appointment appointment : appointmentService.getAllAppointments()) {
                if (appointment.getId().equals(id)) {
                    doctorId = appointment.getDoctorId();
                    break;
                }
            }
        } catch (Exception e) {
            showError(e.getMessage());
            return;
        }

        if (doctorId == null) {
            showError("Could not find doctor for appointment " + id + ".");
            return;
        }

        JTextField dateField = new JTextField();
        dateField.setToolTipText("Enter date as yyyy-MM-dd");

        JComboBox<LocalTime> slotCombo = new JComboBox<>();

        final String targetDoctorId = doctorId;
        Runnable refreshSlots = () -> {
            slotCombo.removeAllItems();

            String dateText = dateField.getText().trim();
            if (dateText.isEmpty()) {
                return;
            }

            try {
                LocalDate date = LocalDate.parse(dateText);
                for (LocalTime slot : appointmentService.getAvailableSlots(targetDoctorId, date)) {
                    slotCombo.addItem(slot);
                }
            } catch (DateTimeParseException ignored) {
                // Wait until the user finishes typing yyyy-MM-dd
            } catch (Exception e) {
                showError(e.getMessage());
            }
        };

        dateField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                refreshSlots.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                refreshSlots.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                refreshSlots.run();
            }
        });

        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));
        panel.add(new JLabel("New Date (yyyy-MM-dd):"));
        panel.add(dateField);
        panel.add(new JLabel("Free Slot:"));
        panel.add(slotCombo);

        if (JOptionPane.showConfirmDialog(this, panel, "Reschedule appointment",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            String dateText = dateField.getText().trim();
            if (dateText.isEmpty()) {
                throw new IllegalArgumentException("Please enter a date (yyyy-MM-dd).");
            }
            LocalDate date = LocalDate.parse(dateText);

            LocalTime slot = (LocalTime) slotCombo.getSelectedItem();
            if (slot == null) {
                throw new IllegalArgumentException("Please select a free slot.");
            }

            appointmentService.reschedule(loggedInUser, id, date, slot);
            loadAppointments();
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    @Override
    public void refresh() {
        loadAppointments();
    }
}