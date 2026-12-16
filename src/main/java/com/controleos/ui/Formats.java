package com.controleos.ui;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class Formats {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Formats() {}

    /** Milissegundos desde epoch -> dd/MM/yyyy (fuso local). Null -> "". */
    public static String date(Long millis) {
        if (millis == null) {
            return "";
        }
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(DATE);
    }

    /** Moeda com ponto decimal (0.00), como no app Python. */
    public static String price(double value) {
        return String.format(Locale.US, "%.2f", value);
    }

    /** Converte o texto do campo preço; aceita ponto como separador. Null se inválido. */
    public static Double parsePrice(String text) {
        try {
            double v = Double.parseDouble(text.trim());
            return Double.isFinite(v) ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static String nz(String s) {
        return s == null ? "" : s;
    }
}
