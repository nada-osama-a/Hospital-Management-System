package gui;

import service.UserService;
import service.patient.PatientQueueService;
import service.system.DepartmentService;
import service.DoctorService;
import service.ConsultationService;
import service.PharmacyService;

import factory.UserFactory;
import model.User.Role;
import model.User.User;

import javax.swing.*;
import java.awt.*;

public class DashboardFrame extends JFrame {

    private User loggedInUser;

    private UserService userService;
    private DoctorService doctorService;
    private DepartmentService departmentService;
    private UserFactory userFactory;

    private PatientQueueService patientQueueService;
    private ConsultationService consultationService;
    private PharmacyService pharmacyService;

    private CardLayout cardLayout;
    private JPanel contentPanel;

    public DashboardFrame(
            User user,
            UserService userService,
            DoctorService doctorService,
            DepartmentService departmentService,
            UserFactory userFactory,
            PatientQueueService patientQueueService,
            ConsultationService consultationService,
            PharmacyService pharmacyService) {

        this.loggedInUser = user;
        this.userService = userService;
        this.doctorService = doctorService;
        this.departmentService = departmentService;
        this.userFactory = userFactory;
        this.patientQueueService = patientQueueService;
        this.consultationService = consultationService;
        this.pharmacyService = pharmacyService;

        setTitle("Hospital Management System");
        setSize(1100, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        initializeComponents();

        setVisible(true);
    }

    private void initializeComponents() {

        setLayout(new BorderLayout());

        JPanel sidebar = createSidebar();

        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);

        // Home
        contentPanel.add(createHomePanel(), "HOME");

        // Profile
        contentPanel.add(createProfilePanel(), "PROFILE");

        // Admin management panels
        if (loggedInUser.getRole() == Role.ADMIN) {

            contentPanel.add(
                    new UserManagementPanel(
                            loggedInUser,
                            userService
                    ),
                    "USERS"
            );

            contentPanel.add(
                    new DoctorManagementPanel(
                            loggedInUser,
                            doctorService,
                            departmentService,
                            userFactory
                    ),
                    "DOCTORS"
            );

            contentPanel.add(
                    new DepartmentManagementPanel(
                            loggedInUser,
                            departmentService
                    ),
                    "DEPARTMENTS"
            );
        }

        // ================= MEMBER 3 PANELS =================

        if (loggedInUser.getRole() == Role.ADMIN
                || loggedInUser.getRole() == Role.DOCTOR
                || loggedInUser.getRole() == Role.RECEPTIONIST) {

            contentPanel.add(
                    new PatientQueuePanel(
                            loggedInUser,
                            patientQueueService,
                            doctorService
                    ),
                    "PATIENT_QUEUE"
            );

            contentPanel.add(
                    new AppointmentPanel(
                            loggedInUser,
                            consultationService,
                            doctorService
                    ),
                    "APPOINTMENTS"
            );
        }

        if (loggedInUser.getRole() == Role.ADMIN
                || loggedInUser.getRole() == Role.DOCTOR) {

            contentPanel.add(
                    new ConsultationPanel(
                            loggedInUser,
                            consultationService,
                            patientQueueService,
                            doctorService,
                            pharmacyService
                    ),
                    "CONSULTATIONS"
            );
        }

        add(sidebar, BorderLayout.WEST);
        add(contentPanel, BorderLayout.CENTER);

        cardLayout.show(contentPanel, "HOME");
    }

    // ================= SIDEBAR =================

    private JPanel createSidebar() {

        JPanel sidebar = new JPanel();

        sidebar.setLayout(
                new BoxLayout(sidebar, BoxLayout.Y_AXIS)
        );

        sidebar.setPreferredSize(
                new Dimension(220, 700)
        );

        sidebar.setBackground(
                new Color(35, 45, 60)
        );

        JLabel title = new JLabel("HOSPITAL SYSTEM");

        title.setForeground(Color.WHITE);

        title.setFont(
                new Font("Arial", Font.BOLD, 18)
        );

        title.setBorder(
                BorderFactory.createEmptyBorder(
                        25, 10, 30, 10
                )
        );

        sidebar.add(title);

        addSidebarButton(sidebar, "Home", "HOME");

        addSidebarButton(sidebar, "My Profile", "PROFILE");

        // Show management buttons only for Admin
        if (loggedInUser.getRole() == Role.ADMIN) {

            JLabel managementLabel =
                    new JLabel("MANAGEMENT");

            managementLabel.setForeground(Color.LIGHT_GRAY);

            managementLabel.setBorder(
                    BorderFactory.createEmptyBorder(
                            25, 10, 10, 10
                    )
            );

            sidebar.add(managementLabel);

            addSidebarButton(
                    sidebar,
                    "User Management",
                    "USERS"
            );

            addSidebarButton(
                    sidebar,
                    "Doctor Management",
                    "DOCTORS"
            );

            addSidebarButton(
                    sidebar,
                    "Department Management",
                    "DEPARTMENTS"
            );
        }

        // ================= MEMBER 3: PATIENT CARE =================

        if (loggedInUser.getRole() == Role.ADMIN
                || loggedInUser.getRole() == Role.DOCTOR
                || loggedInUser.getRole() == Role.RECEPTIONIST) {

            JLabel careLabel = new JLabel("PATIENT CARE");

            careLabel.setForeground(Color.LIGHT_GRAY);

            careLabel.setBorder(
                    BorderFactory.createEmptyBorder(
                            25, 10, 10, 10
                    )
            );

            sidebar.add(careLabel);

            addSidebarButton(
                    sidebar,
                    "Patient Queue",
                    "PATIENT_QUEUE"
            );

            addSidebarButton(
                    sidebar,
                    "Appointments",
                    "APPOINTMENTS"
            );

            if (loggedInUser.getRole() == Role.ADMIN
                    || loggedInUser.getRole() == Role.DOCTOR) {

                addSidebarButton(
                        sidebar,
                        "Consultations",
                        "CONSULTATIONS"
                );
            }
        }

        sidebar.add(Box.createVerticalGlue());

        JButton logoutButton = new JButton("Logout");

        logoutButton.setMaximumSize(
                new Dimension(200, 40)
        );

        logoutButton.addActionListener(e -> logout());

        sidebar.add(logoutButton);

        sidebar.setBorder(
                BorderFactory.createEmptyBorder(
                        10, 10, 20, 10
                )
        );

        return sidebar;
    }

    // ================= SIDEBAR BUTTONS =================

    private void addSidebarButton(
            JPanel sidebar,
            String buttonText,
            String cardName) {

        JButton button = new JButton(buttonText);

        button.setMaximumSize(
                new Dimension(200, 40)
        );

        button.setAlignmentX(Component.CENTER_ALIGNMENT);

        button.addActionListener(e ->
                cardLayout.show(contentPanel, cardName)
        );

        sidebar.add(button);

        sidebar.add(
                Box.createVerticalStrut(5)
        );
    }

    // ================= HOME PANEL =================

    private JPanel createHomePanel() {

        JPanel panel = new JPanel(new BorderLayout());

        JLabel welcomeLabel = new JLabel(
                "Welcome, " + loggedInUser.getName() + "!",
                SwingConstants.CENTER
        );

        welcomeLabel.setFont(
                new Font("Arial", Font.BOLD, 28)
        );

        panel.add(
                welcomeLabel,
                BorderLayout.CENTER
        );

        return panel;
    }

    // ================= PROFILE PANEL =================

    private JPanel createProfilePanel() {

        JPanel panel = new JPanel();

        panel.setLayout(
                new BoxLayout(panel, BoxLayout.Y_AXIS)
        );

        panel.setBorder(
                BorderFactory.createEmptyBorder(
                        40, 50, 40, 50
                )
        );

        JLabel title = new JLabel("My Profile");

        title.setFont(
                new Font("Arial", Font.BOLD, 25)
        );

        JLabel idLabel = new JLabel(
                "ID: " + loggedInUser.getId()
        );

        JLabel nameLabel = new JLabel(
                "Name: " + loggedInUser.getName()
        );

        JLabel usernameLabel = new JLabel(
                "Username: " + loggedInUser.getUsername()
        );

        JLabel roleLabel = new JLabel(
                "Role: " + loggedInUser.getRole()
        );

        panel.add(title);

        panel.add(Box.createVerticalStrut(30));

        panel.add(idLabel);

        panel.add(Box.createVerticalStrut(15));

        panel.add(nameLabel);

        panel.add(Box.createVerticalStrut(15));

        panel.add(usernameLabel);

        panel.add(Box.createVerticalStrut(15));

        panel.add(roleLabel);

        return panel;
    }

    // ================= LOGOUT =================

    private void logout() {

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to logout?",
                "Logout",
                JOptionPane.YES_NO_OPTION
        );

        if (choice == JOptionPane.YES_OPTION) {

            dispose();

            JOptionPane.showMessageDialog(
                    null,
                    "You have logged out successfully."
            );
        }
    }
}