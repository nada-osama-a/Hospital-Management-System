package gui;

import service.AuthService;

import javax.swing.*;

import model.user.User;

import java.awt.*;
import java.util.function.Consumer;

public class LoginFrame extends JFrame {

    private AuthService authService;

    private JTextField usernameField;
    private JPasswordField passwordField;

    private JButton loginButton;

    private Consumer<User> onLoginSuccess;

    public LoginFrame(AuthService authService,
            Consumer<User> onLoginSuccess) {

        this.authService = authService;
        this.onLoginSuccess = onLoginSuccess;

        setTitle("Hospital Management System - Login");

        setSize(450, 350);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        setLocationRelativeTo(null);

        setResizable(false);

        initializeComponents();

        // Show Login Window
        setVisible(true);
    }

    // Create GUI components
    private void initializeComponents() {

        JPanel mainPanel = new JPanel();

        mainPanel.setLayout(new GridBagLayout());

        mainPanel.setBackground(new Color(240, 245, 250));

        GridBagConstraints gbc = new GridBagConstraints();

        gbc.insets = new Insets(10, 10, 10, 10);

        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Title
        JLabel titleLabel = new JLabel(
                "Hospital Management System",
                SwingConstants.CENTER);

        titleLabel.setFont(
                new Font("Arial", Font.BOLD, 22));

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;

        mainPanel.add(titleLabel, gbc);

        // Username Label
        JLabel usernameLabel = new JLabel("Username:");

        gbc.gridy = 1;
        gbc.gridwidth = 1;

        mainPanel.add(usernameLabel, gbc);

        // Username Field
        usernameField = new JTextField(20);

        gbc.gridx = 1;

        mainPanel.add(usernameField, gbc);

        // Password Label
        JLabel passwordLabel = new JLabel("Password:");

        gbc.gridx = 0;
        gbc.gridy = 2;

        mainPanel.add(passwordLabel, gbc);

        // Password Field
        passwordField = new JPasswordField(20);

        gbc.gridx = 1;

        mainPanel.add(passwordField, gbc);

        // Login Button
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

        // Add button action
        loginButton.addActionListener(e -> login());

        // Press Enter to login
        passwordField.addActionListener(e -> login());

        add(mainPanel);
    }

    // Handle login operation
    private void login() {

        String username = usernameField.getText().trim();

        String password = new String(
                passwordField.getPassword());

        try {

            User loggedInUser = authService.login(username, password);

            JOptionPane.showMessageDialog(
                    this,
                    "Welcome " + loggedInUser.getName() + "!");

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
