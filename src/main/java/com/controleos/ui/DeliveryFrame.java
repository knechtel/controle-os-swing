package com.controleos.ui;

import com.controleos.model.Equipment;
import com.controleos.service.EquipmentService;
import com.controleos.service.EquipmentService.Delivered;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Aparelhos entregues num dia: mostra a quantidade, a lista
 * (nº da OS, cliente, aparelho e preço) e o valor total.
 * Aberta como janela interna no {@link DesktopFrame}.
 */
public class DeliveryFrame extends JInternalFrame {

    private final DefaultListModel<Delivered> listModel = new DefaultListModel<>();
    private final JList<Delivered> list = new JList<>(listModel);
    private final JLabel countLabel = new JLabel(" ");
    private final JLabel totalLabel = new JLabel(" ");

    private LocalDate day;

    public DeliveryFrame() {
        super("OS entregues", true, true, true, true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        buildLayout();
        setSize(ScreenUtil.scaled(640), ScreenUtil.scaled(460));
    }

    private void buildLayout() {
        int pad = ScreenUtil.scaled(10);

        Font bold = countLabel.getFont().deriveFont(Font.BOLD);
        countLabel.setFont(bold);
        totalLabel.setFont(bold.deriveFont(bold.getSize2D() * 1.2f));
        totalLabel.setHorizontalAlignment(JLabel.RIGHT);

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new DeliveredRenderer());

        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(ScreenUtil.scaled(600), ScreenUtil.scaled(340)));

        JPanel content = new JPanel(new BorderLayout(pad, pad));
        content.setBorder(BorderFactory.createEmptyBorder(pad, pad, pad, pad));
        content.add(countLabel, BorderLayout.NORTH);
        content.add(scroll, BorderLayout.CENTER);
        content.add(totalLabel, BorderLayout.SOUTH);
        setContentPane(content);
    }

    /** Carrega os aparelhos entregues no dia informado. */
    public void load(LocalDate day) {
        this.day = day;
        setTitle("OS entregues em " + Formats.date(day));
        listModel.clear();

        List<Delivered> delivered;
        try {
            delivered = EquipmentService.findDeliveredOn(day);
        } catch (SQLException e) {
            countLabel.setText("Erro ao carregar as entregas.");
            totalLabel.setText(" ");
            JOptionPane.showMessageDialog(this, "Erro ao consultar o banco:\n" + e.getMessage(),
                    "Erro", JOptionPane.ERROR_MESSAGE);
            return;
        }

        double total = 0;
        for (Delivered d : delivered) {
            listModel.addElement(d);
            total += d.equipment().getPrice();
        }

        int n = delivered.size();
        countLabel.setText(switch (n) {
            case 0 -> "Nenhum aparelho entregue em " + Formats.date(day) + ".";
            case 1 -> "1 aparelho entregue em " + Formats.date(day) + ":";
            default -> n + " aparelhos entregues em " + Formats.date(day) + ":";
        });
        totalLabel.setText("Total: R$ " + Formats.price(total));
    }

    /** Dia mostrado na tela (null antes do primeiro load). */
    public LocalDate getDay() {
        return day;
    }

    /** Nome do aparelho: marca + modelo (ou a descrição, se ambos vazios). */
    private static String deviceName(Equipment e) {
        String name = (Formats.nz(e.getBrand()) + " " + Formats.nz(e.getModel())).trim();
        return name.isEmpty() ? Formats.nz(e.getDescription()).trim() : name;
    }

    /** Cada linha: "OS nº — Cliente — Aparelho" à esquerda e o preço à direita. */
    private static class DeliveredRenderer extends JPanel implements ListCellRenderer<Delivered> {
        private final JLabel left = new JLabel();
        private final JLabel right = new JLabel();

        DeliveredRenderer() {
            super(new BorderLayout(ScreenUtil.scaled(12), 0));
            int v = ScreenUtil.scaled(4);
            int h = ScreenUtil.scaled(8);
            setBorder(BorderFactory.createEmptyBorder(v, h, v, h));
            right.setFont(right.getFont().deriveFont(Font.BOLD));
            add(left, BorderLayout.CENTER);
            add(right, BorderLayout.EAST);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Delivered> list, Delivered value,
                                                      int index, boolean selected, boolean focused) {
            Equipment e = value.equipment();
            left.setText("OS " + e.getId() + "  —  " + Formats.nz(value.clientName())
                    + "  —  " + deviceName(e));
            right.setText("R$ " + Formats.price(e.getPrice()));

            setBackground(selected ? list.getSelectionBackground() : list.getBackground());
            left.setForeground(selected ? list.getSelectionForeground() : list.getForeground());
            right.setForeground(left.getForeground());
            setOpaque(true);
            return this;
        }
    }
}
