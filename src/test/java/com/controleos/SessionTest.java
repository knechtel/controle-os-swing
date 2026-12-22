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
}
