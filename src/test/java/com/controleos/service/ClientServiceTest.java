package com.controleos.service;

import com.controleos.TestDatabase;
import com.controleos.model.Client;
import com.controleos.model.Equipment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ClientServiceTest {

    @BeforeEach
    void setUp() throws SQLException {
        TestDatabase.reset();
    }

    static Client novoCliente(String nome) {
        Client c = new Client();
        c.setName(nome);
        c.setCpf("123.456.789-00");
        c.setTelefone("(51) 99999-0000");
        c.setEndereco("Rua A, 10");
        c.setEmail(nome.toLowerCase() + "@exemplo.com");
        return c;
    }

    @Test
    void createEFindById() throws SQLException {
        long id = ClientService.create(novoCliente("Ana"));
        Client c = ClientService.findById(id);
        assertNotNull(c);
        assertEquals(id, c.getId());
        assertEquals("Ana", c.getName());
        assertEquals("123.456.789-00", c.getCpf());
        assertEquals("(51) 99999-0000", c.getTelefone());
        assertEquals("Rua A, 10", c.getEndereco());
        assertEquals("ana@exemplo.com", c.getEmail());
        assertNull(c.getIdUser());
        assertNull(c.getUserLogin());
        assertTrue(c.getEquipments().isEmpty());
    }

    @Test
    void createGravaUsuarioQueCadastrou() throws SQLException {
        long userId = UserService.create("maria", "1");
        Client novo = novoCliente("Ana");
        novo.setIdUser(userId);
        Client c = ClientService.findById(ClientService.create(novo));
        assertEquals(userId, c.getIdUser());
        assertEquals("maria", c.getUserLogin());
    }

    @Test
    void apagarUsuarioDeixaClienteSemUsuario() throws SQLException {
        long userId = UserService.create("maria", "1");
        Client novo = novoCliente("Ana");
        novo.setIdUser(userId);
        long id = ClientService.create(novo);
        UserService.delete(userId);
        Client c = ClientService.findById(id);
        assertNotNull(c);
        assertNull(c.getIdUser());
    }

    @Test
    void findByIdInexistenteRetornaNull() throws SQLException {
        assertNull(ClientService.findById(9999));
    }

    @Test
    void nomeEhObrigatorio() {
        Client semNome = novoCliente("x");
        semNome.setName("   ");
        assertThrows(IllegalArgumentException.class, () -> ClientService.create(semNome));
        semNome.setName(null);
        assertThrows(IllegalArgumentException.class, () -> ClientService.create(semNome));
    }

    @Test
    void updateAlteraDadosMasNaoOUsuario() throws SQLException {
        long userId = UserService.create("maria", "1");
        Client novo = novoCliente("Ana");
        novo.setIdUser(userId);
        long id = ClientService.create(novo);

        Client c = ClientService.findById(id);
        c.setName("Ana Paula");
        c.setTelefone("0000");
        c.setIdUser(null);
        ClientService.update(c);

        Client salvo = ClientService.findById(id);
        assertEquals("Ana Paula", salvo.getName());
        assertEquals("0000", salvo.getTelefone());
        assertEquals(userId, salvo.getIdUser(), "update não altera quem cadastrou");
    }

    @Test
    void updateSemNomeFalhaENaoAltera() throws SQLException {
        long id = ClientService.create(novoCliente("Ana"));
        Client c = ClientService.findById(id);
        c.setName("");
        assertThrows(IllegalArgumentException.class, () -> ClientService.update(c));
        assertEquals("Ana", ClientService.findById(id).getName());
    }

    @Test
    void findAllTrazClientesOrdenadosComSeusEquipamentos() throws SQLException {
        long ana = ClientService.create(novoCliente("Ana"));
        long beto = ClientService.create(novoCliente("Beto"));
        EquipmentService.create(EquipmentServiceTest.novoEquipamento(beto, "TV"));
        EquipmentService.create(EquipmentServiceTest.novoEquipamento(ana, "Notebook"));
        EquipmentService.create(EquipmentServiceTest.novoEquipamento(ana, "Celular"));

        List<Client> todos = ClientService.findAll();
        assertEquals(List.of(ana, beto), todos.stream().map(Client::getId).toList());
        assertEquals(List.of("Notebook", "Celular"),
                todos.get(0).getEquipments().stream().map(Equipment::getDescription).toList());
        assertEquals(1, todos.get(1).getEquipments().size());
    }

    @Test
    void findByIdTrazEquipamentosDoCliente() throws SQLException {
        long ana = ClientService.create(novoCliente("Ana"));
        long beto = ClientService.create(novoCliente("Beto"));
        EquipmentService.create(EquipmentServiceTest.novoEquipamento(ana, "Notebook"));
        EquipmentService.create(EquipmentServiceTest.novoEquipamento(beto, "TV"));

        Client c = ClientService.findById(ana);
        assertEquals(1, c.getEquipments().size());
        assertEquals("Notebook", c.firstEquipment().getDescription());
    }

    @Test
    void apagarClienteApagaEquipamentosEmCascata() throws SQLException {
        long ana = ClientService.create(novoCliente("Ana"));
        long eqId = EquipmentService.create(EquipmentServiceTest.novoEquipamento(ana, "TV")).getId();
        TestDatabase.execute("DELETE FROM clients WHERE id = " + ana);
        assertNull(EquipmentService.findById(eqId));
    }
}
