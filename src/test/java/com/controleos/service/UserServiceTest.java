package com.controleos.service;

import com.controleos.TestDatabase;
import com.controleos.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UserServiceTest {

    @BeforeEach
    void setUp() throws SQLException {
        TestDatabase.reset();
    }

    @Test
    void autenticaComLoginESenhaCorretos() throws SQLException {
        long id = UserService.create("maria", "s3nha");
        User u = UserService.authenticate("maria", "s3nha");
        assertNotNull(u);
        assertEquals(id, u.getId());
        assertEquals("maria", u.getLogin());
    }

    @Test
    void naoAutenticaComSenhaErradaOuLoginInexistente() throws SQLException {
        UserService.create("maria", "s3nha");
        assertNull(UserService.authenticate("maria", "errada"));
        assertNull(UserService.authenticate("maria", "S3NHA"));
        assertNull(UserService.authenticate("ninguem", "s3nha"));
    }

    @Test
    void createGravaSenhaComoHash() throws SQLException {
        UserService.create("maria", "s3nha");
        // a senha em texto puro não pode servir como hash
        assertNull(UserService.authenticate("maria", com.controleos.db.Database.hashPassword("s3nha")));
    }

    @Test
    void createComLoginDuplicadoFalha() throws SQLException {
        UserService.create("maria", "1");
        assertThrows(SQLException.class, () -> UserService.create("maria", "2"));
    }

    @Test
    void findAllOrdenaPorLoginSemDiferenciarMaiusculas() throws SQLException {
        UserService.create("zeca", "1");
        UserService.create("Bruno", "1");
        UserService.create("carla", "1");
        List<String> logins = UserService.findAll().stream().map(User::getLogin).toList();
        assertEquals(List.of("admin", "Bruno", "carla", "zeca"), logins);
    }

    @Test
    void loginExistsConsideraOIdExcluido() throws SQLException {
        long id = UserService.create("maria", "1");
        assertTrue(UserService.loginExists("maria", null));
        assertFalse(UserService.loginExists("maria", id));
        assertTrue(UserService.loginExists("admin", id));
        assertFalse(UserService.loginExists("outro", null));
    }

    @Test
    void updateTrocaLoginESenha() throws SQLException {
        long id = UserService.create("maria", "antiga");
        UserService.update(id, "maria.silva", "nova");
        assertNull(UserService.authenticate("maria", "antiga"));
        assertNull(UserService.authenticate("maria.silva", "antiga"));
        assertNotNull(UserService.authenticate("maria.silva", "nova"));
    }

    @Test
    void updateComSenhaVaziaOuNulaMantemASenha() throws SQLException {
        long id = UserService.create("maria", "antiga");
        UserService.update(id, "maria2", "");
        assertNotNull(UserService.authenticate("maria2", "antiga"));
        UserService.update(id, "maria3", null);
        assertNotNull(UserService.authenticate("maria3", "antiga"));
    }

    @Test
    void countEDelete() throws SQLException {
        assertEquals(1, UserService.count());
        long id = UserService.create("maria", "1");
        assertEquals(2, UserService.count());
        UserService.delete(id);
        assertEquals(1, UserService.count());
        assertNull(UserService.authenticate("maria", "1"));
    }

    @Test
    void deleteDeIdInexistenteNaoFalhaNemApagaNinguem() throws SQLException {
        long id = UserService.create("maria", "1");
        List<User> antes = UserService.findAll();

        assertDoesNotThrow(() -> UserService.delete(id + 1000));

        assertEquals(2, UserService.count());
        assertEquals(antes.stream().map(User::getId).toList(),
                UserService.findAll().stream().map(User::getId).toList());
        assertNotNull(UserService.authenticate("maria", "1"));
    }
}
