package com.controleos.tools;

import com.controleos.TestDatabase;
import com.controleos.model.Client;
import com.controleos.model.Equipment;
import com.controleos.service.ClientService;
import com.controleos.service.EquipmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class DadosExemploTest {

    @BeforeEach
    void setUp() throws SQLException {
        TestDatabase.reset();
    }

    @Test
    void gerarCriaUmaOsEntreguePorCliente() throws SQLException {
        int geradas = DadosExemplo.gerar(new Random(42));
        assertTrue(geradas > 0);

        List<Client> clientes = ClientService.findAll();
        assertEquals(geradas, clientes.size());
        long agora = System.currentTimeMillis();
        for (Client c : clientes) {
            assertTrue(c.getEmail().endsWith(DadosExemplo.DOMINIO), c.getEmail());
            assertTrue(c.getEmail().matches("[a-z.]+@exemplo\\.com"), "email sem acentos: " + c.getEmail());
            assertTrue(c.getTelefone().matches("\\(51\\) 9\\d{4}-\\d{4}"), c.getTelefone());
            assertEquals("admin", c.getUserLogin());
            assertEquals(1, c.getEquipments().size());

            Equipment e = c.firstEquipment();
            assertTrue(e.isEntregue() && e.isPronto() && e.isAutorizado());
            assertEquals("admin", e.getUserDeliveredLogin());
            assertTrue(e.getEntryDate() < e.getDepartureDate(), "entrada antes da saída");
            assertTrue(e.getPrice() > 0);
            assertEquals(0, e.getPrice() % 5, 0.0001, "preço terminado em 0 ou 5");
            // a saída nunca passa do dia de hoje
            assertTrue(e.getDepartureDate() < LocalDate.now().plusDays(1)
                    .atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());
            assertTrue(e.getEntryDate() < agora);
        }
    }

    @Test
    void gerarPreencheOFaturamentoDoAnoPassado() throws SQLException {
        DadosExemplo.gerar(new Random(42));
        double[] meses = EquipmentService.revenueByMonth(LocalDate.now().getYear() - 1);
        assertTrue(Arrays.stream(meses).allMatch(v -> v > 0), "todos os meses do ano passado têm faturamento");
    }

    @Test
    void gerarComMesmaSementeEhReprodutivel() throws SQLException {
        int primeira = DadosExemplo.gerar(new Random(7));
        List<String> nomes = ClientService.findAll().stream().map(Client::getName).toList();
        DadosExemplo.remover();
        int segunda = DadosExemplo.gerar(new Random(7));
        assertEquals(primeira, segunda);
        assertEquals(nomes, ClientService.findAll().stream().map(Client::getName).toList());
    }

    @Test
    void removerApagaSoOsClientesDeExemploComSeusEquipamentos() throws SQLException {
        Client real = new Client();
        real.setName("Cliente Real");
        real.setEmail("cliente@gmail.com");
        ClientService.create(real);

        int geradas = DadosExemplo.gerar(new Random(1));
        assertEquals(geradas, DadosExemplo.remover());

        List<Client> restantes = ClientService.findAll();
        assertEquals(1, restantes.size());
        assertEquals("Cliente Real", restantes.get(0).getName());
        assertEquals(0, EquipmentService.revenueByMonth(LocalDate.now().getYear() - 1)[0]);
        assertEquals(0, DadosExemplo.remover(), "nada mais a remover");
    }
}
