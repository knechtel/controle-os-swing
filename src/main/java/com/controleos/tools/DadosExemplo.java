package com.controleos.tools;

import com.controleos.db.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Random;

/**
 * Gera OS entregues de exemplo (ano passado e ano atual, até hoje) para
 * ver o gráfico de faturamento. Os clientes de exemplo têm e-mail
 * terminado em {@value #DOMINIO}, o que permite removê-los depois.
 *
 * <pre>
 * java -cp target/controle-os.jar com.controleos.tools.DadosExemplo            # gera
 * java -cp target/controle-os.jar com.controleos.tools.DadosExemplo --remover  # apaga
 * </pre>
 * Usa o mesmo banco do app (-Dcontroleos.db=... para outro arquivo).
 */
public final class DadosExemplo {

    static final String DOMINIO = "@exemplo.com";

    private static final String[] NOMES = {
        "Ana", "Bruno", "Carla", "Diego", "Eduarda", "Felipe", "Gabriela", "Henrique",
        "Isabela", "João", "Larissa", "Marcos", "Natália", "Otávio", "Paula", "Rafael",
        "Sabrina", "Thiago", "Vanessa", "William"
    };
    private static final String[] SOBRENOMES = {
        "Silva", "Souza", "Oliveira", "Pereira", "Costa", "Rodrigues", "Almeida",
        "Nascimento", "Lima", "Araújo", "Fernandes", "Carvalho", "Gomes", "Martins"
    };

    /** Marca, modelo, defeito, preço mínimo e máximo do conserto. */
    private record Servico(String marca, String modelo, String defeito, int min, int max) {}

    private static final Servico[] SERVICOS = {
        new Servico("Samsung", "Galaxy A54", "Tela quebrada", 350, 650),
        new Servico("Samsung", "Galaxy S23", "Não carrega", 180, 320),
        new Servico("Motorola", "Moto G84", "Bateria viciada", 150, 260),
        new Servico("Apple", "iPhone 13", "Troca de tela", 700, 1200),
        new Servico("Apple", "iPhone 11", "Bateria", 250, 420),
        new Servico("Xiaomi", "Redmi Note 12", "Conector de carga", 120, 220),
        new Servico("Dell", "Inspiron 15", "Formatação e limpeza", 150, 250),
        new Servico("Lenovo", "IdeaPad 3", "Troca de SSD", 300, 550),
        new Servico("Acer", "Aspire 5", "Teclado com defeito", 220, 380),
        new Servico("LG", "Smart TV 50\"", "Sem imagem", 400, 900),
        new Servico("Samsung", "Smart TV 43\"", "Placa principal", 450, 850),
        new Servico("Sony", "PlayStation 5", "Superaquecimento", 250, 450),
        new Servico("Nintendo", "Switch", "Joy-Con com drift", 120, 200),
        new Servico("HP", "DeskJet 2774", "Não puxa papel", 90, 180),
    };

    /** Peso de cada mês (jan..dez): movimento maior no fim do ano e nas férias de julho. */
    private static final double[] SAZONALIDADE = {
        0.8, 0.75, 0.9, 0.95, 1.0, 1.05, 1.25, 1.1, 1.0, 1.15, 1.35, 1.6
    };

    private DadosExemplo() {}

    public static void main(String[] args) throws SQLException {
        Database.init();
        if (args.length > 0 && args[0].equals("--remover")) {
            System.out.println("Clientes de exemplo removidos: " + remover());
            return;
        }
        int geradas = gerar(new Random(42));
        System.out.println("OS de exemplo geradas: " + geradas + " (banco " + Database.dbPath() + ")");
    }

    /** Apaga os clientes de exemplo (os equipamentos vão junto, ON DELETE CASCADE). */
    static int remover() throws SQLException {
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM clients WHERE email LIKE ?")) {
            ps.setString(1, "%" + DOMINIO);
            return ps.executeUpdate();
        }
    }

    static int gerar(Random rnd) throws SQLException {
        LocalDate hoje = LocalDate.now();
        ZoneId zone = ZoneId.systemDefault();
        int total = 0;
        try (Connection conn = Database.getConnection()) {
            conn.setAutoCommit(false);
            Long admin = primeiroUsuario(conn);
            for (int ano = hoje.getYear() - 1; ano <= hoje.getYear(); ano++) {
                // ano atual um pouco melhor que o anterior
                double crescimento = ano == hoje.getYear() ? 1.18 : 1.0;
                for (int mes = 1; mes <= 12; mes++) {
                    LocalDate inicio = LocalDate.of(ano, mes, 1);
                    if (inicio.isAfter(hoje)) {
                        break;
                    }
                    int dias = inicio.lengthOfMonth();
                    int qtd = (int) Math.round(14 * SAZONALIDADE[mes - 1] * crescimento
                            * (0.9 + rnd.nextDouble() * 0.2));
                    for (int i = 0; i < qtd; i++) {
                        LocalDate saida = inicio.plusDays(rnd.nextInt(dias));
                        if (saida.isAfter(hoje)) {
                            continue;
                        }
                        LocalDate entrada = saida.minusDays(2 + rnd.nextInt(12));
                        long entradaMs = entrada.atTime(hora(rnd)).atZone(zone).toInstant().toEpochMilli();
                        long saidaMs = saida.atTime(hora(rnd)).atZone(zone).toInstant().toEpochMilli();
                        inserir(conn, rnd, admin, entradaMs, saidaMs);
                        total++;
                    }
                }
            }
            conn.commit();
        }
        return total;
    }

    /** Horário comercial: 8h às 18h. */
    private static LocalTime hora(Random rnd) {
        return LocalTime.of(8 + rnd.nextInt(10), rnd.nextInt(60));
    }

    private static Long primeiroUsuario(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT MIN(id) FROM users")) {
            return rs.next() ? Database.getNullableLong(rs, "MIN(id)") : null;
        }
    }

    private static void inserir(Connection conn, Random rnd, Long usuario, long entrada, long saida)
            throws SQLException {
        String nome = NOMES[rnd.nextInt(NOMES.length)] + " " + SOBRENOMES[rnd.nextInt(SOBRENOMES.length)];
        long idCliente;
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO clients (name, email, cpf, phone, address, id_user) VALUES (?, ?, '', ?, '', ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nome);
            String semAcento = Normalizer.normalize(nome, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
            ps.setString(2, semAcento.toLowerCase().replace(' ', '.') + DOMINIO);
            ps.setString(3, String.format("(51) 9%04d-%04d", rnd.nextInt(10000), rnd.nextInt(10000)));
            Database.setNullableLong(ps, 4, usuario);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                idCliente = keys.getLong(1);
            }
        }

        Servico s = SERVICOS[rnd.nextInt(SERVICOS.length)];
        // preço redondo, terminado em 0 ou 5
        double preco = Math.round((s.min() + rnd.nextInt(s.max() - s.min() + 1)) / 5.0) * 5.0;
        try (PreparedStatement ps = conn.prepareStatement("""
                INSERT INTO equipments
                    (id_client, brand, model, serial, defect_for_repair, price, obs, description,
                     autorizado, devolucao, pronto, entregue, entry_date, departure_date, id_user_delivered)
                VALUES (?, ?, ?, ?, ?, ?, '', ?, 1, 0, 1, 1, ?, ?, ?)""")) {
            ps.setLong(1, idCliente);
            ps.setString(2, s.marca());
            ps.setString(3, s.modelo());
            ps.setString(4, Long.toHexString(rnd.nextLong() & 0xFFFFFFFFFFL).toUpperCase());
            ps.setString(5, s.defeito());
            ps.setDouble(6, preco);
            ps.setString(7, "Serviço realizado: " + s.defeito().toLowerCase());
            ps.setLong(8, entrada);
            ps.setLong(9, saida);
            Database.setNullableLong(ps, 10, usuario);
            ps.executeUpdate();
        }
    }
}
