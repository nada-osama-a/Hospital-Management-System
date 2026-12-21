package gui;

import model.Appointment.Appointment;
import model.Appointment.AppointmentStatus;
import model.Staff.Doctor;
import model.user.Role;
import model.user.User;
import service.ConsultationService;
import service.DoctorService;

import exception.HospitalException;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

import java.math.BigDecimal;

public class AppointmentPanel extends JPanel {

    private User loggedInUser;
    private ConsultationService consultationService;
    private DoctorService doctorService;

    private JTable appointmentTable;
    private DefaultTableModel tableModel;

    public AppointmentPanel(User loggedInUser,
                            ConsultationService consultationService,
                            DoctorService doctorService) {

        this.loggedInUser = loggedInUser;
        this.consultationService = consultationService;
        this.doctorService = doctorService;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        initializeComponents();
        loadAppointments();
    }

    private void initializeComponents() {

        JLabel title = new JLabel("Appointments");
        title.setFont(new Font("Arial", Font.BOLD, 22));
        add(title, BorderLayout.NORTH);

        String[] columns = {
                "Appointment ID",
                "Patient ID",
                "Doctor ID",
                "Date / Time",
                "Reason",
                "Fee",
                "Status"
        };

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        appointmentTable = new JTable(tableModel);
        appointmentTable.setRowHeight(25);
        appointmentTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JScrollPane scrollPane = new JScrollPane(appointmentTable);
        add(scrollPane, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));

        JButton scheduleButton = new JButton("Schedule Appointment");
        JButton checkInButton = new JButton("Check In");
        JButton refreshButton = new JButton("Refresh");

        buttonPanel.add(scheduleButton);
        buttonPanel.add(checkInButton);
        buttonPanel.add(refreshButton);

        add(buttonPanel, BorderLayout.SOUTH);

        scheduleButton.addActionListener(e -> scheduleDialog());
        checkInButton.addActionListener(e -> checkIn());
        refreshButton.addActionListener(e -> loadAppointments());
    }

    private void loadAppointments() {

        tableModel.setRowCount(0);

        try {
            String doctorId = null;
            if (loggedInUser.getRole() == Role.DOCTOR) {
                doctorId = loggedInUser.getId();
            }

            List<Appointment> appointments;
            if (doctorId != null) {
                appointments = consultationService.getAppointmentsByDoctor(doctorId);
            } else {
                appointments = consultationService.getAllAppointments();
            }

            for (Appointment a : appointments) {
                tableModel.addRow(new Object[]{
                        a.getId(),
                        a.getPatientId(),
                        a.getDoctorId(),
                        a.getAppointmentDateTime() != null
                                ? a.getAppointmentDateTime().toString()
                                : "",
                        a.getReason(),
                        a.getConsultationFee(),
                        a.getStatus()
                });
            }
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private Appointment getSelectedAppointment() {

        int selectedRow = appointmentTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(
                    this, "Please select an appointment first.");
            return null;
        }

        String id = tableModel.getValueAt(selectedRow, 0).toString();

        try {
            return consultationService.findAppointmentById(id);
        } catch (Exception e) {
            showError(e.getMessage());
            return null;
        }
    }

    private void scheduleDialog() {

        JTextField patientIdField = new JTextField();
        JTextField dateField = new JTextField(LocalDate.now().toString());
        JTextField reasonField = new JTextField();
        JTextField feeField = new JTextField();

        JComboBox<Doctor> doctorCombo = new JComboBox<>();
        loadDoctors(doctorCombo);

        JComboBox<String> hourCombo = new JComboBox<>();
        JComboBox<String> minuteCombo = new JComboBox<>();
        for (int h = 0; h < 24; h++) {
            hourCombo.addItem(String.format("%02d", h));
        }
        for (int m = 0; m < 60; m += 15) {
            minuteCombo.addItem(String.format("%02d", m));
        }
        hourCombo.setSelectedItem("09");
        minuteCombo.setSelectedItem("00");

        JPanel timePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        timePanel.add(new JLabel("Time:"));
        timePanel.add(hourCombo);
        timePanel.add(new JLabel(":"));
        timePanel.add(minuteCombo);

        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));
        panel.add(new JLabel("Patient ID:"));
        panel.add(patientIdField);
        panel.add(new JLabel("Doctor:"));
        panel.add(doctorCombo);
        panel.add(new JLabel("Date (YYYY-MM-DD):"));
        panel.add(dateField);
        panel.add(timePanel);
        panel.add(new JLabel("Reason:"));
        panel.add(reasonField);
        panel.add(new JLabel("Consultation Fee:"));
        panel.add(feeField);

        int result = JOptionPane.showConfirmDialog(
                this, panel, "Schedule Appointment",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            String patientId = patientIdField.getText().trim();
            Doctor selectedDoctor = (Doctor) doctorCombo.getSelectedItem();
            if (selectedDoctor == null) {
                throw new IllegalArgumentException("Please select a doctor.");
            }

            LocalDate date = LocalDate.parse(dateField.getText().trim());
            LocalTime time = LocalTime.parse(
                    hourCombo.getSelectedItem() + ":" + minuteCombo.getSelectedItem());
            LocalDateTime dateTime = LocalDateTime.of(date, time);

            String reason = reasonField.getText().trim();
            BigDecimal fee = new BigDecimal(feeField.getText().trim());

            consultationService.scheduleAppointment(
                    loggedInUser, patientId, selectedDoctor.getId(),
                    dateTime, reason, fee);

            JOptionPane.showMessageDialog(this, "Appointment scheduled.");
            loadAppointments();
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void checkIn() {

        Appointment appointment = getSelectedAppointment();
        if (appointment == null) return;

        int choice = JOptionPane.showConfirmDialog(
                this, "Check in this patient and add to the live queue?",
                "Confirm Check In", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) return;

        try {
            consultationService.checkIn(loggedInUser, appointment.getId());
            JOptionPane.showMessageDialog(this, "Patient checked in to queue.");
            loadAppointments();
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void loadDoctors(JComboBox<Doctor> doctorCombo) {

        try {
            List<Doctor> doctors;
            if (loggedInUser.getRole() == Role.DOCTOR) {
                doctors = List.of(doctorService.findDoctorById(loggedInUser.getId()));
            } else {
                doctors = doctorService.getActiveDoctors();
            }
            for (Doctor doctor : doctors) {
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
