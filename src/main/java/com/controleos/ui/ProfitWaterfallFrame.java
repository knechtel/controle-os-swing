package com.controleos.ui;

import com.controleos.service.EquipmentService;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.CategoryAxis;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.labels.ItemLabelAnchor;
import org.jfree.chart.labels.ItemLabelPosition;
import org.jfree.chart.labels.StandardCategoryItemLabelGenerator;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.chart.renderer.category.WaterfallBarRenderer;
import org.jfree.chart.title.TextTitle;
import org.jfree.chart.ui.RectangleInsets;
import org.jfree.chart.ui.TextAnchor;
import org.jfree.data.category.CategoryDataset;
import org.jfree.data.category.DefaultCategoryDataset;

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
 * Gráfico em cascata (waterfall, JFreeChart) com o lucro de cada mês do ano:
 * cada barra começa onde a anterior terminou, e a última barra é o total do ano.
 *
 * <p>O banco não guarda custos, então o lucro do mês é a soma dos preços dos
 * aparelhos entregues no mês (pela data de saída), o mesmo valor do faturamento.
 */
public class ProfitWaterfallFrame extends JInternalFrame {

    private static final String[] MONTHS = {
        "Jan", "Fev", "Mar", "Abr", "Mai", "Jun", "Jul", "Ago", "Set", "Out", "Nov", "Dez"
    };
    private static final String SERIES = "Lucro";
    private static final String TOTAL = "Total";

    private static final Color BAR = new Color(0x3B, 0x82, 0xC4);
    private static final Color BAR_NEGATIVE = new Color(0xC8, 0x4B, 0x4B);
    private static final Color BAR_TOTAL = new Color(0x1E, 0x9E, 0x6A);
    private static final Color GRID = new Color(0xE3, 0xE6, 0xEA);
    private static final Color TEXT = new Color(0x33, 0x3A, 0x44);
    private static final Color MUTED = new Color(0x6B, 0x72, 0x80);

    /** Valores com ponto decimal, como no resto do app (Formats.price). */
    private static final DecimalFormat MONEY =
            new DecimalFormat("R$ 0.00", DecimalFormatSymbols.getInstance(Locale.US));
    private static final DecimalFormat MONEY_AXIS =
            new DecimalFormat("R$ 0", DecimalFormatSymbols.getInstance(Locale.US));

    private final DefaultCategoryDataset dataset = new DefaultCategoryDataset();
    private final JFreeChart chart;
    private final TextTitle subtitle = new TextTitle(" ");
    private final JSpinner yearSpinner;

    public ProfitWaterfallFrame() {
        super("Lucro mensal (cascata)", true, true, true, true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        int year = LocalDate.now().getYear();
        yearSpinner = new JSpinner(new SpinnerNumberModel(year, 2000, 2100, 1));
        yearSpinner.setEditor(new JSpinner.NumberEditor(yearSpinner, "0"));
        yearSpinner.addChangeListener(e -> load((Integer) yearSpinner.getValue()));

        chart = buildChart();
        buildLayout();
        setSize(ScreenUtil.scaled(960), ScreenUtil.scaled(580));
        load(year);
    }

    private JFreeChart buildChart() {
        JFreeChart c = new JFreeChart(" ", JFreeChart.DEFAULT_TITLE_FONT, buildPlot(), false);
        float base = new JLabel().getFont().getSize2D();
        c.setBackgroundPaint(Color.WHITE);
        c.getTitle().setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.round(base * 1.5f)));
        c.getTitle().setPaint(TEXT);
        subtitle.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, Math.round(base * 1.1f)));
        subtitle.setPaint(MUTED);
        subtitle.setMargin(ScreenUtil.scaled(4), 0, ScreenUtil.scaled(8), 0);
        c.addSubtitle(subtitle);
        c.setPadding(new RectangleInsets(ScreenUtil.scaled(12), ScreenUtil.scaled(12),
                ScreenUtil.scaled(8), ScreenUtil.scaled(16)));
        return c;
    }

    private CategoryPlot buildPlot() {
        float base = new JLabel().getFont().getSize2D();
        Font tickFont = new Font(Font.SANS_SERIF, Font.PLAIN, Math.round(base * 0.95f));

        CategoryAxis x = new CategoryAxis();
        x.setTickLabelFont(tickFont);
        x.setTickLabelPaint(TEXT);
        x.setAxisLineVisible(false);
        x.setTickMarksVisible(false);
        x.setCategoryMargin(0.2);

        NumberAxis y = new NumberAxis();
        y.setNumberFormatOverride(MONEY_AXIS);
        y.setTickLabelFont(tickFont);
        y.setTickLabelPaint(MUTED);
        y.setAxisLineVisible(false);
        y.setTickMarksVisible(false);
        y.setUpperMargin(0.12); // espaço para o valor em cima da barra do total

        // primeira barra, meses positivos, meses negativos, barra do total
        WaterfallBarRenderer r = new WaterfallBarRenderer(BAR, BAR, BAR_NEGATIVE, BAR_TOTAL);
        r.setBarPainter(new StandardBarPainter()); // cor sólida, sem gradiente
        r.setShadowVisible(false);
        r.setDrawBarOutline(false);
        r.setMaximumBarWidth(0.06);
        r.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator("{2}", MONEY) {
            @Override
            public String generateLabel(CategoryDataset data, int row, int column) {
                Number v = data.getValue(row, column);
                // mês sem entrega não tem barra: não escreve "R$ 0.00" no gráfico
                return v == null || v.doubleValue() == 0 ? null : super.generateLabel(data, row, column);
            }
        });
        r.setDefaultItemLabelsVisible(true);
        r.setDefaultItemLabelFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.round(base * 0.8f)));
        r.setDefaultItemLabelPaint(TEXT);
        r.setDefaultPositiveItemLabelPosition(
                new ItemLabelPosition(ItemLabelAnchor.OUTSIDE12, TextAnchor.BOTTOM_CENTER));
        r.setDefaultNegativeItemLabelPosition(
                new ItemLabelPosition(ItemLabelAnchor.OUTSIDE6, TextAnchor.TOP_CENTER));
        r.setItemLabelAnchorOffset(ScreenUtil.scaled(4));
        r.setDefaultToolTipGenerator(ProfitWaterfallFrame::toolTip);

        CategoryPlot plot = new CategoryPlot(dataset, x, y, r);
        plot.setOrientation(PlotOrientation.VERTICAL);
        plot.setBackgroundPaint(Color.WHITE);
        plot.setOutlineVisible(false);
        plot.setDomainGridlinesVisible(false);
        plot.setRangeGridlinePaint(GRID);
        plot.setRangeGridlineStroke(new BasicStroke(1f));
        plot.setAxisOffset(RectangleInsets.ZERO_INSETS);
        return plot;
    }

    /** Dica ao passar o mouse: lucro do mês e o acumulado até ele. */
    private static String toolTip(CategoryDataset data, int row, int column) {
        Comparable<?> key = data.getColumnKey(column);
        double value = data.getValue(row, column).doubleValue();
        if (TOTAL.equals(key)) {
            return "Total no ano: " + MONEY.format(value);
        }
        double accumulated = 0;
        for (int i = 0; i <= column; i++) {
            accumulated += data.getValue(row, i).doubleValue();
        }
        return key + ": " + MONEY.format(value) + "  (acumulado: " + MONEY.format(accumulated) + ")";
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

    /** Meses do ano já iniciados: 12 para anos passados, o mês atual para o ano corrente. */
    private static int monthsElapsed(int year) {
        LocalDate today = LocalDate.now();
        if (year > today.getYear()) {
            return 0;
        }
        return year == today.getYear() ? today.getMonthValue() : 12;
    }

    /** Ano mostrado no gráfico. */
    public int getYear() {
        return (Integer) yearSpinner.getValue();
    }

    /** Carrega o lucro do ano e redesenha o gráfico. */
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

        // no ano corrente, os meses que ainda não começaram ficam de fora da cascata
        int shown = monthsElapsed(year);
        double total = 0;
        int best = -1;
        for (int i = 0; i < shown; i++) {
            total += months[i];
            if (months[i] > 0 && (best < 0 || months[i] > months[best])) {
                best = i;
            }
        }

        dataset.clear();
        for (int i = 0; i < shown; i++) {
            dataset.addValue(months[i], SERIES, MONTHS[i]);
        }
        // o WaterfallBarRenderer desenha a última coluna como total, a partir do zero
        dataset.addValue(total, SERIES, TOTAL);

        setTitle("Lucro mensal (cascata) — " + year);
        chart.setTitle("Lucro mês a mês — " + year);
        if (best < 0) {
            subtitle.setText("Nenhum aparelho entregue em " + year + ".");
        } else {
            subtitle.setText("Lucro no ano: " + MONEY.format(total)
                    + "     Média por mês: " + MONEY.format(total / shown)
                    + "     Melhor mês: " + MONTHS[best] + " (" + MONEY.format(months[best]) + ")");
        }
    }
}
