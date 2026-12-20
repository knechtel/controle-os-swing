package com.controleos.db;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HexFormat;

/**
 * Banco SQLite local. Mesmo schema do app Python, então o arquivo
 * controle_os.db pode ser compartilhado entre as duas versões.
 *
 * Caminho padrão: ~/.controle-os/controle_os.db, fixo, para o app achar o
 * mesmo banco seja aberto pelo terminal ou pela interface gráfica (que roda
 * a partir de outro diretório). Pode ser trocado com
 * -Dcontroleos.db=/caminho/para/controle_os.db
 */
public final class Database {

    public static final String DEFAULT_LOGIN = "admin";
    public static final String DEFAULT_PASSWORD = "admin";

    private static final String[] SCHEMA = {
        """
        CREATE TABLE IF NOT EXISTS users (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            login TEXT NOT NULL UNIQUE,
            password TEXT NOT NULL
        )""",
        """
        CREATE TABLE IF NOT EXISTS clients (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT NOT NULL,
            cpf TEXT,
            phone TEXT,
            address TEXT,
            email TEXT,
            id_user INTEGER REFERENCES users(id) ON DELETE SET NULL
        )""",
        """
        CREATE TABLE IF NOT EXISTS equipments (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            id_client INTEGER NOT NULL REFERENCES clients(id) ON DELETE CASCADE,
            brand TEXT,
            model TEXT,
            serial TEXT,
            defect_for_repair TEXT,
            price REAL DEFAULT 0,
            obs TEXT,
            description TEXT,
            autorizado INTEGER DEFAULT 0,
            devolucao INTEGER DEFAULT 0,
            pronto INTEGER DEFAULT 0,
            entregue INTEGER DEFAULT 0,
            garantia INTEGER DEFAULT 0,
            departure_warranty INTEGER DEFAULT 0,
            entry_date INTEGER,
            departure_date INTEGER,
            entry_equipment_warranty INTEGER,
            departure_equipment_warranty INTEGER,
            id_user_delivered INTEGER REFERENCES users(id) ON DELETE SET NULL
        )"""
    };

    private Database() {}

    private static Path resolvedPath;

    /** Banco em uso: o de -Dcontroleos.db ou o padrão em ~/.controle-os. */
    public static synchronized Path dbPath() {
        if (resolvedPath == null) {
            String custom = System.getProperty("controleos.db");
            resolvedPath = custom != null
                    ? Paths.get(custom).toAbsolutePath()
                    : defaultPath();
        }
        return resolvedPath;
    }

    /**
     * ~/.controle-os/controle_os.db. Se ainda não existir e houver um
     * controle_os.db no diretório de execução (local antigo), ele é copiado
     * para lá, para não perder os dados. O arquivo antigo não é apagado.
     */
    private static Path defaultPath() {
        Path dir = Paths.get(System.getProperty("user.home"), ".controle-os");
        Path db = dir.resolve("controle_os.db");
        try {
            Files.createDirectories(dir);
            Path legacy = Paths.get("controle_os.db").toAbsolutePath();
            if (Files.notExists(db) && Files.isRegularFile(legacy)) {
                Files.copy(legacy, db);
            }
        } catch (IOException e) {
            // sem permissão ou disco cheio: getConnection mostra o erro ao abrir o banco
            System.err.println("Não foi possível preparar " + db + ": " + e.getMessage());
        }
        return db;
    }

    public static Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbPath());
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
        return conn;
    }

    /** Cria as tabelas e o usuário padrão (admin/admin) na primeira execução. */
    public static void init() throws SQLException {
        try (Connection conn = getConnection()) {
            try (Statement st = conn.createStatement()) {
                for (String ddl : SCHEMA) {
                    st.execute(ddl);
                }
            }
            // bancos criados antes (ou pelo app Python) não têm as colunas de usuário
            addUserColumnIfMissing(conn, "clients", "id_user");
            addUserColumnIfMissing(conn, "equipments", "id_user_delivered");
            boolean hasUser;
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT 1 FROM users LIMIT 1")) {
                hasUser = rs.next();
            }
            if (!hasUser) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO users (login, password) VALUES (?, ?)")) {
                    ps.setString(1, DEFAULT_LOGIN);
                    ps.setString(2, hashPassword(DEFAULT_PASSWORD));
                    ps.executeUpdate();
                }
            }
        }
    }

    private static void addUserColumnIfMissing(Connection conn, String table, String column)
            throws SQLException {
        if (!hasColumn(conn, table, column)) {
            try (Statement st = conn.createStatement()) {
                st.execute("ALTER TABLE " + table + " ADD COLUMN " + column
                        + " INTEGER REFERENCES users(id) ON DELETE SET NULL");
            }
        }
    }

    private static boolean hasColumn(Connection conn, String table, String column) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) {
                if (column.equalsIgnoreCase(rs.getString("name"))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** SHA-256 em hexadecimal, igual ao hashlib.sha256(...).hexdigest() do Python. */
    public static String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(password.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static long nowMillis() {
        return System.currentTimeMillis();
    }

    /** Lê uma coluna INTEGER que pode ser NULL. */
    public static Long getNullableLong(ResultSet rs, String column) throws SQLException {
        long v = rs.getLong(column);
        return rs.wasNull() ? null : v;
    }

    public static void setNullableLong(PreparedStatement ps, int index, Long value) throws SQLException {
        if (value == null) {
            ps.setNull(index, java.sql.Types.INTEGER);
        } else {
            ps.setLong(index, value);
        }
    }
}
