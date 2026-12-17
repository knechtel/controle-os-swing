package com.controleos.model;

/** Usuário do sistema. A senha nunca é carregada do banco (só o hash fica lá). */
public class User {
    private Long id;
    private String login = "";

    public User() {}

    public User(Long id, String login) {
        this.id = id;
        this.login = login;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getLogin() { return login; }
    public void setLogin(String login) { this.login = login; }

    @Override
    public String toString() {
        return "Id: " + id + ", login: " + login;
    }
}
