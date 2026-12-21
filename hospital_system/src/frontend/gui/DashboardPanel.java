package gui;

import model.Appointment.*;
import model.Patient.*;
import model.Staff.*;
import model.User.*;
import model.Common.*;
import patterns.proxy.ReportAccess;
import service.AppointmentService;
import service.DoctorService;

import service.patient.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.*;
import java.util.List;

public class DashboardPanel extends JPanel implements Refreshable {

    private static final long serialVersionUID = 1L;

    private interface ThrowingSupplier {
        Object get() throws Exception;
    }

    private static class Activity {
        final LocalDateTime time;
        final String text;

        Activity(LocalDateTime time, String text) {
            this.time = time;
            this.text = text;
        }
    }

    private final User actor;
    private final PatientService patients;
    private final AppointmentService appointments;
    private final DoctorService doctors;
    private final PatientQueueService queue;
    private final ReportAccess reports;

    private final Map<String, JLabel> kpiValues = new LinkedHashMap<>();

    private final JSpinner dateSpinner = new JSpinner(new SpinnerDateModel());
    private final JLabel updated = new JLabel(" ");
    private final WeeklyChart chart = new WeeklyChart();

    private final DefaultTableModel scheduleModel = AppTheme.readOnlyModel(
            "Time", "Patient", "Doctor", "Reason", "Status");
    private final JTable scheduleTable = new JTable(scheduleModel);
    private final TableRowSorter<DefaultTableModel> scheduleSorter = new TableRowSorter<>(scheduleModel);
    private final JComboBox<String> statusFilter = new JComboBox<>();
    private final JLabel scheduleTitle = AppTheme.sectionTitle("Schedule");

    private final DefaultListModel<String> activityModel = new DefaultListModel<>();
    private final JList<String> activityList = new JList<>(activityModel);

    public DashboardPanel(User actor, PatientService patients,
            AppointmentService appointments, DoctorService doctors,
            PatientQueueService queue, ReportAccess reports) {
        this.actor = actor;
        this.patients = patients;
        this.appointments = appointments;
        this.doctors = doctors;
        this.queue = queue;
        this.reports = reports;

        setLayout(new BorderLayout(0, 12));
        setBackground(AppTheme.BG);
        setBorder(new EmptyBorder(16, 16, 16, 16));

        add(buildTop(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);

        refresh();
    }

    private JComponent buildTop() {
        JPanel top = AppTheme.transparent(new BorderLayout(0, 12));

        JPanel header = AppTheme.transparent(new BorderLayout(12, 0));
        JPanel titles = AppTheme.transparent(new GridLayout(0, 1, 0, 2));
        titles.add(AppTheme.title("Overview Dashboard"));
        updated.setFont(AppTheme.BASE);
        updated.setForeground(AppTheme.MUTED);
        titles.add(updated);
        header.add(titles, BorderLayout.WEST);

        dateSpinner.setEditor(new JSpinner.DateEditor(dateSpinner, "yyyy-MM-dd"));
        dateSpinner.getAccessibleContext().setAccessibleName("Selected date");
        dateSpinner.addChangeListener(e -> refresh());

        JButton prev = AppTheme.secondaryButton("<");
        JButton next = AppTheme.secondaryButton(">");
        JButton today = AppTheme.secondaryButton("Today");
        JButton refreshBtn = AppTheme.secondaryButton("Refresh");
        prev.getAccessibleContext().setAccessibleName("Previous day");
        next.getAccessibleContext().setAccessibleName("Next day");
        prev.addActionListener(e -> shiftDate(-1));
        next.addActionListener(e -> shiftDate(1));
        today.addActionListener(e -> dateSpinner.setValue(new Date()));
        refreshBtn.addActionListener(e -> refresh());

        JPanel controls = AppTheme.transparent(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        controls.add(new JLabel("Date:"));
        controls.add(prev);
        controls.add(dateSpinner);
        controls.add(next);
        controls.add(today);
        controls.add(refreshBtn);
        header.add(controls, BorderLayout.EAST);
        top.add(header, BorderLayout.NORTH);

        JPanel cards = AppTheme.transparent(new GridLayout(0, 4, 12, 12));
        String[] titles2 = { "Registered patients", "Today's appointments",
                "Waiting patients", "In consultation", "Completed today",
                "Cancellations today", "Revenue", "Low-stock medications" };
        for (String t : titles2) {
            cards.add(buildKpiCard(t));
        }
        top.add(cards, BorderLayout.CENTER);

        return top;
    }

    private JComponent buildKpiCard(String title) {
        JPanel card = AppTheme.card(new BorderLayout(0, 4));
        JLabel name = AppTheme.muted(title);
        JLabel value = new JLabel("-");
        value.setFont(AppTheme.KPI);
        value.setForeground(AppTheme.TEXT);
        value.getAccessibleContext().setAccessibleName(title);
        card.add(name, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        kpiValues.put(title, value);
        return card;
    }

    private JComponent buildCenter() {
        JPanel chartCard = AppTheme.card(new BorderLayout(0, 6));
        chartCard.add(AppTheme.sectionTitle("Appointments this week"), BorderLayout.NORTH);
        chartCard.add(chart, BorderLayout.CENTER);

        AppTheme.styleTable(scheduleTable);
        scheduleTable.setRowSorter(scheduleSorter);
        scheduleTable.getColumnModel().getColumn(4)
                .setCellRenderer(new AppTheme.StatusRenderer());

        statusFilter.addItem("All");
        for (AppointmentStatus s : AppointmentStatus.values()) {
            statusFilter.addItem(s.name());
        }
        statusFilter.getAccessibleContext().setAccessibleName("Filter schedule by status");
        statusFilter.addActionListener(e -> applyScheduleFilter());

        JPanel scheduleHeader = AppTheme.transparent(new BorderLayout());
        scheduleHeader.add(scheduleTitle, BorderLayout.WEST);
        JPanel filterBox = AppTheme.transparent(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        filterBox.add(new JLabel("Status:"));
        filterBox.add(statusFilter);
        scheduleHeader.add(filterBox, BorderLayout.EAST);

        JPanel scheduleCard = AppTheme.card(new BorderLayout(0, 6));
        scheduleCard.add(scheduleHeader, BorderLayout.NORTH);
        scheduleCard.add(AppTheme.withEmptyState(scheduleTable,
                "No appointments on this day."), BorderLayout.CENTER);

        JPanel leftColumn = AppTheme.transparent(new GridLayout(2, 1, 0, 12));
        leftColumn.add(chartCard);
        leftColumn.add(scheduleCard);

        activityList.setFont(AppTheme.BASE);
        activityList.setForeground(AppTheme.TEXT);
        activityList.setSelectionBackground(new Color(0xDBEAFE));
        activityList.getAccessibleContext().setAccessibleName("Recent activity");

        final CardLayout cl = new CardLayout();
        final JPanel feed = new JPanel(cl);
        feed.setOpaque(false);
        feed.add(new JScrollPane(activityList), "list");
        JLabel empty = new JLabel("No recent activity.", SwingConstants.CENTER);
        empty.setForeground(AppTheme.MUTED);
        feed.add(empty, "empty");
        activityModel.addListDataListener(new javax.swing.event.ListDataListener() {
            private void update() {
                cl.show(feed, activityModel.isEmpty() ? "empty" : "list");
            }

            public void intervalAdded(javax.swing.event.ListDataEvent e) {
                update();
            }

            public void intervalRemoved(javax.swing.event.ListDataEvent e) {
                update();
            }

            public void contentsChanged(javax.swing.event.ListDataEvent e) {
                update();
            }
        });
        cl.show(feed, "empty");

        JPanel activityCard = AppTheme.card(new BorderLayout(0, 6));
        activityCard.add(AppTheme.sectionTitle("Recent activity"), BorderLayout.NORTH);
        activityCard.add(feed, BorderLayout.CENTER);
        activityCard.setPreferredSize(new Dimension(300, 100));

        JPanel center = AppTheme.transparent(new BorderLayout(12, 0));
        center.add(leftColumn, BorderLayout.CENTER);
        center.add(activityCard, BorderLayout.EAST);
        return center;
    }

    private LocalDate selectedDate() {
        return ((Date) dateSpinner.getValue()).toInstant()
                .atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private void shiftDate(int days) {
        dateSpinner.setValue(Date.from(selectedDate().plusDays(days)
                .atStartOfDay(ZoneId.systemDefault()).toInstant()));
    }

    private void setKpi(String title, String value) {
        JLabel l = kpiValues.get(title);
        l.setText(value);
        l.setForeground("Restricted".equals(value) || "N/A".equals(value)
                ? AppTheme.MUTED
                : AppTheme.TEXT);
    }

    private String safe(ThrowingSupplier supplier) {
        try {
            return String.valueOf(supplier.get());
        } catch (SecurityException e) {
            return "Restricted";
        } catch (Exception e) {
            return "N/A";
        }
    }

    @Override
    public void refresh() {
        final LocalDate today = LocalDate.now();
        final LocalDate selected = selectedDate();

        List<Appointment> loaded = new ArrayList<>();
        Map<String, String> patientNames = new HashMap<>();
        Map<String, String> doctorNames = new HashMap<>();

        try {
            loaded = appointments.getAllAppointments();
            for (Patient p : patients.getAllPatients()) {
                patientNames.put(p.getId(), p.getName());
            }
            for (Doctor d : doctors.getAllDoctors()) {
                doctorNames.put(d.getId(), d.getName());
            }
            updated.setForeground(AppTheme.MUTED);
            updated.setText("Updated at " + java.time.LocalTime.now()
                    .format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        } catch (Exception e) {
            updated.setForeground(AppTheme.DANGER);
            updated.setText("Could not load all data: " + e.getMessage());
        }

        final List<Appointment> all = loaded;

        setKpi("Registered patients", safe(() -> patients.getAllPatients().size()));

        setKpi("Today's appointments", safe(() -> all.stream()
                .filter(a -> a.getDate().equals(today))
                .filter(a -> a.getStatus() != AppointmentStatus.CANCELLED)
                .count()));

        setKpi("Waiting patients", safe(() -> queue.getWaitingCount()));
        setKpi("In consultation", safe(() -> queue.getInConsultationCount()));
        setKpi("Completed today", safe(() -> queue.getCompletedTodayCount()));

        setKpi("Cancellations today", safe(() -> all.stream()
                .filter(a -> a.getDate().equals(today))
                .filter(a -> a.getStatus() == AppointmentStatus.CANCELLED)
                .count()));

        setKpi("Revenue", safe(() -> AppTheme.money(reports.getTotalRevenue())));
        setKpi("Low-stock medications", safe(() -> reports.getLowStockCount() + reports.getOutOfStockCount()));

        LocalDate monday = selected.minusDays(selected.getDayOfWeek().getValue() - 1);
        String[] labels = new String[7];
        int[] counts = new int[7];
        for (int i = 0; i < 7; i++) {
            LocalDate day = monday.plusDays(i);
            labels[i] = day.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
                    + " " + day.getDayOfMonth();
            for (Appointment a : all) {
                if (a.getDate().equals(day)
                        && a.getStatus() != AppointmentStatus.CANCELLED) {
                    counts[i]++;
                }
            }
        }
        chart.setData(labels, counts, selected.getDayOfWeek().getValue() - 1);

        scheduleTitle.setText(selected.equals(today)
                ? "Today's schedule"
                : "Schedule for " + selected);
        scheduleModel.setRowCount(0);

        List<Appointment> day = new ArrayList<>();
        for (Appointment a : all) {
            if (a.getDate().equals(selected)) {
                day.add(a);
            }
        }
        day.sort(Comparator.comparing(Appointment::getStartTime));

        for (Appointment a : day) {
            scheduleModel.addRow(new Object[] {
                    a.getStartTime().toString(),
                    patientNames.getOrDefault(a.getPatientId(), a.getPatientId()),
                    doctorNames.getOrDefault(a.getDoctorId(), a.getDoctorId()),
                    a.getReason(), a.getStatus().name() });
        }
        applyScheduleFilter();

        loadActivity();
    }

    private void applyScheduleFilter() {
        final String status = (String) statusFilter.getSelectedItem();
        scheduleSorter.setRowFilter(new RowFilter<Object, Object>() {
            @Override
            public boolean include(Entry<?, ?> entry) {
                return status == null || "All".equals(status)
                        || status.equals(entry.getStringValue(4));
            }
        });
    }

    private void loadActivity() {
        List<Activity> items = new ArrayList<>();

        try {
            for (QueueEntry q : queue.getQueue(null)) {
                if (q.getJoinedAt() != null) {
                    items.add(new Activity(q.getJoinedAt(),
                            q.getPatient().getName() + " joined the queue ("
                                    + q.getTokenNumber() + ")"));
                }
                if (q.getCompletedAt() != null) {
                    items.add(new Activity(q.getCompletedAt(),
                            q.getPatient().getName() + ": " + q.getStatus().name()));
                }
            }
        } catch (Exception ignored) {
        }

        try {
            for (model.Billing.Payment p : reports.getRecentPayments(10)) {
                items.add(new Activity(p.getDate(), "Payment of "
                        + AppTheme.money(p.getAmount()) + " on invoice #" + p.getInvoiceId()));
            }
        } catch (Exception ignored) {
        }

        items.sort((a, b) -> b.time.compareTo(a.time));

        activityModel.clear();
        DateTimeFormatter timeOnly = DateTimeFormatter.ofPattern("HH:mm");
        DateTimeFormatter withDate = DateTimeFormatter.ofPattern("MM-dd HH:mm");
        LocalDate today = LocalDate.now();

        int limit = Math.min(items.size(), 12);
        for (int i = 0; i < limit; i++) {
            Activity a = items.get(i);
            String when = a.time.toLocalDate().equals(today)
                    ? a.time.format(timeOnly)
                    : a.time.format(withDate);
            activityModel.addElement(when + "   " + a.text);
        }
    }
}