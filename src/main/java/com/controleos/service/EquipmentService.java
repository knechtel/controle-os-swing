package com.controleos.service;

import com.controleos.db.Database;
import com.controleos.model.Equipment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static com.controleos.db.Database.getNullableLong;
import static com.controleos.db.Database.setNullableLong;

public final class EquipmentService {

    private EquipmentService() {}

    /** Equipamentos com o login de quem entregou. */
    static final String SELECT_EQUIPMENTS =
            "SELECT e.*, u.login AS user_delivered_login FROM equipments e "
            + "LEFT JOIN users u ON u.id = e.id_user_delivered";

    static Equipment rowToEquipment(ResultSet rs) throws SQLException {
        Equipment e = new Equipment();
        e.setId(rs.getLong("id"));
        e.setIdClient(rs.getLong("id_client"));
        e.setBrand(rs.getString("brand"));
        e.setModel(rs.getString("model"));
        e.setSerial(rs.getString("serial"));
        e.setDefectForRepair(rs.getString("defect_for_repair"));
        e.setPrice(rs.getDouble("price"));
        e.setObs(rs.getString("obs"));
        e.setDescription(rs.getString("description"));
        e.setAutorizado(rs.getInt("autorizado") != 0);
        e.setDevolucao(rs.getInt("devolucao") != 0);
        e.setPronto(rs.getInt("pronto") != 0);
        e.setEntregue(rs.getInt("entregue") != 0);
        e.setGarantia(rs.getInt("garantia") != 0);
        e.setDepartureWarranty(rs.getInt("departure_warranty") != 0);
        e.setEntryDate(getNullableLong(rs, "entry_date"));
        e.setDepartureDate(getNullableLong(rs, "departure_date"));
        e.setEntryEquipmentWarranty(getNullableLong(rs, "entry_equipment_warranty"));
        e.setDepartureEquipmentWarranty(getNullableLong(rs, "departure_equipment_warranty"));
        e.setIdUserDelivered(getNullableLong(rs, "id_user_delivered"));
        e.setUserDeliveredLogin(rs.getString("user_delivered_login"));
        return e;
    }

    private static Equipment findById(Connection conn, long id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT_EQUIPMENTS + " WHERE e.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rowToEquipment(rs) : null;
            }
        }
    }

    /** Aparelho entregue junto com o nome do cliente dono da OS. */
    public record Delivered(String clientName, Equipment equipment) {}

    /**
     * Aparelhos marcados como entregues cuja data de saída cai no dia
     * informado (fuso local), ordenados pela hora da entrega.
     */
    public static List<Delivered> findDeliveredOn(LocalDate day) throws SQLException {
        ZoneId zone = ZoneId.systemDefault();
        long start = day.atStartOfDay(zone).toInstant().toEpochMilli();
        long end = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli();
        List<Delivered> result = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT e.*, u.login AS user_delivered_login, c.name AS client_name "
                     + "FROM equipments e "
                     + "JOIN clients c ON c.id = e.id_client "
                     + "LEFT JOIN users u ON u.id = e.id_user_delivered "
                     + "WHERE e.entregue = 1 AND e.departure_date >= ? AND e.departure_date < ? "
                     + "ORDER BY e.departure_date, e.id")) {
            ps.setLong(1, start);
            ps.setLong(2, end);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new Delivered(rs.getString("client_name"), rowToEquipment(rs)));
                }
            }
        }
        return result;
    }

    /**
     * Faturamento de cada mês do ano: soma dos preços dos aparelhos entregues,
     * pela data de saída (fuso local). Índice 0 = janeiro ... 11 = dezembro.
     */
    public static double[] revenueByMonth(int year) throws SQLException {
        ZoneId zone = ZoneId.systemDefault();
        long start = LocalDate.of(year, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli();
        long end = LocalDate.of(year + 1, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli();
        double[] months = new double[12];
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT departure_date, price FROM equipments "
                     + "WHERE entregue = 1 AND departure_date >= ? AND departure_date < ?")) {
            ps.setLong(1, start);
            ps.setLong(2, end);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int month = Instant.ofEpochMilli(rs.getLong("departure_date"))
                            .atZone(zone).getMonthValue();
                    months[month - 1] += rs.getDouble("price");
                }
            }
        }
        return months;
    }

    public static Equipment findById(long id) throws SQLException {
        try (Connection conn = Database.getConnection()) {
            return findById(conn, id);
        }
    }

    /**
     * Atualiza o equipamento. As datas são preenchidas uma única vez:
     * saída quando marcado "entregue", entrada da garantia quando marcado
     * "garantia" e saída da garantia quando marcado "entregue garantia".
     * Junto com a data de saída grava equipment.getIdUserDelivered() como
     * quem fez a entrega.
     * Devolve o registro como ficou no banco (ou null se não existir).
     */
    public static Equipment update(Equipment equipment) throws SQLException {
        try (Connection conn = Database.getConnection()) {
            return update(conn, equipment);
        }
    }

    private static Equipment update(Connection conn, Equipment equipment) throws SQLException {
        Equipment current = findById(conn, equipment.getId());
        if (current == null) {
            return null;
        }
        long now = Database.nowMillis();

        Long departureDate = current.getDepartureDate();
        Long userDelivered = current.getIdUserDelivered();
        if (equipment.isEntregue() && departureDate == null) {
            departureDate = now;
            userDelivered = equipment.getIdUserDelivered();
        }
        Long entryWarranty = current.getEntryEquipmentWarranty();
        if (equipment.isGarantia() && entryWarranty == null) {
            entryWarranty = now;
        }
        Long departureWarrantyDate = current.getDepartureEquipmentWarranty();
        if (equipment.isGarantia() && equipment.isDepartureWarranty() && departureWarrantyDate == null) {
            departureWarrantyDate = now;
        }

        try (PreparedStatement ps = conn.prepareStatement("""
                UPDATE equipments SET
                    brand = ?, model = ?, serial = ?, defect_for_repair = ?, price = ?, obs = ?,
                    description = ?, autorizado = ?, devolucao = ?, pronto = ?, entregue = ?,
                    garantia = ?, departure_warranty = ?, departure_date = ?,
                    entry_equipment_warranty = ?, departure_equipment_warranty = ?,
                    id_user_delivered = ?
                WHERE id = ?""")) {
            ps.setString(1, equipment.getBrand());
            ps.setString(2, equipment.getModel());
            ps.setString(3, equipment.getSerial());
            ps.setString(4, equipment.getDefectForRepair());
            ps.setDouble(5, equipment.getPrice());
            ps.setString(6, equipment.getObs());
            ps.setString(7, equipment.getDescription());
            ps.setInt(8, equipment.isAutorizado() ? 1 : 0);
            ps.setInt(9, equipment.isDevolucao() ? 1 : 0);
            ps.setInt(10, equipment.isPronto() ? 1 : 0);
            ps.setInt(11, equipment.isEntregue() ? 1 : 0);
            ps.setInt(12, equipment.isGarantia() ? 1 : 0);
            ps.setInt(13, equipment.isDepartureWarranty() ? 1 : 0);
            setNullableLong(ps, 14, departureDate);
            setNullableLong(ps, 15, entryWarranty);
            setNullableLong(ps, 16, departureWarrantyDate);
            setNullableLong(ps, 17, userDelivered);
            ps.setLong(18, equipment.getId());
            ps.executeUpdate();
        }
        return findById(conn, equipment.getId());
    }

    /**
     * Insere o equipamento com data de entrada = agora e devolve o registro salvo.
     * Os status marcados já na criação (ex.: entregue) recebem as mesmas datas
     * e o mesmo usuário da entrega que receberiam em {@link #update(Equipment)}.
     */
    public static Equipment create(Equipment equipment) throws SQLException {
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement("""
                     INSERT INTO equipments
                         (id_client, brand, model, serial, defect_for_repair, price, obs, description,
                          autorizado, devolucao, pronto, entregue, entry_date)
                     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, equipment.getIdClient());
            ps.setString(2, equipment.getBrand());
            ps.setString(3, equipment.getModel());
            ps.setString(4, equipment.getSerial());
            ps.setString(5, equipment.getDefectForRepair());
            ps.setDouble(6, equipment.getPrice());
            ps.setString(7, equipment.getObs());
            ps.setString(8, equipment.getDescription());
            ps.setInt(9, equipment.isAutorizado() ? 1 : 0);
            ps.setInt(10, equipment.isDevolucao() ? 1 : 0);
            ps.setInt(11, equipment.isPronto() ? 1 : 0);
            ps.setInt(12, equipment.isEntregue() ? 1 : 0);
            ps.setLong(13, Database.nowMillis());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                equipment.setId(keys.getLong(1));
            }
            return update(conn, equipment);
        }
    }
}
