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
import org.jfree.chart.plot.ValueMarker;
import org.jfree.chart.renderer.category.LineAndShapeRenderer;
import org.jfree.chart.title.TextTitle;
import org.jfree.chart.ui.Layer;
import org.jfree.chart.ui.RectangleAnchor;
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
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.util.Locale;

/**
 * Gráfico de linhas (JFreeChart) com o arrecadado em cada mês do ano,
 * destacando o máximo: o ponto do melhor mês fica maior, em verde, com o
 * valor escrito, e uma linha tracejada horizontal marca o máximo do ano.
 * No ano corrente a linha vai só até o mês atual.
 */
public class RevenueLineFrame extends JInternalFrame {

    private static final String[] MONTHS = {
        "Jan", "Fev", "Mar", "Abr", "Mai", "Jun", "Jul", "Ago", "Set", "Out", "Nov", "Dez"
    };
    private static final String[] MONTH_NAMES = {
        "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
        "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
    };
    private static final String SERIES = "Arrecadado";

    private static final Color LINE = new Color(0x3B, 0x82, 0xC4);
    private static final Color BEST = new Color(0x1E, 0x9E, 0x6A);
    private static final Color GRID = new Color(0xE3, 0xE6, 0xEA);
    private static final Color TEXT = new Color(0x33, 0x3A, 0x44);
    private static final Color MUTED = new Color(0x6B, 0x72, 0x80);

    private static final ItemLabelPosition LABEL_CENTER =
            new ItemLabelPosition(ItemLabelAnchor.OUTSIDE12, TextAnchor.BOTTOM_CENTER);
    private static final ItemLabelPosition LABEL_RIGHT =
            new ItemLabelPosition(ItemLabelAnchor.OUTSIDE12, TextAnchor.BOTTOM_RIGHT);

    /** Valores com ponto decimal, como no resto do app (Formats.price). */
    private static final DecimalFormat MONEY =
            new DecimalFormat("R$ 0.00", DecimalFormatSymbols.getInstance(Locale.US));
    private static final DecimalFormat MONEY_AXIS =
            new DecimalFormat("R$ 0", DecimalFormatSymbols.getInstance(Locale.US));

    private final DefaultCategoryDataset dataset = new DefaultCategoryDataset();
    private final ValueMarker maxMarker = new ValueMarker(0);
    private final CategoryPlot plot;
    private final JFreeChart chart;
    private final TextTitle subtitle = new TextTitle(" ");
    private final JSpinner yearSpinner;

    /** Mês (0-11) de maior arrecadação, ou -1 se o ano não teve entregas. */
    private int bestMonth = -1;

    public RevenueLineFrame() {
        super("Máximo arrecadado no ano", true, true, true, true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        int year = LocalDate.now().getYear();
        yearSpinner = new JSpinner(new SpinnerNumberModel(year, 2000, 2100, 1));
        yearSpinner.setEditor(new JSpinner.NumberEditor(yearSpinner, "0"));
        yearSpinner.addChangeListener(e -> load((Integer) yearSpinner.getValue()));

        plot = buildPlot();
        chart = buildChart();
        buildLayout();
        setSize(ScreenUtil.scaled(900), ScreenUtil.scaled(560));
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
        x.setLowerMargin(0.02);
        x.setUpperMargin(0.02);

        NumberAxis y = new NumberAxis();
        y.setNumberFormatOverride(MONEY_AXIS);
        y.setTickLabelFont(tickFont);
        y.setTickLabelPaint(MUTED);
        y.setAxisLineVisible(false);
        y.setTickMarksVisible(false);
        y.setAutoRangeIncludesZero(true);
        y.setUpperMargin(0.18); // espaço para o rótulo do máximo

        double s = ScreenUtil.scaled(8);
        double big = ScreenUtil.scaled(14);
        Shape dot = new Ellipse2D.Double(-s / 2, -s / 2, s, s);
        Shape bigDot = new Ellipse2D.Double(-big / 2, -big / 2, big, big);

        // ponto do melhor mês: maior, verde e com o valor escrito em cima
        LineAndShapeRenderer r = new LineAndShapeRenderer(true, true) {
            @Override
            public Shape getItemShape(int row, int column) {
                return column == bestMonth ? bigDot : dot;
            }

            @Override
            public Paint getItemFillPaint(int row, int column) {
                return column == bestMonth ? BEST : LINE;
            }

            @Override
            public ItemLabelPosition getPositiveItemLabelPosition(int row, int column) {
                // perto da borda direita o rótulo cresce para a esquerda, para não cortar
                return column >= 10 ? LABEL_RIGHT : LABEL_CENTER;
            }

            @Override
            public boolean isItemLabelVisible(int row, int column) {
                return column == bestMonth;
            }
        };
        r.setSeriesPaint(0, LINE);  // a linha fica toda azul
        r.setUseFillPaint(true);    // o ponto usa getItemFillPaint (verde no máximo)
        r.setDrawOutlines(false);
        r.setSeriesStroke(0, new BasicStroke(ScreenUtil.scaled(3),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        r.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator("Máximo: {2}", MONEY));
        r.setDefaultItemLabelFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.round(base * 0.95f)));
        r.setDefaultItemLabelPaint(BEST);
        r.setItemLabelAnchorOffset(ScreenUtil.scaled(6));
        r.setDefaultToolTipGenerator(new StandardCategoryToolTipGenerator("{1}: {2}", MONEY));

        // linha tracejada no valor máximo do ano
        maxMarker.setPaint(BEST);
        maxMarker.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                10f, new float[] {6f, 5f}, 0f));
        maxMarker.setLabelFont(new Font(Font.SANS_SERIF, Font.PLAIN, Math.round(base * 0.85f)));
        maxMarker.setLabelPaint(BEST);
        maxMarker.setLabelBackgroundColor(new Color(255, 255, 255, 0));
        maxMarker.setLabelAnchor(RectangleAnchor.TOP_LEFT);
        maxMarker.setLabelTextAnchor(TextAnchor.BOTTOM_LEFT);
        maxMarker.setLabelOffset(new RectangleInsets(2, 4, 2, 4));

        CategoryPlot p = new CategoryPlot(dataset, x, y, r);
        p.setOrientation(PlotOrientation.VERTICAL);
        p.setBackgroundPaint(Color.WHITE);
        p.setOutlineVisible(false);
        p.setDomainGridlinesVisible(false);
        p.setRangeGridlinePaint(GRID);
        p.setRangeGridlineStroke(new BasicStroke(1f));
        p.setAxisOffset(RectangleInsets.ZERO_INSETS);
        p.setNoDataMessage("Nenhum aparelho entregue neste ano.");
        p.setNoDataMessagePaint(MUTED);
        return p;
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

        int elapsed = monthsElapsed(year);
        double total = 0;
        bestMonth = -1;
        for (int i = 0; i < 12; i++) {
            total += months[i];
            if (months[i] > 0 && (bestMonth < 0 || months[i] > months[bestMonth])) {
                bestMonth = i;
            }
        }

        // meses ainda por vir ficam sem valor, para a linha não despencar a zero
        dataset.clear();
        if (bestMonth >= 0) {
            for (int i = 0; i < 12; i++) {
                dataset.addValue(i < elapsed || months[i] > 0 ? months[i] : null, SERIES, MONTHS[i]);
            }
        }

        plot.removeRangeMarker(maxMarker, Layer.BACKGROUND);
        plot.getRangeAxis().setVisible(bestMonth >= 0); // sem dados, só a mensagem
        plot.setRangeGridlinesVisible(bestMonth >= 0);
        setTitle("Máximo arrecadado no ano de " + year);
        chart.setTitle("Arrecadado por mês e máximo do ano — " + year);
        if (bestMonth < 0) {
            subtitle.setText(" ");
        } else {
            maxMarker.setValue(months[bestMonth]);
            maxMarker.setLabel("Máximo do ano: " + MONEY.format(months[bestMonth]));
            plot.addRangeMarker(maxMarker, Layer.BACKGROUND);
            subtitle.setText("Máximo arrecadado: " + MONEY.format(months[bestMonth])
                    + " em " + MONTH_NAMES[bestMonth]
                    + "     Total no ano: " + MONEY.format(total)
                    + "     Média por mês: " + MONEY.format(total / Math.max(1, elapsed)));
        }
    }
}
