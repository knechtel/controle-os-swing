package com.controleos.service;

import com.controleos.db.Database;
import com.controleos.model.Client;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ClientService {

    private ClientService() {}

    private static Client rowToClient(ResultSet rs) throws SQLException {
        Client c = new Client();
        c.setId(rs.getLong("id"));
        c.setName(rs.getString("name"));
        c.setCpf(rs.getString("cpf"));
        c.setEmail(rs.getString("email"));
        c.setEndereco(rs.getString("address"));
        c.setTelefone(rs.getString("phone"));
        return c;
    }

    /** Todos os clientes com seus equipamentos, ordenados por id. */
    public static List<Client> findAll() throws SQLException {
        Map<Long, Client> byId = new LinkedHashMap<>();
        try (Connection conn = Database.getConnection();
             Statement st = conn.createStatement()) {
            try (ResultSet rs = st.executeQuery("SELECT * FROM clients ORDER BY id")) {
                while (rs.next()) {
                    Client c = rowToClient(rs);
                    byId.put(c.getId(), c);
                }
            }
            try (ResultSet rs = st.executeQuery("SELECT * FROM equipments ORDER BY id")) {
                while (rs.next()) {
                    Client c = byId.get(rs.getLong("id_client"));
                    if (c != null) {
                        c.getEquipments().add(EquipmentService.rowToEquipment(rs));
                    }
                }
            }
        }
        return new ArrayList<>(byId.values());
    }

    public static Client findById(long id) throws SQLException {
        try (Connection conn = Database.getConnection()) {
            Client client;
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM clients WHERE id = ?")) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return null;
                    }
                    client = rowToClient(rs);
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT * FROM equipments WHERE id_client = ? ORDER BY id")) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        client.getEquipments().add(EquipmentService.rowToEquipment(rs));
                    }
                }
            }
            return client;
        }
    }

    public static void update(Client client) throws SQLException {
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE clients SET name = ?, email = ?, cpf = ?, phone = ?, address = ? WHERE id = ?")) {
            ps.setString(1, client.getName());
            ps.setString(2, client.getEmail());
            ps.setString(3, client.getCpf());
            ps.setString(4, client.getTelefone());
            ps.setString(5, client.getEndereco());
            ps.setLong(6, client.getId());
            ps.executeUpdate();
        }
    }

    /** Insere o cliente e devolve o id gerado. */
    public static long create(Client client) throws SQLException {
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO clients (name, email, cpf, phone, address) VALUES (?, ?, ?, ?, ?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, client.getName());
            ps.setString(2, client.getEmail());
            ps.setString(3, client.getCpf());
            ps.setString(4, client.getTelefone());
            ps.setString(5, client.getEndereco());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }
}
