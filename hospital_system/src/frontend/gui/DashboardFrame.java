package gui;

import factory.UserFactory;
import model.User.Role;
import model.User.User;
import patterns.proxy.ReportProxy;
import service.*;
import service.patient.PatientQueueService;
import service.patient.PatientService;
import service.system.DepartmentService;
import service.system.ReportService;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.function.Supplier;

public class DashboardFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    public record Services(AuthService auth, UserService users, UserFactory factory,
            DoctorService doctors, DepartmentService departments, PatientService patients,
            AppointmentService appointments, PatientQueueService queue,
            ConsultationService consultations, PharmacyService pharmacy,
            BillingService billing, ReportService reports) {
    }

    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JPanel sidebar = new JPanel();
    private final User user;
    private final Services s;
    private final Runnable onLogout;
    private PatientQueuePanel queuePanel;

    public DashboardFrame(User user, Services services, Runnable onLogout) {
        super("Hospital Management System - " + user.getName() + " (" + user.getRole() + ")");
        this.user = user;
        this.s = services;
        this.onLogout = onLogout;

        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(AppTheme.SIDEBAR);
        sidebar.setBorder(BorderFactory.createEmptyBorder(16, 12, 16, 12));
        JLabel heading = AppTheme.sectionTitle("Hospital System");
        heading.setForeground(Color.WHITE);
        heading.setBorder(BorderFactory.createEmptyBorder(4, 4, 18, 4));
        sidebar.add(heading);

        Role role = user.getRole();
        screen("Dashboard", () -> new DashboardPanel(user, s.patients(), s.appointments(),
                s.doctors(), s.queue(), new ReportProxy(s.reports(), role)),
                Role.ADMIN, Role.RECEPTIONIST, Role.DOCTOR, Role.PHARMACIST, Role.ACCOUNTANT);
        screen("Patients", () -> new PatientManagementPanel(user, s.patients()),
                Role.ADMIN, Role.RECEPTIONIST);
        screen("Appointments", () -> new AppointmentManagementPanel(user, s.appointments(),
                s.patients(), s.doctors(), s.consultations()),
                Role.ADMIN, Role.RECEPTIONIST, Role.DOCTOR);
        screen("Doctor schedule", () -> new DoctorSchedulePanel(user, s.appointments(),
                s.patients(), s.doctors()), Role.ADMIN, Role.RECEPTIONIST, Role.DOCTOR);
        screen("Patient queue", () -> queuePanel = new PatientQueuePanel(user, s.queue(),
                s.doctors(), s.consultations()), Role.ADMIN, Role.RECEPTIONIST, Role.DOCTOR);
        screen("Consultations", () -> new ConsultationPanel(user, s.consultations(), s.queue(),
                s.doctors(), s.pharmacy()), Role.ADMIN, Role.DOCTOR);
        screen("Pharmacy", () -> new PharmacyPanel(user, s.pharmacy()),
                Role.ADMIN, Role.PHARMACIST);
        screen("Billing", () -> new BillingPanel(user, s.billing(), s.consultations()),
                Role.ADMIN, Role.ACCOUNTANT);
        screen("Users", () -> new UserManagementPanel(user, s.users()), Role.ADMIN);
        screen("Doctors", () -> new DoctorManagementPanel(user, s.doctors(), s.departments(),
                s.factory()), Role.ADMIN);
        screen("Departments", () -> new DepartmentManagementPanel(user, s.departments()), Role.ADMIN);

        sidebar.add(Box.createVerticalGlue());
        JButton logout = AppTheme.navButton("Log out");
        logout.addActionListener(e -> logout());
        sidebar.add(logout);
        sidebar.setPreferredSize(new Dimension(200, 0));

        add(sidebar, BorderLayout.WEST);
        add(content, BorderLayout.CENTER);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 700));
        setSize(1280, 780);
        setLocationRelativeTo(null);
    }

    private void screen(String name, Supplier<JPanel> factory, Role... allowed) {
        if (!List.of(allowed).contains(user.getRole())) {
            return;
        }
        JPanel panel = factory.get();
        AppTheme.dress(panel);
        content.add(panel, name);
        JButton button = AppTheme.navButton(name);
        button.addActionListener(e -> {
            if (panel instanceof Refreshable) {
                ((Refreshable) panel).refresh();
            }
            cards.show(content, name);
        });
        sidebar.add(button);
        sidebar.add(Box.createVerticalStrut(4));
    }

    private void logout() {
        if (!AppTheme.confirm(this, "Log out now?")) {
            return;
        }
        if (queuePanel != null) {
            s.queue().removeObserver(queuePanel);
        }
        dispose();
        onLogout.run();
    }
}
