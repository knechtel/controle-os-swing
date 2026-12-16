package com.controleos.ui;

import javax.swing.JDesktopPane;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.KeyStroke;
import java.awt.Dimension;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.beans.PropertyVetoException;

/**
 * Janela principal da aplicação: um JDesktopPane onde as telas
 * (JInternalFrame) são abertas. Ao abrir, já mostra a tela de OS.
 */
public class DesktopFrame extends JFrame {

    private final JDesktopPane desktop = new JDesktopPane();
    private MainFrame mainFrame;

    public DesktopFrame() {
        super("Controle de OS");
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

        JMenuBar bar = new JMenuBar();
        bar.add(arquivo);
        return bar;
    }

    /** Abre a tela de OS no desktop; se já estiver aberta, só traz para frente. */
    public void openMainFrame() {
        if (mainFrame == null || mainFrame.isClosed()) {
            mainFrame = new MainFrame();
            desktop.add(mainFrame);
            mainFrame.setVisible(true);
            // centraliza quando o desktop já tiver tamanho
            javax.swing.SwingUtilities.invokeLater(() -> center(mainFrame));
        }
        try {
            mainFrame.setIcon(false);
            mainFrame.setSelected(true);
        } catch (PropertyVetoException ignored) {
            // não deve acontecer: nenhuma tela veta a seleção
        }
        mainFrame.toFront();
    }

    private void center(MainFrame f) {
        Dimension d = desktop.getSize();
        if (d.width == 0 || d.height == 0) {
            return;
        }
        int w = Math.min(f.getWidth(), d.width);
        int h = Math.min(f.getHeight(), d.height);
        f.setBounds(Math.max(0, (d.width - w) / 2), Math.max(0, (d.height - h) / 2), w, h);
    }
}
