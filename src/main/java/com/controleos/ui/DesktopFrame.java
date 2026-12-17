package com.controleos.ui;

import javax.swing.JDesktopPane;
import javax.swing.JFrame;
import javax.swing.JInternalFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.KeyStroke;
import java.awt.Dimension;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.beans.PropertyVetoException;
import java.util.function.Supplier;

/**
 * Janela principal da aplicação: um JDesktopPane onde as telas
 * (JInternalFrame) são abertas. Ao abrir, já mostra a tela de OS.
 */
public class DesktopFrame extends JFrame {

    private final JDesktopPane desktop = new JDesktopPane();
    private MainFrame mainFrame;
    private UserFrame userFrame;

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

        JMenu buscar = new JMenu("Buscar");
        buscar.setMnemonic(KeyEvent.VK_B);
        buscar.add(porNumero);
        buscar.add(porNome);
        buscar.add(porSaida);

        JMenuBar bar = new JMenuBar();
        bar.add(arquivo);
        bar.add(cadastros);
        bar.add(buscar);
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
