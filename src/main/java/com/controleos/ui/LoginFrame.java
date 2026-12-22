package com.controleos.ui;

import com.controleos.Session;
import com.controleos.model.User;
import com.controleos.service.UserService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;

public class LoginFrame extends JFrame {

    /** Imagem do login dentro do jar (src/main/resources/images/login.png). */
    private static final String LOGIN_IMAGE_RESOURCE = "/images/login.png";
    /** Largura máxima da imagem na tela, antes da escala da resolução. */
    private static final int LOGIN_IMAGE_MAX_WIDTH = 360;
    /** Largura dos campos, rótulos e botão, antes da escala da resolução. */
    private static final int FORM_WIDTH = 260;

    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);

    public LoginFrame() {
        super("TechOS - Login");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        int pad = ScreenUtil.scaled(20);
        panel.setBorder(BorderFactory.createEmptyBorder(pad, pad, pad, pad));

        JButton loginButton = new JButton("Login");
        // nomes usados pelos testes de tela para achar os componentes
        usernameField.setName("username");
        passwordField.setName("password");
        loginButton.setName("loginButton");
        loginButton.addActionListener(e -> validateLogin());

        JLabel image = loadLoginImage();
        if (image != null) {
            addCentered(panel, image);
            panel.add(Box.createVerticalStrut(ScreenUtil.scaled(16)));
        }
        addFormItem(panel, new JLabel("Login:"));
        addFormItem(panel, usernameField);
        panel.add(Box.createVerticalStrut(ScreenUtil.scaled(8)));
        addFormItem(panel, new JLabel("Password:"));
        addFormItem(panel, passwordField);
        panel.add(Box.createVerticalStrut(ScreenUtil.scaled(12)));
        addFormItem(panel, loginButton);

        // Enter em qualquer campo faz login
        usernameField.addActionListener(e -> passwordField.requestFocusInWindow());
        passwordField.addActionListener(e -> validateLogin());
        getRootPane().setDefaultButton(loginButton);

        // o GridBagLayout mantém o formulário no meio da janela, em qualquer tamanho
        JPanel content = new JPanel(new GridBagLayout());
        content.add(panel);
        setContentPane(content);
        if (image == null) {
            ScreenUtil.centerWindow(this, ScreenUtil.scaled(520), ScreenUtil.scaled(300));
        } else {
            pack();
            ScreenUtil.centerWindow(this, Math.max(getWidth(), ScreenUtil.scaled(520)), getHeight());
        }
    }

    /**
     * Imagem opcional no topo do login. Procura primeiro o arquivo indicado em
     * -Dcontroleos.loginImage=/caminho/imagem.png e depois o recurso
     * images/login.png do jar. Sem imagem, a tela fica como antes.
     */
    private static JLabel loadLoginImage() {
        ImageIcon icon = null;
        String external = System.getProperty("controleos.loginImage");
        if (external != null && !external.isBlank()) {
            Path path = Paths.get(external);
            if (Files.isReadable(path)) {
                icon = new ImageIcon(path.toString());
            }
        }
        if (icon == null) {
            URL url = LoginFrame.class.getResource(LOGIN_IMAGE_RESOURCE);
            if (url != null) {
                icon = new ImageIcon(url);
            }
        }
        if (icon == null || icon.getIconWidth() <= 0) {
            return null;
        }
        int maxW = ScreenUtil.scaled(LOGIN_IMAGE_MAX_WIDTH);
        if (icon.getIconWidth() > maxW) {
            int h = Math.round((float) icon.getIconHeight() * maxW / icon.getIconWidth());
            icon = new ImageIcon(icon.getImage().getScaledInstance(maxW, h, Image.SCALE_SMOOTH));
        }
        return new JLabel(icon);
    }

    private static void addCentered(JPanel panel, JComponent c) {
        c.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(c);
    }

    /**
     * Rótulos, campos e botão com a mesma largura fixa, centralizados:
     * os campos não esticam com a janela e os rótulos ficam alinhados à esquerda deles.
     */
    private static void addFormItem(JPanel panel, JComponent c) {
        Dimension size = new Dimension(ScreenUtil.scaled(FORM_WIDTH), c.getPreferredSize().height);
        c.setPreferredSize(size);
        c.setMaximumSize(size);
        if (c instanceof JLabel label) {
            label.setHorizontalAlignment(SwingConstants.LEFT);
        }
        addCentered(panel, c);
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
