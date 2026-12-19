package com.controleos.service;

import com.controleos.model.Client;
import com.controleos.model.Equipment;
import com.controleos.ui.Formats;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Gera a OS em PDF (A4) a partir do banco local. */
public final class PrintService {

    private PrintService() {}

    private static String yesNo(boolean v) {
        return v ? "Sim" : "Não";
    }

    /**
     * Monta o PDF da OS do cliente, com os dados dele e de cada equipamento.
     *
     * @return os bytes do PDF, ou null se o cliente não existir
     */
    public static byte[] osPdf(long clientId) throws SQLException, IOException {
        Client client = ClientService.findById(clientId);
        if (client == null) {
            return null;
        }

        try (PDDocument doc = new PDDocument()) {
            PDDocumentInformation info = doc.getDocumentInformation();
            info.setTitle("OS " + client.getId());
            info.setCreator("TechOS - Controle de OS");

            Layout pdf = new Layout(doc);
            pdf.title("Ordem de Serviço Nº " + client.getId());
            pdf.note("Emitida em " + Formats.date(LocalDate.now()));

            pdf.row(th("Cliente"), td(client.getName()), th("CPF"), td(client.getCpf()));
            pdf.row(th("Telefone"), td(client.getTelefone()), th("Email"), td(client.getEmail()));
            pdf.row(th("Endereço"), td(client.getEndereco(), 3));

            for (Equipment eq : client.getEquipments()) {
                pdf.heading("Equipamento #" + eq.getId());
                pdf.row(th("Descrição"), td(eq.getDescription()), th("Marca"), td(eq.getBrand()));
                pdf.row(th("Modelo"), td(eq.getModel()), th("Série"), td(eq.getSerial()));
                pdf.row(th("Defeito"), td(eq.getDefectForRepair(), 3));
                pdf.row(th("Preço"), td("R$ " + Formats.price(eq.getPrice())),
                        th("Autorizado"), td(yesNo(eq.isAutorizado())));
                pdf.row(th("Entrada"), td(Formats.date(eq.getEntryDate())),
                        th("Saída"), td(Formats.date(eq.getDepartureDate())));
                pdf.row(th("Garantia"), td(yesNo(eq.isGarantia())),
                        th("Entrada garantia"), td(Formats.date(eq.getEntryEquipmentWarranty())));
                pdf.row(th("Observações"), td(eq.getObs(), 3));
            }
            pdf.finish();

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out);
            return out.toByteArray();
        }
    }

    // ------------------------------------------------------------------ layout

    private record Cell(String text, boolean header, int span) {}

    private static Cell th(String text) {
        return new Cell(text, true, 1);
    }

    private static Cell td(String text) {
        return td(text, 1);
    }

    private static Cell td(String text, int span) {
        return new Cell(text == null ? "" : text, false, span);
    }

    /**
     * Escreve o documento de cima para baixo, como o HTML de antes:
     * títulos e tabelas de 4 colunas (rótulo, valor, rótulo, valor) com bordas,
     * quebrando o texto das células e abrindo página nova quando acaba o espaço.
     */
    private static final class Layout {
        private static final PDRectangle SIZE = PDRectangle.A4;
        private static final float MARGIN = 40;
        private static final float WIDTH = SIZE.getWidth() - 2 * MARGIN;
        /** Largura das 4 colunas: rótulos mais estreitos que os valores. */
        private static final float[] COLS = {WIDTH * 0.16f, WIDTH * 0.34f, WIDTH * 0.16f, WIDTH * 0.34f};
        private static final float PAD = 5;
        private static final float FONT_SIZE = 10;
        private static final float LEADING = 12.5f;

        private static final Color HEADER_BG = new Color(0xEE, 0xEE, 0xEE);
        private static final Color BORDER = new Color(0x99, 0x99, 0x99);
        private static final Color MUTED = new Color(0x66, 0x66, 0x66);

        private final PDDocument doc;
        private final PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        private final PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        private PDPageContentStream cs;
        private float y;

        Layout(PDDocument doc) throws IOException {
            this.doc = doc;
            newPage();
        }

        private void newPage() throws IOException {
            if (cs != null) {
                cs.close();
            }
            PDPage page = new PDPage(SIZE);
            doc.addPage(page);
            cs = new PDPageContentStream(doc, page);
            y = SIZE.getHeight() - MARGIN;
        }

        /** Abre página nova se não couber {@code height} pontos na atual. */
        private void ensure(float height) throws IOException {
            if (y - height < MARGIN) {
                newPage();
            }
        }

        void title(String text) throws IOException {
            text(text, bold, 18, Color.BLACK, 24);
        }

        void heading(String text) throws IOException {
            y -= 10;
            ensure(16 + 40); // não deixa o título sozinho no fim da página
            text(text, bold, 13, Color.BLACK, 18);
        }

        void note(String text) throws IOException {
            text(text, regular, 9, MUTED, 16);
        }

        private void text(String text, PDType1Font font, float size, Color color, float lineHeight)
                throws IOException {
            ensure(lineHeight);
            cs.beginText();
            cs.setFont(font, size);
            cs.setNonStrokingColor(color);
            cs.newLineAtOffset(MARGIN, y - size);
            cs.showText(safe(font, text));
            cs.endText();
            y -= lineHeight;
        }

        void row(Cell... cells) throws IOException {
            // largura de cada célula (somando as colunas que ela ocupa) e suas linhas de texto
            List<Float> widths = new ArrayList<>();
            List<List<String>> lines = new ArrayList<>();
            int col = 0;
            int maxLines = 1;
            for (Cell c : cells) {
                float w = 0;
                for (int i = 0; i < c.span(); i++) {
                    w += COLS[col++];
                }
                widths.add(w);
                List<String> l = wrap(c.header() ? bold : regular, c.text(), w - 2 * PAD);
                lines.add(l);
                maxLines = Math.max(maxLines, l.size());
            }

            // uma célula maior que a página inteira é cortada (não acontece com dados normais)
            int fit = (int) ((SIZE.getHeight() - 2 * MARGIN - 2 * PAD) / LEADING);
            maxLines = Math.min(maxLines, fit);
            float height = maxLines * LEADING + 2 * PAD;
            ensure(height);

            float x = MARGIN;
            for (int i = 0; i < cells.length; i++) {
                Cell c = cells[i];
                float w = widths.get(i);
                if (c.header()) {
                    cs.setNonStrokingColor(HEADER_BG);
                    cs.addRect(x, y - height, w, height);
                    cs.fill();
                }
                cs.setStrokingColor(BORDER);
                cs.setLineWidth(0.6f);
                cs.addRect(x, y - height, w, height);
                cs.stroke();

                PDType1Font font = c.header() ? bold : regular;
                List<String> l = lines.get(i);
                cs.setNonStrokingColor(Color.BLACK);
                for (int n = 0; n < Math.min(l.size(), maxLines); n++) {
                    cs.beginText();
                    cs.setFont(font, FONT_SIZE);
                    // a linha de base fica um pouco abaixo do topo da linha
                    cs.newLineAtOffset(x + PAD, y - PAD - (n + 1) * LEADING + 3);
                    cs.showText(l.get(n));
                    cs.endText();
                }
                x += w;
            }
            y -= height;
        }

        /** Quebra o texto em linhas que cabem em {@code width}, respeitando as quebras do usuário. */
        private List<String> wrap(PDType1Font font, String text, float width) throws IOException {
            List<String> out = new ArrayList<>();
            for (String paragraph : safe(font, text).split("\n", -1)) {
                StringBuilder line = new StringBuilder();
                for (String word : paragraph.split(" ")) {
                    String candidate = line.isEmpty() ? word : line + " " + word;
                    if (width(font, candidate) <= width) {
                        line.setLength(0);
                        line.append(candidate);
                        continue;
                    }
                    if (!line.isEmpty()) {
                        out.add(line.toString());
                        line.setLength(0);
                    }
                    // palavra maior que a célula: quebra no meio
                    while (width(font, word) > width && word.length() > 1) {
                        int cut = word.length() - 1;
                        while (cut > 1 && width(font, word.substring(0, cut)) > width) {
                            cut--;
                        }
                        out.add(word.substring(0, cut));
                        word = word.substring(cut);
                    }
                    line.append(word);
                }
                out.add(line.toString());
            }
            return out;
        }

        private static float width(PDType1Font font, String s) throws IOException {
            return font.getStringWidth(s) / 1000 * FONT_SIZE;
        }

        /**
         * As fontes padrão do PDF só têm os caracteres do WinAnsi (que inclui os acentos
         * do português); o que não existir nelas, como emojis, vira "?".
         */
        private static String safe(PDType1Font font, String text) {
            String s = text.replace("\r\n", "\n").replace('\r', '\n').replace('\t', ' ');
            StringBuilder sb = new StringBuilder(s.length());
            s.codePoints().forEach(cp -> {
                String ch = new String(Character.toChars(cp));
                if (cp == '\n') {
                    sb.append(ch);
                    return;
                }
                try {
                    font.encode(ch);
                    sb.append(ch);
                } catch (IOException | IllegalArgumentException e) {
                    sb.append('?');
                }
            });
            return sb.toString();
        }

        void finish() throws IOException {
            cs.close();
        }
    }
}
