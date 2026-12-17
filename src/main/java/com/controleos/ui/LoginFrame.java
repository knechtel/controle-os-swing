package com.controleos.ui;

import com.controleos.Session;
import com.controleos.model.User;
import com.controleos.service.UserService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Dimension;
import java.sql.SQLException;

public class LoginFrame extends JFrame {

    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);

    public LoginFrame() {
        super("Cadastro de ordem de serviço.");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        int pad = ScreenUtil.scaled(20);
        panel.setBorder(BorderFactory.createEmptyBorder(pad, pad, pad, pad));

        JButton loginButton = new JButton("Login");
        loginButton.addActionListener(e -> validateLogin());

        addCentered(panel, new JLabel("Login:"));
        addCentered(panel, usernameField);
        panel.add(Box.createVerticalStrut(ScreenUtil.scaled(8)));
        addCentered(panel, new JLabel("Password:"));
        addCentered(panel, passwordField);
        panel.add(Box.createVerticalStrut(ScreenUtil.scaled(12)));
        addCentered(panel, loginButton);

        // Enter em qualquer campo faz login
        usernameField.addActionListener(e -> passwordField.requestFocusInWindow());
        passwordField.addActionListener(e -> validateLogin());
        getRootPane().setDefaultButton(loginButton);

        setContentPane(panel);
        ScreenUtil.centerWindow(this, ScreenUtil.scaled(520), ScreenUtil.scaled(300));
    }

    private static void addCentered(JPanel panel, Component c) {
        if (c instanceof JTextField tf) {
            tf.setMaximumSize(new Dimension(Integer.MAX_VALUE, tf.getPreferredSize().height));
        }
        ((javax.swing.JComponent) c).setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(c);
    }

    private void validateLogin() {
        String user = usernameField.getText();
        String password = new String(passwordField.getPassword());
        try {
            User logged = UserService.authenticate(user, password);
            if (logged != null) {
                Session.setCurrentUser(logged);
                dispose();
                SwingUtilities.invokeLater(() -> new DesktopFrame().setVisible(true));
            } else {
                JOptionPane.showMessageDialog(this, "Invalid username or password",
                        "Login Failed", JOptionPane.ERROR_MESSAGE);
                passwordField.setText("");
                passwordField.requestFocusInWindow();
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Erro ao acessar o banco: " + ex.getMessage(),
                    "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }
}
