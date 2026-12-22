package com.controleos.service;

import com.controleos.TestDatabase;
import com.controleos.model.Equipment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EquipmentServiceTest {

    private long clientId;

    @BeforeEach
    void setUp() throws SQLException {
        TestDatabase.reset();
        clientId = ClientService.create(ClientServiceTest.novoCliente("Ana"));
    }

    static Equipment novoEquipamento(long clientId, String descricao) {
        Equipment e = new Equipment();
        e.setIdClient(clientId);
        e.setDescription(descricao);
        e.setBrand("Samsung");
        e.setModel("X1");
        e.setSerial("SN-001");
        e.setDefectForRepair("Não liga");
        e.setPrice(150.0);
        e.setObs("Sem carregador");
        return e;
    }

    private static long millis(LocalDateTime t) {
        return t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    private static void setDeparture(long equipmentId, long millis) throws SQLException {
        TestDatabase.execute("UPDATE equipments SET departure_date = " + millis + " WHERE id = " + equipmentId);
    }

    @Test
    void createGravaCamposEDataDeEntrada() throws SQLException {
        long antes = System.currentTimeMillis();
        Equipment salvo = EquipmentService.create(novoEquipamento(clientId, "TV"));
        long depois = System.currentTimeMillis();

        assertTrue(salvo.getId() > 0);
        assertEquals(clientId, salvo.getIdClient());
        assertEquals("TV", salvo.getDescription());
        assertEquals("Samsung", salvo.getBrand());
        assertEquals("X1", salvo.getModel());
        assertEquals("SN-001", salvo.getSerial());
        assertEquals("Não liga", salvo.getDefectForRepair());
        assertEquals(150.0, salvo.getPrice());
        assertEquals("Sem carregador", salvo.getObs());
        assertNotNull(salvo.getEntryDate());
        assertTrue(salvo.getEntryDate() >= antes && salvo.getEntryDate() <= depois);
        assertNull(salvo.getDepartureDate());
        assertNull(salvo.getEntryEquipmentWarranty());
        assertNull(salvo.getDepartureEquipmentWarranty());
        assertNull(salvo.getIdUserDelivered());
        assertFalse(salvo.isEntregue());
    }

    @Test
    void createParaClienteInexistenteFalha() {
        assertThrows(SQLException.class, () -> EquipmentService.create(novoEquipamento(9999, "TV")));
    }

    @Test
    void createJaEntregueGravaSaidaEUsuario() throws SQLException {
        long userId = UserService.create("maria", "1");
        Equipment e = novoEquipamento(clientId, "TV");
        e.setEntregue(true);
        e.setIdUserDelivered(userId);

        Equipment salvo = EquipmentService.create(e);
        assertTrue(salvo.isEntregue());
        assertNotNull(salvo.getDepartureDate());
        assertEquals(userId, salvo.getIdUserDelivered());
        assertEquals("maria", salvo.getUserDeliveredLogin());
    }

    @Test
    void findByIdInexistenteRetornaNull() throws SQLException {
        assertNull(EquipmentService.findById(9999));
    }

    @Test
    void updateInexistenteRetornaNull() throws SQLException {
        Equipment e = novoEquipamento(clientId, "TV");
        e.setId(9999);
        assertNull(EquipmentService.update(e));
    }

    @Test
    void updateAlteraCamposEStatus() throws SQLException {
        Equipment e = EquipmentService.create(novoEquipamento(clientId, "TV"));
        e.setBrand("LG");
        e.setPrice(99.9);
        e.setAutorizado(true);
        e.setPronto(true);
        e.setDevolucao(true);

        Equipment salvo = EquipmentService.update(e);
        assertEquals("LG", salvo.getBrand());
        assertEquals(99.9, salvo.getPrice());
        assertTrue(salvo.isAutorizado());
        assertTrue(salvo.isPronto());
        assertTrue(salvo.isDevolucao());
        assertNull(salvo.getDepartureDate(), "só ganha data de saída quando entregue");
    }

    @Test
    void entregarPreencheSaidaEUsuarioUmaUnicaVez() throws SQLException {
        long maria = UserService.create("maria", "1");
        long joao = UserService.create("joao", "1");
        Equipment e = EquipmentService.create(novoEquipamento(clientId, "TV"));

        e.setEntregue(true);
        e.setIdUserDelivered(maria);
        Equipment primeira = EquipmentService.update(e);
        assertNotNull(primeira.getDepartureDate());
        assertEquals(maria, primeira.getIdUserDelivered());

        // salvar de novo (até por outro usuário) não muda data nem quem entregou
        setDeparture(e.getId(), 1000L);
        e.setIdUserDelivered(joao);
        Equipment segunda = EquipmentService.update(e);
        assertEquals(1000L, segunda.getDepartureDate());
        assertEquals(maria, segunda.getIdUserDelivered());
        assertEquals("maria", segunda.getUserDeliveredLogin());
    }

    @Test
    void desmarcarEntregueMantemDataDeSaida() throws SQLException {
        Equipment e = novoEquipamento(clientId, "TV");
        e.setEntregue(true);
        Equipment salvo = EquipmentService.create(e);
        Long saida = salvo.getDepartureDate();

        salvo.setEntregue(false);
        Equipment depois = EquipmentService.update(salvo);
        assertFalse(depois.isEntregue());
        assertEquals(saida, depois.getDepartureDate());
    }

    @Test
    void garantiaPreencheEntradaESaidaDaGarantia() throws SQLException {
        Equipment e = EquipmentService.create(novoEquipamento(clientId, "TV"));

        // "entregue garantia" sem garantia marcada não tem efeito
        e.setDepartureWarranty(true);
        Equipment semGarantia = EquipmentService.update(e);
        assertNull(semGarantia.getEntryEquipmentWarranty());
        assertNull(semGarantia.getDepartureEquipmentWarranty());

        e.setDepartureWarranty(false);
        e.setGarantia(true);
        Equipment entrou = EquipmentService.update(e);
        assertTrue(entrou.isGarantia());
        assertNotNull(entrou.getEntryEquipmentWarranty());
        assertNull(entrou.getDepartureEquipmentWarranty());

        TestDatabase.execute("UPDATE equipments SET entry_equipment_warranty = 500 WHERE id = " + e.getId());
        e.setDepartureWarranty(true);
        Equipment saiu = EquipmentService.update(e);
        assertEquals(500L, saiu.getEntryEquipmentWarranty(), "entrada da garantia não é sobrescrita");
        assertNotNull(saiu.getDepartureEquipmentWarranty());
    }

    @Test
    void apagarUsuarioQueEntregouDeixaCampoNulo() throws SQLException {
        long maria = UserService.create("maria", "1");
        Equipment e = novoEquipamento(clientId, "TV");
        e.setEntregue(true);
        e.setIdUserDelivered(maria);
        long id = EquipmentService.create(e).getId();

        UserService.delete(maria);
        Equipment salvo = EquipmentService.findById(id);
        assertNull(salvo.getIdUserDelivered());
        assertNull(salvo.getUserDeliveredLogin());
        assertNotNull(salvo.getDepartureDate());
    }

    @Test
    void findDeliveredOnFiltraPorDiaEOrdenaPorHora() throws SQLException {
        LocalDate dia = LocalDate.of(2026, 3, 10);
        long tarde = entregue("Tarde", millis(dia.atTime(16, 0)));
        long manha = entregue("Manhã", millis(dia.atTime(0, 0)));
        entregue("Dia anterior", millis(dia.minusDays(1).atTime(23, 59, 59)));
        entregue("Dia seguinte", millis(dia.plusDays(1).atStartOfDay()));

        // tem data de saída no dia mas foi desmarcado como entregue
        Equipment desmarcado = EquipmentService.findById(entregue("Desmarcado", millis(dia.atTime(12, 0))));
        desmarcado.setEntregue(false);
        EquipmentService.update(desmarcado);

        List<EquipmentService.Delivered> lista = EquipmentService.findDeliveredOn(dia);
        assertEquals(List.of(manha, tarde), lista.stream().map(d -> d.equipment().getId()).toList());
        assertEquals("Ana", lista.get(0).clientName());
    }

    @Test
    void findDeliveredOnSemEntregasRetornaListaVazia() throws SQLException {
        assertTrue(EquipmentService.findDeliveredOn(LocalDate.of(2026, 1, 1)).isEmpty());
    }

    @Test
    void revenueByMonthSomaPrecosDosEntreguesPorMes() throws SQLException {
        entregue("Jan 1", millis(LocalDateTime.of(2026, 1, 1, 0, 0)), 100);
        entregue("Jan 2", millis(LocalDateTime.of(2026, 1, 31, 23, 59)), 50.5);
        entregue("Dez", millis(LocalDateTime.of(2026, 12, 31, 23, 59)), 200);
        entregue("Ano anterior", millis(LocalDateTime.of(2025, 12, 31, 23, 59)), 999);
        entregue("Ano seguinte", millis(LocalDateTime.of(2027, 1, 1, 0, 0)), 999);
        // não entregue: não fatura
        EquipmentService.create(novoEquipamento(clientId, "Pendente"));

        double[] meses = EquipmentService.revenueByMonth(2026);
        assertEquals(12, meses.length);
        assertEquals(150.5, meses[0], 0.0001);
        assertEquals(200, meses[11], 0.0001);
        for (int m = 1; m < 11; m++) {
            assertEquals(0, meses[m], 0.0001, "mês " + (m + 1));
        }
    }

    private long entregue(String descricao, long departureMillis) throws SQLException {
        return entregue(descricao, departureMillis, 10);
    }

    private long entregue(String descricao, long departureMillis, double preco) throws SQLException {
        Equipment e = novoEquipamento(clientId, descricao);
        e.setPrice(preco);
        e.setEntregue(true);
        long id = EquipmentService.create(e).getId();
        setDeparture(id, departureMillis);
        return id;
    }
}
