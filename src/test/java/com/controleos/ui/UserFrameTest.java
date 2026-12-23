package com.controleos.ui;

import com.controleos.Session;
import com.controleos.model.User;
import com.controleos.service.UserService;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JDesktopPane;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.sql.SQLException;
import java.util.List;

import static com.controleos.ui.GuiRobot.onEdt;
import static com.controleos.ui.GuiRobot.runOnEdt;
import static org.junit.jupiter.api.Assertions.*;

class UserFrameTest extends GuiTest {

    private UserFrame users;
    private JTable table;
    private JButton deleteButton;
    private JButton saveButton;
    private JTextField loginField;
    private JPasswordField passwordField;
    private JPasswordField confirmField;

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
        saveButton = robot.find(users, JButton.class, b -> "Salvar".equals(b.getText()));
        loginField = robot.find(users, JTextField.class, f -> !(f instanceof JPasswordField));
        List<JPasswordField> senhas = onEdt(() -> GuiRobot.findAll(users, JPasswordField.class).toList());
        passwordField = senhas.get(0);
        confirmField = senhas.get(1);
    }

    private User admin() throws SQLException {
        return UserService.findAll().stream()
                .filter(u -> "admin".equals(u.getLogin()))
                .findFirst().orElseThrow();
    }

    /**
     * Preenche o formulário direto nos campos, mesmo nos desabilitados ou não editáveis:
     * assim dá para conferir que o save() valida sozinho, sem contar só com a tela.
     */
    private void preencher(String login, String senha, String confirmacao) {
        runOnEdt(() -> {
            loginField.setText(login);
            passwordField.setText(senha);
            confirmField.setText(confirmacao);
        });
    }

    /** Clica em Salvar, fecha a caixa de mensagem que aparecer e devolve o texto dela. */
    private String salvar(int tipoEsperado) {
        robot.click(saveButton);
        JOptionPane caixa = robot.waitForOptionPane();
        assertEquals(tipoEsperado, onEdt(caixa::getMessageType));
        String mensagem = String.valueOf(onEdt(caixa::getMessage));
        robot.click(robot.find(caixa, JButton.class, b -> "OK".equals(b.getText())));
        robot.waitUntil("caixa de mensagem fechada", () -> !caixa.isShowing());
        return mensagem;
    }

    private String salvarComAviso() {
        return salvar(JOptionPane.WARNING_MESSAGE);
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

    // ------------------------------------------------------------ save()

    @Test
    void loginVazioNaoSalva() throws SQLException {
        abrirComo(admin());
        preencher("   ", "senha123", "senha123");

        assertEquals("Informe o login.", salvarComAviso());
        assertEquals(1, UserService.count());
    }

    @Test
    void loginDoAdminNaoPodeSerRenomeado() throws SQLException {
        abrirComo(admin());
        selecionar("admin");
        assertFalse(onEdt(loginField::isEditable), "o campo de login do admin fica travado");

        preencher("root", "", "");
        assertEquals("O login do administrador não pode ser alterado.", salvarComAviso());
        assertTrue(UserService.loginExists("admin", null));
        assertFalse(UserService.loginExists("root", null));
    }

    @Test
    void loginAdminEhReservadoParaOAdministrador() throws SQLException {
        long mariaId = UserService.create("maria", "senha123");
        abrirComo(admin());

        preencher("Admin", "senha123", "senha123");
        assertEquals("O login \"Admin\" é reservado ao administrador.", salvarComAviso());
        assertEquals(2, UserService.count());

        selecionar("maria");
        preencher(" ADMIN ", "", "");
        assertEquals("O login \"ADMIN\" é reservado ao administrador.", salvarComAviso());
        assertTrue(UserService.loginExists("maria", null));
        assertEquals(mariaId, UserService.authenticate("maria", "senha123").getId());
    }

    @Test
    void quemNaoEhAdminNaoTrocaSenhaDeOutroUsuario() throws SQLException {
        long mariaId = UserService.create("maria", "senha123");
        UserService.create("joao", "senha123");
        abrirComo(new User(mariaId, "maria"));

        selecionar("joao");
        assertFalse(onEdt(passwordField::isEnabled), "a senha fica desabilitada para quem não é admin");

        preencher("joao", "nova1234", "nova1234");
        assertEquals("Somente o administrador pode alterar senhas.", salvarComAviso());
        assertEquals(0, onEdt(() -> passwordField.getPassword().length), "a senha digitada é apagada");
        assertNotNull(UserService.authenticate("joao", "senha123"));
        assertNull(UserService.authenticate("joao", "nova1234"));
    }

    @Test
    void senhaCurtaNaoSalva() throws SQLException {
        abrirComo(admin());
        preencher("maria", "123", "123");

        assertEquals("A senha deve ter pelo menos 4 caracteres.", salvarComAviso());
        assertFalse(UserService.loginExists("maria", null));
    }

    @Test
    void senhaEConfirmacaoDiferentesNaoSalva() throws SQLException {
        abrirComo(admin());
        preencher("maria", "senha123", "senha124");

        assertEquals("A senha e a confirmação não conferem.", salvarComAviso());
        assertFalse(UserService.loginExists("maria", null));
    }

    @Test
    void loginDuplicadoNaoSalva() throws SQLException {
        UserService.create("maria", "senha123");
        UserService.create("joao", "senha123");
        abrirComo(admin());

        preencher("maria", "outra123", "outra123");
        assertEquals("Já existe um usuário com o login \"maria\".", salvarComAviso());
        assertEquals(3, UserService.count());

        selecionar("joao");
        preencher("maria", "", "");
        assertEquals("Já existe um usuário com o login \"maria\".", salvarComAviso());
        assertTrue(UserService.loginExists("joao", null));
    }

    @Test
    void cadastraUsuarioNovoESelecionaNaTabela() throws SQLException {
        abrirComo(admin());
        preencher("maria", "senha123", "senha123");

        assertEquals("Usuário cadastrado com sucesso!", salvar(JOptionPane.INFORMATION_MESSAGE));
        User maria = UserService.authenticate("maria", "senha123");
        assertNotNull(maria);
        assertEquals("maria", onEdt(() -> table.getValueAt(table.getSelectedRow(), 1)));
        assertEquals("maria", onEdt(loginField::getText));
    }

    @Test
    void alteraLoginESenhaDeUsuarioExistente() throws SQLException {
        long mariaId = UserService.create("maria", "senha123");
        abrirComo(admin());

        selecionar("maria");
        preencher("maria.silva", "nova1234", "nova1234");
        assertEquals("Usuário alterado com sucesso!", salvar(JOptionPane.INFORMATION_MESSAGE));
        User alterada = UserService.authenticate("maria.silva", "nova1234");
        assertNotNull(alterada);
        assertEquals(mariaId, alterada.getId());
        assertFalse(UserService.loginExists("maria", null));
        assertEquals("maria.silva", onEdt(() -> table.getValueAt(table.getSelectedRow(), 1)));
    }

    @Test
    void alterarSoOLoginMantemASenha() throws SQLException {
        long joaoId = UserService.create("joao", "senha123");
        abrirComo(new User(joaoId, "joao"));

        selecionar("joao");
        preencher("joao.souza", "", "");
        assertEquals("Usuário alterado com sucesso!", salvar(JOptionPane.INFORMATION_MESSAGE));
        assertNotNull(UserService.authenticate("joao.souza", "senha123"));
    }
}
