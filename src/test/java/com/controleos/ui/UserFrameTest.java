package com.controleos.ui;

import com.controleos.Session;
import com.controleos.model.User;
import com.controleos.service.UserService;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JDesktopPane;
import javax.swing.JFrame;
import javax.swing.JTable;
import java.sql.SQLException;

import static com.controleos.ui.GuiRobot.onEdt;
import static com.controleos.ui.GuiRobot.runOnEdt;
import static org.junit.jupiter.api.Assertions.*;

class UserFrameTest extends GuiTest {

    private UserFrame users;
    private JTable table;
    private JButton deleteButton;

    /** Abre o cadastro de usuários num desktop próprio, logado como o usuário dado. */
    private void abrirComo(User logado) {
        Session.setCurrentUser(logado);
        users = onEdt(() -> {
            JDesktopPane desktop = new JDesktopPane();
            JFrame window = new JFrame("teste");
            window.setContentPane(desktop);
            window.setSize(900, 600);
            UserFrame f = new UserFrame();
            desktop.add(f);
            f.setVisible(true);
            window.setVisible(true);
            // como no DesktopFrame: sem isso o primeiro clique só ativa a janela interna
            f.setSelected(true);
            return f;
        });
        table = robot.find(users, JTable.class, t -> true);
        deleteButton = robot.find(users, JButton.class, b -> "Excluir".equals(b.getText()));
    }

    private void selecionar(String login) {
        runOnEdt(() -> {
            for (int row = 0; row < table.getRowCount(); row++) {
                if (login.equals(table.getValueAt(row, 1))) {
                    table.setRowSelectionInterval(row, row);
                    return;
                }
            }
            fail("usuário " + login + " não está na tabela");
        });
        robot.waitForIdle();
    }

    @Test
    void naoPermiteExcluirAPropriaConta() throws SQLException {
        long mariaId = UserService.create("maria", "senha123");
        UserService.create("joao", "senha123");
        abrirComo(new User(mariaId, "maria"));

        selecionar("maria");
        assertFalse(onEdt(deleteButton::isEnabled), "a própria conta não pode ser excluída");

        selecionar("joao");
        assertTrue(onEdt(deleteButton::isEnabled), "outro usuário pode ser excluído");
    }

    @Test
    void excluirOutroUsuarioContinuaFuncionando() throws SQLException {
        long mariaId = UserService.create("maria", "senha123");
        UserService.create("joao", "senha123");
        abrirComo(new User(mariaId, "maria"));

        selecionar("joao");
        robot.click(deleteButton);
        var confirmacao = robot.waitForOptionPane();
        robot.click(robot.find(confirmacao, JButton.class,
                b -> "Yes".equals(b.getText()) || "Sim".equals(b.getText())));

        robot.waitUntil("joao excluído", () -> !UserService.loginExists("joao", null));
        assertTrue(UserService.loginExists("maria", null));
    }
}
