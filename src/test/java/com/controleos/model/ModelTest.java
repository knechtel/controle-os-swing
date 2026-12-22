package com.controleos.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ModelTest {

    @Test
    void clienteNovoTemCamposVaziosESemEquipamentos() {
        Client c = new Client();
        assertNull(c.getId());
        assertEquals("", c.getName());
        assertEquals("", c.getCpf());
        assertTrue(c.getEquipments().isEmpty());
        assertNull(c.firstEquipment());
    }

    @Test
    void firstEquipmentRetornaOPrimeiro() {
        Client c = new Client();
        Equipment a = new Equipment();
        Equipment b = new Equipment();
        c.getEquipments().add(a);
        c.getEquipments().add(b);
        assertSame(a, c.firstEquipment());
    }

    @Test
    void copyDatesFromCopiaDatasEUsuarioDaEntrega() {
        Equipment origem = new Equipment();
        origem.setEntryDate(1L);
        origem.setDepartureDate(2L);
        origem.setEntryEquipmentWarranty(3L);
        origem.setDepartureEquipmentWarranty(4L);
        origem.setIdUserDelivered(5L);
        origem.setUserDeliveredLogin("ana");
        origem.setBrand("Samsung");

        Equipment destino = new Equipment();
        destino.setBrand("LG");
        destino.copyDatesFrom(origem);

        assertEquals(1L, destino.getEntryDate());
        assertEquals(2L, destino.getDepartureDate());
        assertEquals(3L, destino.getEntryEquipmentWarranty());
        assertEquals(4L, destino.getDepartureEquipmentWarranty());
        assertEquals(5L, destino.getIdUserDelivered());
        assertEquals("ana", destino.getUserDeliveredLogin());
        assertEquals("LG", destino.getBrand(), "não deve copiar outros campos");
    }

    @Test
    void userConstrutor() {
        User u = new User(3L, "joao");
        assertEquals(3L, u.getId());
        assertEquals("joao", u.getLogin());
        assertEquals("Id: 3, login: joao", u.toString());
    }
}
