package gui;

import model.Appointment.Appointment;
import model.Staff.Doctor;
import model.User.Role;
import model.User.User;
import service.AppointmentService;
import service.DoctorService;
import service.patient.PatientService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class DoctorSchedulePanel extends JPanel {

    private User loggedInUser;

    private AppointmentService appointmentService;
    private PatientService patientService;
    private DoctorService doctorService;

    private JComboBox<Doctor> doctorCombo;
    private JTextField dateField;
    private JLabel infoLabel;

    private JTable scheduleTable;
    private DefaultTableModel tableModel;

    public DoctorSchedulePanel(
            User loggedInUser,
            AppointmentService appointmentService,
            PatientService patientService,
            DoctorService doctorService) {

        this.loggedInUser = loggedInUser;
        this.appointmentService = appointmentService;
        this.patientService = patientService;
        this.doctorService = doctorService;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        initializeComponents();
        loadSchedule();
    }

    // Initialize GUI components
    private void initializeComponents() {

        JLabel title = new JLabel("Doctor Schedule");
        title.setFont(new Font("Arial", Font.BOLD, 22));

        doctorCombo = new JComboBox<>();

        loadDoctorsIntoCombo();

        dateField = new JTextField(LocalDate.now().toString(), 10);

        JButton previousButton = new JButton("<");
        JButton todayButton = new JButton("Today");
        JButton nextButton = new JButton(">");
        JButton loadButton = new JButton("Show");

        JPanel controlPanel = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 8, 5)
        );

        controlPanel.add(new JLabel("Doctor:"));
        controlPanel.add(doctorCombo);
        controlPanel.add(new JLabel("Date (yyyy-MM-dd):"));
        controlPanel.add(previousButton);
        controlPanel.add(dateField);
        controlPanel.add(nextButton);
        controlPanel.add(todayButton);
        controlPanel.add(loadButton);

        infoLabel = new JLabel(" ");

        JPanel northPanel = new JPanel(new BorderLayout());
        northPanel.add(title, BorderLayout.NORTH);
        northPanel.add(controlPanel, BorderLayout.CENTER);
        northPanel.add(infoLabel, BorderLayout.SOUTH);

        add(northPanel, BorderLayout.NORTH);

        String[] columns = {
                "Time",
                "Status",
                "Patient",
                "Appointment ID",
                "Reason"
        };

        tableModel = new DefaultTableModel(columns, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        scheduleTable = new JTable(tableModel);
        scheduleTable.setRowHeight(25);

        add(new JScrollPane(scheduleTable), BorderLayout.CENTER);

        doctorCombo.addActionListener(e -> loadSchedule());
        dateField.addActionListener(e -> loadSchedule());
        loadButton.addActionListener(e -> loadSchedule());

        previousButton.addActionListener(e -> moveDate(-1));
        nextButton.addActionListener(e -> moveDate(1));

        todayButton.addActionListener(e -> {
            dateField.setText(LocalDate.now().toString());
            loadSchedule();
        });
    }

    // A doctor only sees his own schedule
    private void loadDoctorsIntoCombo() {

        try {

            for (Doctor doctor : doctorService.getActiveDoctors()) {

                if (loggedInUser.getRole() == Role.DOCTOR
                        && !doctor.getId().equals(loggedInUser.getId())) {
                    continue;
                }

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
                        Doctor doctor = (Doctor) value;
                        setText(doctor.getName()
                                + " (" + doctor.getSpecialty() + ")");
                    }

                    return this;
                }
            });

        } catch (Exception e) {

            showError(e.getMessage());
        }
    }

    // Move the date forward or backward
    private void moveDate(int days) {

        try {

            LocalDate date = LocalDate.parse(dateField.getText().trim());

            dateField.setText(date.plusDays(days).toString());

            loadSchedule();

        } catch (DateTimeParseException e) {

            showError("Date must be in the format yyyy-MM-dd.");
        }
    }

    // Load the day's slots into the table
    private void loadSchedule() {

        tableModel.setRowCount(0);
        infoLabel.setText(" ");

        Doctor doctor = (Doctor) doctorCombo.getSelectedItem();

        if (doctor == null) {
            return;
        }

        try {

            LocalDate date = LocalDate.parse(dateField.getText().trim());

            // Sorted by time: free slots and booked slots together
            Map<LocalTime, Object[]> rows = new TreeMap<>();

            for (LocalTime slot : appointmentService
                    .getAvailableSlots(doctor.getId(), date)) {

                rows.put(slot, new Object[]{
                        slot + " - " + slot.plus(Appointment.SLOT_LENGTH),
                        "Available",
                        "",
                        "",
                        ""
                });
            }

            List<Appointment> booked =
                    appointmentService.getDoctorSchedule(doctor.getId(), date);

            for (Appointment appointment : booked) {

                rows.put(appointment.getStartTime(), new Object[]{
                        appointment.getStartTime() + " - "
                                + appointment.getEndTime(),
                        appointment.getStatus(),
                        patientName(appointment.getPatientId()),
                        appointment.getId(),
                        appointment.getReason()
                });
            }

            for (Object[] row : rows.values()) {
                tableModel.addRow(row);
            }

            if (rows.isEmpty()) {
                infoLabel.setText(
                        "No slots: the doctor does not work on "
                                + date.getDayOfWeek()
                                + " or the day is in the past.");
            } else {
                infoLabel.setText(
                        booked.size() + " booked, "
                                + (rows.size() - booked.size())
                                + " available.");
            }

        } catch (DateTimeParseException e) {

            showError("Date must be in the format yyyy-MM-dd.");

        } catch (Exception e) {

            showError(e.getMessage());
        }
    }

    // Patient name for the table (falls back to the ID)
    private String patientName(String patientId) {

        try {
            return patientService.findPatientById(patientId).getName();
        } catch (Exception e) {
            return patientId;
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
