package com.controleos.ui;

import com.controleos.model.Client;
import com.controleos.model.Equipment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/** Regras de busca da tela principal (sem abrir a janela). */
class MainFrameSearchTest {

    private static Client cliente(String nome, String cpf, String telefone, String... series) {
        Client c = new Client();
        c.setName(nome);
        c.setCpf(cpf);
        c.setTelefone(telefone);
        for (String s : series) {
            Equipment e = new Equipment();
            e.setSerial(s);
            c.getEquipments().add(e);
        }
        return c;
    }

    private static long millis(LocalDate d, int hora) {
        return d.atTime(hora, 30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    // ------------------------------------------------------------ auxiliares

    @Test
    void normalizeTiraAcentosEMaiusculas() {
        assertEquals("joao conceicao", MainFrame.normalize("João Conceição"));
        assertEquals("aeiou ao u", MainFrame.normalize("ÁÉÍÓÚ ãõ ü"));
        assertEquals("", MainFrame.normalize(null));
    }

    @Test
    void digitsMantemSoNumeros() {
        assertEquals("12345678900", MainFrame.digits("123.456.789-00"));
        assertEquals("51999990000", MainFrame.digits("(51) 99999-0000"));
        assertEquals("", MainFrame.digits("abc"));
        assertEquals("", MainFrame.digits(null));
    }

    @Test
    void serialKeyMantemSoLetrasEDigitosEmMinusculas() {
        assertEquals("ab12cd", MainFrame.serialKey(" AB-12/cd. "));
        assertEquals("sn001", MainFrame.serialKey("SN 001"));
        assertEquals("", MainFrame.serialKey("-./ "));
        assertEquals("", MainFrame.serialKey(null));
    }

    @Test
    void parseIdAceitaInteirosPositivos() {
        assertEquals(42L, MainFrame.parseId("42"));
        assertEquals(7L, MainFrame.parseId("  7 "));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "0", "-3", "abc", "1.5", "99999999999999999999"})
    void parseIdInvalidoRetornaNull(String texto) {
        assertNull(MainFrame.parseId(texto));
    }

    // ------------------------------------------------------------ filtros

    @Test
    void buscaPorNomeIgnoraMaiusculasEAcentos() {
        Client c = cliente("José da Conceição", "", "");
        assertTrue(MainFrame.byName("jose").test(c));
        assertTrue(MainFrame.byName("CONCEICAO").test(c));
        assertTrue(MainFrame.byName("da Concei").test(c));
        assertFalse(MainFrame.byName("Maria").test(c));
        assertFalse(MainFrame.byName("jose").test(cliente(null, "", "")));
    }

    @Test
    void buscaPorCpfIgnoraPontuacaoDosDoisLados() {
        Client c = cliente("Ana", "123.456.789-00", "");
        assertTrue(MainFrame.byCpf("12345678900").test(c));
        assertTrue(MainFrame.byCpf("123.456.789-00").test(c));
        assertTrue(MainFrame.byCpf("456.789").test(c), "parte do CPF");
        assertFalse(MainFrame.byCpf("99999999999").test(c));
        assertFalse(MainFrame.byCpf("123").test(cliente("Sem CPF", null, "")));
    }

    @Test
    void buscaPorTelefoneIgnoraPontuacaoDosDoisLados() {
        Client c = cliente("Ana", "", "(51) 99999-1234");
        assertTrue(MainFrame.byPhone("51999991234").test(c));
        assertTrue(MainFrame.byPhone("9999-1234").test(c));
        assertTrue(MainFrame.byPhone("1234").test(c));
        assertFalse(MainFrame.byPhone("4321").test(c));
        assertFalse(MainFrame.byPhone("1234").test(cliente("Sem telefone", "", null)));
    }

    @Test
    void buscaPorSerieOlhaTodosOsAparelhos() {
        Client c = cliente("Ana", "", "", "ABC-001", "xyz/99.7");
        assertTrue(MainFrame.bySerial("abc001").test(c));
        assertTrue(MainFrame.bySerial("ABC 001").test(c));
        assertTrue(MainFrame.bySerial("XYZ997").test(c), "segundo aparelho");
        assertTrue(MainFrame.bySerial("99.7").test(c));
        assertFalse(MainFrame.bySerial("abc002").test(c));
    }

    @Test
    void buscaPorSerieSemAparelhosOuSerieNulaNaoEncontra() {
        assertFalse(MainFrame.bySerial("abc").test(cliente("Ana", "", "")));
        assertFalse(MainFrame.bySerial("abc").test(cliente("Ana", "", "", (String) null)));
    }

    @Test
    void buscaPorDataUsaOPrimeiroAparelho() {
        LocalDate dia = LocalDate.of(2026, 5, 20);
        Client c = cliente("Ana", "", "", "S1", "S2");
        c.getEquipments().get(0).setEntryDate(millis(dia, 9));
        c.getEquipments().get(1).setEntryDate(millis(dia.plusDays(1), 9));

        Predicate<Client> noDia = MainFrame.byDate(dia, Equipment::getEntryDate);
        Predicate<Client> noDiaSeguinte = MainFrame.byDate(dia.plusDays(1), Equipment::getEntryDate);
        assertTrue(noDia.test(c));
        assertFalse(noDiaSeguinte.test(c), "só o primeiro aparelho conta");
    }

    @Test
    void buscaPorDataSemAparelhoOuSemDataNaoEncontra() {
        LocalDate dia = LocalDate.of(2026, 5, 20);
        Predicate<Client> saida = MainFrame.byDate(dia, Equipment::getDepartureDate);
        assertFalse(saida.test(cliente("Sem aparelho", "", "")));
        assertFalse(saida.test(cliente("Não entregue", "", "", "S1")));
    }
}
