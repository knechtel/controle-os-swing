package com.controleos.ui;

import com.controleos.service.EquipmentService;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.labels.StandardPieSectionLabelGenerator;
import org.jfree.chart.labels.StandardPieToolTipGenerator;
import org.jfree.chart.plot.PiePlot;
import org.jfree.chart.title.TextTitle;
import org.jfree.chart.ui.RectangleInsets;
import org.jfree.data.general.DefaultPieDataset;

import javax.swing.BorderFactory;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.util.Locale;

/**
 * Gráfico de pizza (JFreeChart) com o arrecadado em cada mês do ano:
 * soma dos preços dos aparelhos entregues, pela data de saída.
 * Cada fatia é um mês; meses sem entrega não aparecem.
 */
public class RevenuePieFrame extends JInternalFrame {

    private static final String[] MONTHS = {
        "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
        "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
    };

    /** Uma cor por mês, na ordem do ano (as estações vão do frio ao quente e voltam). */
    private static final Color[] COLORS = {
        new Color(0x3B, 0x82, 0xC4), new Color(0x2F, 0xA4, 0xB8), new Color(0x1E, 0x9E, 0x6A),
        new Color(0x6A, 0xB0, 0x4C), new Color(0xB5, 0xB8, 0x32), new Color(0xE0, 0xA8, 0x2E),
        new Color(0xE0, 0x7B, 0x39), new Color(0xD0, 0x55, 0x4B), new Color(0xC2, 0x4E, 0x8A),
        new Color(0x8E, 0x5B, 0xC4), new Color(0x5E, 0x63, 0xC9), new Color(0x6B, 0x72, 0x80)
    };
    private static final Color TEXT = new Color(0x33, 0x3A, 0x44);
    private static final Color MUTED = new Color(0x6B, 0x72, 0x80);

    /** Valores com ponto decimal, como no resto do app (Formats.price). */
    private static final DecimalFormat MONEY =
            new DecimalFormat("R$ 0.00", DecimalFormatSymbols.getInstance(Locale.US));
    private static final DecimalFormat PERCENT =
            new DecimalFormat("0.0%", DecimalFormatSymbols.getInstance(Locale.US));

    private final DefaultPieDataset<String> dataset = new DefaultPieDataset<>();
    private final PiePlot<String> plot = new PiePlot<>(dataset);
    private final JFreeChart chart;
    private final TextTitle subtitle = new TextTitle(" ");
    private final JSpinner yearSpinner;

    public RevenuePieFrame() {
        super("Arrecadado por mês", true, true, true, true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        int year = LocalDate.now().getYear();
        yearSpinner = new JSpinner(new SpinnerNumberModel(year, 2000, 2100, 1));
        yearSpinner.setEditor(new JSpinner.NumberEditor(yearSpinner, "0"));
        yearSpinner.addChangeListener(e -> load((Integer) yearSpinner.getValue()));

        setupPlot();
        chart = buildChart();
        buildLayout();
        setSize(ScreenUtil.scaled(900), ScreenUtil.scaled(620));
        load(year);
    }

    private JFreeChart buildChart() {
        JFreeChart c = new JFreeChart(" ", JFreeChart.DEFAULT_TITLE_FONT, plot, false);
        float base = new JLabel().getFont().getSize2D();
        c.setBackgroundPaint(Color.WHITE);
        c.getTitle().setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.round(base * 1.5f)));
        c.getTitle().setPaint(TEXT);
        subtitle.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, Math.round(base * 1.1f)));
        subtitle.setPaint(MUTED);
        subtitle.setMargin(ScreenUtil.scaled(4), 0, ScreenUtil.scaled(8), 0);
        c.addSubtitle(subtitle);
        c.setPadding(new RectangleInsets(ScreenUtil.scaled(12), ScreenUtil.scaled(12),
                ScreenUtil.scaled(8), ScreenUtil.scaled(12)));
        return c;
    }

    private void setupPlot() {
        float base = new JLabel().getFont().getSize2D();
        for (int i = 0; i < 12; i++) {
            plot.setSectionPaint(MONTHS[i], COLORS[i]);
        }
        plot.setBackgroundPaint(Color.WHITE);
        plot.setOutlineVisible(false);
        plot.setShadowPaint(null);
        plot.setDefaultSectionOutlinePaint(Color.WHITE); // separa as fatias com um fio branco
        plot.setDefaultSectionOutlineStroke(new BasicStroke(2f));
        plot.setSectionOutlinesVisible(true);
        plot.setIgnoreZeroValues(true);
        plot.setIgnoreNullValues(true);
        plot.setStartAngle(90); // janeiro começa no topo, sentido horário
        plot.setNoDataMessage("Nenhum aparelho entregue neste ano.");
        plot.setNoDataMessagePaint(MUTED);

        // rótulos fora da pizza, ligados por uma linha: "Março: R$ 5965.00 (8.0%)"
        plot.setLabelGenerator(new StandardPieSectionLabelGenerator("{0}: {1} ({2})", MONEY, PERCENT));
        plot.setLabelFont(new Font(Font.SANS_SERIF, Font.PLAIN, Math.round(base * 0.9f)));
        plot.setLabelPaint(TEXT);
        plot.setLabelBackgroundPaint(Color.WHITE);
        plot.setLabelOutlinePaint(null);
        plot.setLabelShadowPaint(null);
        plot.setLabelLinkPaint(MUTED);
        plot.setToolTipGenerator(new StandardPieToolTipGenerator("{0}: {1} ({2} do ano)", MONEY, PERCENT));
    }

    private void buildLayout() {
        int pad = ScreenUtil.scaled(8);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, pad, pad));
        top.add(new JLabel("Ano:"));
        top.add(yearSpinner);

        ChartPanel chartPanel = new ChartPanel(chart, false, true, true, false, true);
        chartPanel.setBorder(BorderFactory.createEmptyBorder());

        JPanel content = new JPanel(new BorderLayout());
        content.add(top, BorderLayout.NORTH);
        content.add(chartPanel, BorderLayout.CENTER);
        setContentPane(content);
    }

    /** Ano mostrado no gráfico. */
    public int getYear() {
        return (Integer) yearSpinner.getValue();
    }

    /** Carrega o arrecadado do ano e redesenha o gráfico. */
    public void load(int year) {
        if (!yearSpinner.getValue().equals(year)) {
            yearSpinner.setValue(year); // dispara o listener, que chama load de novo
            return;
        }
        double[] months;
        try {
            months = EquipmentService.revenueByMonth(year);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Erro ao consultar o banco:\n" + e.getMessage(),
                    "Erro", JOptionPane.ERROR_MESSAGE);
            return;
        }

        double total = 0;
        int best = -1;
        dataset.clear();
        for (int i = 0; i < 12; i++) {
            if (months[i] > 0) {
                dataset.setValue(MONTHS[i], months[i]);
                total += months[i];
                if (best < 0 || months[i] > months[best]) {
                    best = i;
                }
            }
        }

        setTitle("Arrecadado por mês — " + year);
        chart.setTitle("Arrecadado em cada mês — " + year);
        if (best < 0) {
            subtitle.setText(" ");
        } else {
            subtitle.setText("Total arrecadado: " + MONEY.format(total)
                    + "     Maior fatia: " + MONTHS[best] + " (" + PERCENT.format(months[best] / total) + ")");
        }
    }
}
