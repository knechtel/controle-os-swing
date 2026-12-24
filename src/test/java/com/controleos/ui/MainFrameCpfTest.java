package com.controleos.ui;

import com.controleos.Session;
import com.controleos.model.Client;
import com.controleos.service.ClientService;
import com.controleos.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JDesktopPane;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTextField;
import java.awt.Color;
import java.sql.SQLException;
import java.util.List;

import static com.controleos.ui.GuiRobot.onEdt;
import static com.controleos.ui.GuiRobot.runOnEdt;
import static org.junit.jupiter.api.Assertions.*;

class MainFrameCpfTest extends GuiTest {

    private MainFrame os;
    private JTextField nome;
    private JTextField cpf;
    private JButton salvar;

    @BeforeEach
    void abrirOs() throws SQLException {
        Session.setCurrentUser(UserService.findAll().stream()
                .filter(u -> "admin".equals(u.getLogin())).findFirst().orElseThrow());
        os = onEdt(() -> {
            JDesktopPane desktop = new JDesktopPane();
            JFrame window = new JFrame("teste");
            window.setContentPane(desktop);
            window.setSize(1400, 900);
            MainFrame f = new MainFrame();
            desktop.add(f);
            f.setVisible(true);
            window.setVisible(true);
            f.setSelected(true);
            return f;
        });
        nome = robot.find(os, "nome", JTextField.class);
        cpf = robot.find(os, "cpf", JTextField.class);
        salvar = robot.find(os, JButton.class, b -> "Salvar".equals(b.getText()));
        robot.click(robot.find(os, JButton.class, b -> "Novo".equals(b.getText())));
    }

    /** Clica em Salvar, fecha a caixa de mensagem e devolve o texto dela (ou null se não abriu). */
    private String salvarComAviso() {
        robot.click(salvar);
        JOptionPane caixa = robot.waitForOptionPane();
        assertEquals(JOptionPane.WARNING_MESSAGE, onEdt(caixa::getMessageType));
        String mensagem = String.valueOf(onEdt(caixa::getMessage));
        robot.click(robot.find(caixa, JButton.class, b -> "OK".equals(b.getText())));
        robot.waitUntil("caixa de mensagem fechada", () -> !caixa.isShowing());
        return mensagem;
    }

    private List<String> cpfsGravados() throws SQLException {
        return ClientService.findAll().stream().map(Client::getCpf).toList();
    }

    @Test
    void mascaraFormataOQueEDigitado() {
        robot.typeInto(cpf, "52998x22472599");
        assertEquals("529.982.247-25", onEdt(cpf::getText));
    }

    @Test
    void cpfComDigitoVerificadorErradoNaoSalva() throws SQLException {
        robot.typeInto(nome, "Fulano");
        robot.typeInto(cpf, "52998224724");

        assertEquals("CPF inválido! Os dígitos verificadores não conferem.", salvarComAviso());
        assertEquals(Color.YELLOW, onEdt(cpf::getBackground));
        assertFalse(cpfsGravados().contains("529.982.247-24"));
    }

    @Test
    void cpfIncompletoNaoSalva() throws SQLException {
        robot.typeInto(nome, "Fulano");
        robot.typeInto(cpf, "5299822");

        assertEquals("CPF incompleto! O CPF tem 11 dígitos.", salvarComAviso());
        assertFalse(cpfsGravados().contains("529.982.2"));
    }

    @Test
    void cpfValidoEVazioSalvam() throws SQLException {
        robot.typeInto(nome, "Fulano");
        robot.typeInto(cpf, "52998224725");
        robot.click(salvar);
        robot.waitUntil("OS gravada", () -> cpfsGravados().contains("529.982.247-25"));

        robot.click(robot.find(os, JButton.class, b -> "Novo".equals(b.getText())));
        runOnEdt(() -> nome.setText("Sem CPF"));
        robot.click(salvar);
        robot.waitUntil("OS sem CPF gravada", () -> ClientService.findAll().stream()
                .anyMatch(c -> "Sem CPF".equals(c.getName()) && "".equals(c.getCpf())));
    }

    /** Abre a busca por CPF (o diálogo é modal, então vai para a fila do Swing) e devolve o campo dela. */
    private JTextField abrirBuscaPorCpf(JOptionPane[] caixa) {
        javax.swing.SwingUtilities.invokeLater(os::buscarPorCpf);
        caixa[0] = robot.waitForOptionPane();
        JTextField campo = robot.find(caixa[0], "buscaCpf", JTextField.class);
        robot.waitUntil("foco no campo da busca", campo::isFocusOwner);
        return campo;
    }

    @Test
    void buscaPorCpfTemMascaraEEnterBusca() throws SQLException {
        robot.typeInto(nome, "Fulano");
        robot.typeInto(cpf, "52998224725");
        robot.click(salvar);
        robot.waitUntil("OS gravada", () -> cpfsGravados().contains("529.982.247-25"));

        JOptionPane[] caixa = new JOptionPane[1];
        JTextField campo = abrirBuscaPorCpf(caixa);
        robot.type("529982");
        assertEquals("529.982", onEdt(campo::getText));
        robot.type("24725");
        assertEquals("529.982.247-25", onEdt(campo::getText));
        robot.pressEnter();
        robot.waitUntil("busca fechada", () -> !caixa[0].isShowing());

        JLabel status = robot.find(os, JLabel.class, l -> l.getText() != null && l.getText().contains("com CPF"));
        assertEquals("1 OS encontrada com CPF \"529.982.247-25\".", onEdt(status::getText));
    }

    @Test
    void buscaPorCpfReabreComOUltimoCpfFormatadoECancelarNaoFiltra() {
        JOptionPane[] caixa = new JOptionPane[1];
        abrirBuscaPorCpf(caixa);
        robot.type("1114447");
        robot.pressEnter();
        // a busca precisa fechar antes: senão waitForOptionPane pode achar ela em vez do aviso
        JOptionPane busca = caixa[0];
        robot.waitUntil("busca fechada", () -> !busca.isShowing());
        // nenhuma OS com esse CPF: fecha o aviso
        JOptionPane aviso = robot.waitForOptionPane();
        assertEquals("Nenhuma OS com CPF \"111.444.7\".", String.valueOf(onEdt(aviso::getMessage)));
        robot.click(robot.find(aviso, JButton.class, b -> "OK".equals(b.getText())));
        robot.waitUntil("aviso fechado", () -> !aviso.isShowing());

        JTextField campo = abrirBuscaPorCpf(caixa);
        assertEquals("111.444.7", onEdt(campo::getText));
        robot.click(robot.find(caixa[0], JButton.class, b -> "Cancel".equals(b.getText())
                || "Cancelar".equals(b.getText())));
        robot.waitUntil("busca fechada", () -> !caixa[0].isShowing());
    }
}
