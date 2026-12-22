package com.controleos;

import com.controleos.db.Database;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Banco SQLite isolado para os testes. O Maven aponta -Dcontroleos.db para
 * target/test-db; rodando pela IDE sem essa propriedade, usa um arquivo
 * temporário. Nunca toca no banco real em ~/.controle-os.
 */
public final class TestDatabase {

    private TestDatabase() {}

    static {
        if (System.getProperty("controleos.db") == null) {
            try {
                Path tmp = Files.createTempDirectory("controle-os-test");
                System.setProperty("controleos.db", tmp.resolve("controle_os_test.db").toString());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    /** Apaga todos os dados e recria o schema com o usuário admin padrão. */
    public static void reset() throws SQLException {
        try {
            Files.createDirectories(Database.dbPath().getParent());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Database.init();
        try (Connection conn = Database.getConnection();
             Statement st = conn.createStatement()) {
            st.execute("DELETE FROM equipments");
            st.execute("DELETE FROM clients");
            st.execute("DELETE FROM users");
        }
        Database.init();
        Session.setCurrentUser(null);
    }

    /** Executa um UPDATE/DELETE direto no banco (para preparar cenários). */
    public static void execute(String sql) throws SQLException {
        try (Connection conn = Database.getConnection();
             Statement st = conn.createStatement()) {
            st.execute(sql);
        }
    }
}
