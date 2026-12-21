package com.controleos.ui;

import javax.swing.JDesktopPane;
import javax.swing.JFrame;
import javax.swing.JInternalFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.KeyStroke;
import java.awt.Dimension;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.beans.PropertyVetoException;
import java.time.LocalDate;
import java.util.function.Supplier;

/**
 * Janela principal da aplicação: um JDesktopPane onde as telas
 * (JInternalFrame) são abertas. Ao abrir, já mostra a tela de OS.
 */
public class DesktopFrame extends JFrame {

    private final JDesktopPane desktop = new JDesktopPane();
    private MainFrame mainFrame;
    private UserFrame userFrame;
    private DeliveryFrame deliveryFrame;
    private RevenueChartFrame revenueChartFrame;
    private ProfitWaterfallFrame profitWaterfallFrame;
    private RevenuePieFrame revenuePieFrame;
    private RevenueLineFrame revenueLineFrame;

    public DesktopFrame() {
        super("TechOS - Controle de OS");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setContentPane(desktop);
        setJMenuBar(buildMenu());

        ScreenUtil.centerWindow(this, ScreenUtil.scaled(1280), ScreenUtil.scaled(760));
        setExtendedState(getExtendedState() | MAXIMIZED_BOTH);

        openMainFrame();
    }

    private JMenuBar buildMenu() {
        JMenuItem os = new JMenuItem("Controle de OS");
        os.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, InputEvent.CTRL_DOWN_MASK));
        os.addActionListener(e -> openMainFrame());

        JMenuItem sair = new JMenuItem("Sair");
        sair.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK));
        sair.addActionListener(e -> dispose());

        JMenu arquivo = new JMenu("Arquivo");
        arquivo.setMnemonic(KeyEvent.VK_A);
        arquivo.add(os);
        arquivo.addSeparator();
        arquivo.add(sair);

        JMenuItem usuarios = new JMenuItem("Usuários");
        usuarios.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_U, InputEvent.CTRL_DOWN_MASK));
        usuarios.addActionListener(e -> openUserFrame());

        JMenu cadastros = new JMenu("Cadastros");
        cadastros.setMnemonic(KeyEvent.VK_C);
        cadastros.add(usuarios);

        JMenuItem porSaida = new JMenuItem("OS por data de saída...");
        porSaida.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_D, InputEvent.CTRL_DOWN_MASK));
        porSaida.addActionListener(e -> buscarPorDataSaida());

        JMenuItem porNumero = new JMenuItem("OS por número...");
        porNumero.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK));
        porNumero.addActionListener(e -> buscarPorId());

        JMenuItem porNome = new JMenuItem("OS por nome do cliente...");
        porNome.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK));
        porNome.addActionListener(e -> buscarPorNome());

        JMenuItem porCpf = new JMenuItem("OS por CPF do cliente...");
        porCpf.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_I, InputEvent.CTRL_DOWN_MASK));
        porCpf.addActionListener(e -> buscarPorCpf());

        JMenuItem porSerie = new JMenuItem("OS por número de série...");
        porSerie.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_R, InputEvent.CTRL_DOWN_MASK));
        porSerie.addActionListener(e -> buscarPorSerie());

        JMenuItem porTelefone = new JMenuItem("OS por telefone do cliente...");
        porTelefone.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_T, InputEvent.CTRL_DOWN_MASK));
        porTelefone.addActionListener(e -> buscarPorTelefone());

        JMenu buscar = new JMenu("Buscar");
        buscar.setMnemonic(KeyEvent.VK_B);
        buscar.add(porNumero);
        buscar.add(porNome);
        buscar.add(porCpf);
        buscar.add(porTelefone);
        buscar.add(porSerie);
        buscar.add(porSaida);

        JMenuItem entregas = new JMenuItem("Aparelhos entregues no dia...");
        entregas.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_E, InputEvent.CTRL_DOWN_MASK));
        entregas.addActionListener(e -> abrirEntregasDoDia());

        JMenu relatorios = new JMenu("Relatórios");
        relatorios.setMnemonic(KeyEvent.VK_R);
        relatorios.add(entregas);

        JMenuItem faturamento = new JMenuItem("Gráfico de faturamento no ano");
        faturamento.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_G, InputEvent.CTRL_DOWN_MASK));
        faturamento.addActionListener(e -> openRevenueChart());
        relatorios.add(faturamento);

        JMenuItem lucro = new JMenuItem("Gráfico de lucro mensal (cascata)");
        lucro.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_L, InputEvent.CTRL_DOWN_MASK));
        lucro.addActionListener(e -> openProfitWaterfall());
        relatorios.add(lucro);

        JMenuItem pizza = new JMenuItem("Gráfico de pizza do arrecadado por mês");
        pizza.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_P, InputEvent.CTRL_DOWN_MASK));
        pizza.addActionListener(e -> openRevenuePie());
        relatorios.add(pizza);

        JMenuItem linhas = new JMenuItem("Gráfico de linhas do máximo arrecadado no ano");
        linhas.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_M, InputEvent.CTRL_DOWN_MASK));
        linhas.addActionListener(e -> openRevenueLine());
        relatorios.add(linhas);

        JMenuBar bar = new JMenuBar();
        bar.add(arquivo);
        bar.add(cadastros);
        bar.add(buscar);
        bar.add(relatorios);
        return bar;
    }

    /** Abre a tela de OS no desktop; se já estiver aberta, só traz para frente. */
    public void openMainFrame() {
        mainFrame = open(mainFrame, MainFrame::new);
    }

    /** Abre (ou traz para frente) a tela de OS e pergunta a data de saída. */
    public void buscarPorDataSaida() {
        openMainFrame();
        mainFrame.buscarPorDataSaida();
    }

    /** Abre (ou traz para frente) a tela de OS e pergunta o número da OS. */
    public void buscarPorId() {
        openMainFrame();
        mainFrame.buscarPorId();
    }

    /** Abre (ou traz para frente) a tela de OS e pergunta o nome do cliente. */
    public void buscarPorNome() {
        openMainFrame();
        mainFrame.buscarPorNome();
    }

    /** Abre (ou traz para frente) a tela de OS e pergunta o CPF do cliente. */
    public void buscarPorCpf() {
        openMainFrame();
        mainFrame.buscarPorCpf();
    }

    /** Abre (ou traz para frente) a tela de OS e pergunta o número de série. */
    public void buscarPorSerie() {
        openMainFrame();
        mainFrame.buscarPorSerie();
    }

    /** Abre (ou traz para frente) a tela de OS e pergunta o telefone do cliente. */
    public void buscarPorTelefone() {
        openMainFrame();
        mainFrame.buscarPorTelefone();
    }

    /**
     * Pede a data de entrega num JOptionPane e abre (ou atualiza) a tela
     * com os aparelhos entregues nesse dia. Cancelar não abre nada.
     */
    public void abrirEntregasDoDia() {
        LocalDate last = deliveryFrame != null && !deliveryFrame.isClosed() ? deliveryFrame.getDay() : null;
        String initial = Formats.date(last != null ? last : LocalDate.now());
        while (true) {
            Object answer = JOptionPane.showInputDialog(this,
                    "Data de entrega (dd/mm/aaaa):", "Aparelhos entregues no dia",
                    JOptionPane.QUESTION_MESSAGE, null, null, initial);
            if (answer == null) {
                return; // cancelado
            }
            String text = answer.toString().trim();
            LocalDate d = Formats.parseDate(text);
            if (d != null) {
                deliveryFrame = open(deliveryFrame, DeliveryFrame::new);
                deliveryFrame.load(d);
                return;
            }
            JOptionPane.showMessageDialog(this, "Data inválida! Use o formato dd/mm/aaaa.",
                    "Aviso!", JOptionPane.WARNING_MESSAGE);
            initial = text;
        }
    }

    /** Abre o gráfico de faturamento; se já estiver aberto, recarrega e traz para frente. */
    public void openRevenueChart() {
        boolean existing = revenueChartFrame != null && !revenueChartFrame.isClosed();
        revenueChartFrame = open(revenueChartFrame, RevenueChartFrame::new);
        if (existing) {
            revenueChartFrame.load(revenueChartFrame.getYear());
        }
    }

    /** Abre o gráfico de lucro em cascata; se já estiver aberto, recarrega e traz para frente. */
    public void openProfitWaterfall() {
        boolean existing = profitWaterfallFrame != null && !profitWaterfallFrame.isClosed();
        profitWaterfallFrame = open(profitWaterfallFrame, ProfitWaterfallFrame::new);
        if (existing) {
            profitWaterfallFrame.load(profitWaterfallFrame.getYear());
        }
    }

    /** Abre a pizza do arrecadado por mês; se já estiver aberta, recarrega e traz para frente. */
    public void openRevenuePie() {
        boolean existing = revenuePieFrame != null && !revenuePieFrame.isClosed();
        revenuePieFrame = open(revenuePieFrame, RevenuePieFrame::new);
        if (existing) {
            revenuePieFrame.load(revenuePieFrame.getYear());
        }
    }

    /** Abre o gráfico de linhas do máximo arrecadado; se já estiver aberto, recarrega e traz para frente. */
    public void openRevenueLine() {
        boolean existing = revenueLineFrame != null && !revenueLineFrame.isClosed();
        revenueLineFrame = open(revenueLineFrame, RevenueLineFrame::new);
        if (existing) {
            revenueLineFrame.load(revenueLineFrame.getYear());
        }
    }

    /** Abre um PDF numa janela interna nova, já em foco. */
    public void openPdf(String title, byte[] pdf, String fileName) throws java.io.IOException {
        PdfViewerFrame viewer = new PdfViewerFrame(title, pdf, fileName);
        open(null, () -> viewer);
    }

    /** Abre o cadastro de usuários; se já estiver aberto, só traz para frente. */
    public void openUserFrame() {
        userFrame = open(userFrame, UserFrame::new);
    }

    /** Cria a janela interna se necessário, centraliza e traz para frente. */
    private <T extends JInternalFrame> T open(T frame, Supplier<T> factory) {
        if (frame == null || frame.isClosed()) {
            T created = factory.get();
            desktop.add(created);
            created.setVisible(true);
            // centraliza quando o desktop já tiver tamanho
            javax.swing.SwingUtilities.invokeLater(() -> center(created));
            frame = created;
        }
        try {
            frame.setIcon(false);
            frame.setSelected(true);
        } catch (PropertyVetoException ignored) {
            // não deve acontecer: nenhuma tela veta a seleção
        }
        frame.toFront();
        return frame;
    }

    private void center(JInternalFrame f) {
        Dimension d = desktop.getSize();
        if (d.width == 0 || d.height == 0) {
            return;
        }
        int w = Math.min(f.getWidth(), d.width);
        int h = Math.min(f.getHeight(), d.height);
        f.setBounds(Math.max(0, (d.width - w) / 2), Math.max(0, (d.height - h) / 2), w, h);
    }
}
