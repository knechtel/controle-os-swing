package com.controleos;

import com.controleos.db.Database;
import com.controleos.ui.LoginFrame;
import com.controleos.ui.DesktopFrame;
import com.controleos.ui.ScreenUtil;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.util.Arrays;

/**
 * Ponto de entrada. Abre a tela de login (login.py);
 * com o argumento --no-login abre direto a tela principal (main.py),
 * que fica dentro do JDesktopPane do DesktopFrame.
 */
public final class Main {

    private Main() {}

    public static void main(String[] args) {
        boolean noLogin = Arrays.asList(args).contains("--no-login");
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // mantém o look and feel padrão
            }
            ScreenUtil.scaleUi();
            try {
                Database.init();
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null,
                        "Não foi possível abrir o banco " + Database.dbPath() + ":\n" + e.getMessage(),
                        "Erro", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
            if (noLogin) {
                new DesktopFrame().setVisible(true);
            } else {
                new LoginFrame().setVisible(true);
            }
        });
    }
}
