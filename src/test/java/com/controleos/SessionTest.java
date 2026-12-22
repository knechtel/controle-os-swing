package com.controleos;

import com.controleos.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SessionTest {

    @AfterEach
    void limpar() {
        Session.setCurrentUser(null);
    }

    @Test
    void semLoginNaoHaUsuarioNemAdmin() {
        Session.setCurrentUser(null);
        assertNull(Session.currentUser());
        assertNull(Session.currentUserId());
        assertFalse(Session.isAdmin());
    }

    @Test
    void guardaUsuarioLogado() {
        User u = new User(7L, "maria");
        Session.setCurrentUser(u);
        assertSame(u, Session.currentUser());
        assertEquals(7L, Session.currentUserId());
        assertFalse(Session.isAdmin());
    }

    @Test
    void reconheceAdmin() {
        Session.setCurrentUser(new User(1L, "admin"));
        assertTrue(Session.isAdmin());
    }

    @Test
    void isAdminLoginIgnoraMaiusculasEEspacos() {
        assertTrue(Session.isAdminLogin("admin"));
        assertTrue(Session.isAdminLogin("ADMIN"));
        assertTrue(Session.isAdminLogin("  Admin  "));
        assertFalse(Session.isAdminLogin("administrador"));
        assertFalse(Session.isAdminLogin(""));
        assertFalse(Session.isAdminLogin(null));
    }

    @Test
    void isCurrentUserComparaComOIdDoUsuarioLogado() {
        assertFalse(Session.isCurrentUser(7L), "sem login ninguém é o usuário logado");
        Session.setCurrentUser(new User(7L, "maria"));
        assertTrue(Session.isCurrentUser(7L));
        assertFalse(Session.isCurrentUser(8L));
        assertFalse(Session.isCurrentUser(null));
    }
}
