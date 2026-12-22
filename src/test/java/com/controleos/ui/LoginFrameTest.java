package com.controleos.ui;

import com.controleos.Session;
import com.controleos.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.sql.SQLException;

import static com.controleos.ui.GuiRobot.onEdt;
import static org.junit.jupiter.api.Assertions.*;

class LoginFrameTest extends GuiTest {

    private LoginFrame login;
    private JTextField username;
    private JPasswordField password;
    private JButton loginButton;

    @BeforeEach
    void abrirLogin() {
        login = onEdt(() -> {
            LoginFrame f = new LoginFrame();
            f.setVisible(true);
            return f;
        });
        username = robot.find(login, "username", JTextField.class);
        password = robot.find(login, "password", JPasswordField.class);
        loginButton = robot.find(login, "loginButton", JButton.class);
    }

    @Test
    void telaComecaComCamposVazios() {
        assertEquals("TechOS - Login", onEdt(login::getTitle));
        assertEquals("", onEdt(username::getText));
        assertTrue(onEdt(username::isEditable));
        assertEquals(0, onEdt(() -> password.getPassword().length));
        assertEquals("Login", onEdt(loginButton::getText));
        assertTrue(onEdt(loginButton::isEnabled));
    }

    @Test
    void loginCorretoAbreATelaPrincipal() {
        robot.typeInto(username, "admin");
        robot.typeInto(password, "admin");
        robot.click(loginButton);

        DesktopFrame desktop = robot.waitForWindow(DesktopFrame.class);
        assertEquals("TechOS - Controle de OS", onEdt(desktop::getTitle));
        assertFalse(onEdt(login::isDisplayable), "a tela de login é fechada");
        assertEquals("admin", Session.currentUser().getLogin());
    }

    @Test
    void enterNoLoginVaiParaASenhaEEnterNaSenhaEntra() throws SQLException {
        UserService.create("Maria", "S3nha@2026");
        robot.typeInto(username, "Maria\n");
        robot.waitUntil("foco na senha", password::isFocusOwner);
        robot.type("S3nha@2026\n");

        robot.waitForWindow(DesktopFrame.class);
        assertEquals("Maria", Session.currentUser().getLogin());
    }

    @Test
    void senhaErradaMostraErroELimpaASenha() {
        robot.typeInto(username, "admin");
        robot.typeInto(password, "errada");
        robot.click(loginButton);

        JOptionPane erro = robot.waitForOptionPane();
        assertEquals(JOptionPane.ERROR_MESSAGE, onEdt(erro::getMessageType));
        assertEquals("Invalid username or password", onEdt(erro::getMessage));
        robot.click(robot.find(erro, JButton.class, b -> "OK".equals(b.getText())));

        robot.waitUntil("caixa de erro fechada", () -> !erro.isShowing());
        assertTrue(onEdt(login::isShowing));
        assertEquals(0, onEdt(() -> password.getPassword().length));
        assertEquals("admin", onEdt(username::getText));
        assertNull(Session.currentUser());
    }
}
