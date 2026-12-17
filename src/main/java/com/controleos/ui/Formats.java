package com.controleos.ui;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;

public final class Formats {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    /** Leitura estrita: rejeita datas como 31/02/2026. */
    private static final DateTimeFormatter DATE_STRICT =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private Formats() {}

    /** Milissegundos desde epoch -> dd/MM/yyyy (fuso local). Null -> "". */
    public static String date(Long millis) {
        if (millis == null) {
            return "";
        }
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(DATE);
    }

    /** Milissegundos desde epoch -> dia local. Null -> null. */
    public static LocalDate localDate(Long millis) {
        return millis == null ? null : Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate();
    }

    /** dd/MM/aaaa -> LocalDate; null se vazio ou inválido. */
    public static LocalDate parseDate(String text) {
        try {
            return LocalDate.parse(text.trim(), DATE_STRICT);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public static String date(LocalDate d) {
        return d == null ? "" : d.format(DATE);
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
