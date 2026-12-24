package com.controleos.ui;

import javax.swing.JTextField;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

/**
 * Máscara de CPF (000.000.000-00) para um {@link JTextField} comum: só aceita
 * dígitos, no máximo 11, e põe os pontos e o traço sozinha enquanto se digita
 * ou cola. Diferente de um {@code MaskFormatter}, o campo pode ficar vazio
 * (o CPF é opcional) e não mostra espaços reservados.
 */
public final class CpfMask extends DocumentFilter {

    private final JTextField field;

    private CpfMask(JTextField field) {
        this.field = field;
    }

    /** Liga a máscara no campo. */
    public static void install(JTextField field) {
        ((AbstractDocument) field.getDocument()).setDocumentFilter(new CpfMask(field));
    }

    @Override
    public void insertString(FilterBypass fb, int offset, String text, AttributeSet attr)
            throws BadLocationException {
        replace(fb, offset, 0, text, attr);
    }

    @Override
    public void remove(FilterBypass fb, int offset, int length) throws BadLocationException {
        String current = fb.getDocument().getText(0, fb.getDocument().getLength());
        // apagar só um ponto ou o traço (Backspace/Delete) apaga o dígito do lado,
        // senão a máscara poria o separador de volta e o cursor ficaria parado
        if (length == 1 && !Character.isDigit(current.charAt(offset))) {
            boolean backspace = field.getCaretPosition() == offset + 1;
            if (backspace && offset > 0) {
                offset--;
            } else if (!backspace && offset + 1 < current.length()) {
                offset++;
            }
        }
        replace(fb, offset, length, "", null);
    }

    @Override
    public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
            throws BadLocationException {
        String current = fb.getDocument().getText(0, fb.getDocument().getLength());
        String typed = text == null ? "" : text.replaceAll("\\D", "");
        String before = digits(current.substring(0, offset));
        String after = digits(current.substring(offset + length));
        // não deixa passar de 11 dígitos: o que sobra do que foi digitado é descartado
        int room = Math.max(0, 11 - before.length() - after.length());
        if (typed.length() > room) {
            typed = typed.substring(0, room);
        }
        String formatted = Formats.formatCpf(before + typed + after);
        fb.replace(0, current.length(), formatted, attrs);
        // cursor logo depois do último dígito inserido
        field.setCaretPosition(positionAfterDigits(formatted, before.length() + typed.length()));
    }

    private static String digits(String s) {
        return s.replaceAll("\\D", "");
    }

    /** Posição no texto formatado logo depois do {@code n}-ésimo dígito. */
    private static int positionAfterDigits(String formatted, int n) {
        if (n == 0) {
            return 0;
        }
        int seen = 0;
        for (int i = 0; i < formatted.length(); i++) {
            if (Character.isDigit(formatted.charAt(i)) && ++seen == n) {
                return i + 1;
            }
        }
        return formatted.length();
    }
}
