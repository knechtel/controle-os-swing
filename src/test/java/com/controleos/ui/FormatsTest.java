package com.controleos.ui;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

class FormatsTest {

    private static long millis(LocalDate d) {
        return d.atStartOfDay(ZoneId.systemDefault()).plusHours(15).toInstant().toEpochMilli();
    }

    @Test
    void dateDeMillisFormataNoFusoLocal() {
        assertEquals("05/03/2026", Formats.date(millis(LocalDate.of(2026, 3, 5))));
    }

    @Test
    void dateDeMillisNuloViraVazio() {
        assertEquals("", Formats.date((Long) null));
    }

    @Test
    void dateDeLocalDate() {
        assertEquals("31/12/2025", Formats.date(LocalDate.of(2025, 12, 31)));
        assertEquals("", Formats.date((LocalDate) null));
    }

    @Test
    void localDate() {
        LocalDate d = LocalDate.of(2026, 7, 14);
        assertEquals(d, Formats.localDate(millis(d)));
        assertNull(Formats.localDate(null));
    }

    @Test
    void parseDateValida() {
        assertEquals(LocalDate.of(2026, 2, 28), Formats.parseDate("28/02/2026"));
        assertEquals(LocalDate.of(2024, 2, 29), Formats.parseDate("  29/02/2024 "));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "31/02/2026", "29/02/2025", "2026-01-01", "1/1/2026", "abc", "32/01/2026"})
    void parseDateInvalidaRetornaNull(String texto) {
        assertNull(Formats.parseDate(texto));
    }

    @Test
    void parseDateEDateSaoInversas() {
        LocalDate d = LocalDate.of(2026, 11, 9);
        assertEquals(d, Formats.parseDate(Formats.date(d)));
    }

    @Test
    void priceUsaPontoEDuasCasas() {
        assertEquals("0.00", Formats.price(0));
        assertEquals("150.50", Formats.price(150.5));
        assertEquals("1234.57", Formats.price(1234.567));
        assertEquals("-10.00", Formats.price(-10));
    }

    @Test
    void parsePriceValido() {
        assertEquals(150.5, Formats.parsePrice("150.5"));
        assertEquals(10.0, Formats.parsePrice(" 10 "));
        assertEquals(0.0, Formats.parsePrice("0"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "10,50", "NaN", "Infinity", "-Infinity", "1.2.3"})
    void parsePriceInvalidoRetornaNull(String texto) {
        assertNull(Formats.parsePrice(texto));
    }

    @Test
    void nz() {
        assertEquals("", Formats.nz(null));
        assertEquals("x", Formats.nz("x"));
    }
}
