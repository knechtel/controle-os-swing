package com.controleos.service;

import com.controleos.TestDatabase;
import com.controleos.model.Client;
import com.controleos.model.Equipment;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class PrintServiceTest {

    @BeforeEach
    void setUp() throws SQLException {
        TestDatabase.reset();
    }

    @Test
    void clienteInexistenteRetornaNull() throws Exception {
        assertNull(PrintService.osPdf(9999));
    }

    @Test
    void geraPdfComDadosDoClienteEEquipamentos() throws Exception {
        long id = ClientService.create(ClientServiceTest.novoCliente("Ana Souza"));
        Equipment e = EquipmentServiceTest.novoEquipamento(id, "Notebook");
        e.setPrice(250.75);
        e.setAutorizado(true);
        long eqId = EquipmentService.create(e).getId();

        byte[] pdf = PrintService.osPdf(id);
        assertNotNull(pdf);
        assertEquals("%PDF", new String(pdf, 0, 4));

        try (PDDocument doc = Loader.loadPDF(pdf)) {
            assertEquals("OS " + id, doc.getDocumentInformation().getTitle());
            String texto = new PDFTextStripper().getText(doc);
            assertTrue(texto.contains("Ordem de Serviço Nº " + id));
            assertTrue(texto.contains("Ana Souza"));
            assertTrue(texto.contains("Equipamento #" + eqId));
            assertTrue(texto.contains("Notebook"));
            assertTrue(texto.contains("R$ 250.75"));
            assertTrue(texto.contains("Sim"));
        }
    }

    @Test
    void clienteComCamposNulosNaoQuebraOPdf() throws Exception {
        Client c = new Client();
        c.setName("Sem Dados");
        c.setCpf(null);
        c.setEmail(null);
        c.setTelefone(null);
        c.setEndereco(null);
        long id = ClientService.create(c);

        byte[] pdf = PrintService.osPdf(id);
        assertNotNull(pdf);
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            assertTrue(new PDFTextStripper().getText(doc).contains("Sem Dados"));
        }
    }

    @Test
    void muitosEquipamentosQuebramEmVariasPaginas() throws SQLException, IOException {
        long id = ClientService.create(ClientServiceTest.novoCliente("Ana"));
        for (int i = 0; i < 15; i++) {
            Equipment e = EquipmentServiceTest.novoEquipamento(id, "Aparelho " + i);
            e.setObs("Observação longa ".repeat(30));
            EquipmentService.create(e);
        }
        try (PDDocument doc = Loader.loadPDF(PrintService.osPdf(id))) {
            assertTrue(doc.getNumberOfPages() > 1);
            assertTrue(new PDFTextStripper().getText(doc).contains("Aparelho 14"));
        }
    }
}
