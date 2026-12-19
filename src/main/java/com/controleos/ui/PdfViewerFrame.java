package com.controleos.ui;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.printing.PDFPageable;
import org.apache.pdfbox.rendering.PDFRenderer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;
import javax.swing.SwingWorker;
import javax.swing.event.InternalFrameAdapter;
import javax.swing.event.InternalFrameEvent;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

/**
 * Mostra um PDF dentro do desktop da aplicação, uma página embaixo da outra,
 * com botões para imprimir, salvar o arquivo e mudar o zoom.
 */
public class PdfViewerFrame extends JInternalFrame {

    private static final double[] ZOOMS = {0.5, 0.75, 1.0, 1.25, 1.5, 2.0, 3.0};
    private static final int DEFAULT_ZOOM = 2; // 100%
    private static final Color BACKGROUND = new Color(0x52, 0x56, 0x59);

    private final byte[] pdf;
    private final String fileName;
    private final PDDocument document;
    private final PDFRenderer renderer;

    private final JPanel pages = new JPanel();
    private final JLabel zoomLabel = new JLabel();
    private final JButton zoomOut = new JButton("−");
    private final JButton zoomIn = new JButton("+");
    private int zoom = DEFAULT_ZOOM;

    /**
     * @param title    título da janela
     * @param pdf      bytes do PDF
     * @param fileName nome sugerido ao salvar (ex.: OS_12.pdf)
     */
    public PdfViewerFrame(String title, byte[] pdf, String fileName) throws IOException {
        super(title, true, true, true, true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        this.pdf = pdf;
        this.fileName = fileName;
        this.document = Loader.loadPDF(pdf);
        this.renderer = new PDFRenderer(document);

        addInternalFrameListener(new InternalFrameAdapter() {
            @Override
            public void internalFrameClosed(InternalFrameEvent e) {
                try {
                    document.close();
                } catch (IOException ignored) {
                    // só libera memória; nada a fazer se falhar
                }
            }
        });

        buildLayout();
        render();
        setSize(ScreenUtil.scaled(760), ScreenUtil.scaled(700));
    }

    private void buildLayout() {
        JButton print = new JButton("Imprimir...");
        print.addActionListener(e -> print());
        JButton save = new JButton("Salvar PDF...");
        save.addActionListener(e -> save());
        zoomOut.setToolTipText("Diminuir zoom (Ctrl -)");
        zoomOut.addActionListener(e -> setZoom(zoom - 1));
        zoomIn.setToolTipText("Aumentar zoom (Ctrl +)");
        zoomIn.addActionListener(e -> setZoom(zoom + 1));

        JToolBar bar = new JToolBar();
        bar.setFloatable(false);
        bar.add(print);
        bar.addSeparator();
        bar.add(save);
        bar.add(Box.createHorizontalGlue());
        bar.add(zoomOut);
        bar.add(Box.createHorizontalStrut(ScreenUtil.scaled(6)));
        bar.add(zoomLabel);
        bar.add(Box.createHorizontalStrut(ScreenUtil.scaled(6)));
        bar.add(zoomIn);

        pages.setLayout(new BoxLayout(pages, BoxLayout.Y_AXIS));
        pages.setBackground(BACKGROUND);
        int gap = ScreenUtil.scaled(12);
        pages.setBorder(BorderFactory.createEmptyBorder(gap, gap, gap, gap));

        JScrollPane scroll = new JScrollPane(pages);
        scroll.getVerticalScrollBar().setUnitIncrement(ScreenUtil.scaled(24));
        scroll.getHorizontalScrollBar().setUnitIncrement(ScreenUtil.scaled(24));
        scroll.getViewport().setBackground(BACKGROUND);

        JPanel content = new JPanel(new BorderLayout());
        content.add(bar, BorderLayout.NORTH);
        content.add(scroll, BorderLayout.CENTER);
        setContentPane(content);

        // atalhos com o visualizador em foco (ganham do menu): Ctrl+P imprime, Ctrl+S salva, Ctrl +/- zoom
        JComponent root = getRootPane();
        bind(root, KeyStroke.getKeyStroke(KeyEvent.VK_P, InputEvent.CTRL_DOWN_MASK), "print", this::print);
        bind(root, KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK), "save", this::save);
        bind(root, KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS, InputEvent.CTRL_DOWN_MASK), "in", () -> setZoom(zoom + 1));
        bind(root, KeyStroke.getKeyStroke(KeyEvent.VK_ADD, InputEvent.CTRL_DOWN_MASK), "in2", () -> setZoom(zoom + 1));
        bind(root, KeyStroke.getKeyStroke(KeyEvent.VK_MINUS, InputEvent.CTRL_DOWN_MASK), "out", () -> setZoom(zoom - 1));
        bind(root, KeyStroke.getKeyStroke(KeyEvent.VK_SUBTRACT, InputEvent.CTRL_DOWN_MASK), "out2", () -> setZoom(zoom - 1));
    }

    private static void bind(JComponent c, KeyStroke key, String name, Runnable action) {
        c.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(key, name);
        c.getActionMap().put(name, new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                action.run();
            }
        });
    }

    private void setZoom(int index) {
        int z = Math.max(0, Math.min(ZOOMS.length - 1, index));
        if (z != zoom) {
            zoom = z;
            render();
        }
    }

    /** Desenha as páginas no zoom atual (100% = tamanho real do papel na tela). */
    private void render() {
        zoomLabel.setText(Math.round(ZOOMS[zoom] * 100) + "%");
        zoomOut.setEnabled(zoom > 0);
        zoomIn.setEnabled(zoom < ZOOMS.length - 1);

        // 1 ponto do PDF = 1/72 polegada; a tela tem ~96 dpi, mais a escala do app
        float scale = (float) (ZOOMS[zoom] * 96 / 72 * ScreenUtil.screenFactor());
        pages.removeAll();
        int gap = ScreenUtil.scaled(12);
        try {
            for (int i = 0; i < document.getNumberOfPages(); i++) {
                BufferedImage img = renderer.renderImage(i, scale);
                JLabel page = new JLabel(new ImageIcon(img));
                page.setAlignmentX(Component.CENTER_ALIGNMENT);
                page.setBorder(BorderFactory.createLineBorder(Color.BLACK));
                if (i > 0) {
                    pages.add(Box.createVerticalStrut(gap));
                }
                pages.add(page);
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Erro ao mostrar o PDF:\n" + e.getMessage(),
                    "Erro", JOptionPane.ERROR_MESSAGE);
        }
        pages.revalidate();
        pages.repaint();
    }

    /** Abre o diálogo da impressora e imprime em segundo plano. */
    private void print() {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName(getTitle());
        job.setPageable(new PDFPageable(document));
        if (!job.printDialog()) {
            return; // cancelado
        }
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws PrinterException {
                job.print();
                return null;
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    get();
                } catch (Exception e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    JOptionPane.showMessageDialog(PdfViewerFrame.this,
                            "Erro ao imprimir:\n" + cause.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    /** Salva o PDF num arquivo escolhido pelo usuário. */
    private void save() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Salvar PDF");
        chooser.setFileFilter(new FileNameExtensionFilter("Arquivo PDF", "pdf"));
        chooser.setSelectedFile(new File(fileName));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".pdf")) {
            file = new File(file.getParentFile(), file.getName() + ".pdf");
        }
        if (file.exists() && JOptionPane.showConfirmDialog(this,
                "O arquivo " + file.getName() + " já existe. Substituir?", "Salvar PDF",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            Files.write(file.toPath(), pdf);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Erro ao salvar o PDF:\n" + e.getMessage(),
                    "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }
}
