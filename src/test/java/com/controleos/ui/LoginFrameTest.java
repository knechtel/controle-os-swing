package com.controleos.ui;

import com.controleos.Session;
import com.controleos.service.UserService;
import org.assertj.swing.edt.GuiActionRunner;
import org.assertj.swing.core.GenericTypeMatcher;
import org.assertj.swing.fixture.JOptionPaneFixture;
import org.assertj.swing.fixture.FrameFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.Frame;
import java.sql.SQLException;

import static org.assertj.swing.finder.WindowFinder.findFrame;
import static org.assertj.swing.finder.JOptionPaneFinder.findOptionPane;
import static org.junit.jupiter.api.Assertions.*;

class LoginFrameTest extends GuiTest {

    private FrameFixture login;

    @BeforeEach
    void abrirLogin() {
        LoginFrame frame = GuiActionRunner.execute(LoginFrame::new);
        login = new FrameFixture(robot, frame);
        login.show();
    }

    @Test
    void telaComecaComCamposVazios() {
        login.requireTitle("TechOS - Login");
        login.textBox("username").requireEmpty().requireEditable();
        login.textBox("password").requireEmpty();
        login.button("loginButton").requireEnabled().requireText("Login");
    }

    @Test
    void loginCorretoAbreATelaPrincipal() {
        login.textBox("username").enterText("admin");
        login.textBox("password").enterText("admin");
        login.button("loginButton").click();

        FrameFixture desktop = findFrame(new GenericTypeMatcher<Frame>(Frame.class) {
            @Override
            protected boolean isMatching(Frame f) {
                return "TechOS - Controle de OS".equals(f.getTitle()) && f.isShowing();
            }
        }).using(robot);
        desktop.requireVisible();
        login.requireNotVisible();
        assertEquals("admin", Session.currentUser().getLogin());
    }

    @Test
    void enterNaSenhaFazLogin() throws SQLException {
        UserService.create("maria", "s3nha");
        login.textBox("username").enterText("maria");
        login.textBox("password").enterText("s3nha\n");

        findFrame(DesktopFrame.class).using(robot).requireVisible();
        assertEquals("maria", Session.currentUser().getLogin());
    }

    @Test
    void senhaErradaMostraErroELimpaASenha() {
        login.textBox("username").enterText("admin");
        login.textBox("password").enterText("errada");
        login.button("loginButton").click();

        JOptionPaneFixture erro = findOptionPane().using(robot);
        erro.requireErrorMessage().requireTitle("Login Failed").requireMessage("Invalid username or password");
        erro.okButton().click();

        login.requireVisible();
        login.textBox("password").requireEmpty();
        login.textBox("username").requireText("admin");
        assertNull(Session.currentUser());
    }
}
