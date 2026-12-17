package com.controleos;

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
}
