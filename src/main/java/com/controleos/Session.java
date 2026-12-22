package com.controleos;

import com.controleos.db.Database;
import com.controleos.model.User;

/** Usuário logado na aplicação. Fica null quando o app é aberto com --no-login. */
public final class Session {

    private static User currentUser;

    private Session() {}

    public static User currentUser() {
        return currentUser;
    }

    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    /** Id do usuário logado, ou null se não houver login. */
    public static Long currentUserId() {
        return currentUser == null ? null : currentUser.getId();
    }

    /** True se há login e o id é o do usuário logado. */
    public static boolean isCurrentUser(Long id) {
        return id != null && currentUser != null && id.equals(currentUser.getId());
    }

    /** True se o usuário logado é o administrador (login "admin"). */
    public static boolean isAdmin() {
        return currentUser != null && isAdminLogin(currentUser.getLogin());
    }

    /** True se o login é o do administrador. */
    public static boolean isAdminLogin(String login) {
        return Database.DEFAULT_LOGIN.equalsIgnoreCase(login == null ? "" : login.trim());
    }
}
