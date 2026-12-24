package com.controleos.ui;

import com.controleos.Session;
import com.controleos.model.Client;
import com.controleos.model.Equipment;
import com.controleos.service.ClientService;
import com.controleos.service.EquipmentService;
import com.controleos.service.PrintService;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFormattedTextField;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.text.MaskFormatter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.text.ParseException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;
import java.text.Normalizer;

/**
 * Tela principal "Controle de OS" (equivalente ao main.py), aberta como
 * janela interna dentro do JDesktopPane do {@link DesktopFrame}.
 *
 * A lista à esquerda mostra os números das OS (id do cliente). Cada OS tem
 * um cliente e, na tela, o primeiro equipamento dele.
 */
public class MainFrame extends JInternalFrame {

    private static final Color WARN_BG = Color.YELLOW;

    // ---- estado (variáveis globais do main.py) ----
    private Client currentClient = new Client();
    private boolean flagNovo = false;
    /** Evita recarregar a tela quando a seleção da lista é alterada pelo próprio código. */
    private boolean ignoreSelection = false;

    // ---- lista de OS ----
    /** Todas as OS carregadas; listModel mostra só as que passam no filtro. */
    private final List<Client> allClients = new ArrayList<>();
    private final DefaultListModel<Client> listModel = new DefaultListModel<>();
    /** Busca ativa (por data ou nome), ou null para mostrar todas as OS. */
    private Predicate<Client> filter;
    /** Complemento da mensagem da busca, ex.: "com saída em 17/12/2026". */
    private String filterLabel = "";
    /** Últimos valores digitados nos JOptionPane, para reaproveitar. */
    private String ultimaSaida;
    private String ultimoNome = "";
    private String ultimoCpf = "";
    private String ultimaSerie = "";
    private String ultimoTelefone = "";

    // ---- busca por data de entrada ----
    private final JFormattedTextField buscaData = createDateField();
    private final JLabel buscaStatus = new JLabel(" ");
    private final JTextField buscaId = new JTextField(6);
    private final JList<Client> listbox = new JList<>(listModel);

    // ---- cliente ----
    private final JTextField entryName = new JTextField(16);
    private final JTextField eCPF = new JTextField(16);
    private final JTextField eTelefone = new JTextField(16);
    private final JTextField eEmail = new JTextField(16);
    private final JTextField endereco = new JTextField(16);
    private final JLabel idCad = new JLabel(" ");
    /** Usuário que cadastrou o cliente (só leitura). */
    private final JTextField cadastradoPor = new JTextField(16);
    /** Usuário que marcou a OS como entregue (só leitura). */
    private final JTextField entreguePor = new JTextField(16);

    // ---- equipamento ----
    private final JTextField descricaoAparelho = new JTextField(16);
    private final JTextField eAparelhoModelo = new JTextField(16);
    private final JTextField eAparelhoSerial = new JTextField(16);
    private final JTextField eAparelhoMarca = new JTextField(16);
    private final JTextField eAparelhoDefeito = new JTextField(16);
    private final JTextField eAparelhoPreco = new JTextField(16);
    private final JTextArea textObs = new JTextArea(5, 25);

    private final JLabel dataEntrada = new JLabel(" ");
    private final JLabel dataSaida = new JLabel(" ");
    private final JTextField dataEntradaGarantia = new JTextField(16);
    private final JTextField dataSaidaGarantia = new JTextField(16);

    // ---- status ----
    private final JCheckBox itemPronto = new JCheckBox("Pronto");
    private final JCheckBox itemEntregue = new JCheckBox("Entregue");
    private final JCheckBox itemDevolucao = new JCheckBox("Devolução");
    private final JCheckBox itemAutorizado = new JCheckBox("Autorizado");
    private final JCheckBox itemGarantia = new JCheckBox("Garantia");
    private final JCheckBox itemEntregueGarantia = new JCheckBox("Entregue Garantia");

    private final JTextField[] editableFields = {
        entryName, eTelefone, eEmail, endereco, eCPF, descricaoAparelho,
        eAparelhoModelo, eAparelhoSerial, eAparelhoMarca, eAparelhoDefeito, eAparelhoPreco
    };

    public MainFrame() {
        // redimensionável, fechável, maximizável, minimizável
        super("Controle de OS", true, true, true, true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        CpfMask.install(eCPF);
        entryName.setName("nome");
        eCPF.setName("cpf");
        buildLayout();
        loadClients();
        eAparelhoPreco.setText("0.00");
        pack();
    }

    // =====================================================================
    // Layout (mesma grade row/column do Tkinter)
    // =====================================================================

    private void buildLayout() {
        JPanel p = new JPanel(new GridBagLayout());
        int pad = ScreenUtil.scaled(10);
        p.setBorder(BorderFactory.createEmptyBorder(pad, pad, pad, pad));

        // Coluna 0: lista de OS
        JLabel osLabel = new JLabel("OS", JLabel.CENTER);
        osLabel.setForeground(Color.RED);
        osLabel.setBackground(Color.WHITE);
        osLabel.setOpaque(true);
        add(p, osLabel, 2, 0);

        listbox.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listbox.setVisibleRowCount(20);
        listbox.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                Object shown = value instanceof Client c ? c.getId() : value;
                return super.getListCellRendererComponent(list, shown, index, isSelected, cellHasFocus);
            }
        });
        listbox.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !ignoreSelection) {
                selectFromListBox();
            }
        });
        JScrollPane listScroll = new JScrollPane(listbox);
        listScroll.setPreferredSize(new java.awt.Dimension(ScreenUtil.scaled(70), ScreenUtil.scaled(340)));
        GridBagConstraints lc = gbc(3, 0);
        lc.gridheight = 10;
        lc.fill = GridBagConstraints.VERTICAL;
        lc.insets = new Insets(pad, pad, pad, pad);
        p.add(listScroll, lc);

        // Linha 0
        add(p, new JLabel("Nome"), 0, 1);
        add(p, entryName, 0, 2);
        add(p, new JLabel("Email"), 0, 3);
        add(p, eEmail, 0, 4);
        // Linha 1
        add(p, new JLabel("CPF"), 1, 1);
        add(p, eCPF, 1, 2);
        add(p, new JLabel("Endereço"), 1, 3);
        add(p, endereco, 1, 4);
        // Linha 2
        add(p, new JLabel("Telefone"), 2, 1);
        add(p, eTelefone, 2, 2);
        add(p, new JLabel("Cadastrado por"), 2, 3);
        add(p, cadastradoPor, 2, 4);
        // Linha 3
        add(p, idCad, 3, 1);
        add(p, new JLabel("Entregue por"), 3, 3);
        add(p, entreguePor, 3, 4);
        // Linha 4
        add(p, new JLabel("Aparelho"), 4, 1);
        add(p, descricaoAparelho, 4, 2);
        add(p, new JLabel("Defeito"), 4, 3);
        add(p, eAparelhoDefeito, 4, 4);
        // Linha 5
        add(p, new JLabel("Modelo"), 5, 1);
        add(p, eAparelhoModelo, 5, 2);
        add(p, new JLabel("Preco"), 5, 3);
        add(p, eAparelhoPreco, 5, 4);
        // Linha 6
        add(p, new JLabel("Serial"), 6, 1);
        add(p, eAparelhoSerial, 6, 2);
        add(p, itemPronto, 6, 3);
        // Linha 7
        add(p, new JLabel("Marca"), 7, 1);
        add(p, eAparelhoMarca, 7, 2);
        add(p, itemEntregue, 7, 3);
        add(p, itemDevolucao, 7, 4);
        // Linha 8
        add(p, new JLabel("Entrada"), 8, 1);
        add(p, dataEntrada, 8, 2);
        add(p, itemAutorizado, 8, 4);
        // Linha 9
        add(p, new JLabel("Saida"), 9, 1);
        add(p, dataSaida, 9, 2);
        add(p, itemGarantia, 9, 4);
        // Linha 10
        add(p, new JLabel("Garantia"), 10, 1);
        add(p, itemEntregueGarantia, 10, 2);
        add(p, new JLabel("Obs"), 10, 3);
        textObs.setLineWrap(true);
        textObs.setWrapStyleWord(true);
        JScrollPane obsScroll = new JScrollPane(textObs);
        GridBagConstraints oc = gbc(10, 4);
        oc.fill = GridBagConstraints.BOTH;
        p.add(obsScroll, oc);
        // Linha 11
        add(p, new JLabel("Entrada"), 11, 1);
        add(p, dataEntradaGarantia, 11, 2);
        JButton btnSalvar = new JButton("Salvar");
        JButton btnNovo = new JButton("Novo");
        JButton btnImprimir = new JButton("Imprimir");
        btnSalvar.addActionListener(e -> doSave());
        btnNovo.addActionListener(e -> novoOs());
        btnImprimir.addActionListener(e -> imprimirOs());
        add(p, btnSalvar, 11, 4);
        add(p, btnNovo, 11, 5);
        add(p, btnImprimir, 11, 6);
        // Linha 12
        add(p, new JLabel("Saida"), 12, 1);
        add(p, dataSaidaGarantia, 12, 2);

        for (JTextField ro : new JTextField[] {cadastradoPor, entreguePor}) {
            ro.setEditable(false);
            ro.setFocusable(false);
        }
        dataEntradaGarantia.setEditable(false);
        dataSaidaGarantia.setEditable(false);
        dataSaidaGarantia.setEnabled(false);

        // Mantém o tamanho natural de cada célula (sem encolher em gerenciadores
        // de janela em mosaico); se faltar espaço aparece barra de rolagem.
        for (Component comp : p.getComponents()) {
            comp.setMinimumSize(comp.getPreferredSize());
        }
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.add(buildSearchBar(pad), BorderLayout.NORTH);
        wrapper.add(p, BorderLayout.CENTER);
        JPanel outer = new JPanel(new BorderLayout());
        outer.add(wrapper, BorderLayout.WEST);
        JScrollPane scroll = new JScrollPane(outer);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        setContentPane(scroll);
    }

    /** Barra de busca: OS com data de entrada igual à informada. */
    private JPanel buildSearchBar(int pad) {
        JButton buscar = new JButton("Buscar");
        JButton limpar = new JButton("Limpar");
        buscar.addActionListener(e -> buscarPorData());
        limpar.addActionListener(e -> limparBusca());
        buscaData.addActionListener(e -> buscarPorData());
        buscaData.setToolTipText("Data de entrada (dd/mm/aaaa)");

        JButton abrir = new JButton("Abrir");
        abrir.addActionListener(e -> buscarPorIdDoCampo());
        buscaId.addActionListener(e -> buscarPorIdDoCampo());
        buscaId.setToolTipText("Número da OS");

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, ScreenUtil.scaled(6), 0));
        bar.setBorder(BorderFactory.createEmptyBorder(pad, pad, 0, pad));
        bar.add(new JLabel("Nº OS:"));
        bar.add(buscaId);
        bar.add(abrir);
        bar.add(javax.swing.Box.createHorizontalStrut(ScreenUtil.scaled(16)));
        bar.add(new JLabel("Buscar OS com entrada em:"));
        bar.add(buscaData);
        bar.add(buscar);
        bar.add(limpar);
        bar.add(buscaStatus);
        return bar;
    }

    private static JFormattedTextField createDateField() {
        try {
            MaskFormatter mask = new MaskFormatter("##/##/####");
            mask.setPlaceholderCharacter('_');
            JFormattedTextField f = new JFormattedTextField(mask);
            f.setFocusLostBehavior(JFormattedTextField.PERSIST);
            f.setColumns(10);
            return f;
        } catch (ParseException e) {
            throw new IllegalStateException(e);
        }
    }

    private static GridBagConstraints gbc(int row, int col) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.gridx = col;
        int i = ScreenUtil.scaled(3);
        c.insets = new Insets(i, i, i, i);
        return c;
    }

    private static void add(JPanel p, JComponent comp, int row, int col) {
        GridBagConstraints c = gbc(row, col);
        if (comp instanceof JTextField) {
            c.fill = GridBagConstraints.HORIZONTAL;
        }
        p.add(comp, c);
    }

    // =====================================================================
    // Dados
    // =====================================================================

    private void loadClients() {
        try {
            allClients.addAll(ClientService.findAll());
            applyFilter();
        } catch (Exception e) {
            showError("Erro ao carregar as OS", e);
        }
    }

    // =====================================================================
    // Ações dos botões
    // =====================================================================

    // =====================================================================
    // Busca por data de entrada
    // =====================================================================

    private void buscarPorData() {
        String text = buscaData.getText();
        if (text.replaceAll("[^0-9]", "").isEmpty()) {
            limparBusca();
            return;
        }
        LocalDate d = Formats.parseDate(text);
        if (d == null) {
            buscaData.setBackground(WARN_BG);
            warn("Data inválida! Use o formato dd/mm/aaaa.");
            buscaData.requestFocusInWindow();
            return;
        }
        buscaData.setBackground(UIManager.getColor("FormattedTextField.background"));
        setFilter(byDate(d, Equipment::getEntryDate), "com entrada em " + Formats.date(d));
    }

    /**
     * Pede a data de saída num JOptionPane e filtra a lista pelas OS entregues
     * nesse dia. Cancelar não altera a busca atual.
     */
    public void buscarPorDataSaida() {
        String initial = ultimaSaida != null ? ultimaSaida : Formats.date(LocalDate.now());
        while (true) {
            Object answer = JOptionPane.showInputDialog(this,
                    "Data de saída (dd/mm/aaaa):", "Buscar OS por data de saída",
                    JOptionPane.QUESTION_MESSAGE, null, null, initial);
            if (answer == null) {
                return; // cancelado
            }
            String text = answer.toString().trim();
            LocalDate d = Formats.parseDate(text);
            if (d != null) {
                ultimaSaida = Formats.date(d);
                clearDateField(); // a busca por entrada da barra deixa de valer
                setFilter(byDate(d, Equipment::getDepartureDate), "com saída em " + Formats.date(d));
                avisarSeVazio();
                return;
            }
            warn("Data inválida! Use o formato dd/mm/aaaa.");
            initial = text;
        }
    }

    /**
     * Pede o nome do cliente num JOptionPane e filtra a lista pelas OS cujo
     * nome contém o texto (sem diferenciar maiúsculas nem acentos). Se só
     * uma OS for encontrada, ela já é aberta.
     */
    public void buscarPorNome() {
        String initial = ultimoNome;
        while (true) {
            Object answer = JOptionPane.showInputDialog(this,
                    "Nome do cliente (ou parte dele):", "Buscar OS por nome do cliente",
                    JOptionPane.QUESTION_MESSAGE, null, null, initial);
            if (answer == null) {
                return; // cancelado
            }
            String text = answer.toString().trim();
            if (text.isEmpty()) {
                warn("Informe o nome do cliente.");
                initial = text;
                continue;
            }
            ultimoNome = text;
            clearDateField();
            setFilter(byName(text), "com nome \"" + text + "\"");
            if (listModel.size() == 1 && !flagNovo) {
                abrirOs(listModel.get(0).getId());
            }
            avisarSeVazio();
            return;
        }
    }

    /**
     * Pede o CPF do cliente num JOptionPane e filtra a lista pelas OS desse
     * CPF. Pontos, traços e espaços são ignorados, tanto no que é digitado
     * quanto no CPF gravado; com menos de 11 dígitos, acha os CPFs que
     * contêm esses dígitos. Se só uma OS for encontrada, ela já é aberta.
     * O campo tem a mesma máscara do CPF da tela ({@link CpfMask}).
     */
    public void buscarPorCpf() {
        String initial = ultimoCpf;
        while (true) {
            String answer = askCpf(initial);
            if (answer == null) {
                return; // cancelado
            }
            String text = answer.trim();
            String wanted = digits(text);
            if (wanted.isEmpty()) {
                warn("Informe o CPF do cliente (somente números, ou no formato 000.000.000-00).");
                initial = text;
                continue;
            }
            if (wanted.length() > 11) {
                warn("CPF inválido! O CPF tem 11 dígitos.");
                initial = text;
                continue;
            }
            ultimoCpf = text;
            clearDateField();
            setFilter(byCpf(wanted), "com CPF \"" + text + "\"");
            if (listModel.size() == 1 && !flagNovo) {
                abrirOs(listModel.get(0).getId());
            }
            avisarSeVazio();
            return;
        }
    }

    /**
     * Como um {@code showInputDialog}, mas com a máscara de CPF no campo.
     * Enter confirma (o OK é o botão padrão). Devolve null se cancelado.
     */
    private String askCpf(String initial) {
        JTextField field = new JTextField(14);
        field.setName("buscaCpf");
        CpfMask.install(field);
        field.setText(initial);
        JOptionPane pane = new JOptionPane(new Object[] {"CPF do cliente:", field},
                JOptionPane.QUESTION_MESSAGE, JOptionPane.OK_CANCEL_OPTION) {
            @Override
            public void selectInitialValue() {
                // chamado ao abrir, como no showInputDialog: o foco vai para o campo
                field.requestFocusInWindow();
            }
        };
        JDialog dialog = pane.createDialog(this, "Buscar OS por CPF");
        dialog.setVisible(true); // modal: espera fechar
        dialog.dispose();
        return Integer.valueOf(JOptionPane.OK_OPTION).equals(pane.getValue()) ? field.getText() : null;
    }

    /**
     * Pede o número de série num JOptionPane e filtra a lista pelas OS com
     * algum aparelho cuja série contém o texto (sem diferenciar maiúsculas
     * e ignorando espaços, pontos, traços e barras). Se só uma OS for
     * encontrada, ela já é aberta.
     */
    public void buscarPorSerie() {
        String initial = ultimaSerie;
        while (true) {
            Object answer = JOptionPane.showInputDialog(this,
                    "Número de série do aparelho (ou parte dele):", "Buscar OS por número de série",
                    JOptionPane.QUESTION_MESSAGE, null, null, initial);
            if (answer == null) {
                return; // cancelado
            }
            String text = answer.toString().trim();
            String wanted = serialKey(text);
            if (wanted.isEmpty()) {
                warn("Informe o número de série do aparelho.");
                initial = text;
                continue;
            }
            ultimaSerie = text;
            clearDateField();
            setFilter(bySerial(wanted), "com número de série \"" + text + "\"");
            if (listModel.size() == 1 && !flagNovo) {
                abrirOs(listModel.get(0).getId());
            }
            avisarSeVazio();
            return;
        }
    }

    /**
     * Pede o telefone do cliente num JOptionPane e filtra a lista pelas OS
     * cujo telefone contém os dígitos digitados. Parênteses, traços e
     * espaços são ignorados, tanto no que é digitado quanto no telefone
     * gravado. Se só uma OS for encontrada, ela já é aberta.
     */
    public void buscarPorTelefone() {
        String initial = ultimoTelefone;
        while (true) {
            Object answer = JOptionPane.showInputDialog(this,
                    "Telefone do cliente (ou parte dele):", "Buscar OS por telefone",
                    JOptionPane.QUESTION_MESSAGE, null, null, initial);
            if (answer == null) {
                return; // cancelado
            }
            String text = answer.toString().trim();
            String wanted = digits(text);
            if (wanted.isEmpty()) {
                warn("Informe o telefone do cliente (somente números, ou no formato (00) 00000-0000).");
                initial = text;
                continue;
            }
            ultimoTelefone = text;
            clearDateField();
            setFilter(byPhone(wanted), "com telefone \"" + text + "\"");
            if (listModel.size() == 1 && !flagNovo) {
                abrirOs(listModel.get(0).getId());
            }
            avisarSeVazio();
            return;
        }
    }

    /** OS cujo nome do cliente contém o texto (sem diferenciar maiúsculas nem acentos). */
    static Predicate<Client> byName(String text) {
        String wanted = normalize(text);
        return c -> normalize(c.getName()).contains(wanted);
    }

    /** OS cujo CPF contém os dígitos de {@code text} (pontuação ignorada). */
    static Predicate<Client> byCpf(String text) {
        String wanted = digits(text);
        return c -> digits(c.getCpf()).contains(wanted);
    }

    /** OS cujo telefone contém os dígitos de {@code text} (pontuação ignorada). */
    static Predicate<Client> byPhone(String text) {
        String wanted = digits(text);
        return c -> digits(c.getTelefone()).contains(wanted);
    }

    /** OS com algum aparelho cuja série contém o texto (ver {@link #serialKey}). */
    static Predicate<Client> bySerial(String text) {
        String wanted = serialKey(text);
        return c -> c.getEquipments().stream()
                .anyMatch(eq -> serialKey(eq.getSerial()).contains(wanted));
    }

    /** Número de série para comparar: minúsculas, só letras e dígitos. */
    static String serialKey(String s) {
        return normalize(s).replaceAll("[^\\p{Alnum}]", "");
    }

    /** Só os dígitos do texto (tira pontos, traços e espaços do CPF). */
    static String digits(String s) {
        return s == null ? "" : s.replaceAll("\\D", "");
    }

    /** Minúsculas e sem acentos, para comparar nomes. */
    static String normalize(String s) {
        if (s == null) {
            return "";
        }
        return Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    static Predicate<Client> byDate(LocalDate date, Function<Equipment, Long> getter) {
        // as datas da OS são as do equipamento mostrado na tela (o primeiro)
        return c -> {
            Equipment eq = c.firstEquipment();
            return eq != null && date.equals(Formats.localDate(getter.apply(eq)));
        };
    }

    private void setFilter(Predicate<Client> f, String label) {
        filter = f;
        filterLabel = label;
        applyFilter();
    }

    private void avisarSeVazio() {
        if (filter != null && listModel.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nenhuma OS " + filterLabel + ".",
                    "Aviso!", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void clearDateField() {
        buscaData.setValue(null);
        buscaData.setText("");
        buscaData.setBackground(UIManager.getColor("FormattedTextField.background"));
    }

    private void buscarPorIdDoCampo() {
        String text = buscaId.getText().trim();
        if (text.isEmpty()) {
            buscaId.requestFocusInWindow();
            return;
        }
        Long id = parseId(text);
        if (id == null) {
            warn("Número de OS inválido!");
            buscaId.requestFocusInWindow();
            return;
        }
        if (abrirOs(id)) {
            buscaId.setText("");
        } else {
            buscaId.requestFocusInWindow();
        }
    }

    /** Pede o número da OS num JOptionPane e abre a OS. */
    public void buscarPorId() {
        String initial = "";
        while (true) {
            Object answer = JOptionPane.showInputDialog(this, "Número da OS:", "Buscar OS por número",
                    JOptionPane.QUESTION_MESSAGE, null, null, initial);
            if (answer == null) {
                return; // cancelado
            }
            String text = answer.toString().trim();
            Long id = parseId(text);
            if (id == null) {
                warn("Número de OS inválido!");
            } else if (abrirOs(id)) {
                return;
            }
            initial = text;
        }
    }

    static Long parseId(String text) {
        try {
            long id = Long.parseLong(text.trim());
            return id > 0 ? id : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Seleciona a OS com esse número. Se uma busca por data a esconder,
     * a busca é desfeita. Devolve false (com aviso) se a OS não existir.
     */
    private boolean abrirOs(long id) {
        if (flagNovo && !confirmarDescartarNova()) {
            return false;
        }
        Client found = null;
        for (Client c : allClients) {
            if (c.getId() != null && c.getId() == id) {
                found = c;
                break;
            }
        }
        if (found == null) {
            warn("OS " + id + " não encontrada.");
            return false;
        }
        if (listModel.indexOf(found) < 0) {
            limparBusca();
        }
        int idx = listModel.indexOf(found);
        listbox.setSelectedIndex(idx); // o listener carrega a OS na tela
        listbox.ensureIndexIsVisible(idx);
        if (currentClient != found) {
            // já estava selecionada mas a tela foi limpa: recarrega
            selectFromListBox();
        }
        return true;
    }

    /** OS nova sendo digitada: pergunta antes de trocar para outra. */
    private boolean confirmarDescartarNova() {
        boolean vazia = entryName.getText().isBlank();
        return vazia || JOptionPane.showConfirmDialog(this,
                "A OS nova ainda não foi salva. Descartar e abrir outra OS?",
                "Confirmar", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                == JOptionPane.YES_OPTION;
    }

    private void limparBusca() {
        clearDateField();
        setFilter(null, "");
    }

    /**
     * Refaz a lista de OS com o filtro atual. Se a OS aberta continuar na
     * lista ela segue selecionada; se sair, a tela é limpa. Uma OS nova
     * sendo digitada não é afetada.
     */
    private void applyFilter() {
        ignoreSelection = true;
        try {
            listModel.clear();
            for (Client c : allClients) {
                if (filter == null || filter.test(c)) {
                    listModel.addElement(c);
                }
            }
            if (!flagNovo && currentClient.getId() != null) {
                int idx = listModel.indexOf(currentClient);
                if (idx >= 0) {
                    listbox.setSelectedIndex(idx);
                    listbox.ensureIndexIsVisible(idx);
                } else {
                    listbox.clearSelection();
                    clearFields();
                    currentClient = new Client();
                    idCad.setText(" ");
                    eAparelhoPreco.setText("0.00");
                }
            }
        } finally {
            ignoreSelection = false;
        }
        if (filter == null) {
            buscaStatus.setText(" ");
        } else {
            int n = listModel.size();
            buscaStatus.setText((n == 0 ? "Nenhuma OS"
                    : n + (n == 1 ? " OS encontrada" : " OS encontradas")) + " " + filterLabel + ".");
        }
    }

    private void imprimirOs() {
        if (currentClient.getId() == null) {
            warn("Selecione uma OS para imprimir.");
            return;
        }
        try {
            long id = currentClient.getId();
            byte[] pdf = PrintService.osPdf(id);
            if (pdf == null) {
                warn("OS " + id + " não encontrada.");
                return;
            }
            DesktopFrame desktop = (DesktopFrame) SwingUtilities.getAncestorOfClass(DesktopFrame.class, this);
            desktop.openPdf("OS " + id, pdf, "OS_" + id + ".pdf");
        } catch (Exception e) {
            showError("Erro ao imprimir a OS", e);
        }
    }

    private void novoOs() {
        ignoreSelection = true;
        listbox.clearSelection();
        ignoreSelection = false;
        clearFields();
        currentClient = new Client();
        idCad.setText(" ");
        // OS nova: será gravada com o usuário logado
        cadastradoPor.setText(Session.currentUser() != null ? Session.currentUser().getLogin() : "");
        eAparelhoPreco.setText("0.00");
        flagNovo = true;
        entryName.requestFocusInWindow();
    }

    private void doSave() {
        try {
            if (flagNovo) {
                saveNew();
            } else {
                saveEdit();
            }
        } catch (Exception e) {
            showError("Erro ao salvar", e);
        }
    }

    /** Cria cliente + equipamento (OS nova). */
    private void saveNew() throws Exception {
        if (!checkName() || !checkCpf()) {
            return;
        }
        Double price = Formats.parsePrice(eAparelhoPreco.getText());
        if (price == null) {
            eAparelhoPreco.setBackground(WARN_BG);
            warn("Campo preço com valor inválido!");
            return;
        }
        resetBg(eAparelhoPreco);

        Client client = new Client();
        fillClientFromFields(client);
        client.setIdUser(Session.currentUserId());
        if (Session.currentUser() != null) {
            client.setUserLogin(Session.currentUser().getLogin());
        }

        Equipment equipment = new Equipment();
        equipment.setSerial(eAparelhoSerial.getText());
        equipment.setModel(eAparelhoModelo.getText());
        equipment.setBrand(eAparelhoMarca.getText());
        equipment.setDefectForRepair(eAparelhoDefeito.getText());
        equipment.setObs(textObs.getText());
        equipment.setDescription(descricaoAparelho.getText());
        equipment.setPrice(price);
        equipment.setAutorizado(itemAutorizado.isSelected());
        equipment.setDevolucao(itemDevolucao.isSelected());
        equipment.setPronto(itemPronto.isSelected());
        equipment.setEntregue(itemEntregue.isSelected());
        equipment.setGarantia(itemGarantia.isSelected());
        equipment.setDepartureWarranty(itemGarantia.isSelected() && itemEntregueGarantia.isSelected());
        equipment.setIdUserDelivered(Session.currentUserId());

        long idClient = ClientService.create(client);
        client.setId(idClient);
        equipment.setIdClient(idClient);
        Equipment saved = EquipmentService.create(equipment);
        client.getEquipments().add(saved);

        allClients.add(0, client);
        flagNovo = false;
        // a OS nova precisa aparecer na lista, então a busca é desfeita
        clearDateField();
        setFilter(null, ""); // currentClient ainda não tem id: a seleção fica para baixo
        currentClient = client;
        // seleciona a OS nova; o listener recarrega a tela a partir do registro salvo
        listbox.setSelectedIndex(0);
        listbox.ensureIndexIsVisible(0);
    }

    /** Atualiza a OS selecionada. */
    private void saveEdit() throws Exception {
        if (currentClient.getId() == null) {
            warn("Selecione uma OS na lista ou clique em Novo.");
            return;
        }
        if (!checkName() || !checkCpf()) {
            return;
        }
        Equipment eq = currentClient.firstEquipment();
        Double price = null;
        if (eq != null) {
            price = Formats.parsePrice(eAparelhoPreco.getText());
            if (price == null) {
                eAparelhoPreco.setBackground(WARN_BG);
                warn("Campo preço com valor inválido!");
                return;
            }
            resetBg(eAparelhoPreco);
        }

        fillClientFromFields(currentClient);
        ClientService.update(currentClient);

        if (eq != null) {
            eq.setDescription(descricaoAparelho.getText());
            eq.setBrand(eAparelhoMarca.getText());
            eq.setDefectForRepair(eAparelhoDefeito.getText());
            eq.setPrice(price);
            eq.setModel(eAparelhoModelo.getText());
            eq.setObs(textObs.getText());
            eq.setSerial(eAparelhoSerial.getText());
            eq.setAutorizado(itemAutorizado.isSelected());
            eq.setDevolucao(itemDevolucao.isSelected());
            eq.setPronto(itemPronto.isSelected());
            eq.setEntregue(itemEntregue.isSelected());
            eq.setGarantia(itemGarantia.isSelected());
            eq.setDepartureWarranty(itemGarantia.isSelected() && itemEntregueGarantia.isSelected());
            // só é gravado se esta for a entrega (o serviço não sobrescreve uma entrega anterior)
            eq.setIdUserDelivered(Session.currentUserId());

            Equipment saved = EquipmentService.update(eq);
            if (saved != null) {
                eq.copyDatesFrom(saved);

                showEntreguePor(eq);
                if (eq.getDepartureDate() != null) {
                    dataSaida.setText(Formats.date(eq.getDepartureDate()));
                    itemEntregue.setEnabled(false);
                    disableFields();
                } else {
                    dataSaida.setText(" ");
                }

                if (eq.getEntryDate() != null) {
                    dataEntrada.setText(Formats.date(eq.getEntryDate()));
                }

                if (eq.getEntryEquipmentWarranty() != null) {
                    dataEntradaGarantia.setText(Formats.date(eq.getEntryEquipmentWarranty()));
                    itemGarantia.setEnabled(false);
                }

                if (eq.getDepartureEquipmentWarranty() != null && itemGarantia.isSelected()) {
                    dataSaidaGarantia.setEnabled(true);
                    dataSaidaGarantia.setText(Formats.date(eq.getDepartureEquipmentWarranty()));
                    itemEntregueGarantia.setSelected(true);
                    itemEntregueGarantia.setEnabled(false);
                }
            }
        }
        listbox.repaint();
        JOptionPane.showMessageDialog(this, "Cliente editado com sucesso!", "Aviso!",
                JOptionPane.INFORMATION_MESSAGE);
    }

    /** O cliente precisa de nome (OS nova ou edição): avisa e marca o campo se estiver vazio. */
    private boolean checkName() {
        if (entryName.getText().isBlank()) {
            entryName.setBackground(WARN_BG);
            warn("É necessário ao menos o cadastro do nome do cliente!");
            entryName.requestFocusInWindow();
            return false;
        }
        resetBg(entryName);
        return true;
    }

    /**
     * O CPF é opcional, mas se for preenchido precisa ser válido (11 dígitos e
     * dígitos verificadores corretos): avisa e marca o campo se não for.
     * OS entregue tem o campo travado, então ali o CPF gravado não é conferido.
     */
    private boolean checkCpf() {
        String cpf = eCPF.getText();
        if (!eCPF.isEditable() || cpf.isBlank() || Formats.isValidCpf(cpf)) {
            resetBg(eCPF);
            return true;
        }
        eCPF.setBackground(WARN_BG);
        warn(digits(cpf).length() < 11
                ? "CPF incompleto! O CPF tem 11 dígitos."
                : "CPF inválido! Os dígitos verificadores não conferem.");
        eCPF.requestFocusInWindow();
        return false;
    }

    private void fillClientFromFields(Client c) {
        c.setName(entryName.getText().trim());
        c.setCpf(eCPF.getText());
        c.setTelefone(eTelefone.getText());
        c.setEndereco(endereco.getText());
        c.setEmail(eEmail.getText());
    }

    // =====================================================================
    // Seleção na lista -> preenche a tela
    // =====================================================================

    private void selectFromListBox() {
        int idx = listbox.getSelectedIndex();
        if (idx < 0) {
            return;
        }
        flagNovo = false;
        clearFields();
        currentClient = listModel.get(idx);
        idCad.setText("ID " + currentClient.getId());
        setClient();
        setEquipment();
    }

    private void setClient() {
        entryName.setText(Formats.nz(currentClient.getName()));
        endereco.setText(Formats.nz(currentClient.getEndereco()));
        eEmail.setText(Formats.nz(currentClient.getEmail()));
        eCPF.setText(Formats.nz(currentClient.getCpf()));
        eTelefone.setText(Formats.nz(currentClient.getTelefone()));
        cadastradoPor.setText(currentClient.getUserLogin() != null
                ? currentClient.getUserLogin() : "Não informado");
    }

    private void setEquipment() {
        Equipment eq = currentClient.firstEquipment();
        dataSaida.setText(" ");
        if (eq == null) {
            return;
        }
        eAparelhoModelo.setText(Formats.nz(eq.getModel()));
        eAparelhoSerial.setText(Formats.nz(eq.getSerial()));
        eAparelhoMarca.setText(Formats.nz(eq.getBrand()));
        eAparelhoDefeito.setText(Formats.nz(eq.getDefectForRepair()));
        descricaoAparelho.setText(Formats.nz(eq.getDescription()));
        eAparelhoPreco.setText(Formats.price(eq.getPrice()));

        if (eq.getEntryDate() != null) {
            dataEntrada.setText(Formats.date(eq.getEntryDate()));
        }

        showEntreguePor(eq);
        if (eq.getDepartureDate() != null) {
            dataSaida.setText(Formats.date(eq.getDepartureDate()));
            disableFields();
        } else {
            setStatusEnabled(true);
        }

        itemDevolucao.setSelected(eq.isDevolucao());
        itemPronto.setSelected(eq.isPronto());
        itemAutorizado.setSelected(eq.isAutorizado());

        // entrou para garantia
        itemGarantia.setSelected(eq.isGarantia());
        itemGarantia.setEnabled(!eq.isGarantia());

        dataEntradaGarantia.setEnabled(true);
        dataEntradaGarantia.setText(Formats.date(eq.getEntryEquipmentWarranty()));
        if (eq.getEntryEquipmentWarranty() == null) {
            itemEntregueGarantia.setEnabled(true);
        }

        // parte final da garantia
        dataSaidaGarantia.setEnabled(true);
        if (eq.getDepartureEquipmentWarranty() != null) {
            dataSaidaGarantia.setText(Formats.date(eq.getDepartureEquipmentWarranty()));
            itemEntregueGarantia.setSelected(true);
            itemEntregueGarantia.setEnabled(false);
        } else {
            dataSaidaGarantia.setText("");
            itemEntregueGarantia.setSelected(false);
            itemEntregueGarantia.setEnabled(true);
        }

        textObs.setText(Formats.nz(eq.getObs()));
        textObs.setCaretPosition(0);

        if (eq.isEntregue()) {
            itemEntregue.setSelected(true);
            itemEntregue.setEnabled(false);
        } else {
            itemEntregue.setSelected(false);
            itemEntregue.setEnabled(true);
            setFieldsEditable(true);
        }
    }

    /** Quem entregou: vazio se ainda não foi entregue. */
    private void showEntreguePor(Equipment eq) {
        if (eq.getDepartureDate() == null) {
            entreguePor.setText("");
        } else {
            entreguePor.setText(eq.getUserDeliveredLogin() != null
                    ? eq.getUserDeliveredLogin() : "Não informado");
        }
    }

    // =====================================================================
    // Estado dos campos
    // =====================================================================

    private void clearFields() {
        setFieldsEditable(true);
        for (JTextField f : editableFields) {
            f.setText("");
            resetBg(f);
        }
        textObs.setText("");
        cadastradoPor.setText("");
        entreguePor.setText("");
        itemPronto.setSelected(false);
        itemDevolucao.setSelected(false);
        itemAutorizado.setSelected(false);
        itemEntregue.setSelected(false);
        itemGarantia.setSelected(false);
        itemEntregueGarantia.setSelected(false);
        dataEntrada.setText(" ");
        dataSaida.setText(" ");
        dataEntradaGarantia.setText("");
        dataEntradaGarantia.setEnabled(false);
        dataSaidaGarantia.setText("");
        dataSaidaGarantia.setEnabled(false);
        setStatusEnabled(true);
        itemGarantia.setEnabled(true);
        itemEntregueGarantia.setEnabled(true);
    }

    /** OS entregue: trava os dados (a garantia continua editável). */
    private void disableFields() {
        itemAutorizado.setEnabled(false);
        itemEntregue.setEnabled(false);
        itemDevolucao.setEnabled(false);
        itemPronto.setEnabled(false);
        setFieldsEditable(false);
    }

    private void setStatusEnabled(boolean enabled) {
        itemAutorizado.setEnabled(enabled);
        itemEntregue.setEnabled(enabled);
        itemDevolucao.setEnabled(enabled);
        itemPronto.setEnabled(enabled);
        itemGarantia.setEnabled(enabled);
        itemEntregueGarantia.setEnabled(enabled);
    }

    private void setFieldsEditable(boolean editable) {
        for (JTextField f : editableFields) {
            f.setEditable(editable);
        }
        textObs.setEditable(editable);
        textObs.setBackground(editable
                ? UIManager.getColor("TextArea.background")
                : UIManager.getColor("TextField.inactiveBackground"));
    }

    private static void resetBg(JTextField f) {
        f.setBackground(UIManager.getColor(f.isEditable() ? "TextField.background" : "TextField.inactiveBackground"));
    }

    // =====================================================================
    // Mensagens
    // =====================================================================

    private void warn(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Aviso!", JOptionPane.WARNING_MESSAGE);
    }

    private void showError(String title, Exception e) {
        e.printStackTrace();
        JOptionPane.showMessageDialog(this, title + ":\n" + e.getMessage(), "Erro",
                JOptionPane.ERROR_MESSAGE);
    }
}
