package com.controleos.ui;

import com.controleos.Session;
import com.controleos.model.User;
import com.controleos.service.UserService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Cadastro de usuários (login/senha), aberto como janela interna no
 * JDesktopPane do {@link DesktopFrame}.
 *
 * Selecionar um usuário na tabela carrega o formulário para edição;
 * "Novo" limpa o formulário. Na edição, deixar a senha em branco mantém a atual.
 *
 * Só o administrador (login "admin") altera a senha de usuários já cadastrados;
 * para os demais os campos de senha ficam desabilitados na edição. A conta do
 * administrador não pode ser renomeada nem excluída, e o login "admin" não pode
 * ser usado por outro usuário. Ninguém exclui a própria conta enquanto está
 * logado com ela.
 */
public class UserFrame extends JInternalFrame {

    private static final int MIN_PASSWORD = 4;

    private final UserTableModel tableModel = new UserTableModel();
    private final JTable table = new JTable(tableModel);

    private final JLabel idLabel = new JLabel("(novo)");
    private final JTextField loginField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JPasswordField confirmField = new JPasswordField(20);
    private final JLabel passwordHint = new JLabel(" ");

    private final JButton deleteButton = new JButton("Excluir");

    /** Usuário em edição; null quando o formulário é de um novo usuário. */
    private User current;

    public UserFrame() {
        super("Cadastro de Usuários", true, true, true, true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        buildLayout();
        loadUsers(null);
        clearForm();
        pack();
    }

    // =====================================================================
    // Layout
    // =====================================================================

    private void buildLayout() {
        int pad = ScreenUtil.scaled(10);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setRowHeight(Math.max(table.getRowHeight(), ScreenUtil.scaled(22)));
        table.getColumnModel().getColumn(0).setMaxWidth(ScreenUtil.scaled(70));
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = table.getSelectedRow();
                if (row >= 0) {
                    editUser(tableModel.get(table.convertRowIndexToModel(row)));
                }
            }
        });
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setPreferredSize(new Dimension(ScreenUtil.scaled(260), ScreenUtil.scaled(260)));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Dados do usuário"));
        addRow(form, 0, "Id:", idLabel);
        addRow(form, 1, "Login:", loginField);
        addRow(form, 2, "Senha:", passwordField);
        addRow(form, 3, "Confirmar senha:", confirmField);
        GridBagConstraints hc = new GridBagConstraints();
        hc.gridx = 1;
        hc.gridy = 4;
        hc.anchor = GridBagConstraints.WEST;
        hc.insets = new Insets(0, 4, 4, 4);
        passwordHint.setFont(passwordHint.getFont().deriveFont(java.awt.Font.ITALIC));
        form.add(passwordHint, hc);
        // empurra os campos para o topo
        GridBagConstraints filler = new GridBagConstraints();
        filler.gridy = 5;
        filler.weighty = 1;
        form.add(new JLabel(), filler);

        JButton newButton = new JButton("Novo");
        newButton.addActionListener(e -> {
            table.clearSelection();
            clearForm();
        });
        JButton saveButton = new JButton("Salvar");
        saveButton.addActionListener(e -> save());
        deleteButton.addActionListener(e -> delete());

        loginField.addActionListener(e -> passwordField.requestFocusInWindow());
        passwordField.addActionListener(e -> confirmField.requestFocusInWindow());
        confirmField.addActionListener(e -> save());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(newButton);
        buttons.add(saveButton);
        buttons.add(deleteButton);

        JPanel right = new JPanel(new BorderLayout());
        right.add(form, BorderLayout.CENTER);
        right.add(buttons, BorderLayout.SOUTH);

        JPanel root = new JPanel(new BorderLayout(pad, pad));
        root.setBorder(BorderFactory.createEmptyBorder(pad, pad, pad, pad));
        root.add(tableScroll, BorderLayout.WEST);
        root.add(right, BorderLayout.CENTER);
        setContentPane(root);
    }

    private static void addRow(JPanel p, int row, String label, java.awt.Component field) {
        Insets in = new Insets(4, 4, 4, 4);
        GridBagConstraints lc = new GridBagConstraints();
        lc.gridx = 0;
        lc.gridy = row;
        lc.anchor = GridBagConstraints.EAST;
        lc.insets = in;
        p.add(new JLabel(label), lc);

        GridBagConstraints fc = new GridBagConstraints();
        fc.gridx = 1;
        fc.gridy = row;
        fc.weightx = 1;
        fc.fill = GridBagConstraints.HORIZONTAL;
        fc.anchor = GridBagConstraints.WEST;
        fc.insets = in;
        p.add(field, fc);
    }

    // =====================================================================
    // Ações
    // =====================================================================

    /** Recarrega a tabela e, se selectId não for null, seleciona esse usuário. */
    private void loadUsers(Long selectId) {
        try {
            tableModel.setUsers(UserService.findAll());
        } catch (SQLException e) {
            showError("Erro ao carregar usuários", e);
            return;
        }
        if (selectId != null) {
            for (int i = 0; i < tableModel.getRowCount(); i++) {
                if (selectId.equals(tableModel.get(i).getId())) {
                    int viewRow = table.convertRowIndexToView(i);
                    table.setRowSelectionInterval(viewRow, viewRow);
                    table.scrollRectToVisible(table.getCellRect(viewRow, 0, true));
                    break;
                }
            }
        }
    }

    private void clearForm() {
        current = null;
        idLabel.setText("(novo)");
        loginField.setText("");
        clearPasswords();
        setPasswordEditable(true);
        loginField.setEditable(true);
        passwordHint.setText("Mínimo de " + MIN_PASSWORD + " caracteres.");
        deleteButton.setEnabled(false);
        loginField.requestFocusInWindow();
    }

    private void editUser(User u) {
        current = u;
        idLabel.setText(String.valueOf(u.getId()));
        loginField.setText(u.getLogin());
        clearPasswords();
        boolean canChangePassword = Session.isAdmin();
        setPasswordEditable(canChangePassword);
        passwordHint.setText(canChangePassword
                ? "Deixe em branco para manter a senha atual."
                : "Somente o administrador pode alterar senhas.");
        boolean adminAccount = Session.isAdminLogin(u.getLogin());
        loginField.setEditable(!adminAccount);
        deleteButton.setEnabled(!adminAccount && !Session.isCurrentUser(u.getId()));
    }

    private void setPasswordEditable(boolean editable) {
        passwordField.setEnabled(editable);
        confirmField.setEnabled(editable);
    }

    private void clearPasswords() {
        passwordField.setText("");
        confirmField.setText("");
    }

    private void save() {
        String login = loginField.getText().trim();
        char[] pw = passwordField.getPassword();
        char[] confirm = confirmField.getPassword();
        try {
            if (login.isEmpty()) {
                warn("Informe o login.", loginField);
                return;
            }
            boolean isNew = current == null;
            boolean editingAdmin = !isNew && Session.isAdminLogin(current.getLogin());
            if (editingAdmin && !login.equals(current.getLogin())) {
                warn("O login do administrador não pode ser alterado.", loginField);
                return;
            }
            if (!editingAdmin && Session.isAdminLogin(login)) {
                warn("O login \"" + login + "\" é reservado ao administrador.", loginField);
                return;
            }
            boolean changingPassword = pw.length > 0 || confirm.length > 0;
            if (!isNew && changingPassword && !Session.isAdmin()) {
                warn("Somente o administrador pode alterar senhas.", null);
                clearPasswords();
                return;
            }
            if (isNew || changingPassword) {
                if (pw.length < MIN_PASSWORD) {
                    warn("A senha deve ter pelo menos " + MIN_PASSWORD + " caracteres.", passwordField);
                    return;
                }
                if (!Arrays.equals(pw, confirm)) {
                    warn("A senha e a confirmação não conferem.", confirmField);
                    return;
                }
            }
            if (UserService.loginExists(login, isNew ? null : current.getId())) {
                warn("Já existe um usuário com o login \"" + login + "\".", loginField);
                return;
            }

            long id;
            if (isNew) {
                id = UserService.create(login, new String(pw));
            } else {
                id = current.getId();
                UserService.update(id, login, new String(pw));
            }
            JOptionPane.showMessageDialog(this,
                    isNew ? "Usuário cadastrado com sucesso!" : "Usuário alterado com sucesso!",
                    "Aviso!", JOptionPane.INFORMATION_MESSAGE);
            loadUsers(id);
            if (table.getSelectedRow() < 0) {
                clearForm();
            }
        } catch (SQLException e) {
            showError("Erro ao salvar usuário", e);
        } finally {
            Arrays.fill(pw, '\0');
            Arrays.fill(confirm, '\0');
        }
    }

    private void delete() {
        if (current == null) {
            return;
        }
        if (Session.isAdminLogin(current.getLogin())) {
            warn("O usuário administrador não pode ser excluído.", null);
            return;
        }
        if (Session.isCurrentUser(current.getId())) {
            // a sessão ficaria apontando para um usuário que não existe mais
            warn("Você não pode excluir a sua própria conta enquanto está logado com ela.", null);
            return;
        }
        try {
            if (UserService.count() <= 1) {
                warn("Não é possível excluir o último usuário do sistema.", null);
                return;
            }
            int answer = JOptionPane.showConfirmDialog(this,
                    "Excluir o usuário \"" + current.getLogin() + "\"?",
                    "Confirmar exclusão", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
            UserService.delete(current.getId());
            table.clearSelection();
            loadUsers(null);
            clearForm();
        } catch (SQLException e) {
            showError("Erro ao excluir usuário", e);
        }
    }

    private void warn(String msg, javax.swing.JComponent focus) {
        JOptionPane.showMessageDialog(this, msg, "Aviso!", JOptionPane.WARNING_MESSAGE);
        if (focus != null) {
            focus.requestFocusInWindow();
        }
    }

    private void showError(String title, Exception e) {
        JOptionPane.showMessageDialog(this, title + ":\n" + e.getMessage(), "Erro",
                JOptionPane.ERROR_MESSAGE);
    }

    // =====================================================================
    // Modelo da tabela
    // =====================================================================

    private static final class UserTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {"Id", "Login"};
        private List<User> users = new ArrayList<>();

        void setUsers(List<User> users) {
            this.users = users;
            fireTableDataChanged();
        }

        User get(int row) {
            return users.get(row);
        }

        @Override
        public int getRowCount() {
            return users.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Class<?> getColumnClass(int column) {
            return column == 0 ? Long.class : String.class;
        }

        @Override
        public Object getValueAt(int row, int column) {
            User u = users.get(row);
            return column == 0 ? u.getId() : u.getLogin();
        }
    }
}
