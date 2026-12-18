package com.controleos.ui;

import com.controleos.service.EquipmentService;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.CategoryAxis;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.labels.ItemLabelAnchor;
import org.jfree.chart.labels.ItemLabelPosition;
import org.jfree.chart.labels.StandardCategoryItemLabelGenerator;
import org.jfree.chart.labels.StandardCategoryToolTipGenerator;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.chart.title.TextTitle;
import org.jfree.chart.ui.RectangleInsets;
import org.jfree.chart.ui.TextAnchor;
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
import java.awt.Paint;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.util.Locale;

/**
 * Gráfico de barras (JFreeChart) com o faturamento de cada mês do ano:
 * soma dos preços dos aparelhos entregues, pela data de saída.
 * O mês de maior faturamento aparece em destaque.
 */
public class RevenueChartFrame extends JInternalFrame {

    private static final String[] MONTHS = {
        "Jan", "Fev", "Mar", "Abr", "Mai", "Jun", "Jul", "Ago", "Set", "Out", "Nov", "Dez"
    };
    private static final String SERIES = "Faturamento";

    private static final Color BAR = new Color(0x3B, 0x82, 0xC4);
    private static final Color BAR_BEST = new Color(0x1E, 0x9E, 0x6A);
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

    /** Mês (0-11) de maior faturamento, ou -1 se o ano não teve faturamento. */
    private int bestMonth = -1;

    public RevenueChartFrame() {
        super("Faturamento no ano", true, true, true, true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        int year = LocalDate.now().getYear();
        yearSpinner = new JSpinner(new SpinnerNumberModel(year, 2000, 2100, 1));
        yearSpinner.setEditor(new JSpinner.NumberEditor(yearSpinner, "0"));
        yearSpinner.addChangeListener(e -> load((Integer) yearSpinner.getValue()));

        chart = buildChart();
        buildLayout();
        setSize(ScreenUtil.scaled(900), ScreenUtil.scaled(560));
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
        x.setCategoryMargin(0.25);

        NumberAxis y = new NumberAxis();
        y.setNumberFormatOverride(MONEY_AXIS);
        y.setTickLabelFont(tickFont);
        y.setTickLabelPaint(MUTED);
        y.setAxisLineVisible(false);
        y.setTickMarksVisible(false);
        y.setUpperMargin(0.15); // espaço para o valor em cima da barra mais alta

        BarRenderer r = new BarRenderer() {
            @Override
            public Paint getItemPaint(int row, int column) {
                return column == bestMonth ? BAR_BEST : BAR;
            }
        };
        r.setBarPainter(new StandardBarPainter()); // cor sólida, sem gradiente
        r.setShadowVisible(false);
        r.setDrawBarOutline(false);
        r.setMaximumBarWidth(0.07);
        r.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator("{2}", MONEY));
        r.setDefaultItemLabelsVisible(true);
        r.setDefaultItemLabelFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.round(base * 0.85f)));
        r.setDefaultItemLabelPaint(TEXT);
        r.setDefaultPositiveItemLabelPosition(
                new ItemLabelPosition(ItemLabelAnchor.OUTSIDE12, TextAnchor.BOTTOM_CENTER));
        r.setItemLabelAnchorOffset(ScreenUtil.scaled(4));
        r.setDefaultToolTipGenerator(new StandardCategoryToolTipGenerator("{1}: {2}", MONEY));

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
        return year == today.getYear() ? today.getMonthValue() : 12;
    }

        /** Ano mostrado no gráfico. */
    public int getYear() {
        return (Integer) yearSpinner.getValue();
    }

    /** Carrega o faturamento do ano e redesenha o gráfico. */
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
        bestMonth = -1;
        for (int i = 0; i < 12; i++) {
            total += months[i];
            if (months[i] > 0 && (bestMonth < 0 || months[i] > months[bestMonth])) {
                bestMonth = i;
            }
        }

        dataset.clear();
        for (int i = 0; i < 12; i++) {
            dataset.addValue(months[i], SERIES, MONTHS[i]);
        }

        setTitle("Faturamento no ano de " + year);
        chart.setTitle("Faturamento mensal — " + year);
        if (bestMonth < 0) {
            subtitle.setText("Nenhum aparelho entregue em " + year + ".");
        } else {
            subtitle.setText("Total no ano: " + MONEY.format(total)
                    + "     Média por mês: " + MONEY.format(total / monthsElapsed(year))
                    + "     Melhor mês: " + MONTHS[bestMonth] + " (" + MONEY.format(months[bestMonth]) + ")");
        }
    }
}
