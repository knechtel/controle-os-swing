package com.controleos.model;

import java.util.ArrayList;
import java.util.List;

public class Client {
    private Long id;
    private String name = "";
    private String cpf = "";
    private String telefone = "";
    private String endereco = "";
    private String email = "";
    /** Usuário que cadastrou o cliente (null se desconhecido). */
    private Long idUser;
    private String userLogin;
    private final List<Equipment> equipments = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCpf() { return cpf; }
    public void setCpf(String cpf) { this.cpf = cpf; }

    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }

    public String getEndereco() { return endereco; }
    public void setEndereco(String endereco) { this.endereco = endereco; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Long getIdUser() { return idUser; }
    public void setIdUser(Long idUser) { this.idUser = idUser; }

    /** Login de quem cadastrou, vindo do JOIN com users (só leitura). */
    public String getUserLogin() { return userLogin; }
    public void setUserLogin(String userLogin) { this.userLogin = userLogin; }

    public List<Equipment> getEquipments() { return equipments; }

    /** Primeiro equipamento da OS (a tela trabalha só com ele), ou null. */
    public Equipment firstEquipment() {
        return equipments.isEmpty() ? null : equipments.get(0);
    }

    @Override
    public String toString() {
        return "Id: " + id + ", name: " + name + ", cpf: " + cpf;
    }
}
