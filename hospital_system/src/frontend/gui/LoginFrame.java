package gui;

import service.AuthService;

import javax.swing.*;

import model.User.User;

import java.awt.*;
import java.util.function.Consumer;

public class LoginFrame extends JFrame {

    private AuthService authService;

    private JTextField usernameField;
    private JPasswordField passwordField;

    private JButton loginButton;

    private Consumer<User> onLoginSuccess;

    public LoginFrame() {
        this(AppContext.services().auth(), user ->
                new DashboardFrame(user, AppContext.services(),
                        () -> new LoginFrame().setVisible(true)).setVisible(true));
    }

    private LoginFrame(AuthService authService,
            Consumer<User> onLoginSuccess) {

        this.authService = authService;
        this.onLoginSuccess = onLoginSuccess;

        setTitle("Hospital Management System - Login");

        setSize(450, 350);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        setLocationRelativeTo(null);

        setMinimumSize(new Dimension(450, 350));

        initializeComponents();
        AppTheme.dress(getContentPane());

        setVisible(true);
    }

    private void initializeComponents() {

        JPanel mainPanel = new JPanel();

        mainPanel.setLayout(new GridBagLayout());

        mainPanel.setBackground(new Color(240, 245, 250));

        GridBagConstraints gbc = new GridBagConstraints();

        gbc.insets = new Insets(10, 10, 10, 10);

        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel titleLabel = new JLabel(
                "Hospital Management System",
                SwingConstants.CENTER);

        titleLabel.setFont(
                new Font("Arial", Font.BOLD, 22));

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;

        mainPanel.add(titleLabel, gbc);

        JLabel usernameLabel = new JLabel("Username:");

        gbc.gridy = 1;
        gbc.gridwidth = 1;

        mainPanel.add(usernameLabel, gbc);

        usernameField = new JTextField(20);

        gbc.gridx = 1;

        mainPanel.add(usernameField, gbc);

        JLabel passwordLabel = new JLabel("Password:");

        gbc.gridx = 0;
        gbc.gridy = 2;

        mainPanel.add(passwordLabel, gbc);

        passwordField = new JPasswordField(20);

        gbc.gridx = 1;

        mainPanel.add(passwordField, gbc);

        loginButton = new JButton("Login");

        loginButton.setFont(
                new Font("Arial", Font.BOLD, 14));

        loginButton.setBackground(
                new Color(40, 100, 160));

        loginButton.setForeground(Color.WHITE);

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;

        mainPanel.add(loginButton, gbc);

        loginButton.addActionListener(e -> login());

        passwordField.addActionListener(e -> login());

        add(mainPanel);
    }

    private void login() {

        String username = usernameField.getText().trim();

        String password = new String(
                passwordField.getPassword());

        try {

            User loggedInUser = authService.login(username, password);

            dispose();

            if (onLoginSuccess != null) {
                onLoginSuccess.accept(loggedInUser);
            }

        } catch (Exception e) {

            JOptionPane.showMessageDialog(
                    this,
                    e.getMessage(),
                    "Login Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}
