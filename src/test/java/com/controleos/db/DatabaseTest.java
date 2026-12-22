package com.controleos.db;

import com.controleos.TestDatabase;
import com.controleos.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseTest {

    @BeforeEach
    void setUp() throws SQLException {
        TestDatabase.reset();
    }

    @Test
    void hashPasswordEhSha256EmHexadecimal() {
        assertEquals("8c6976e5b5410415bde908bd4dee15dfb167a9c873fc4bb8a81f6f2ab448a918",
                Database.hashPassword("admin"));
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                Database.hashPassword(""));
    }

    @Test
    void hashPasswordEhDeterministicoEDiferenciaSenhas() {
        assertEquals(Database.hashPassword("segredo"), Database.hashPassword("segredo"));
        assertNotEquals(Database.hashPassword("segredo"), Database.hashPassword("Segredo"));
        assertEquals(64, Database.hashPassword("ção").length());
    }

    @Test
    void dbPathUsaPropriedadeDoSistema() {
        String esperado = System.getProperty("controleos.db");
        assertNotNull(esperado);
        assertTrue(Database.dbPath().toString().endsWith("controle_os_test.db"));
    }

    @Test
    void initCriaUsuarioAdminPadrao() throws SQLException {
        assertEquals(1, UserService.count());
        assertNotNull(UserService.authenticate(Database.DEFAULT_LOGIN, Database.DEFAULT_PASSWORD));
    }

    @Test
    void initEhIdempotente() throws SQLException {
        Database.init();
        Database.init();
        assertEquals(1, UserService.count());
    }

    @Test
    void initNaoRecriaAdminSeJaExisteOutroUsuario() throws SQLException {
        UserService.create("joao", "123");
        TestDatabase.execute("DELETE FROM users WHERE login = 'admin'");
        Database.init();
        assertEquals(1, UserService.count());
        assertNull(UserService.authenticate("admin", "admin"));
    }

    @Test
    void conexaoHabilitaChavesEstrangeiras() throws SQLException {
        try (Connection conn = Database.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA foreign_keys")) {
            assertTrue(rs.next());
            assertEquals(1, rs.getInt(1));
        }
    }

    @Test
    void initAdicionaColunasDeUsuarioEmBancoAntigo() throws SQLException {
        // simula um banco criado pelo app Python, sem id_user/id_user_delivered
        TestDatabase.execute("DROP TABLE equipments");
        TestDatabase.execute("DROP TABLE clients");
        TestDatabase.execute("CREATE TABLE clients (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL,"
                + " cpf TEXT, phone TEXT, address TEXT, email TEXT)");
        TestDatabase.execute("CREATE TABLE equipments (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " id_client INTEGER NOT NULL REFERENCES clients(id) ON DELETE CASCADE, brand TEXT, model TEXT,"
                + " serial TEXT, defect_for_repair TEXT, price REAL DEFAULT 0, obs TEXT, description TEXT,"
                + " autorizado INTEGER DEFAULT 0, devolucao INTEGER DEFAULT 0, pronto INTEGER DEFAULT 0,"
                + " entregue INTEGER DEFAULT 0, garantia INTEGER DEFAULT 0, departure_warranty INTEGER DEFAULT 0,"
                + " entry_date INTEGER, departure_date INTEGER, entry_equipment_warranty INTEGER,"
                + " departure_equipment_warranty INTEGER)");

        Database.init();

        assertTrue(hasColumn("clients", "id_user"));
        assertTrue(hasColumn("equipments", "id_user_delivered"));
    }

    @Test
    void nullableLongIdaEVolta() throws SQLException {
        try (Connection conn = Database.getConnection()) {
            try (Statement st = conn.createStatement()) {
                st.execute("CREATE TEMP TABLE t (v INTEGER)");
            }
            try (PreparedStatement ps = conn.prepareStatement("INSERT INTO t (v) VALUES (?)")) {
                Database.setNullableLong(ps, 1, null);
                ps.executeUpdate();
                Database.setNullableLong(ps, 1, 42L);
                ps.executeUpdate();
            }
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT v FROM t ORDER BY rowid")) {
                assertTrue(rs.next());
                assertNull(Database.getNullableLong(rs, "v"));
                assertTrue(rs.next());
                assertEquals(42L, Database.getNullableLong(rs, "v"));
            }
        }
    }

    private static boolean hasColumn(String table, String column) throws SQLException {
        try (Connection conn = Database.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) {
                if (column.equals(rs.getString("name"))) {
                    return true;
                }
            }
        }
        return false;
    }
}
