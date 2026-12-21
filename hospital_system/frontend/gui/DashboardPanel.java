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

/**
 * Overview dashboard: KPI cards, weekly appointments chart, today's schedule
 * and a recent-activity feed. All numbers come from the services; the reports
 * object is a ReportProxy, so cards the current role may not see show
 * "Restricted" instead of crashing.
 */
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

    private final DefaultTableModel scheduleModel = Theme.readOnlyModel(
            "Time", "Patient", "Doctor", "Reason", "Status");
    private final JTable scheduleTable = new JTable(scheduleModel);
    private final TableRowSorter<DefaultTableModel> scheduleSorter = new TableRowSorter<>(scheduleModel);
    private final JComboBox<String> statusFilter = new JComboBox<>();
    private final JLabel scheduleTitle = Theme.sectionTitle("Schedule");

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
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(16, 16, 16, 16));

        add(buildTop(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);

        refresh();
    }

    // ---------------------------------------------------------------- layout

    private JComponent buildTop() {
        JPanel top = Theme.transparent(new BorderLayout(0, 12));

        // header row
        JPanel header = Theme.transparent(new BorderLayout(12, 0));
        JPanel titles = Theme.transparent(new GridLayout(0, 1, 0, 2));
        titles.add(Theme.title("Overview Dashboard"));
        updated.setFont(Theme.BASE);
        updated.setForeground(Theme.MUTED);
        titles.add(updated);
        header.add(titles, BorderLayout.WEST);

        dateSpinner.setEditor(new JSpinner.DateEditor(dateSpinner, "yyyy-MM-dd"));
        dateSpinner.getAccessibleContext().setAccessibleName("Selected date");
        dateSpinner.addChangeListener(e -> refresh());

        JButton prev = Theme.secondaryButton("<");
        JButton next = Theme.secondaryButton(">");
        JButton today = Theme.secondaryButton("Today");
        JButton refreshBtn = Theme.secondaryButton("Refresh");
        prev.getAccessibleContext().setAccessibleName("Previous day");
        next.getAccessibleContext().setAccessibleName("Next day");
        prev.addActionListener(e -> shiftDate(-1));
        next.addActionListener(e -> shiftDate(1));
        today.addActionListener(e -> dateSpinner.setValue(new Date()));
        refreshBtn.addActionListener(e -> refresh());

        JPanel controls = Theme.transparent(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        controls.add(new JLabel("Date:"));
        controls.add(prev);
        controls.add(dateSpinner);
        controls.add(next);
        controls.add(today);
        controls.add(refreshBtn);
        header.add(controls, BorderLayout.EAST);
        top.add(header, BorderLayout.NORTH);

        // KPI cards
        JPanel cards = Theme.transparent(new GridLayout(0, 4, 12, 12));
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
        JPanel card = Theme.card(new BorderLayout(0, 4));
        JLabel name = Theme.muted(title);
        JLabel value = new JLabel("-");
        value.setFont(Theme.KPI);
        value.setForeground(Theme.TEXT);
        value.getAccessibleContext().setAccessibleName(title);
        card.add(name, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        kpiValues.put(title, value);
        return card;
    }

    private JComponent buildCenter() {
        // chart
        JPanel chartCard = Theme.card(new BorderLayout(0, 6));
        chartCard.add(Theme.sectionTitle("Appointments this week"), BorderLayout.NORTH);
        chartCard.add(chart, BorderLayout.CENTER);

        // schedule
        Theme.styleTable(scheduleTable);
        scheduleTable.setRowSorter(scheduleSorter);
        scheduleTable.getColumnModel().getColumn(4)
                .setCellRenderer(new Theme.StatusRenderer());

        statusFilter.addItem("All");
        for (AppointmentStatus s : AppointmentStatus.values()) {
            statusFilter.addItem(s.name());
        }
        statusFilter.getAccessibleContext().setAccessibleName("Filter schedule by status");
        statusFilter.addActionListener(e -> applyScheduleFilter());

        JPanel scheduleHeader = Theme.transparent(new BorderLayout());
        scheduleHeader.add(scheduleTitle, BorderLayout.WEST);
        JPanel filterBox = Theme.transparent(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        filterBox.add(new JLabel("Status:"));
        filterBox.add(statusFilter);
        scheduleHeader.add(filterBox, BorderLayout.EAST);

        JPanel scheduleCard = Theme.card(new BorderLayout(0, 6));
        scheduleCard.add(scheduleHeader, BorderLayout.NORTH);
        scheduleCard.add(Theme.withEmptyState(scheduleTable,
                "No appointments on this day."), BorderLayout.CENTER);

        JPanel leftColumn = Theme.transparent(new GridLayout(2, 1, 0, 12));
        leftColumn.add(chartCard);
        leftColumn.add(scheduleCard);

        // activity feed
        activityList.setFont(Theme.BASE);
        activityList.setForeground(Theme.TEXT);
        activityList.setSelectionBackground(new Color(0xDBEAFE));
        activityList.getAccessibleContext().setAccessibleName("Recent activity");

        final CardLayout cl = new CardLayout();
        final JPanel feed = new JPanel(cl);
        feed.setOpaque(false);
        feed.add(new JScrollPane(activityList), "list");
        JLabel empty = new JLabel("No recent activity.", SwingConstants.CENTER);
        empty.setForeground(Theme.MUTED);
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

        JPanel activityCard = Theme.card(new BorderLayout(0, 6));
        activityCard.add(Theme.sectionTitle("Recent activity"), BorderLayout.NORTH);
        activityCard.add(feed, BorderLayout.CENTER);
        activityCard.setPreferredSize(new Dimension(300, 100));

        JPanel center = Theme.transparent(new BorderLayout(12, 0));
        center.add(leftColumn, BorderLayout.CENTER);
        center.add(activityCard, BorderLayout.EAST);
        return center;
    }

    // ---------------------------------------------------------------- data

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
                ? Theme.MUTED
                : Theme.TEXT);
    }

    /**
     * Runs one query; a card the role may not see (or that fails) shows text
     * instead of crashing the screen.
     */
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
            updated.setForeground(Theme.MUTED);
            updated.setText("Updated at " + java.time.LocalTime.now()
                    .format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        } catch (Exception e) {
            updated.setForeground(Theme.DANGER);
            updated.setText("Could not load all data: " + e.getMessage());
        }

        final List<Appointment> all = loaded;

        // ----- KPI cards (today's numbers)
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

        setKpi("Revenue", safe(() -> Theme.money(reports.getTotalRevenue())));
        setKpi("Low-stock medications", safe(() -> reports.getLowStockCount() + reports.getOutOfStockCount()));

        // ----- weekly chart (week that contains the selected date)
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

        // ----- schedule for the selected day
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

        // ----- recent activity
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
            // activity is optional; the rest of the dashboard still works
        }

        try {
            for (model.Billing.Payment p : reports.getRecentPayments(10)) {
                items.add(new Activity(p.getDate(), "Payment of "
                        + Theme.money(p.getAmount()) + " on invoice #" + p.getInvoiceId()));
            }
        } catch (Exception ignored) {
            // role may not see financial data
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