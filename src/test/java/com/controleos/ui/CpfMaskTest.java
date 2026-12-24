package com.controleos.ui;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JTextField;
import javax.swing.text.BadLocationException;

import static org.junit.jupiter.api.Assertions.*;

/** A máscara funciona só sobre o documento do campo: não precisa de tela. */
class CpfMaskTest {

    private JTextField field;

    @BeforeEach
    void criarCampo() {
        field = new JTextField();
        CpfMask.install(field);
    }

    /** Digita como o teclado: insere na posição do cursor. */
    private void digitar(String text) throws BadLocationException {
        for (char ch : text.toCharArray()) {
            field.getDocument().insertString(field.getCaretPosition(), String.valueOf(ch), null);
        }
    }

    /** Backspace: apaga o caractere antes do cursor. */
    private void backspace() throws BadLocationException {
        int pos = field.getCaretPosition();
        field.getDocument().remove(pos - 1, 1);
    }

    @Test
    void digitandoPoeOsPontosEOTraco() throws BadLocationException {
        digitar("529");
        assertEquals("529", field.getText());
        digitar("9");
        assertEquals("529.9", field.getText());
        digitar("8224725");
        assertEquals("529.982.247-25", field.getText());
        assertEquals(14, field.getCaretPosition());
    }

    @Test
    void ignoraLetrasEPassarDe11Digitos() throws BadLocationException {
        digitar("5a2b9.982 247-2599");
        assertEquals("529.982.247-25", field.getText());
    }

    @Test
    void setTextEColarFormatam() {
        field.setText("52998224725");
        assertEquals("529.982.247-25", field.getText());
        field.setText("529.982.247-25");
        assertEquals("529.982.247-25", field.getText());
        field.setText("");
        assertEquals("", field.getText());
    }

    @Test
    void backspaceLogoDepoisDoPontoApagaODigitoAnterior() throws BadLocationException {
        digitar("5299");
        backspace(); // apaga o 9 -> "529"
        assertEquals("529", field.getText());
        digitar("9");
        field.setCaretPosition(4); // logo depois do ponto: "529.|9"
        backspace();
        // "529.9" sem o 9 seria "529." e a máscara recolocaria o ponto: some o 9 antes dele
        assertEquals("529", field.getText());
        assertEquals(2, field.getCaretPosition());
    }

    @Test
    void inserirNoMeioMantemOCursorDepoisDoDigito() throws BadLocationException {
        field.setText("5299822472");
        field.setCaretPosition(1); // "5|29.982.247-2"
        digitar("0");
        assertEquals("502.998.224-72", field.getText());
        assertEquals(2, field.getCaretPosition());
    }
}
