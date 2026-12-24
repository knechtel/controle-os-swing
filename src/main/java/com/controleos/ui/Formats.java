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

    /**
     * Formata os dígitos do texto como CPF, à medida que são digitados:
     * "123" -> "123", "1234" -> "123.4", "12345678901" -> "123.456.789-01".
     * Tudo que não é dígito é ignorado e só os 11 primeiros dígitos contam.
     */
    public static String formatCpf(String text) {
        String d = text == null ? "" : text.replaceAll("\\D", "");
        if (d.length() > 11) {
            d = d.substring(0, 11);
        }
        StringBuilder sb = new StringBuilder(14);
        for (int i = 0; i < d.length(); i++) {
            if (i == 3 || i == 6) {
                sb.append('.');
            } else if (i == 9) {
                sb.append('-');
            }
            sb.append(d.charAt(i));
        }
        return sb.toString();
    }

    /**
     * Confere o CPF (com ou sem pontuação): 11 dígitos, não todos iguais,
     * e os dois dígitos verificadores batendo com o cálculo do módulo 11.
     */
    public static boolean isValidCpf(String text) {
        if (text == null || !text.trim().matches("\\d{3}\\.?\\d{3}\\.?\\d{3}-?\\d{2}")) {
            return false;
        }
        String d = text.replaceAll("\\D", "");
        if (d.chars().distinct().count() == 1) {
            return false; // 000.000.000-00, 111.111.111-11... passam no cálculo mas não existem
        }
        return cpfCheckDigit(d, 9) == d.charAt(9) - '0'
                && cpfCheckDigit(d, 10) == d.charAt(10) - '0';
    }

    /** Dígito verificador calculado sobre os {@code n} primeiros dígitos (pesos n+1 até 2). */
    private static int cpfCheckDigit(String d, int n) {
        int sum = 0;
        for (int i = 0; i < n; i++) {
            sum += (d.charAt(i) - '0') * (n + 1 - i);
        }
        int rest = sum % 11;
        return rest < 2 ? 0 : 11 - rest;
    }

    public static String nz(String s) {
        return s == null ? "" : s;
    }
}
